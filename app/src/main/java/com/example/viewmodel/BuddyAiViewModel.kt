package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BuddyChatMessage
import com.example.data.DebtSimplifier
import com.example.data.HisaabGroup
import com.example.data.SmartDraftExpense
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
import java.util.UUID

class BuddyAiViewModel : ViewModel() {

    companion object {
        private const val TAG = "BuddyAiViewModel"
        private const val PRIMARY_MODEL = "gemini-2.5-flash"
        private const val FALLBACK_MODEL = "gemini-2.5-flash-lite"
        private const val DEEP_THINKING_MODEL = "gemini-2.5-pro"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
    }

    private val _messages = MutableStateFlow<List<BuddyChatMessage>>(
        listOf(
            BuddyChatMessage(
                id = "msg_welcome_1",
                isUser = false,
                text = "Namaste Aarav! Main Buddy hoon — aapka AI Hisaab Assistant. Ask me anything about your group balances, Goa Trip spend, or tell me to draft an expense!",
                timestampLabel = "10:15 AM"
            ),
            BuddyChatMessage(
                id = "msg_user_initial",
                isUser = true,
                text = "Kis-kisko kitna dena hai?",
                timestampLabel = "10:16 AM"
            ),
            BuddyChatMessage(
                id = "msg_buddy_initial",
                isUser = false,
                text = "Aapka overall net balance +₹1,630 (Milna hai) hai:\n\n• Koramangala Flat 4B: Aapko Priya Verma ko −₹820 Dena hai (WiFi & Utilities).\n• Goa Trip 2026: Aapko Rohan (+₹1,450) aur Kabir (+₹400) se total +₹1,850 Milna hai.\n• Office Chai & Snacks: Aapko +₹600 Milna hai.\n• Lonavala Weekend: Settled ₹0.",
                timestampLabel = "10:16 AM",
                settleActionGroupId = "grp_flat_4b",
                settleActionRecipientName = "Priya Verma",
                settleActionAmount = 820L
            )
        )
    )
    val messages: StateFlow<List<BuddyChatMessage>> = _messages.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _deepThinkingEnabled = MutableStateFlow(false)
    val deepThinkingEnabled: StateFlow<Boolean> = _deepThinkingEnabled.asStateFlow()

    private val _dailyQueryCount = MutableStateFlow(18)
    val dailyQueryCount: StateFlow<Int> = _dailyQueryCount.asStateFlow()

    private val conversationHistory = mutableListOf<Content>()

    fun toggleDeepThinking() {
        _deepThinkingEnabled.value = !_deepThinkingEnabled.value
    }

    fun sendUserPrompt(
        promptText: String,
        hisaabContext: String,
        groups: List<HisaabGroup>
    ) {
        val cleanPrompt = promptText.trim()
        if (cleanPrompt.isBlank() || _isGenerating.value) return

        val userMsg = BuddyChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            isUser = true,
            text = cleanPrompt,
            timestampLabel = "Just now"
        )
        _messages.value = _messages.value + userMsg
        if (_dailyQueryCount.value > 0) {
            _dailyQueryCount.value -= 1
        }

        // Detect if the prompt is asking to draft an expense or settle up
        val detectedDraft = parseSmartDraftFromPrompt(cleanPrompt, groups)
        val detectedSettle = parseSettleUpFromPrompt(cleanPrompt)

        val assistantMsgId = "msg_${UUID.randomUUID().toString().take(8)}"
        val placeholderMsg = BuddyChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = if (_deepThinkingEnabled.value) "Deep thinking across your Hisaab ledger..." else "Checking your Hisaab ledger...",
            timestampLabel = "Just now",
            smartDraft = detectedDraft,
            settleActionGroupId = detectedSettle?.first,
            settleActionRecipientName = detectedSettle?.second,
            settleActionAmount = detectedSettle?.third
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
                        updateMessageText(assistantMsgId, partial)
                    }
                )
                val finalResponse = streamedResponse.trim().ifBlank {
                    buildDeterministicFallbackReply(cleanPrompt, detectedDraft)
                }
                updateMessageText(assistantMsgId, finalResponse)
                conversationHistory.add(userTurn)
                conversationHistory.add(content("model") { text(finalResponse) })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Buddy AI generation failed, falling back to context summary", e)
                val fallbackText = buildDeterministicFallbackReply(cleanPrompt, detectedDraft)
                updateMessageText(assistantMsgId, fallbackText)
            } finally {
                _isGenerating.value = false
            }
        }
    }

    private fun updateMessageText(messageId: String, newText: String) {
        _messages.value = _messages.value.map { msg ->
            if (msg.id == messageId) msg.copy(text = newText) else msg
        }
    }

    private suspend fun generateBuddyStreamWithFailover(
        systemInstructionText: String,
        history: List<Content>,
        deepThinking: Boolean,
        onPartialUpdate: (String) -> Unit
    ): String {
        val primaryModelName = if (deepThinking) DEEP_THINKING_MODEL else PRIMARY_MODEL
        val primaryThinkingLevel = if (deepThinking) ThinkingLevel.HIGH else ThinkingLevel.LOW

        var accumulated = ""
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                    modelName = primaryModelName,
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
            Follow these strict rules:
            1. Speak naturally in clear English + Hinglish.
            2. Strictly use the terminology: "Group", "Expense", "Split", "Settle up", "Milna hai" (always with + sign), "Dena hai" (always with − sign), and "Settled". NEVER use the phrase "Lena hai".
            3. Always quote exact ₹ figures from the live ledger context below.
            4. Keep responses concise (3-6 lines max) and well-structured with bullet points.
            5. If the user asks to draft an expense (e.g. "Draft ₹500 Chai expense"), confirm that you have prepared the Smart Draft Expense card below so they can tap "Review & Save Expense".

            LIVE HISAAB LEDGER CONTEXT:
            $hisaabContext
        """.trimIndent()
    }

    private fun parseSmartDraftFromPrompt(prompt: String, groups: List<HisaabGroup>): SmartDraftExpense? {
        val lower = prompt.lowercase()
        val isDraftIntent = lower.contains("draft") ||
            lower.contains("add expense") ||
            lower.contains("kharch") ||
            lower.contains("chai") ||
            lower.contains("split ₹") ||
            lower.contains("bill")

        if (!isDraftIntent && !Regex("""₹?\s*(\d{2,6})""").containsMatchIn(prompt)) {
            return null
        }

        val amountMatch = Regex("""(?:₹|rs\.?|inr)?\s*(\d{2,6})""", RegexOption.IGNORE_CASE).find(prompt)
        val amount = amountMatch?.groupValues?.getOrNull(1)?.toLongOrNull() ?: if (lower.contains("chai")) 500L else return null

        val matchedGroup = when {
            lower.contains("goa") || lower.contains("trip") -> groups.find { it.id == "grp_goa_2026" }
            lower.contains("flat") || lower.contains("koramangala") || lower.contains("rent") -> groups.find { it.id == "grp_flat_4b" }
            lower.contains("chai") || lower.contains("office") || lower.contains("snack") -> groups.find { it.id == "grp_office_chai" }
            lower.contains("lonavala") -> groups.find { it.id == "grp_lonavala" }
            else -> groups.find { it.id == "grp_office_chai" } ?: groups.firstOrNull()
        } ?: return null

        val category = when {
            lower.contains("flight") || lower.contains("cab") || lower.contains("scooty") || lower.contains("fuel") -> "Travel"
            lower.contains("villa") || lower.contains("hotel") || lower.contains("rent") || lower.contains("wifi") -> "Stay"
            lower.contains("shop") || lower.contains("grocery") -> "Shopping"
            else -> "Food"
        }

        val title = when {
            lower.contains("chai") -> "Evening Chai & Samosa"
            lower.contains("dinner") -> "Team Dinner"
            lower.contains("cab") -> "Airport Cab Split"
            else -> "Quick Group Expense"
        }

        val count = matchedGroup.members.size.coerceAtLeast(1)
        return SmartDraftExpense(
            groupId = matchedGroup.id,
            groupName = matchedGroup.name,
            title = title,
            amount = amount,
            category = category,
            splitType = "Equally",
            memberCount = count,
            perPersonAmount = amount / count
        )
    }

    private fun parseSettleUpFromPrompt(prompt: String): Triple<String, String, Long>? {
        val lower = prompt.lowercase()
        return if (lower.contains("dena") || lower.contains("priya") || lower.contains("flat") || lower.contains("kis-kisko")) {
            Triple("grp_flat_4b", "Priya Verma", 820L)
        } else null
    }

    private fun buildDeterministicFallbackReply(prompt: String, draft: SmartDraftExpense?): String {
        val lower = prompt.lowercase()
        if (draft != null) {
            return "Maine ${draft.groupName} ke liye ${DebtSimplifier.formatRupees(draft.amount)} ka \"${draft.title}\" Smart Draft ready kar diya hai (${draft.memberCount} members mein Equally split = ${DebtSimplifier.formatRupees(draft.perPersonAmount)}/person). Neeche card par tap karke pre-fill aur save karein!"
        }
        return when {
            lower.contains("goa") -> {
                "Goa Trip 2026 Hisaab Summary:\n" +
                    "• Total Group Spend: ₹18,400 (Villa ₹12,000, Thalassa Dinner ₹4,800, Scooty Fuel ₹1,600)\n" +
                    "• Aapko Milna hai: +₹1,850 (Rohan Sharma se +₹1,450 aur Kabir Nair se +₹400)."
            }
            lower.contains("flat") || lower.contains("priya") -> {
                "Koramangala Flat 4B Hisaab:\n" +
                    "• Total Spend: ₹5,680 (ACT Fibernet + Blinkit Groceries + Maid)\n" +
                    "• Aapko Priya Verma ko −₹820 Dena hai (UPI: priya@okaxis)."
            }
            lower.contains("chai") || lower.contains("office") -> {
                "Office Chai & Snacks Hisaab:\n" +
                    "• Total Spend: ₹900\n" +
                    "• Aapko +₹600 Milna hai (Neha +₹300, Vikram +₹300)."
            }
            else -> {
                "Aapka Overall Hisaab Net Balance +₹1,630 hai:\n" +
                    "• Aapko Milna hai: +₹2,450 (Goa Trip 2026 +₹1,850, Office Chai & Snacks +₹600)\n" +
                    "• Aapko Dena hai: −₹820 (Koramangala Flat 4B mein Priya Verma ko)\n" +
                    "• Lonavala Weekend: Settled ₹0"
            }
        }
    }
}
