package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.HisaabColors
import com.example.ui.theme.HisaabMonoTextStyles
import com.example.ui.theme.LocalHisaabStrings
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

/**
 * Screen 15: Activity Feed (Tab 2 of Bottom Nav)
 */
@Composable
fun ActivityFeedScreen(
    activities: List<HisaabActivity>,
    groups: List<HisaabGroup>,
    currentUserId: String = "",
    settlements: List<HisaabSettlement> = emptyList(),
    onOpenGroup: (String) -> Unit,
    onOpenExpenseDetail: (groupId: String, expenseId: String) -> Unit,
    onOpenSettlementReceipt: (String) -> Unit,
    onApproveSettlement: (String) -> Unit = {},
    onDisputeSettlement: (String) -> Unit = {}
) {
    val strings = LocalHisaabStrings.current
    var selectedGroupId by remember { mutableStateOf("ALL") }

    val filteredActivities = remember(activities, selectedGroupId) {
        if (selectedGroupId == "ALL") activities
        else activities.filter { it.groupId == selectedGroupId }
    }

    val pendingSettlements = remember(settlements, selectedGroupId) {
        settlements.filter { s ->
            (s.isPendingVerification || s.isDisputed) &&
                (selectedGroupId == "ALL" || s.groupId == selectedGroupId)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        HisaabTopBar(
            title = strings.activityFeedTitle,
            subtitle = "Real-time chronological multi-user ledger"
        )

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                val isSelected = selectedGroupId == "ALL"
                FilterChipPill(
                    label = "${strings.filterAll} (${activities.size})",
                    selected = isSelected,
                    onClick = { selectedGroupId = "ALL" }
                )
            }
            items(groups, key = { it.id }) { grp ->
                val isSelected = selectedGroupId == grp.id
                FilterChipPill(
                    label = grp.name,
                    selected = isSelected,
                    onClick = { selectedGroupId = grp.id }
                )
            }
        }

        if (filteredActivities.isEmpty() && pendingSettlements.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.emptyActivityText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(pendingSettlements, key = { "act_pending_${it.id}" }) { pending ->
                    PendingPaymentVerificationCard(
                        settlement = pending,
                        currentUserId = currentUserId,
                        onApproveSettlement = onApproveSettlement,
                        onDisputeSettlement = onDisputeSettlement
                    )
                }

                items(filteredActivities, key = { it.id }) { act ->
                    val isDeleted = act.type == "EXPENSE_DELETED"
                    val isSettlement = act.type == "SETTLEMENT" || act.type == "SETTLED_UPI"

                    HisaabCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("activity_item_${act.id}"),
                        onClick = {
                            when {
                                isSettlement && act.referenceId.isNotBlank() -> {
                                    onOpenSettlementReceipt(act.referenceId)
                                }
                                act.type == "EXPENSE" && act.referenceId.isNotBlank() -> {
                                    onOpenExpenseDetail(act.groupId, act.referenceId)
                                }
                                act.groupId.isNotBlank() -> {
                                    onOpenGroup(act.groupId)
                                }
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                isSettlement -> MaterialTheme.colorScheme.secondaryContainer
                                                isDeleted -> HisaabColors.errorContainer
                                                else -> MaterialTheme.colorScheme.primaryContainer
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isSettlement -> Icons.Default.Verified
                                            isDeleted -> Icons.Default.DeleteOutline
                                            else -> Icons.Default.ReceiptLong
                                        },
                                        contentDescription = act.type,
                                        tint = when {
                                            isSettlement -> MaterialTheme.colorScheme.secondary
                                            isDeleted -> HisaabColors.error
                                            else -> MaterialTheme.colorScheme.primary
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = act.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            textDecoration = if (isDeleted) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = act.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(
                                                    when {
                                                        act.statusLabel.startsWith("Milna") -> HisaabColors.successContainer
                                                        act.statusLabel.startsWith("Dena") -> HisaabColors.errorContainer
                                                        isSettlement -> MaterialTheme.colorScheme.secondaryContainer
                                                        else -> HisaabColors.surfaceContainerHigh
                                                    }
                                                )
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = act.statusLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = FiraCodeFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = when {
                                                    act.statusLabel.startsWith("Milna") -> HisaabColors.success
                                                    act.statusLabel.startsWith("Dena") -> HisaabColors.error
                                                    isSettlement -> MaterialTheme.colorScheme.secondary
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }

                                        if (isSettlement) {
                                            Text(
                                                text = "Tap for Receipt →",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = act.timestampLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else HisaabColors.surfaceContainerLowest
            )
            .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Screen 16: Notifications Screen
 */
@Composable
fun NotificationsScreen(
    notifications: List<HisaabNotification>,
    currentUserId: String = "",
    onBack: () -> Unit,
    onMarkAllRead: () -> Unit,
    onDeleteNotification: (String) -> Unit = {},
    onOpenGroup: (String) -> Unit
) {
    val strings = LocalHisaabStrings.current
    val unreadList = remember(notifications) { notifications.filter { it.isUnread } }
    val earlierList = remember(notifications) { notifications.filter { !it.isUnread } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HisaabTopBar(
            title = strings.tr("Notifications", "Notifications", "सूचनाएं"),
            subtitle = "${unreadList.size} ${strings.tr("unread updates", "unread updates", "नई सूचनाएं")}",
            onBackClick = onBack,
            trailingContent = {
                TextButton(
                    onClick = onMarkAllRead,
                    modifier = Modifier.testTag("mark_all_read_button")
                ) {
                    Text(
                        text = strings.tr("Mark all read", "Sab read karein", "सभी पढ़ा हुआ करें"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        )

        if (notifications.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.tr(
                        en = "No notifications yet. Payment reminders and updates will appear here.",
                        hinglish = "Abhi koi notification nahi hai. Payment reminders aur updates yahan dikhenge.",
                        hi = "अभी तक कोई सूचना नहीं है। भुगतान अनुस्मारक और अपडेट यहां दिखेंगे।"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (unreadList.isNotEmpty()) {
                    item {
                        Text(
                            text = "NEW (${unreadList.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(unreadList, key = { it.id }) { notif ->
                        val canDeleteOwn = currentUserId.isBlank() ||
                            notif.ownerId == currentUserId ||
                            notif.targetUserId == currentUserId
                        NotificationItemCard(
                            notification = notif,
                            canDelete = canDeleteOwn,
                            onDelete = { onDeleteNotification(notif.id) },
                            onClick = {
                                if (notif.groupId.isNotBlank()) onOpenGroup(notif.groupId)
                            }
                        )
                    }
                }

                if (earlierList.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "EARLIER (${earlierList.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(earlierList, key = { it.id }) { notif ->
                        val canDeleteOwn = currentUserId.isBlank() ||
                            notif.ownerId == currentUserId ||
                            notif.targetUserId == currentUserId
                        NotificationItemCard(
                            notification = notif,
                            canDelete = canDeleteOwn,
                            onDelete = { onDeleteNotification(notif.id) },
                            onClick = {
                                if (notif.groupId.isNotBlank()) onOpenGroup(notif.groupId)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationItemCard(
    notification: HisaabNotification,
    canDelete: Boolean,
    onDelete: () -> Unit,
    onClick: () -> Unit
) {
    HisaabCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (notification.isUnread) HisaabColors.surfaceContainerLowest
        else HisaabColors.surfaceContainerLow,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        when (notification.type) {
                            "REMINDER" -> HisaabColors.errorContainer
                            "SETTLEMENT" -> HisaabColors.successContainer
                            else -> MaterialTheme.colorScheme.primaryContainer
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (notification.type) {
                        "REMINDER" -> Icons.Default.NotificationsActive
                        "SETTLEMENT" -> Icons.Default.Verified
                        else -> Icons.Default.Receipt
                    },
                    contentDescription = notification.type,
                    tint = when (notification.type) {
                        "REMINDER" -> HisaabColors.error
                        "SETTLEMENT" -> HisaabColors.success
                        else -> MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notification.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (notification.isUnread) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = notification.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = notification.timestampLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (canDelete) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("delete_notification_${notification.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete notification",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Screen 17: Buddy (AI Hisaab Assistant Chat with Live Firestore Ledger Context & Smart Draft Cards)
 */
@Composable
fun BuddyAiChatScreen(
    messages: List<BuddyChatMessage>,
    groups: List<HisaabGroup>,
    isGenerating: Boolean,
    deepThinkingEnabled: Boolean,
    dailyQueryCount: Int,
    onBack: () -> Unit,
    onToggleDeepThinking: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onOpenSmartDraftInAddExpense: (SmartDraftExpense) -> Unit,
    onQuickSaveSmartDraft: (SmartDraftExpense) -> Unit,
    onOpenSettleUpFromBuddy: (groupId: String, fromMemberId: String?, toMemberId: String?, amount: Long) -> Unit
) {
    val strings = LocalHisaabStrings.current
    var inputPrompt by remember { mutableStateOf("") }

    val quickSuggestions = remember(groups) {
        val firstGroupName = groups.firstOrNull()?.name
        buildList {
            add("Kis-kisko kitna dena hai?")
            if (!firstGroupName.isNullOrBlank()) {
                add("$firstGroupName ka hisaab batao")
                add("Draft ₹500 Chai expense in $firstGroupName")
            } else {
                add("Mera overall balance kya hai?")
                add("Draft ₹500 Chai expense")
            }
            add("Simplify debts kaise kaam karta hai?")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HisaabTopBar(
            title = strings.buddyHeaderTitle,
            subtitle = strings.buddyHeaderSubtitle,
            onBackClick = onBack,
            trailingContent = {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$dailyQueryCount/20 today",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FiraCodeFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        )

        // Guardrail Bar + Deep Thinking Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(HisaabColors.surfaceContainerLow)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = "Guardrail",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Live Firestore Ledger (${groups.size} groups)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (deepThinkingEnabled) MaterialTheme.colorScheme.primary
                        else HisaabColors.surfaceContainerLowest
                    )
                    .border(
                        width = 1.dp,
                        color = if (deepThinkingEnabled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(999.dp)
                    )
                    .clickable(onClick = onToggleDeepThinking)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("buddy_deep_thinking_toggle")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = "Deep Thinking",
                        tint = if (deepThinkingEnabled) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (deepThinkingEnabled) "Deep Thinking: ON" else "Deep Thinking",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (deepThinkingEnabled) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

        // Chat Messages Thread
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
                ) {
                    HisaabCard(
                        modifier = Modifier.widthIn(max = 330.dp),
                        containerColor = when {
                            msg.isUser -> MaterialTheme.colorScheme.primary
                            msg.isError -> HisaabColors.errorContainer
                            else -> HisaabColors.surfaceContainerLowest
                        },
                        borderColor = when {
                            msg.isUser -> MaterialTheme.colorScheme.primary
                            msg.isError -> HisaabColors.error
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (msg.isUser) "You" else "Buddy AI",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = msg.timestampLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = when {
                                    msg.isUser -> MaterialTheme.colorScheme.onPrimary
                                    msg.isError -> HisaabColors.error
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )

                            // Interactive Settle via UPI CTA inside Buddy reply
                            if (!msg.isUser && msg.settleActionGroupId != null && msg.settleActionAmount != null) {
                                Button(
                                    onClick = {
                                        onOpenSettleUpFromBuddy(
                                            msg.settleActionGroupId,
                                            msg.settleActionFromMemberId,
                                            msg.settleActionToMemberId,
                                            msg.settleActionAmount
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                        .testTag("buddy_settle_upi_action"),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CurrencyRupee,
                                        contentDescription = "Settle",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Settle ${DebtSimplifier.formatRupees(msg.settleActionAmount)} with ${msg.settleActionRecipientName ?: "Member"}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Interactive Smart Draft Expense Card
                            val draft = msg.smartDraft
                            if (!msg.isUser && draft != null) {
                                HisaabCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    containerColor = HisaabColors.surfaceContainerLow,
                                    borderColor = MaterialTheme.colorScheme.primary
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "SMART DRAFT EXPENSE",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            RupeeText(
                                                amount = draft.amount,
                                                style = HisaabMonoTextStyles.CardAmount,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        Text(
                                            text = "${draft.title} • ${draft.groupName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Split ${draft.splitType} among ${draft.memberCount} members (${DebtSimplifier.formatRupees(draft.perPersonAmount)}/person)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { onOpenSmartDraftInAddExpense(draft) },
                                                modifier = Modifier
                                                    .weight(1.2f)
                                                    .height(40.dp)
                                                    .testTag("buddy_prefill_draft_button"),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "Pre-fill & Review",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = { onQuickSaveSmartDraft(draft) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(40.dp)
                                                    .testTag("buddy_quicksave_draft_button"),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "Quick Save",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Suggestion Chips Row
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickSuggestions) { chipText ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(HisaabColors.surfaceContainerLowest)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp))
                        .clickable { onSendPrompt(chipText) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = chipText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Bottom Prompt Input Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(HisaabColors.surfaceContainerLowest)
        ) {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputPrompt,
                    onValueChange = { inputPrompt = it },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("buddy_prompt_input"),
                    placeholder = { Text(strings.buddyInputPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp)
                )
                IconButton(
                    onClick = {
                        if (inputPrompt.isNotBlank() && !isGenerating) {
                            onSendPrompt(inputPrompt)
                            inputPrompt = ""
                        }
                    },
                    enabled = !isGenerating,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("buddy_send_button")
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send to Buddy",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Screen 18: Profile & Settings (Tab 3 of Bottom Nav)
 * - Working English, Hinglish, and Hindi switcher via LocalHisaabStrings.
 * - Zero fake demo data reset buttons.
 * - Permanent Delete Account wiping Firestore user data + Firebase Auth account.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileAndSettingsScreen(
    profile: UserProfile,
    themeMode: String,
    exportCsvText: String,
    groups: List<HisaabGroup> = emptyList(),
    expenses: List<HisaabExpense> = emptyList(),
    settlements: List<HisaabSettlement> = emptyList(),
    onSetThemeMode: (String) -> Unit,
    onUpdateProfile: (
        name: String,
        phone: String,
        upiId: String,
        language: String,
        pushNotifications: Boolean,
        whatsappReminders: Boolean
    ) -> Unit,
    onDownloadBrandedPdfToDevice: (groupId: String?) -> Unit = {},
    onExportBrandedPdf: (groupId: String?) -> Unit = {},
    onShareCleanSummary: (groupId: String?) -> Unit = {},
    onSendTestNotification: () -> Unit = {},
    onDeleteAccountPermanently: () -> Unit,
    onLogout: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val strings = LocalHisaabStrings.current
    val firebaseUser = FirebaseAuth.getInstance().currentUser

    var showEditModal by remember { mutableStateOf(false) }
    var showPrivacyModal by remember { mutableStateOf(false) }
    var showDeleteAccountModal by remember { mutableStateOf(false) }
    var showExportChooserModal by remember { mutableStateOf(false) }
    var selectedExportScopeGroupId by remember(groups) {
        mutableStateOf<String?>(groups.firstOrNull()?.id)
    } // non-null = Single Group mode; null = All-Time Complete History
    var showGroupDropdownMenu by remember { mutableStateOf(false) }

    var editName by remember(profile.name) { mutableStateOf(profile.name) }
    var editPhone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var editUpi by remember(profile.upiId) { mutableStateOf(profile.upiId) }
    var editLanguage by remember(profile.language) { mutableStateOf(profile.language.ifBlank { "Hinglish" }) }
    var pushNotifs by remember(profile.pushNotifications) { mutableStateOf(profile.pushNotifications) }
    var whatsappReminders by remember(profile.whatsappReminders) { mutableStateOf(profile.whatsappReminders) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        HisaabTopBar(
            title = strings.profileAndSettingsTitle,
            subtitle = "UPI ID, Theme, Language & Account Controls"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // User Identity Card
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            MemberAvatar(
                                initials = profile.avatarInitials,
                                size = 54.dp,
                                accentIndex = 0
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = profile.name.ifBlank { "Hisaab User" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = formatIndianPhoneDisplay(profile.phone).ifBlank { "No +91 phone linked" },
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FiraCodeFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        OutlinedButton(
                            onClick = {
                                editName = profile.name
                                editPhone = profile.phone
                                editUpi = profile.upiId
                                editLanguage = profile.language.ifBlank { "Hinglish" }
                                showEditModal = true
                            },
                            modifier = Modifier.testTag("edit_profile_button"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Edit",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "UPI: ${profile.upiId.ifBlank { "Not configured" }}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FiraCodeFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Dynamic 3-Language Switcher (English | Hinglish | Hindi)
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.appLanguageLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("English", "Hinglish", "Hindi").forEach { lang ->
                            val isSelected = profile.language.equals(lang, ignoreCase = true) ||
                                (lang == "Hinglish" && profile.language !in listOf("English", "Hindi"))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else HisaabColors.surfaceContainerLow
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        editLanguage = lang
                                        onUpdateProfile(
                                            editName,
                                            editPhone,
                                            editUpi,
                                            lang,
                                            pushNotifs,
                                            whatsappReminders
                                        )
                                    }
                                    .padding(vertical = 10.dp)
                                    .testTag("language_option_$lang"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lang,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Appearance Theme Switcher (Light | Dark | System)
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "APPEARANCE · SUNLIT TERRACOTTA THEME",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Light", "Dark", "System").forEach { mode ->
                            val isSelected = themeMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else HisaabColors.surfaceContainerLow
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onSetThemeMode(mode) }
                                    .padding(vertical = 10.dp)
                                    .testTag("theme_mode_$mode"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Preferences & Notifications Card
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.appPreferencesSection,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Expense & Settlement Alerts", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Instant notification when someone splits a bill",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = pushNotifs,
                            onCheckedChange = {
                                pushNotifs = it
                                onUpdateProfile(editName, editPhone, editUpi, editLanguage, it, whatsappReminders)
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("WhatsApp Hisaab Reminders", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Include direct UPI link in WhatsApp settlement reminders",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = whatsappReminders,
                            onCheckedChange = {
                                whatsappReminders = it
                                onUpdateProfile(editName, editPhone, editUpi, editLanguage, pushNotifs, it)
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = onSendTestNotification,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("send_test_notification_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = "Test notification",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.tr(
                                en = "Send Test Notification",
                                hinglish = "Test Notification Bhejein",
                                hi = "टेस्ट नोटिफिकेशन भेजें"
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Cloud Account & Ledger Export Card (Zero fake demo reset buttons)
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "CLOUD SYNC & LEDGER EXPORT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (firebaseUser != null) {
                        Text(
                            text = "Connected to Firebase Firestore (${firebaseUser.email ?: firebaseUser.phoneNumber ?: firebaseUser.uid.take(8)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = HisaabColors.success
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (selectedExportScopeGroupId == null && groups.isNotEmpty()) {
                                selectedExportScopeGroupId = groups.first().id
                            }
                            showExportChooserModal = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_all_data_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = "Export")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.tr(
                                en = "Export Group / All-Time Statement (PDF / Summary)",
                                hinglish = "Export Group / All-Time Statement (PDF / Summary)",
                                hi = "ग्रुप / कुल हिसाब स्टेटमेंट डाउनलोड करें (PDF)"
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Legal, Log Out & Permanent Delete Account Card
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = { showPrivacyModal = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Privacy policy & terms of service",
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                signOutGoogleAndFirebase(context)
                                onLogout()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("logout_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Logout, contentDescription = "Log out")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.signOutButton,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    TextButton(
                        onClick = { showDeleteAccountModal = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_button")
                    ) {
                        Text(
                            text = strings.deleteAccountButton,
                            color = HisaabColors.error,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }

    // Edit Profile Modal
    if (showEditModal) {
        AlertDialog(
            onDismissRequest = { showEditModal = false },
            title = { Text("Edit Profile, +91 Phone & UPI ID") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it.take(40) },
                        label = { Text("Full Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = { editPhone = it.take(16) },
                        label = { Text("+91 Mobile Number (auto-links groups)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editUpi,
                        onValueChange = { editUpi = it.take(50) },
                        label = { Text("UPI ID (must contain '@', e.g. name@okicici)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(editName, editPhone, editUpi, editLanguage, pushNotifs, whatsappReminders)
                        showEditModal = false
                    }
                ) {
                    Text(
                        text = "Save",
                        maxLines = 1,
                        softWrap = false
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditModal = false }) {
                    Text(
                        text = "Cancel",
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        )
    }

    if (showPrivacyModal) {
        AlertDialog(
            onDismissRequest = { showPrivacyModal = false },
            title = { Text("Hisaab Privacy Policy & Terms") },
            text = {
                Text(
                    "Hisaab ('Hisaab kitaab, bina jhagde ke') stores your group expense ledgers and UPI references securely in Firebase Firestore with member-scoped security rules. Buddy AI uses your live Firestore ledger context solely to answer hisaab queries and draft expenses."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyModal = false }) { Text("Got it") }
            }
        )
    }

    if (showDeleteAccountModal) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountModal = false },
            title = { Text("Permanently Delete Account?") },
            text = {
                Text("This permanently wipes your Firestore user profile, owned groups, and Firebase Authentication account, and returns you to the Login screen.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountModal = false
                        onDeleteAccountPermanently()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HisaabColors.error)
                ) {
                    Text(
                        text = "Delete Account Permanently",
                        maxLines = 1,
                        softWrap = false
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountModal = false }) {
                    Text(
                        text = "Cancel",
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        )
    }

    // Stitch Export Hisaab Statement ModalBottomSheet
    if (showExportChooserModal) {
        val selectedSingleGroup = groups.find { it.id == selectedExportScopeGroupId } ?: groups.firstOrNull()
        val isAllTimeSelected = selectedExportScopeGroupId == null || selectedSingleGroup == null
        val scopedExpenses = remember(expenses, selectedExportScopeGroupId, selectedSingleGroup, isAllTimeSelected) {
            if (isAllTimeSelected) expenses
            else expenses.filter { it.groupId == selectedSingleGroup?.id }
        }
        val scopedTotalSpend = remember(scopedExpenses) {
            scopedExpenses.sumOf { it.amount }
        }
        val currentUid = firebaseUser?.uid ?: profile.id
        val (scopedReceivables, scopedPayables) = remember(scopedExpenses, settlements, currentUid, selectedSingleGroup, isAllTimeSelected) {
            var milna = 0L
            var dena = 0L
            scopedExpenses.forEach { exp ->
                if (!exp.isSoloPersonalExpense) {
                    if (exp.paidById == currentUid) {
                        val othersOwe = exp.splits.filter { it.memberId != currentUid }.sumOf { it.amount }
                        milna += othersOwe
                    } else {
                        val mySplit = exp.splits.find { it.memberId == currentUid }?.amount ?: 0L
                        dena += mySplit
                    }
                }
            }
            milna to dena
        }

        ModalBottomSheet(
            onDismissRequest = { showExportChooserModal = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Sheet Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.tr(
                            en = "Export Hisaab Statement",
                            hinglish = "Export Hisaab Statement",
                            hi = "हिसाब स्टेटमेंट एक्सपोर्ट करें"
                        ),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = { showExportChooserModal = false },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Segmented Scope Selector Toggle: Single Group vs All-Time Complete History
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(HisaabColors.surfaceContainerLow)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val singleGroupLabel = if (selectedSingleGroup != null) {
                            strings.tr(
                                en = "Single Group (${selectedSingleGroup.name} ▼)",
                                hinglish = "Single Group (${selectedSingleGroup.name} ▼)",
                                hi = "एक ग्रुप (${selectedSingleGroup.name} ▼)"
                            )
                        } else {
                            strings.tr("Single Group", "Single Group", "एक ग्रुप")
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (!isAllTimeSelected) MaterialTheme.colorScheme.primary
                                    else androidx.compose.ui.graphics.Color.Transparent
                                )
                                .clickable(enabled = groups.isNotEmpty()) {
                                    if (isAllTimeSelected) {
                                        selectedExportScopeGroupId = groups.firstOrNull()?.id
                                    } else if (groups.size > 1) {
                                        showGroupDropdownMenu = true
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 9.dp)
                                .testTag("export_scope_single_group"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = singleGroupLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (!isAllTimeSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (isAllTimeSelected) MaterialTheme.colorScheme.primary
                                    else androidx.compose.ui.graphics.Color.Transparent
                                )
                                .clickable {
                                    selectedExportScopeGroupId = null
                                }
                                .padding(horizontal = 8.dp, vertical = 9.dp)
                                .testTag("export_scope_all_time"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.tr(
                                    en = "All-Time Complete History",
                                    hinglish = "All-Time Complete History",
                                    hi = "सभी ग्रुप्स का कुल इतिहास"
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isAllTimeSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showGroupDropdownMenu,
                        onDismissRequest = { showGroupDropdownMenu = false }
                    ) {
                        groups.forEach { grp ->
                            DropdownMenuItem(
                                text = { Text("${grp.name} (${grp.members.size} members)") },
                                onClick = {
                                    selectedExportScopeGroupId = grp.id
                                    showGroupDropdownMenu = false
                                }
                            )
                        }
                    }
                }

                // Mini Preview Card of Branded PDF Ledger Statement
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(HisaabColors.surfaceContainerLow)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = "HISAAB STATEMENT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        val previewBadgeName = if (isAllTimeSelected) {
                            "ALL-TIME (${groups.size} GROUPS) · PDF"
                        } else {
                            "${selectedSingleGroup?.name?.uppercase() ?: "GROUP"} · PDF"
                        }
                        Text(
                            text = previewBadgeName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FiraCodeFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    // 3-Column Metrics Row: Total Spend | Receivables | Payables
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = strings.tr("Total spend", "Total spend", "कुल खर्च"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Text(
                                text = formatRupees(scopedTotalSpend),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FiraCodeFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(HisaabColors.successContainer)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = strings.tr("Receivables", "Milna Hai", "मिलना है"),
                                style = MaterialTheme.typography.labelSmall,
                                color = HisaabColors.success,
                                maxLines = 1
                            )
                            Text(
                                text = "+${formatRupees(scopedReceivables)}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FiraCodeFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = HisaabColors.success,
                                maxLines = 1
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(HisaabColors.errorContainer)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = strings.tr("Payables", "Dena Hai", "देना है"),
                                style = MaterialTheme.typography.labelSmall,
                                color = HisaabColors.error,
                                maxLines = 1
                            )
                            Text(
                                text = "−${formatRupees(scopedPayables)}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FiraCodeFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = HisaabColors.error,
                                maxLines = 1
                            )
                        }
                    }

                    // Mini Ledger Rows Preview
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    val previewExpenses = scopedExpenses.take(2)
                    if (previewExpenses.isEmpty()) {
                        Text(
                            text = strings.tr(
                                en = "No expenses recorded in this scope yet",
                                hinglish = "Is scope mein abhi koi kharch nahi hai",
                                hi = "इस दायरे में अभी कोई खर्च नहीं है"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        previewExpenses.forEach { exp ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${exp.dateLabel} · ${exp.title} (${exp.paidByName})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = formatRupees(exp.amount),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FiraCodeFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // 3 Full-Width Action Buttons
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val targetGroupId = if (isAllTimeSelected) null else selectedSingleGroup?.id

                    // 1) Primary Terracotta Button: Download PDF to Device (.pdf)
                    Button(
                        onClick = {
                            showExportChooserModal = false
                            onDownloadBrandedPdfToDevice(targetGroupId)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("export_download_pdf_device_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = "Download PDF",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.tr(
                                en = "Download PDF to Device (.pdf)",
                                hinglish = "Download PDF to Device (.pdf)",
                                hi = "डिवाइस में PDF डाउनलोड करें (.pdf)"
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    // 2) Outlined Button: Share Branded PDF (.pdf)
                    OutlinedButton(
                        onClick = {
                            showExportChooserModal = false
                            onExportBrandedPdf(targetGroupId)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_format_pdf_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "Share PDF",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.tr(
                                en = "Share Branded PDF (.pdf)",
                                hinglish = "Share Branded PDF (.pdf)",
                                hi = "ब्रांडेड PDF शेयर करें (.pdf)"
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    // 3) Outlined Button: Share Clean WhatsApp Summary
                    OutlinedButton(
                        onClick = {
                            showExportChooserModal = false
                            onShareCleanSummary(targetGroupId)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_format_whatsapp_summary_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Chat,
                            contentDescription = "Share Summary",
                            tint = HisaabColors.success,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.tr(
                                en = "Share Clean WhatsApp Summary",
                                hinglish = "Share Clean WhatsApp Summary",
                                hi = "साफ़ व्हाट्सएप सारांश शेयर करें"
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
