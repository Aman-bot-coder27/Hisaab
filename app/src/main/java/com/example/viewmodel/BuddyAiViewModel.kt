package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BuddyChatMessage
import com.example.data.HisaabGroup
import com.example.data.SmartDraftExpense
import com.example.data.SuggestedSettlement
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class BuddyAiViewModel : ViewModel() {

    companion object {
        private const val TAG = "BuddyAiViewModel"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
    }

    private val _messages = MutableStateFlow<List<BuddyChatMessage>>(
        listOf(
            BuddyChatMessage(
                id = "msg_welcome_live",
                isUser = false,
                text = "Namaste! Main Buddy hoon — aapka live AI Hisaab Assistant. Aapke Firestore groups, member balances, aur expenses mere saath real-time connected hain. Puchiye \"Kis-kisko kitna dena hai?\" ya boliye \"Draft ₹500 Chai expense\"!",
                timestampLabel = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
            )
        )
    )
    val messages: StateFlow<List<BuddyChatMessage>> = _messages.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _deepThinkingEnabled = MutableStateFlow(false)
    val deepThinkingEnabled: StateFlow<Boolean> = _deepThinkingEnabled.asStateFlow()

    private val _dailyQueryCount = MutableStateFlow(20)
    val dailyQueryCount: StateFlow<Int> = _dailyQueryCount.asStateFlow()

    private val conversationHistory = mutableListOf<Content>()

    fun toggleDeepThinking() {
        _deepThinkingEnabled.value = !_deepThinkingEnabled.value
    }

    fun sendUserPrompt(
        promptText: String,
        hisaabContext: String,
        groups: List<HisaabGroup>,
        currentUserId: String = "",
        suggestedSettlementsByGroup: Map<String, List<SuggestedSettlement>> = emptyMap()
    ) {
        val cleanPrompt = promptText.trim()
        if (cleanPrompt.isBlank() || _isGenerating.value) return

        val nowLabel = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
        val userMsg = BuddyChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            isUser = true,
            text = cleanPrompt,
            timestampLabel = nowLabel
        )
        _messages.value = _messages.value + userMsg
        if (_dailyQueryCount.value > 0) {
            _dailyQueryCount.value -= 1
        }

        val detectedDraft = parseSmartDraftFromLiveGroups(cleanPrompt, groups)
        val detectedSettle = findLiveSettlementAction(cleanPrompt, currentUserId, suggestedSettlementsByGroup)

        val assistantMsgId = "msg_${UUID.randomUUID().toString().take(8)}"
        val placeholderMsg = BuddyChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = if (_deepThinkingEnabled.value) "Analyzing your live Firestore Hisaab ledger..." else "Checking your live Hisaab ledger...",
            timestampLabel = nowLabel,
            smartDraft = detectedDraft,
            settleActionGroupId = detectedSettle?.groupId,
            settleActionFromMemberId = detectedSettle?.fromMemberId,
            settleActionToMemberId = detectedSettle?.toMemberId,
            settleActionRecipientName = detectedSettle?.recipientName,
            settleActionAmount = detectedSettle?.amount
        )
        _messages.value = _messages.value + placeholderMsg
        _isGenerating.value = true

        viewModelScope.launch {
            val systemInstructionText = buildSystemInstruction(hisaabContext)
            val userTurn = content("user") { text(cleanPrompt) }
            val requestHistory = conversationHistory + userTurn

            try {
                val streamedResponse = generateBuddyStreamWithFailover(
                    systemInstructionText = systemInstructionText,
                    history = requestHistory,
                    deepThinking = _deepThinkingEnabled.value,
                    onPartialUpdate = { partial ->
                        updateMessageText(assistantMsgId, partial, isError = false)
                    }
                )
                val finalResponse = streamedResponse.trim()
                if (finalResponse.isNotEmpty()) {
                    updateMessageText(assistantMsgId, finalResponse, isError = false)
                    conversationHistory.add(userTurn)
                    conversationHistory.add(content("model") { text(finalResponse) })
                } else {
                    updateMessageText(
                        assistantMsgId,
                        "Buddy received an empty response from Gemini. Please tap your question again.",
                        isError = true
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Buddy AI live generation failed", e)
                updateMessageText(
                    assistantMsgId,
                    "Buddy could not reach Gemini right now (${e.localizedMessage ?: "Network/AI error"}). Please try sending your message again.",
                    isError = true
                )
            } finally {
                _isGenerating.value = false
            }
        }
    }

    private fun updateMessageText(messageId: String, newText: String, isError: Boolean) {
        _messages.value = _messages.value.map { msg ->
            if (msg.id == messageId) msg.copy(text = newText, isError = isError) else msg
        }
    }

    private suspend fun generateBuddyStreamWithFailover(
        systemInstructionText: String,
        history: List<Content>,
        deepThinking: Boolean,
        onPartialUpdate: (String) -> Unit
    ): String {
        val primaryThinkingLevel = if (deepThinking) ThinkingLevel.HIGH else ThinkingLevel.LOW

        var accumulated = ""
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                    modelName = PRIMARY_MODEL,
                    generationConfig = generationConfig {
                        thinkingConfig = thinkingConfig {
                            thinkingLevel = primaryThinkingLevel
                        }
                    },
                    systemInstruction = content { text(systemInstructionText) }
                )
                model.generateContentStream(history).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        accumulated += piece
                        onPartialUpdate(accumulated)
                    }
                }
                accumulated
            }
        } catch (e: CancellationException) {
            if (accumulated.isNotEmpty()) return accumulated
            Log.w(TAG, "Primary model timed out, failing over to $FALLBACK_MODEL", e)
        } catch (e: Exception) {
            if (accumulated.isNotEmpty()) return accumulated
            Log.w(TAG, "Primary model failed, failing over to $FALLBACK_MODEL", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) {
            val fallbackModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = FALLBACK_MODEL,
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = ThinkingLevel.MINIMAL
                    }
                },
                systemInstruction = content { text(systemInstructionText) }
            )
            var fallbackAccum = ""
            fallbackModel.generateContentStream(history).collect { chunk ->
                val piece = chunk.text.orEmpty()
                if (piece.isNotEmpty()) {
                    fallbackAccum += piece
                    onPartialUpdate(fallbackAccum)
                }
            }
            fallbackAccum
        }
    }

    private fun buildSystemInstruction(hisaabContext: String): String {
        return """
            You are Buddy, the friendly India-first AI Hisaab Assistant inside the Hisaab app ("Hisaab kitaab, bina jhagde ke").
            Follow these rules strictly on every turn:
            1. Reply dynamically and conversationally in natural Hinglish (or the user's requested language), grounded 100% in the LIVE HISAAB LEDGER CONTEXT below.
            2. Never invent fake groups (like Goa Trip or Priya Verma) if they are not in the LIVE HISAAB LEDGER CONTEXT below. If the user has 0 groups, tell them kindly that "Abhi koi hisaab pending nahi hai — pehla group banayein!"
            3. Strictly use the terminology: "Group", "Expense", "Split", "Settle up", "Milna hai" (always with + sign), "Dena hai" (always with − sign), and "Settled". NEVER use the phrase "Lena hai".
            4. Quote exact ₹ rupee amounts and member names from the live Firestore ledger context below.
            5. Keep responses concise (3-6 lines or bullet points).
            6. If the user asks to draft or add an expense (e.g. "Draft ₹500 Chai expense"), confirm the exact group and per-person split shown in the interactive Smart Draft Expense card below.

            LIVE HISAAB LEDGER CONTEXT:
            $hisaabContext
        """.trimIndent()
    }

    private fun parseSmartDraftFromLiveGroups(prompt: String, groups: List<HisaabGroup>): SmartDraftExpense? {
        if (groups.isEmpty()) return null
        val lower = prompt.lowercase()
        val isDraftIntent = lower.contains("draft") ||
            lower.contains("add expense") ||
            lower.contains("kharch") ||
            lower.contains("split") ||
            lower.contains("chai") ||
            lower.contains("dinner") ||
            lower.contains("lunch") ||
            lower.contains("cab") ||
            lower.contains("bill")

        val amountMatch = Regex("""(?:₹|rs\.?|inr)?\s*(\d{2,7})""", RegexOption.IGNORE_CASE).find(prompt)
        val amount = amountMatch?.groupValues?.getOrNull(1)?.toLongOrNull() ?: return null
        if (!isDraftIntent) return null

        val matchedGroup = groups.firstOrNull { grp ->
            lower.contains(grp.name.lowercase()) ||
                grp.name.split(" ").any { word -> word.length >= 3 && lower.contains(word.lowercase()) }
        } ?: groups.first()

        val category = when {
            lower.contains("flight") || lower.contains("cab") || lower.contains("uber") || lower.contains("ola") || lower.contains("fuel") -> "Travel"
            lower.contains("hotel") || lower.contains("rent") || lower.contains("wifi") || lower.contains("stay") -> "Stay"
            lower.contains("shop") || lower.contains("grocery") || lower.contains("blinkit") -> "Shopping"
            else -> "Food"
        }

        val cleanedTitle = prompt
            .replace(Regex("""(?i)\b(draft|add|expense|split|for|in|group|rs\.?|inr)\b"""), "")
            .replace(Regex("""₹?\s*\d{2,7}"""), "")
            .trim()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
            .ifBlank { "Group Expense" }

        val count = matchedGroup.parsedMembers().size.coerceAtLeast(1)
        return SmartDraftExpense(
            groupId = matchedGroup.id,
            groupName = matchedGroup.name,
            title = cleanedTitle.take(40),
            amount = amount,
            category = category,
            splitType = "Equally",
            memberCount = count,
            perPersonAmount = amount / count
        )
    }

    private data class LiveSettleAction(
        val groupId: String,
        val fromMemberId: String,
        val toMemberId: String,
        val recipientName: String,
        val amount: Long
    )

    private fun findLiveSettlementAction(
        prompt: String,
        currentUserId: String,
        suggestedByGroup: Map<String, List<SuggestedSettlement>>
    ): LiveSettleAction? {
        if (currentUserId.isBlank()) return null
        val lower = prompt.lowercase()
        if (!lower.contains("dena") && !lower.contains("settle") && !lower.contains("pay") && !lower.contains("hisaab")) {
            return null
        }
        for ((groupId, suggestions) in suggestedByGroup) {
            val myDebt = suggestions.firstOrNull { it.fromMember.id == currentUserId && it.amount > 0L }
            if (myDebt != null) {
                return LiveSettleAction(
                    groupId = groupId,
                    fromMemberId = myDebt.fromMember.id,
                    toMemberId = myDebt.toMember.id,
                    recipientName = myDebt.toMember.name,
                    amount = myDebt.amount
                )
            }
        }
        return null
    }
}
