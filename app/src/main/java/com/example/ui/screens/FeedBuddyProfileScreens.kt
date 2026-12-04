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
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.HisaabColors
import com.example.ui.theme.HisaabMonoTextStyles
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

/**
 * Screen 15: Activity Feed (Tab 2 of Bottom Nav)
 */
@Composable
fun ActivityFeedScreen(
    activities: List<HisaabActivity>,
    groups: List<HisaabGroup>,
    onOpenGroup: (String) -> Unit,
    onOpenExpenseDetail: (groupId: String, expenseId: String) -> Unit,
    onOpenSettlementReceipt: (String) -> Unit
) {
    var selectedGroupId by remember { mutableStateOf("ALL") }

    val filteredActivities = remember(activities, selectedGroupId) {
        if (selectedGroupId == "ALL") activities
        else activities.filter { it.groupId == selectedGroupId }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        HisaabTopBar(
            title = "Activity Feed",
            subtitle = "Saare groups ka chronological hisaab log"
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
                    label = "All groups (${activities.size})",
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

        if (filteredActivities.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No activity recorded yet.",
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
                items(filteredActivities, key = { it.id }) { act ->
                    val isDeleted = act.type == "EXPENSE_DELETED"
                    val isSettlement = act.type == "SETTLED_UPI"

                    HisaabCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("activity_item_${act.id}"),
                        onClick = {
                            when {
                                isSettlement && act.referenceId.isNotBlank() -> {
                                    onOpenSettlementReceipt(act.referenceId)
                                }
                                act.type == "EXPENSE_ADDED" && act.referenceId.isNotBlank() -> {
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
            else MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Screen 16: Notifications Screen
 */
@Composable
fun NotificationsScreen(
    notifications: List<HisaabNotification>,
    onBack: () -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenGroup: (String) -> Unit
) {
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
            title = "Notifications",
            subtitle = "${unreadList.size} unread updates",
            onBackClick = onBack,
            trailingContent = {
                TextButton(
                    onClick = onMarkAllRead,
                    modifier = Modifier.testTag("mark_all_read_button")
                ) {
                    Text(
                        text = "Mark all read",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        )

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
                    NotificationItemCard(
                        notification = notif,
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
                    NotificationItemCard(
                        notification = notif,
                        onClick = {
                            if (notif.groupId.isNotBlank()) onOpenGroup(notif.groupId)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationItemCard(
    notification: HisaabNotification,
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
                            "SETTLED" -> HisaabColors.successContainer
                            else -> MaterialTheme.colorScheme.primaryContainer
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (notification.type) {
                        "REMINDER" -> Icons.Default.NotificationsActive
                        "SETTLED" -> Icons.Default.Verified
                        else -> Icons.Default.Receipt
                    },
                    contentDescription = notification.type,
                    tint = when (notification.type) {
                        "REMINDER" -> HisaabColors.error
                        "SETTLED" -> HisaabColors.success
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
        }
    }
}

/**
 * Screen 17: Buddy (AI Hisaab Assistant Chat with Smart Draft Cards & Deep Thinking Toggle)
 */
@Composable
fun BuddyAiChatScreen(
    messages: List<BuddyChatMessage>,
    isGenerating: Boolean,
    deepThinkingEnabled: Boolean,
    dailyQueryCount: Int,
    onBack: () -> Unit,
    onToggleDeepThinking: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onOpenSmartDraftInAddExpense: (SmartDraftExpense) -> Unit,
    onQuickSaveSmartDraft: (SmartDraftExpense) -> Unit,
    onOpenSettleUpFromBuddy: (groupId: String, amount: Long) -> Unit
) {
    var inputPrompt by remember { mutableStateOf("") }

    val quickSuggestions = listOf(
        "Kis-kisko kitna dena hai?",
        "Goa Trip hisaab",
        "Draft ₹500 Chai expense",
        "Flat 4B ka hisaab"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HisaabTopBar(
            title = "Buddy · AI Hisaab Assistant",
            subtitle = "Real-time group balance & smart expense drafting",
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
                        color = MaterialTheme.colorScheme.secondary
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
                    text = "Your groups only · Smart draft",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Deep Thinking Toggle Chip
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
                        else MaterialTheme.colorScheme.primary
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
                        modifier = Modifier.widthIn(max = 320.dp),
                        containerColor = if (msg.isUser) MaterialTheme.colorScheme.primary
                        else HisaabColors.surfaceContainerLowest,
                        borderColor = if (msg.isUser) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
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
                                color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )

                            // Interactive Settle via UPI CTA inside Buddy reply
                            if (!msg.isUser && msg.settleActionGroupId != null && msg.settleActionAmount != null) {
                                Button(
                                    onClick = {
                                        onOpenSettleUpFromBuddy(
                                            msg.settleActionGroupId,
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
                                        text = "Settle ${DebtSimplifier.formatRupees(msg.settleActionAmount)} with ${msg.settleActionRecipientName ?: "Priya"} via UPI",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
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
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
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
                                                    style = MaterialTheme.typography.labelMedium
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
                        color = MaterialTheme.colorScheme.primary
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
                    placeholder = { Text("Ask Buddy or 'Draft ₹500 Chai expense'...") },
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
 */
@Composable
fun ProfileAndSettingsScreen(
    profile: UserProfile,
    themeMode: String,
    exportCsvText: String,
    onSetThemeMode: (String) -> Unit,
    onUpdateProfile: (
        name: String,
        phone: String,
        upiId: String,
        language: String,
        pushNotifications: Boolean,
        whatsappReminders: Boolean
    ) -> Unit,
    onResetDemoData: () -> Unit,
    onClearAllGroups: () -> Unit,
    onLogout: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val firebaseUser = FirebaseAuth.getInstance().currentUser

    var showEditModal by remember { mutableStateOf(false) }
    var showPrivacyModal by remember { mutableStateOf(false) }
    var showDeleteAccountModal by remember { mutableStateOf(false) }

    var editName by remember(profile.name) { mutableStateOf(profile.name) }
    var editPhone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var editUpi by remember(profile.upiId) { mutableStateOf(profile.upiId) }
    var editLanguage by remember(profile.language) { mutableStateOf(profile.language) }
    var pushNotifs by remember(profile.pushNotifications) { mutableStateOf(profile.pushNotifications) }
    var whatsappReminders by remember(profile.whatsappReminders) { mutableStateOf(profile.whatsappReminders) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        HisaabTopBar(
            title = "Profile & Settings",
            subtitle = "UPI ID, Theme, Language & Data Controls"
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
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
                                text = profile.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = profile.phone,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FiraCodeFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "UPI: ${profile.upiId}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FiraCodeFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showEditModal = true },
                        modifier = Modifier.testTag("edit_profile_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit")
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
                                    else MaterialTheme.colorScheme.onSurface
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
                        text = "PREFERENCES & NOTIFICATIONS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = if (editLanguage.contains("Hinglish")) "English (India)" else "English + Hinglish"
                                editLanguage = next
                                onUpdateProfile(editName, editPhone, editUpi, next, pushNotifs, whatsappReminders)
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Language", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = editLanguage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "Switch →",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Expense & Settlement Alerts", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Instant push notification when someone splits a bill",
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
                }
            }

            // Cloud Account & Demo Data Management Card
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "DATA, EXPORT & DEMO CONTROLS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (firebaseUser == null) {
                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    onGoogleSignInClicked(context) { err -> onShowMessage(err) }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_connect_google_button"),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = "Google Cloud Sync",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Connect Google Account for Firestore Sync",
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    } else {
                        Text(
                            text = "Connected to Firestore as ${firebaseUser.email ?: firebaseUser.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = HisaabColors.success
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Hisaab All Groups Export")
                                putExtra(Intent.EXTRA_TEXT, exportCsvText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Export group data (CSV / PDF)"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_all_data_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Download, contentDescription = "Export")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export group data (CSV / PDF)")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onResetDemoData,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("reset_demo_data_button"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Reset Demo Data", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onClearAllGroups,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("clear_empty_state_button"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Test 0 Groups", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Legal, Log Out & Delete Account Card
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = { showPrivacyModal = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Privacy policy & terms of service")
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
                        Text("Log out")
                    }

                    TextButton(
                        onClick = { showDeleteAccountModal = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_button")
                    ) {
                        Text(
                            text = "Delete account",
                            color = HisaabColors.error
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
            title = { Text("Edit Profile & UPI ID") },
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
                        label = { Text("Mobile Number") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editUpi,
                        onValueChange = { editUpi = it.take(40) },
                        label = { Text("UPI ID (for receiving settlements)") },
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
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditModal = false }) { Text("Cancel") }
            }
        )
    }

    if (showPrivacyModal) {
        AlertDialog(
            onDismissRequest = { showPrivacyModal = false },
            title = { Text("Hisaab Privacy Policy & Terms") },
            text = {
                Text(
                    "Hisaab ('Hisaab kitaab, bina jhagde ke') stores your group expense ledgers and UPI references securely in Firebase Firestore with owner-only zero-trust security rules. Buddy AI uses your live group context solely to answer hisaab queries and draft expenses."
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
            title = { Text("Delete Account?") },
            text = {
                Text("This will permanently clear your local and cloud Hisaab groups and log you out.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountModal = false
                        onClearAllGroups()
                        coroutineScope.launch {
                            signOutGoogleAndFirebase(context)
                            onLogout()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HisaabColors.error)
                ) {
                    Text("Delete & Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountModal = false }) { Text("Cancel") }
            }
        )
    }
}
