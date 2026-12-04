package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "Aarav Mehta",
    val phone: String = "+91 98765 43210",
    val upiId: String = "aarav@okicici",
    val avatarInitials: String = "AM",
    val language: String = "English + Hinglish",
    val themeMode: String = "Light",
    val notifyNewExpense: Boolean = true,
    val notifyReminders: Boolean = true,
    val pushNotifications: Boolean = true,
    val whatsappReminders: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class GroupMember(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val upiId: String = "",
    val avatarInitials: String = "GM",
    val role: String = "Member", // "Admin", "Member", "Placeholder"
    val avatarColorKey: String = "secondary",
    val isPlaceholder: Boolean = role == "Placeholder"
) {
    val isCurrentUser: Boolean get() = id == "m_aarav"
}

data class ExpenseSplit(
    val memberId: String = "",
    val memberName: String = "",
    val amount: Long = 0L,
    val percentage: Double = 0.0,
    val shares: Int = 1
)

data class ExpenseComment(
    val id: String = "",
    val authorId: String = "m_aarav",
    val authorName: String = "",
    val text: String = "",
    val timeLabel: String = "",
    val timestampLabel: String = timeLabel.ifBlank { "Just now" }
)

@Keep
@IgnoreExtraProperties
data class HisaabGroup(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerId: String = userId,
    val name: String = "",
    val type: String = "Trip", // "Trip", "Flat", "Office", "Other"
    val iconName: String = "flight_takeoff",
    val currency: String = "INR",
    val simplifyDebts: Boolean = true,
    val archived: Boolean = false,
    val lastActivityLabel: String = "Today",
    val membersJson: String = "[]",
    val members: List<GroupMember> = parseMembersJson(membersJson),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedMembers(): List<GroupMember> = if (members.isNotEmpty()) members else parseMembersJson(membersJson)
}

@Keep
@IgnoreExtraProperties
data class ExpenseItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerId: String = userId,
    val groupId: String = "",
    val title: String = "",
    val amount: Long = 0L,
    val category: String = "Food", // "Food", "Travel", "Stay", "Shopping"
    val paidByMemberId: String = "m_aarav",
    val paidById: String = paidByMemberId,
    val addedByName: String = "Aarav Mehta",
    val paidByName: String = addedByName,
    val splitType: String = "Equally", // "Equally", "Exact", "%", "Shares"
    val splitsJson: String = "{}",
    val splitRawJson: String = "{}",
    val commentsJson: String = "[]",
    val dateGroupLabel: String = "14 Mar 2026",
    val dateLabel: String = dateGroupLabel,
    val timeLabel: String = "14 Mar, 9:42 PM",
    val splits: List<ExpenseSplit> = emptyList(),
    val comments: List<ExpenseComment> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedSplits(): Map<String, Int> {
        if (splits.isNotEmpty()) {
            return splits.associate { it.memberId to it.amount.toInt() }
        }
        return parseIntMapJson(splitsJson)
    }

    fun parsedRawSplits(): Map<String, Int> = parseIntMapJson(splitRawJson)

    fun parsedComments(): List<ExpenseComment> {
        return if (comments.isNotEmpty()) comments else parseCommentsJson(commentsJson)
    }
}

typealias HisaabExpense = ExpenseItem

@Keep
@IgnoreExtraProperties
data class SettlementRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerId: String = userId,
    val groupId: String = "",
    val groupName: String = "",
    val fromMemberId: String = "",
    val fromMemberName: String = "",
    val toMemberId: String = "",
    val toMemberName: String = "",
    val toUpiId: String = "priya@okaxis",
    val amount: Long = 0L,
    val method: String = "UPI", // "UPI", "Cash", "Other"
    val note: String = "",
    val upiTxnId: String = "",
    val upiTxId: String = upiTxnId.ifBlank { "UPI/409283746512" },
    val dateTimeLabel: String = "14 Mar 2026 • 5:22 PM",
    val timestampLabel: String = dateTimeLabel,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

typealias HisaabSettlement = SettlementRecord

@Keep
@IgnoreExtraProperties
data class ActivityEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerId: String = userId,
    val groupId: String = "",
    val groupName: String = "",
    val eventType: String = "EXPENSE_ADDED",
    val type: String = eventType,
    val actorName: String = "",
    val title: String = "",
    val subtitle: String = "",
    val amount: Long = 0L,
    val amountImpact: Long = amount,
    val statusLabel: String = "Milna hai · +₹0",
    val targetId: String = "",
    val referenceId: String = targetId,
    val timeLabel: String = "Today, 9:42 PM",
    val timestampLabel: String = timeLabel,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

typealias HisaabActivity = ActivityEvent

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerId: String = userId,
    val notifType: String = "REMINDER",
    val type: String = notifType,
    val actorName: String = "",
    val title: String = "",
    val message: String = "",
    val body: String = message,
    val amount: Long = 0L,
    val groupId: String = "",
    val groupName: String = "",
    val targetId: String = "",
    val timeLabel: String = "10 min ago",
    val timestampLabel: String = timeLabel,
    val unread: Boolean = true,
    val isUnread: Boolean = unread,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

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
    val involvesCurrentUser: Boolean
        get() = fromMember.isCurrentUser || toMember.isCurrentUser
}

data class SmartDraftExpense(
    val groupId: String,
    val groupName: String,
    val title: String,
    val amount: Long,
    val category: String,
    val splitType: String = "Equally",
    val memberCount: Int = 3,
    val perPersonAmount: Long = amount / memberCount.coerceAtLeast(1)
)

data class BuddyChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampLabel: String,
    val smartDraft: SmartDraftExpense? = null,
    val settleActionGroupId: String? = null,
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
            val name = obj.optString("name", "Member")
            val role = obj.optString("role", "Member")
            GroupMember(
                id = obj.optString("id", "m_$i"),
                name = name,
                phone = obj.optString("phone", ""),
                upiId = obj.optString("upiId", if (role == "Placeholder") "" else "${name.substringBefore(" ").lowercase()}@okicici"),
                avatarInitials = obj.optString("avatarInitials", DebtSimplifier.initialsFor(name)),
                role = role,
                avatarColorKey = obj.optString("avatarColorKey", "secondary"),
                isPlaceholder = obj.optBoolean("isPlaceholder", role == "Placeholder")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

fun encodeIntMapJson(map: Map<String, Int>): String {
    val obj = JSONObject()
    for ((k, v) in map) {
        obj.put(k, v)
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
            result[k] = obj.optInt(k, 0)
        }
        result
    } catch (_: Exception) {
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
                authorId = obj.optString("authorId", "m_aarav"),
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

// Currency Formatter with Indian numbering format (₹1,850, +₹1,850, −₹820)
fun formatRupees(amount: Long, showSign: Boolean = false): String {
    val absAmt = abs(amount)
    val formatter = NumberFormat.getIntegerInstance(Locale("en", "IN"))
    val formatted = formatter.format(absAmt)
    return when {
        !showSign -> if (amount < 0) "−₹$formatted" else "₹$formatted"
        amount > 0 -> "+₹$formatted"
        amount < 0 -> "−₹$formatted"
        else -> "₹0"
    }
}
