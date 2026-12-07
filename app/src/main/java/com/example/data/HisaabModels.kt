package com.example.data

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Normalizes any Indian mobile number input into strict E.164 format (+91XXXXXXXXXX).
 * Returns null if the input does not contain a valid 10-digit Indian mobile number.
 */
fun normalizeIndianPhone(rawPhone: String): String? {
    val digitsOnly = rawPhone.filter { it.isDigit() }
    val tenDigits = when {
        digitsOnly.length == 10 -> digitsOnly
        digitsOnly.length == 12 && digitsOnly.startsWith("91") -> digitsOnly.substring(2)
        digitsOnly.length == 11 && digitsOnly.startsWith("0") -> digitsOnly.substring(1)
        else -> return null
    }
    if (tenDigits.length != 10 || tenDigits.first() !in listOf('6', '7', '8', '9')) {
        return null
    }
    return "+91$tenDigits"
}

fun formatIndianPhoneDisplay(e164Phone: String): String {
    val norm = normalizeIndianPhone(e164Phone) ?: return e164Phone
    val digits = norm.removePrefix("+91")
    return if (digits.length == 10) "+91 ${digits.substring(0, 5)} ${digits.substring(5)}" else norm
}

fun isValidUpiId(upiId: String?): Boolean {
    if (upiId.isNullOrBlank()) return false
    val trimmed = upiId.trim()
    val parts = trimmed.split("@")
    return parts.size == 2 && parts[0].length >= 2 && parts[1].length >= 2 && !trimmed.contains(" ")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val upiId: String = "",
    val language: String = "Hinglish", // "English", "Hinglish", "Hindi"
    val darkMode: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val pushNotifications: Boolean = true,
    val whatsappReminders: Boolean = true
) {
    val avatarInitials: String
        get() = DebtSimplifier.initialsFor(name.ifBlank { "Hisaab User" })
    val themeMode: String
        get() = if (darkMode) "Dark" else "Light"
    val hasVerifiedIndianPhone: Boolean
        get() = normalizeIndianPhone(phone) != null
}

data class GroupMember(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val upiId: String = "",
    val avatarInitials: String = "GM",
    val role: String = "Member", // "Admin", "Member", "Placeholder"
    val avatarColorKey: String = "secondary",
    val isPlaceholder: Boolean = role == "Placeholder" || id.startsWith("placeholder_")
) {
    val hasValidUpi: Boolean
        get() = !isPlaceholder && isValidUpiId(upiId)
}

data class ExpenseSplit(
    val memberId: String = "",
    val memberName: String = "",
    val amount: Long = 0L,
    val percentage: Double = 0.0,
    val shares: Int = 1,
    val amountDouble: Double = amount.toDouble()
)

data class ExpenseComment(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    val timeLabel: String = "",
    val timestampLabel: String = timeLabel.ifBlank { "Just now" }
)

private const val INVITE_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

/**
 * Generates a unique, uppercase 6-character alphanumeric invite code (e.g. "KOT482").
 */
fun generateSixCharInviteCode(seed: String = ""): String {
    val cleanAlnum = seed.uppercase(Locale.US).filter { it.isLetterOrDigit() }
    return buildString(6) {
        for (i in 0 until 6) {
            val idx = if (cleanAlnum.isNotEmpty()) {
                val h = (cleanAlnum.hashCode() xor (i * 31 + System.nanoTime().toInt())) and 0x7FFFFFFF
                h % INVITE_CODE_ALPHABET.length
            } else {
                (0 until INVITE_CODE_ALPHABET.length).random()
            }
            append(INVITE_CODE_ALPHABET[idx])
        }
    }
}

/**
 * Normalizes any invite code or deep link input (`KOT482`, `hisaab://join?code=KOT482`, `HISAAB-KOT482`)
 * into a clean uppercase alphanumeric invite code.
 */
fun normalizeInviteCode(rawInput: String): String {
    val trimmed = rawInput.trim()
    val fromQuery = if (trimmed.contains("code=", ignoreCase = true)) {
        trimmed.substringAfter("code=", "").substringBefore("&").trim()
    } else if (trimmed.contains("/join/", ignoreCase = true)) {
        trimmed.substringAfterLast("/join/", "").substringBefore("?").trim()
    } else {
        trimmed
    }
    val withoutPrefix = if (fromQuery.startsWith("HISAAB-", ignoreCase = true)) {
        fromQuery.substringAfter("-")
    } else {
        fromQuery
    }
    return withoutPrefix.uppercase(Locale.US).filter { it.isLetterOrDigit() }.take(12)
}

sealed interface JoinGroupResult {
    data class Joined(val group: HisaabGroup) : JoinGroupResult
    data class AlreadyMember(val group: HisaabGroup) : JoinGroupResult
    data class NotFound(val message: String) : JoinGroupResult
    data class InvalidCode(val message: String) : JoinGroupResult
    data class Failure(val message: String) : JoinGroupResult
}

@Keep
@IgnoreExtraProperties
data class HisaabGroup(
    val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val category: String = "Trip", // "Trip", "Flat", "Office", "Other"
    val emoji: String = "flight_takeoff",
    val inviteCode: String = "KOT482",
    val simplifyDebts: Boolean = true,
    val defaultSplitType: String = "EQUAL",
    val memberIds: List<String> = emptyList(),
    val membersJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val archived: Boolean = false
) {
    val createdBy: String get() = ownerId
    val type: String get() = category
    val iconName: String get() = emoji
    val members: List<GroupMember> get() = parseMembersJson(membersJson)
    fun parsedMembers(): List<GroupMember> = parseMembersJson(membersJson)

    fun isAdmin(userId: String): Boolean =
        ownerId == userId || parsedMembers().any { it.id == userId && it.role.equals("Admin", ignoreCase = true) }

    /**
     * Always returns a clean 6-character uppercase alphanumeric invite code (e.g., `KOT482`).
     */
    val sixCharInviteCode: String
        get() {
            val cleaned = normalizeInviteCode(inviteCode)
            return if (cleaned.length == 6) {
                cleaned
            } else {
                val base = (cleaned + id.uppercase(Locale.US).filter { it.isLetterOrDigit() } + "KOT482")
                base.take(6)
            }
        }

    /**
     * Deep link URI `hisaab://join?code={inviteCode}` for Share, WhatsApp, Copy, and QR Code.
     */
    val deepLinkInviteUri: String
        get() = "hisaab://join?code=$sixCharInviteCode"
}

@Keep
@IgnoreExtraProperties
data class ExpenseItem(
    val id: String = "",
    val ownerId: String = "",
    val groupId: String = "",
    val groupName: String = "",
    val title: String = "",
    val amount: Long = 0L,
    val category: String = "Food",
    val paidByMemberId: String = "",
    val paidByName: String = "",
    val splitType: String = "EQUAL", // "EQUAL", "EXACT", "PERCENTAGE"
    val memberIds: List<String> = emptyList(),
    val splitsJson: String = "{}",
    val commentsJson: String = "[]",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val editHistory: List<String> = emptyList()
) {
    val paidById: String get() = paidByMemberId
    val dateLabel: String
        get() = notes.ifBlank {
            SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(createdAt))
        }
    val dateGroupLabel: String get() = dateLabel
    val splits: List<ExpenseSplit>
        get() {
            val map = parsedSplits()
            return map.entries.map { (mId, amt) ->
                ExpenseSplit(
                    memberId = mId,
                    memberName = mId,
                    amount = amt.toLong(),
                    percentage = if (amount > 0) (amt * 100.0 / amount) else 0.0,
                    shares = 1
                )
            }
        }
    val comments: List<ExpenseComment>
        get() = parsedComments()

    /**
     * True when the expense has only 1 active payer and 1 active split member (amount > 0) and they are the same member.
     */
    val isSoloPersonalExpense: Boolean
        get() {
            val activePayers = parsedPayers().filter { it.value > 0L }
            val activeSplits = parsedSplits().filter { it.value > 0 }
            return activePayers.size == 1 && activeSplits.size == 1 &&
                activePayers.keys.first() == activeSplits.keys.first()
        }

    val isMultiPayer: Boolean
        get() = parsedPayers().count { it.value > 0L } > 1

    fun parsedSplits(): Map<String, Int> = parseIntMapJson(splitsJson)
    fun parsedPayers(): Map<String, Long> =
        parsePayersFromSplitsJson(splitsJson, paidByMemberId, amount)

    fun paidAmountFor(memberId: String): Long =
        parsedPayers()[memberId] ?: 0L

    /**
     * Computes exact per-expense directional obligations (debtorId, creditorId, amountOwedOnThisExpense).
     * Works seamlessly for single-payer, Paid by All (Equal), and Multiple Payers (2, 3, 6...).
     */
    fun computeExpensePairwiseObligations(): List<Triple<String, String, Long>> {
        val payersMap = parsedPayers().filter { it.value > 0L }
        val splitsMap = parsedSplits().filter { it.value > 0 }
        if (payersMap.isEmpty() || splitsMap.isEmpty()) return emptyList()

        if (payersMap.size == 1) {
            val solePayerId = payersMap.keys.first()
            return splitsMap.entries
                .filter { (mId, share) -> mId != solePayerId && share > 0 }
                .map { (mId, share) -> Triple(mId, solePayerId, share.toLong()) }
        }

        // Multi-payer net contribution on this expense: paid[m] - share[m]
        val allMemberIds = (payersMap.keys + splitsMap.keys).distinct()
        val creditors = mutableListOf<Pair<String, Long>>()
        val debtors = mutableListOf<Pair<String, Long>>()

        for (mId in allMemberIds) {
            val paid = payersMap[mId] ?: 0L
            val share = (splitsMap[mId] ?: 0).toLong()
            val net = paid - share
            if (net > 0L) {
                creditors.add(mId to net)
            } else if (net < 0L) {
                debtors.add(mId to -net)
            }
        }

        val obligations = mutableListOf<Triple<String, String, Long>>()
        var i = 0
        var j = 0
        while (i < debtors.size && j < creditors.size) {
            val (debtorId, debtAmt) = debtors[i]
            val (creditorId, credAmt) = creditors[j]
            val matched = minOf(debtAmt, credAmt)
            if (matched > 0L && debtorId != creditorId) {
                obligations.add(Triple(debtorId, creditorId, matched))
            }
            val remDebt = debtAmt - matched
            val remCred = credAmt - matched
            debtors[i] = debtorId to remDebt
            creditors[j] = creditorId to remCred
            if (remDebt == 0L) i++
            if (remCred == 0L) j++
        }
        return obligations
    }

    fun parsedComments(): List<ExpenseComment> = parseCommentsJson(commentsJson)
}

typealias HisaabExpense = ExpenseItem

@Keep
@IgnoreExtraProperties
data class SettlementRecord(
    val id: String = "",
    val ownerId: String = "",
    val groupId: String = "",
    val groupName: String = "",
    val fromMemberId: String = "",
    val fromMemberName: String = "",
    val toMemberId: String = "",
    val toMemberName: String = "",
    val toUpiId: String = "",
    val amount: Long = 0L,
    val method: String = "UPI", // "UPI" or "CASH"
    val referenceId: String = "",
    val status: String = "", // "VERIFIED", "PENDING_VERIFICATION", "DISPUTED", "UNVERIFIED_PLACEHOLDER", "DISMISSED"
    val expenseId: String = "",
    val memberIds: List<String> = emptyList(),
    val settledAt: Long = System.currentTimeMillis()
) {
    val effectiveStatus: String
        get() = when {
            status.equals("DISMISSED", ignoreCase = true) ||
                referenceId.startsWith("DISMISSED:", ignoreCase = true) -> "DISMISSED"
            status.equals("UNVERIFIED_PLACEHOLDER", ignoreCase = true) ||
                referenceId.startsWith("UNVERIFIED_PLACEHOLDER:", ignoreCase = true) -> "UNVERIFIED_PLACEHOLDER"
            status.equals("PENDING_VERIFICATION", ignoreCase = true) ||
                referenceId.startsWith("PENDING:", ignoreCase = true) -> "PENDING_VERIFICATION"
            status.equals("DISPUTED", ignoreCase = true) ||
                referenceId.startsWith("DISPUTED:", ignoreCase = true) -> "DISPUTED"
            else -> "VERIFIED"
        }

    val isVerifiedSettlement: Boolean
        get() = effectiveStatus == "VERIFIED"

    val isUnverifiedPlaceholder: Boolean
        get() = effectiveStatus == "UNVERIFIED_PLACEHOLDER"

    /**
     * Settlements that count toward reducing group/expense balances:
     * - VERIFIED (confirmed by registered recipient)
     * - UNVERIFIED_PLACEHOLDER (provisional cash recorded toward an unregistered placeholder friend;
     *   automatically converts to PENDING_VERIFICATION when the friend signs up so they can confirm or dispute).
     */
    val countsTowardBalance: Boolean
        get() = effectiveStatus == "VERIFIED" || effectiveStatus == "UNVERIFIED_PLACEHOLDER"

    val isPendingVerification: Boolean
        get() = effectiveStatus == "PENDING_VERIFICATION"

    val isDisputed: Boolean
        get() = effectiveStatus == "DISPUTED"

    val isDismissed: Boolean
        get() = effectiveStatus == "DISMISSED"

    val isPlaceholderInstantSettlement: Boolean
        get() = isUnverifiedPlaceholder ||
            referenceId.contains("PLACEHOLDER", ignoreCase = true) ||
            toMemberId.startsWith("placeholder_")

    val cleanUtr: String
        get() = referenceId
            .removePrefix("PENDING:")
            .removePrefix("VERIFIED:")
            .removePrefix("DISPUTED:")
            .removePrefix("UNVERIFIED_PLACEHOLDER:")
            .removePrefix("DISMISSED:")
            .removePrefix("UPI/")
            .trim()

    val upiTxId: String
        get() {
            val cleaned = referenceId
                .removePrefix("PENDING:")
                .removePrefix("VERIFIED:")
                .removePrefix("DISPUTED:")
                .removePrefix("UNVERIFIED_PLACEHOLDER:")
                .removePrefix("DISMISSED:")
                .trim()
            return cleaned.ifBlank { "UPI/$settledAt" }
        }

    val note: String get() = "Group settlement (${groupName})"
    val timestampLabel: String
        get() = SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.US).format(Date(settledAt))
}

typealias HisaabSettlement = SettlementRecord

data class UserGroupBalanceBreakdown(
    val milnaHaiTotal: Long = 0L, // Bills you paid that others still owe you
    val denaHaiTotal: Long = 0L,  // Bills others paid that you still owe
    val netBalance: Long = 0L
)

data class UnsettledExpenseItem(
    val expense: ExpenseItem,
    val debtorMember: GroupMember,
    val creditorMember: GroupMember,
    val unsettledAmount: Long,
    val isCurrentUserCreditor: Boolean,
    val isCurrentUserDebtor: Boolean
)

@Keep
@IgnoreExtraProperties
data class ActivityEvent(
    val id: String = "",
    val ownerId: String = "",
    val type: String = "EXPENSE", // "EXPENSE", "SETTLEMENT", "GROUP", "COMMENT"
    val title: String = "",
    val subtitle: String = "",
    val amount: Long = 0L,
    val isPositive: Boolean = true,
    val groupId: String = "",
    val expenseId: String = "",
    val memberIds: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
) {
    val referenceId: String get() = expenseId
    val timestampLabel: String
        get() = SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(createdAt))
    val statusLabel: String
        get() = when {
            type == "SETTLEMENT" -> "Settled · ${formatRupees(amount)}"
            amount == 0L -> "Settled · ₹0"
            isPositive -> "Milna hai · +${formatRupees(amount)}"
            else -> "Dena hai · −${formatRupees(amount)}"
        }
}

typealias HisaabActivity = ActivityEvent

@Keep
@IgnoreExtraProperties
data class AppNotification(
    val id: String = "",
    val ownerId: String = "",
    val targetUserId: String = "",
    val senderId: String = "",
    val type: String = "REMINDER", // "REMINDER", "EXPENSE", "SETTLEMENT", "INVITE", "GROUP"
    val title: String = "",
    val body: String = "",
    val groupId: String = "",
    val amount: Long = 0L,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isUnread: Boolean get() = !isRead
    val timestampLabel: String
        get() = SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(createdAt))
}

typealias HisaabNotification = AppNotification

data class MemberNetBalance(
    val member: GroupMember,
    val netAmount: Long
)

data class SuggestedSettlement(
    val fromMember: GroupMember,
    val toMember: GroupMember,
    val amount: Long
) {
    fun involvesUser(currentUserId: String): Boolean =
        fromMember.id == currentUserId || toMember.id == currentUserId
}

data class SmartDraftExpense(
    val groupId: String,
    val groupName: String,
    val title: String,
    val amount: Long,
    val category: String,
    val splitType: String = "Equally",
    val memberCount: Int = 2,
    val perPersonAmount: Long = amount / memberCount.coerceAtLeast(1)
)

data class BuddyChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampLabel: String,
    val isError: Boolean = false,
    val smartDraft: SmartDraftExpense? = null,
    val settleActionGroupId: String? = null,
    val settleActionFromMemberId: String? = null,
    val settleActionToMemberId: String? = null,
    val settleActionRecipientName: String? = null,
    val settleActionAmount: Long? = null
)

// JSON Serialization Helpers
fun encodeMembersJson(members: List<GroupMember>): String {
    val arr = JSONArray()
    for (m in members) {
        arr.put(
            JSONObject().apply {
                put("id", m.id)
                put("name", m.name)
                put("phone", m.phone)
                put("upiId", m.upiId)
                put("avatarInitials", m.avatarInitials)
                put("role", m.role)
                put("avatarColorKey", m.avatarColorKey)
                put("isPlaceholder", m.isPlaceholder)
            }
        )
    }
    return arr.toString()
}

fun parseMembersJson(json: String): List<GroupMember> {
    if (json.isBlank()) return emptyList()
    return try {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val id = obj.optString("id", "m_$i")
            val name = obj.optString("name", "Member")
            val role = obj.optString("role", "Member")
            val isPlaceholder = obj.optBoolean("isPlaceholder", role == "Placeholder" || id.startsWith("placeholder_"))
            GroupMember(
                id = id,
                name = name,
                phone = obj.optString("phone", ""),
                upiId = if (isPlaceholder) "" else obj.optString("upiId", ""),
                avatarInitials = obj.optString("avatarInitials", DebtSimplifier.initialsFor(name)),
                role = if (isPlaceholder) "Placeholder" else role,
                avatarColorKey = obj.optString("avatarColorKey", "secondary"),
                isPlaceholder = isPlaceholder
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

fun encodeIntMapJson(map: Map<String, Int>): String {
    val obj = JSONObject()
    for ((k, v) in map) {
        if (k == "__payers__") continue
        obj.put(k, v)
    }
    return obj.toString()
}

fun encodeSplitsAndPayersJson(splits: Map<String, Int>, payers: Map<String, Long>): String {
    val obj = JSONObject()
    for ((k, v) in splits) {
        if (k == "__payers__") continue
        obj.put(k, v)
    }
    val nonZeroPayers = payers.filter { it.key.isNotBlank() && it.value > 0L }
    if (nonZeroPayers.size > 1) {
        val payersObj = JSONObject()
        for ((pId, amt) in nonZeroPayers) {
            payersObj.put(pId, amt)
        }
        obj.put("__payers__", payersObj)
    }
    return obj.toString()
}

fun parseIntMapJson(json: String): Map<String, Int> {
    if (json.isBlank()) return emptyMap()
    return try {
        val obj = JSONObject(json)
        val result = mutableMapOf<String, Int>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            if (k == "__payers__") continue
            result[k] = obj.optInt(k, 0)
        }
        result
    } catch (_: Exception) {
        emptyMap()
    }
}

fun parsePayersFromSplitsJson(
    json: String,
    fallbackPayerId: String,
    fallbackAmount: Long
): Map<String, Long> {
    if (json.isNotBlank()) {
        try {
            val obj = JSONObject(json)
            val payersObj = obj.optJSONObject("__payers__")
            if (payersObj != null) {
                val map = mutableMapOf<String, Long>()
                val keys = payersObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = payersObj.optLong(k, 0L)
                    if (k.isNotBlank() && v > 0L) {
                        map[k] = v
                    }
                }
                if (map.isNotEmpty()) {
                    return map
                }
            }
        } catch (_: Exception) {
        }
    }
    return if (fallbackPayerId.isNotBlank() && fallbackAmount > 0L) {
        mapOf(fallbackPayerId to fallbackAmount)
    } else {
        emptyMap()
    }
}

fun encodeCommentsJson(comments: List<ExpenseComment>): String {
    val arr = JSONArray()
    for (c in comments) {
        arr.put(
            JSONObject().apply {
                put("id", c.id)
                put("authorId", c.authorId)
                put("authorName", c.authorName)
                put("text", c.text)
                put("timeLabel", c.timestampLabel)
            }
        )
    }
    return arr.toString()
}

fun parseCommentsJson(json: String): List<ExpenseComment> {
    if (json.isBlank()) return emptyList()
    return try {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val t = obj.optString("timeLabel", "Just now")
            ExpenseComment(
                id = obj.optString("id", "c_$i"),
                authorId = obj.optString("authorId", ""),
                authorName = obj.optString("authorName", "Member"),
                text = obj.optString("text", ""),
                timeLabel = t,
                timestampLabel = t
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

fun toFirestoreSplitType(uiSplitType: String): String {
    return when (uiSplitType.uppercase()) {
        "EXACT" -> "EXACT"
        "%", "PERCENTAGE", "SHARES" -> "PERCENTAGE"
        else -> "EQUAL"
    }
}

fun toUiSplitType(firestoreSplitType: String): String {
    return when (firestoreSplitType.uppercase()) {
        "EXACT" -> "Exact"
        "PERCENTAGE" -> "%"
        else -> "Equally"
    }
}

private fun formatIndianCompactValue(value: Double, unit: String): String {
    val roundedHundredths = kotlin.math.round(value * 100.0).toLong()
    val numStr = when {
        roundedHundredths % 100L == 0L -> (roundedHundredths / 100L).toString()
        roundedHundredths % 10L == 0L -> String.format(Locale.US, "%.1f", roundedHundredths / 100.0)
        else -> String.format(Locale.US, "%.2f", roundedHundredths / 100.0)
    }
    return "$numStr $unit"
}

private fun formatIndianCompactLakh(absRupees: Double): String {
    return if (absRupees >= 10_000_000.0) {
        formatIndianCompactValue(absRupees / 10_000_000.0, "Cr")
    } else {
        formatIndianCompactValue(absRupees / 100_000.0, "L")
    }
}

/**
 * Formats amounts up to ₹99,999 in full (₹99,999), and formats amounts >= ₹1,00,000
 * in clean Indian compact style (₹1 L, ₹55.55 L, ₹1.11 Cr) so digits never overflow or wrap vertically.
 */
fun formatRupees(amount: Long, showSign: Boolean = false): String {
    val absAmt = abs(amount)
    val formatted = if (absAmt >= 100_000L) {
        formatIndianCompactLakh(absAmt.toDouble())
    } else {
        val formatter = NumberFormat.getIntegerInstance(Locale("en", "IN"))
        formatter.format(absAmt)
    }
    return when {
        !showSign -> if (amount < 0) "−₹$formatted" else "₹$formatted"
        amount > 0 -> "+₹$formatted"
        amount < 0 -> "−₹$formatted"
        else -> "₹0"
    }
}

/**
 * Formats an amount in INR with up to 2 decimal places for fractional amounts (e.g., ₹1.20, ₹2.50, ₹3.80),
 * clean integer formatting up to ₹99,999, and Indian compact style (₹1 Lakh, ₹5.5 Lakh, ₹10 Lakh) for >= ₹1,00,000.
 */
fun formatRupeesDecimal(amount: Double, alwaysShowDecimals: Boolean = false): String {
    val clean = if (abs(amount) < 0.005) 0.0 else amount
    val absClean = abs(clean)
    val signPrefix = if (clean < 0.0) "−" else ""
    if (!alwaysShowDecimals && absClean >= 100_000.0) {
        return "${signPrefix}₹${formatIndianCompactLakh(absClean)}"
    }
    val cents = kotlin.math.round(absClean * 100.0).toLong()
    return if (!alwaysShowDecimals && cents % 100L == 0L) {
        val formatter = NumberFormat.getIntegerInstance(Locale("en", "IN"))
        "${signPrefix}₹${formatter.format(cents / 100L)}"
    } else {
        String.format(Locale.US, "%s₹%.2f", signPrefix, cents / 100.0)
    }
}

/**
 * Enforces the ₹1.00 minimum non-zero share rule with 2-decimal precision:
 * - Rounds shares to 2 decimal places so their sum equals totalExpenseAmount.
 * - When totalExpenseAmount >= activeMemberCount, ensures no active (non-zero) member gets an amount
 *   between ₹0.01 and ₹0.99 by clamping any share in (0.0, 1.0) to ₹1.00 and adjusting the largest
 *   shareholder(s) so the sum ALWAYS equals totalExpenseAmount.
 */
fun enforceMinOneRupeeShares(rawShares: List<Double>, totalExpenseAmount: Double): List<Double> {
    if (rawShares.isEmpty()) return emptyList()
    val targetCents = kotlin.math.round(totalExpenseAmount * 100.0).toLong().coerceAtLeast(0L)
    val activeIndices = rawShares.indices.filter { rawShares[it] > 0.0 }
    if (activeIndices.isEmpty() || targetCents == 0L) {
        return rawShares.map { 0.0 }
    }

    val cents = LongArray(rawShares.size) { idx ->
        val raw = rawShares[idx]
        if (raw > 0.0) {
            kotlin.math.round(raw * 100.0).toLong().coerceAtLeast(1L)
        } else {
            0L
        }
    }

    // Reconcile rounding discrepancy on the largest shareholder so sum(cents) == targetCents
    val initialDiff = targetCents - cents.sum()
    if (initialDiff != 0L) {
        val adjustIdx = activeIndices.maxByOrNull { cents[it] } ?: activeIndices.first()
        cents[adjustIdx] = (cents[adjustIdx] + initialDiff).coerceAtLeast(0L)
    }

    val activeMemberCount = activeIndices.size
    if (targetCents >= activeMemberCount * 100L) {
        for (i in activeIndices) {
            if (cents[i] in 1L..99L) {
                var deficit = 100L - cents[i]
                cents[i] = 100L
                while (deficit > 0L) {
                    val largestIdx = activeIndices
                        .filter { it != i && cents[it] > 100L }
                        .maxByOrNull { cents[it] } ?: break
                    val available = (cents[largestIdx] - 100L).coerceAtLeast(0L)
                    val take = minOf(deficit, available)
                    if (take <= 0L) break
                    cents[largestIdx] -= take
                    deficit -= take
                }
            }
        }
    }

    // Final safety check so sum always equals targetCents
    val finalDiff = targetCents - cents.sum()
    if (finalDiff != 0L) {
        val targetIdx = activeIndices.maxByOrNull { cents[it] } ?: activeIndices.first()
        cents[targetIdx] = (cents[targetIdx] + finalDiff).coerceAtLeast(0L)
    }

    return cents.map { it / 100.0 }
}
