package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.HisaabColors
import com.example.ui.theme.HisaabMonoTextStyles
import com.example.ui.theme.LocalHisaabStrings
import com.example.ui.theme.RedHatDisplayFontFamily
import com.example.ui.theme.RedditMonoFontFamily
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Screen 7: Group Detail (`group_detail_breakfast_b0e6f2cb.html`)
 * - Tactile Obsidian & Brushed Gold header, 3 recessed summary wells (`MILNA HAI`, `DENA HAI`, `TOTAL SPEND`),
 *   member avatar strip + `+ Add Member` pill, segmented `Expenses` | `Balances` tabs, and sticky bottom bar.
 */
@Composable
fun GroupDetailScreen(
    group: HisaabGroup,
    expenses: List<HisaabExpense>,
    currentUserId: String,
    myNetBalance: Long,
    totalGroupSpend: Long,
    memberNetBalances: List<MemberNetBalance>,
    suggestedSettlements: List<SuggestedSettlement>,
    userBalanceBreakdown: UserGroupBalanceBreakdown = UserGroupBalanceBreakdown(),
    unsettledExpenses: List<UnsettledExpenseItem> = emptyList(),
    groupSettlements: List<HisaabSettlement> = emptyList(),
    pendingUndoExpense: HisaabExpense?,
    undoSecondsRemaining: Int,
    initialTab: Int = 0,
    onBack: () -> Unit,
    onOpenBuddyChat: () -> Unit,
    onOpenGroupSettings: () -> Unit,
    onOpenAddMembers: () -> Unit,
    onOpenAddExpense: () -> Unit,
    onOpenExpenseDetail: (String) -> Unit,
    onOpenSettleUp: (fromId: String?, toId: String?, amount: Long?) -> Unit,
    onToggleSimplifyDebts: (Boolean) -> Unit,
    onSendReminder: (targetMemberId: String, memberName: String, amount: Long) -> Unit,
    onApproveSettlement: (String) -> Unit = {},
    onDisputeSettlement: (String) -> Unit = {},
    onDismissDisputedSettlement: (String) -> Unit = {},
    isExpenseSettled: (HisaabExpense) -> Boolean = { false },
    onUndoDelete: () -> Unit
) {
    val strings = LocalHisaabStrings.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val pendingVerifications = remember(groupSettlements) {
        groupSettlements.filter { it.isPendingVerification || it.isDisputed }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HisaabColors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Contextual Top Bar: Back + "${group.name} (${group.members.size} members)" + Buddy AI & Settings buttons
        HisaabTopBar(
            title = "${group.name} (${group.members.size} ${strings.tr("members", "members", "सदस्य")})",
            onBackClick = onBack,
            trailingContent = {
                TitaniumIconButton(
                    icon = Icons.Default.AutoAwesome,
                    contentDescription = "Ask Buddy AI",
                    onClick = onOpenBuddyChat,
                    iconTint = HisaabColors.primary,
                    testTag = "group_buddy_button"
                )
                TitaniumIconButton(
                    icon = Icons.Default.Settings,
                    contentDescription = "Group Settings",
                    onClick = onOpenGroupSettings,
                    iconTint = HisaabColors.surfaceMuted,
                    testTag = "group_settings_button"
                )
            }
        )

        // 5-second Undo Banner when an expense was just deleted
        if (pendingUndoExpense != null && undoSecondsRemaining > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HisaabColors.payableContainer)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.tr(
                        en = "Deleted \"${pendingUndoExpense.title}\" (${undoSecondsRemaining}s left)",
                        hinglish = "Deleted \"${pendingUndoExpense.title}\" (${undoSecondsRemaining}s baaki)",
                        hi = "\"${pendingUndoExpense.title}\" हटाया गया (${undoSecondsRemaining} सेकंड बाकी)"
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = HisaabColors.payable
                )
                TextButton(
                    onClick = onUndoDelete,
                    modifier = Modifier.testTag("undo_delete_expense_button")
                ) {
                    Text(
                        text = strings.tr("UNDO", "UNDO", "वापस लाएं"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = HisaabColors.payable
                    )
                }
            }
        }

        // Top Summary Card + 2 Segmented Tabs (`Expenses` | `Balances`)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 3 Compact Summary Tiles + Member Avatars Strip
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Tile 1: MILNA HAI
                        HisaabRecessedWell(
                            modifier = Modifier.weight(1f),
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Text(
                                text = strings.tr("MILNA HAI", "MILNA HAI", "मिलना है"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = HisaabColors.surfaceMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (userBalanceBreakdown.milnaHaiTotal > 0L) {
                                    "+${DebtSimplifier.formatRupees(userBalanceBreakdown.milnaHaiTotal)}"
                                } else {
                                    "₹0"
                                },
                                style = HisaabMonoTextStyles.CardAmount.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (userBalanceBreakdown.milnaHaiTotal > 0L) HisaabColors.receivable else HisaabColors.surfaceMuted,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Tile 2: DENA HAI
                        HisaabRecessedWell(
                            modifier = Modifier.weight(1f),
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Text(
                                text = strings.tr("DENA HAI", "DENA HAI", "देना है"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = HisaabColors.surfaceMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (userBalanceBreakdown.denaHaiTotal > 0L) {
                                    "−${DebtSimplifier.formatRupees(userBalanceBreakdown.denaHaiTotal)}"
                                } else {
                                    "₹0"
                                },
                                style = HisaabMonoTextStyles.CardAmount.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (userBalanceBreakdown.denaHaiTotal > 0L) HisaabColors.payable else HisaabColors.surfaceMuted,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Tile 3: TOTAL SPEND
                        HisaabRecessedWell(
                            modifier = Modifier.weight(1f),
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Text(
                                text = strings.tr("TOTAL SPEND", "TOTAL SPEND", "कुल खर्च"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = HisaabColors.surfaceMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = DebtSimplifier.formatRupees(totalGroupSpend),
                                style = HisaabMonoTextStyles.CardAmount.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = HisaabColors.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(thickness = 1.dp, color = HisaabColors.outline)
                    Spacer(modifier = Modifier.height(10.dp))

                    // Member Avatars Row + "+ Add Member" button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            group.members.take(5).forEachIndexed { idx, member ->
                                MemberAvatar(
                                    initials = member.avatarInitials,
                                    size = 30.dp,
                                    isPlaceholder = member.isPlaceholder,
                                    accentIndex = idx
                                )
                            }
                            if (group.members.size <= 3) {
                                Text(
                                    text = group.members.joinToString(" · ") { it.name.substringBefore(" ") },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = HisaabColors.surfaceMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(HisaabColors.primaryContainer)
                                .border(1.dp, HisaabColors.primary.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenAddMembers)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("group_add_member_chip")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PersonAdd,
                                    contentDescription = "Add Member",
                                    tint = HisaabColors.onPrimaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = strings.tr("+ Add Member", "+ Add Member", "+ सदस्य जोड़ें"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = HisaabColors.onPrimaryContainer,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Segmented 2-Tab Bar (`Expenses` | `Balances`) inside Recessed Well
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(HisaabColors.surfaceRecessed)
                    .border(1.dp, HisaabColors.outline, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabs = listOf(
                    "${strings.tr("Expenses", "Expenses", "खर्चे")} (${expenses.size})",
                    strings.tr("Balances", "Balances", "बकाया")
                )
                tabs.forEachIndexed { index, label ->
                    val isSelected = selectedTab == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (isSelected) HisaabColors.primary else Color.Transparent
                            )
                            .clickable { selectedTab = index }
                            .testTag("group_tab_$index"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = if (isSelected) HisaabColors.onPrimary else HisaabColors.surfaceMuted
                        )
                    }
                }
            }
        }

        // Main Tab Body
        Box(modifier = Modifier.weight(1f)) {
            if (selectedTab == 0) {
                GroupExpensesTabContent(
                    expenses = expenses,
                    currentUserId = currentUserId,
                    pendingSettlements = pendingVerifications,
                    isExpenseSettled = isExpenseSettled,
                    onApproveSettlement = onApproveSettlement,
                    onDisputeSettlement = onDisputeSettlement,
                    onDismissDisputedSettlement = onDismissDisputedSettlement,
                    onOpenExpenseDetail = onOpenExpenseDetail,
                    onOpenAddExpense = onOpenAddExpense
                )
            } else {
                // Screen 12: Group Balances & Simplified Debts Tab
                GroupBalancesTabContent(
                    group = group,
                    currentUserId = currentUserId,
                    memberNetBalances = memberNetBalances,
                    suggestedSettlements = suggestedSettlements,
                    userBalanceBreakdown = userBalanceBreakdown,
                    unsettledExpenses = unsettledExpenses,
                    groupSettlements = groupSettlements,
                    onToggleSimplifyDebts = onToggleSimplifyDebts,
                    onOpenExpenseDetail = onOpenExpenseDetail,
                    onOpenSettleUp = onOpenSettleUp,
                    onSendReminder = onSendReminder,
                    onApproveSettlement = onApproveSettlement,
                    onDisputeSettlement = onDisputeSettlement,
                    onDismissDisputedSettlement = onDismissDisputedSettlement
                )
            }
        }

        // Frosted Sticky Bottom Action Bar: "Chukayein" (Titanium) + "+ Kharch Jodein" (Brushed Gold)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(HisaabColors.background.copy(alpha = 0.96f))
        ) {
            HorizontalDivider(thickness = 1.dp, color = HisaabColors.outline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onOpenSettleUp(null, null, null) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("group_settle_up_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HisaabColors.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = HisaabColors.surface,
                        contentColor = HisaabColors.onSurface
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Handshake,
                        contentDescription = strings.tr("Settle Up", "Chukayein", "चुकाएं"),
                        tint = HisaabColors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.tr("Settle Up", "Chukayein", "चुकाएं"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = HisaabColors.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                BrushedGoldButton(
                    text = strings.tr("+ Add Expense", "+ Kharch Jodein", "+ खर्च जोड़ें"),
                    onClick = onOpenAddExpense,
                    modifier = Modifier.weight(1.15f),
                    height = 48.dp,
                    testTag = "group_add_expense_button"
                )
            }
        }
    }
}

@Composable
private fun GroupExpensesTabContent(
    expenses: List<HisaabExpense>,
    currentUserId: String,
    pendingSettlements: List<HisaabSettlement> = emptyList(),
    isExpenseSettled: (HisaabExpense) -> Boolean = { false },
    onApproveSettlement: (String) -> Unit = {},
    onDisputeSettlement: (String) -> Unit = {},
    onDismissDisputedSettlement: (String) -> Unit = {},
    onOpenExpenseDetail: (String) -> Unit,
    onOpenAddExpense: () -> Unit
) {
    val strings = LocalHisaabStrings.current
    if (expenses.isEmpty() && pendingSettlements.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = strings.tr(
                    en = "No expenses added yet",
                    hinglish = "Abhi tak koi expense nahi hai",
                    hi = "अभी तक कोई खर्च नहीं जोड़ा गया है"
                ),
                style = MaterialTheme.typography.titleMedium,
                color = HisaabColors.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = strings.tr(
                    en = "Tap '+ Add Expense' below to split your first bill.",
                    hinglish = "Pehla bill split karne ke liye neeche '+ Kharch Jodein' dabayein.",
                    hi = "अपना पहला बिल बांटने के लिए नीचे '+ खर्च जोड़ें' दबाएं।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = HisaabColors.surfaceMuted
            )
            Spacer(modifier = Modifier.height(14.dp))
            BrushedGoldButton(
                text = strings.tr("+ Add first expense", "+ Pehla kharch jodein", "+ पहला खर्च जोड़ें"),
                onClick = onOpenAddExpense,
                modifier = Modifier.width(220.dp),
                height = 44.dp
            )
        }
        return
    }

    val groupedByDate = remember(expenses) {
        expenses.groupBy { it.dateLabel }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (pendingSettlements.isNotEmpty()) {
            items(
                pendingSettlements,
                key = { "exp_tab_pending_${it.id}" }
            ) { settlement ->
                PendingPaymentVerificationCard(
                    settlement = settlement,
                    currentUserId = currentUserId,
                    onApproveSettlement = onApproveSettlement,
                    onDisputeSettlement = onDisputeSettlement,
                    onDismissDisputedSettlement = onDismissDisputedSettlement
                )
            }
        }

        groupedByDate.forEach { (dateLabel, dateExpenses) ->
            item(key = "header_$dateLabel") {
                Text(
                    text = dateLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = HisaabColors.surfaceMuted,
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                )
            }
            items(dateExpenses, key = { it.id }) { expense ->
                val myShare = expense.splits.find { it.memberId == currentUserId }?.amount ?: 0L
                val myPaid = expense.paidAmountFor(currentUserId)
                val myDelta = myPaid - myShare
                val isSolo = expense.isSoloPersonalExpense
                val isSettled = !isSolo && isExpenseSettled(expense)

                HisaabCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_item_${expense.id}"),
                    onClick = { onOpenExpenseDetail(expense.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(HisaabColors.primaryContainer)
                                    .border(1.dp, HisaabColors.primary.copy(alpha = 0.25f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIconForName(expense.category),
                                    contentDescription = expense.category,
                                    tint = HisaabColors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = expense.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = HisaabColors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${strings.tr("Paid by", "Paid by", "भुगतान:")} ${if (expense.paidById == currentUserId) strings.tr("You", "Aap", "आप") else expense.paidByName} (${DebtSimplifier.formatRupees(expense.amount)}) · ${expense.splitType}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HisaabColors.surfaceMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(horizontalAlignment = Alignment.End) {
                            when {
                                isSolo -> {
                                    Text(
                                        text = DebtSimplifier.formatRupees(expense.amount),
                                        style = HisaabMonoTextStyles.CardAmount,
                                        color = HisaabColors.surfaceMuted
                                    )
                                    Text(
                                        text = strings.tr("Personal · No Split", "Personal · No Split", "व्यक्तिगत खर्च"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HisaabColors.surfaceMuted
                                    )
                                }
                                isSettled -> {
                                    RupeeText(
                                        amount = myDelta,
                                        signed = true,
                                        style = HisaabMonoTextStyles.CardAmount,
                                        color = if (myDelta >= 0L) HisaabColors.receivable else HisaabColors.payable
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(HisaabColors.receivableContainer)
                                            .border(1.dp, HisaabColors.receivable.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                            .testTag("expense_settled_badge_${expense.id}")
                                    ) {
                                        Text(
                                            text = strings.tr("✓ Settled", "✓ Settled", "✓ हिसाब पूरा"),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = HisaabColors.receivable,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                else -> {
                                    RupeeText(
                                        amount = myDelta,
                                        signed = true,
                                        style = HisaabMonoTextStyles.CardAmount,
                                        color = when {
                                            myDelta > 0L -> HisaabColors.receivable
                                            myDelta < 0L -> HisaabColors.payable
                                            else -> HisaabColors.surfaceMuted
                                        }
                                    )
                                    Text(
                                        text = when {
                                            myDelta > 0L -> strings.youAreOwedLabel
                                            myDelta < 0L -> strings.youOweLabel
                                            else -> strings.settledLabel
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            myDelta > 0L -> HisaabColors.receivable
                                            myDelta < 0L -> HisaabColors.payable
                                            else -> HisaabColors.surfaceMuted
                                        }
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

/**
 * Screens 8 & 20: Add / Edit Expense Screen (`add_expense_breakfast_16a50aa5.html`)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddOrEditExpenseScreen(
    group: HisaabGroup,
    currentUserId: String,
    existingExpense: HisaabExpense? = null,
    smartDraft: SmartDraftExpense? = null,
    onBack: () -> Unit,
    onSaveExpense: (
        existingId: String?,
        groupId: String,
        title: String,
        amount: Long,
        category: String,
        paidById: String,
        splitType: String,
        dateLabel: String,
        splits: List<ExpenseSplit>,
        payerContributions: Map<String, Long>
    ) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalHisaabStrings.current
    val isEditMode = existingExpense != null

    var title by remember {
        mutableStateOf(existingExpense?.title ?: smartDraft?.title ?: "")
    }
    var amountInput by remember {
        mutableStateOf(
            existingExpense?.amount?.toString()
                ?: smartDraft?.amount?.toString()
                ?: ""
        )
    }
    var selectedCategory by remember {
        mutableStateOf(existingExpense?.category ?: smartDraft?.category ?: "Food")
    }
    var selectedDateLabel by remember {
        mutableStateOf(existingExpense?.dateLabel ?: "Today")
    }
    var paidById by remember {
        mutableStateOf(existingExpense?.paidById ?: currentUserId.ifBlank { group.members.firstOrNull()?.id ?: "" })
    }
    var splitType by remember {
        mutableStateOf(existingExpense?.splitType ?: smartDraft?.splitType ?: "Equally")
    }

    // Smart Multi-Payer state: "SINGLE", "ALL_EQUAL", or "MULTIPLE"
    var payerMode by remember(existingExpense, group.members) {
        val existingPayers = existingExpense?.parsedPayers().orEmpty()
        val initialMode = if (existingPayers.size > 1) {
            val isAllEqual = group.members.size > 1 &&
                existingPayers.size == group.members.size &&
                (existingPayers.values.max() - existingPayers.values.min() <= 1L)
            if (isAllEqual) "ALL_EQUAL" else "MULTIPLE"
        } else {
            "SINGLE"
        }
        mutableStateOf(initialMode)
    }

    val multiPayerChecked = remember(existingExpense, group.members) {
        val existingPayers = existingExpense?.parsedPayers().orEmpty()
        mutableStateMapOf<String, Boolean>().apply {
            group.members.forEach { m ->
                put(m.id, if (existingPayers.size > 1) (existingPayers[m.id] ?: 0L) > 0L else true)
            }
        }
    }

    val multiPayerAmounts = remember(existingExpense, group.members) {
        val existingPayers = existingExpense?.parsedPayers().orEmpty()
        mutableStateMapOf<String, String>().apply {
            group.members.forEach { m ->
                val amt = existingPayers[m.id] ?: 0L
                put(m.id, if (amt > 0L) amt.toString() else "")
            }
        }
    }

    val parsedAmountDouble = amountInput.trim().toDoubleOrNull() ?: 0.0
    val totalAmount = parsedAmountDouble.roundToLong()
    val isOverTenLakhCap = parsedAmountDouble > 1_000_000.0 || totalAmount > 1_000_000L

    var selectedMemberIds by remember(group.members) {
        mutableStateOf(
            existingExpense?.splits?.map { it.memberId }?.toSet()
                ?: group.members.map { it.id }.toSet()
        )
    }

    var customSplits by remember(existingExpense) {
        mutableStateOf<List<ExpenseSplit>?>(existingExpense?.splits)
    }

    var showSplitOptionsModal by remember { mutableStateOf(false) }
    var showDatePickerDialog by remember { mutableStateOf(false) }
    var showPaidByDialog by remember { mutableStateOf(false) }
    var showMultiPayerSheetInDialog by remember { mutableStateOf(false) }

    val activePayerContributions: Map<String, Long> = remember(
        payerMode,
        paidById,
        totalAmount,
        group.members,
        multiPayerChecked.toMap(),
        multiPayerAmounts.toMap()
    ) {
        when (payerMode) {
            "ALL_EQUAL" -> {
                val count = group.members.size.coerceAtLeast(1)
                if (totalAmount <= 0L) {
                    emptyMap()
                } else {
                    val base = totalAmount / count
                    val rem = (totalAmount % count).toInt()
                    group.members.mapIndexed { index, member ->
                        member.id to (base + if (index < rem) 1L else 0L)
                    }.filter { it.second > 0L }.toMap()
                }
            }
            "MULTIPLE" -> {
                group.members
                    .filter { multiPayerChecked[it.id] == true }
                    .associate { m -> m.id to (multiPayerAmounts[m.id]?.trim()?.toLongOrNull() ?: 0L) }
                    .filterValues { it > 0L }
            }
            else -> {
                if (totalAmount > 0L && paidById.isNotBlank()) mapOf(paidById to totalAmount) else emptyMap()
            }
        }
    }

    val openSplitOptionsIfValid: () -> Unit = {
        if (amountInput.isBlank() || parsedAmountDouble <= 0.0 || totalAmount <= 0L) {
            onShowMessage(
                strings.tr(
                    en = "Please enter the expense amount first",
                    hinglish = "Pehle expense amount daalein",
                    hi = "कृपया पहले खर्च की राशि दर्ज करें"
                )
            )
        } else {
            showSplitOptionsModal = true
        }
    }

    // Live computed splits with 2-decimal precision & min ₹1.00 non-zero share rule
    val activeSplits = remember(parsedAmountDouble, totalAmount, splitType, selectedMemberIds, customSplits, group.members) {
        if (splitType == "%" && customSplits != null && customSplits!!.isNotEmpty()) {
            val rawShares = customSplits!!.map { sp -> (parsedAmountDouble * sp.percentage) / 100.0 }
            val clampedShares = DebtSimplifier.enforceMinOneRupeeShares(rawShares, parsedAmountDouble)
            var runningLong = 0L
            customSplits!!.mapIndexed { idx, sp ->
                val dbl = clampedShares.getOrElse(idx) { 0.0 }
                val amtLong = if (idx == customSplits!!.lastIndex) {
                    (totalAmount - runningLong).coerceAtLeast(0L)
                } else {
                    val piece = dbl.roundToLong()
                    runningLong += piece
                    piece
                }
                sp.copy(amount = amtLong, amountDouble = dbl)
            }
        } else if (splitType == "Shares" && customSplits != null && customSplits!!.isNotEmpty()) {
            val totalS = customSplits!!.sumOf { it.shares }.coerceAtLeast(1)
            val rawShares = customSplits!!.map { sp -> (parsedAmountDouble * sp.shares) / totalS.toDouble() }
            val clampedShares = DebtSimplifier.enforceMinOneRupeeShares(rawShares, parsedAmountDouble)
            var runningLong = 0L
            customSplits!!.mapIndexed { idx, sp ->
                val dbl = clampedShares.getOrElse(idx) { 0.0 }
                val amtLong = if (idx == customSplits!!.lastIndex) {
                    (totalAmount - runningLong).coerceAtLeast(0L)
                } else {
                    val piece = dbl.roundToLong()
                    runningLong += piece
                    piece
                }
                sp.copy(amount = amtLong, amountDouble = dbl)
            }
        } else if (
            splitType != "Equally" &&
            customSplits != null &&
            (customSplits!!.sumOf { it.amount } == totalAmount || kotlin.math.abs(customSplits!!.sumOf { it.amountDouble } - parsedAmountDouble) < 0.01)
        ) {
            val rawShares = customSplits!!.map { it.amountDouble }
            val clampedShares = DebtSimplifier.enforceMinOneRupeeShares(rawShares, parsedAmountDouble)
            var runningLong = 0L
            customSplits!!.mapIndexed { idx, sp ->
                val dbl = clampedShares.getOrElse(idx) { 0.0 }
                val amtLong = if (idx == customSplits!!.lastIndex) {
                    (totalAmount - runningLong).coerceAtLeast(0L)
                } else {
                    val piece = dbl.roundToLong()
                    runningLong += piece
                    piece
                }
                sp.copy(amount = amtLong, amountDouble = dbl)
            }
        } else {
            val activeMembers = group.members.filter { selectedMemberIds.contains(it.id) }
            val count = activeMembers.size.coerceAtLeast(1)
            val rawEqual = List(activeMembers.size) { parsedAmountDouble / count.toDouble() }
            val clampedEqual = DebtSimplifier.enforceMinOneRupeeShares(rawEqual, parsedAmountDouble)
            val baseShare = totalAmount / count
            val remainder = totalAmount % count
            activeMembers.mapIndexed { idx, member ->
                val amt = baseShare + if (idx == 0) remainder else 0L
                val dbl = clampedEqual.getOrElse(idx) { amt.toDouble() }
                ExpenseSplit(
                    memberId = member.id,
                    memberName = member.name,
                    amount = amt,
                    percentage = if (parsedAmountDouble > 0.0) (dbl * 100.0 / parsedAmountDouble) else 0.0,
                    shares = 1,
                    amountDouble = dbl
                )
            }
        }
    }

    if (showSplitOptionsModal) {
        SplitOptionsScreen(
            group = group,
            totalAmount = totalAmount,
            totalExpenseAmount = parsedAmountDouble,
            initialSplitType = splitType,
            initialSplits = activeSplits,
            onBack = { showSplitOptionsModal = false },
            onApplySplit = { chosenMode, newSplits ->
                splitType = chosenMode
                customSplits = newSplits
                selectedMemberIds = newSplits.filter { it.amountDouble > 0.0 || it.amount > 0 || it.percentage > 0.0 || it.shares > 0 }.map { it.memberId }.toSet()
                showSplitOptionsModal = false
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HisaabColors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HisaabTopBar(
            title = if (isEditMode) {
                "${strings.tr("Edit Expense", "Expense Edit Karein", "खर्च संपादित करें")} · ${group.name}"
            } else {
                "${strings.tr("Add Expense", "Kharch Jodein", "खर्च जोड़ें")} · ${group.name}"
            },
            onBackClick = onBack,
            trailingContent = {
                // Brushed-gold date pill matching `add_expense_breakfast_16a50aa5.html`
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(HisaabColors.surface)
                        .border(1.dp, HisaabColors.outline, RoundedCornerShape(10.dp))
                        .clickable { showDatePickerDialog = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "Date",
                            modifier = Modifier.size(14.dp),
                            tint = HisaabColors.primary
                        )
                        Text(
                            text = selectedDateLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.onSurface
                        )
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Amount, Description & Category Titanium Card (`add_expense_breakfast_16a50aa5.html`)
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Recessed Amount Input Well
                    HisaabRecessedWell(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = HisaabColors.primary.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.tr("AMOUNT", "AMOUNT", "राशि"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                color = HisaabColors.surfaceMuted
                            )
                            Text(
                                text = strings.tr(
                                    en = "Max ₹10 Lakh per expense",
                                    hinglish = "Max ₹10 Lakh per expense",
                                    hi = "प्रति खर्च अधिकतम ₹10 लाख"
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RedditMonoFontFamily,
                                    fontSize = 10.sp
                                ),
                                color = if (isOverTenLakhCap) HisaabColors.payable else HisaabColors.surfaceMuted,
                                modifier = Modifier.testTag("max_expense_amount_helper")
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isDigit() || it == '.' }
                                if (filtered.count { it == '.' } <= 1) {
                                    val candidate = filtered.take(9)
                                    val numeric = candidate.toDoubleOrNull() ?: 0.0
                                    if (numeric <= 1_000_000.0) {
                                        amountInput = candidate
                                    } else {
                                        amountInput = "1000000"
                                        onShowMessage(
                                            strings.tr(
                                                en = "Max ₹10 Lakh per expense",
                                                hinglish = "Max ₹10 Lakh per expense",
                                                hi = "प्रति खर्च अधिकतम ₹10 लाख"
                                            )
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("expense_amount_input"),
                            textStyle = HisaabMonoTextStyles.HeroDisplay.copy(
                                color = HisaabColors.onSurface
                            ),
                            prefix = {
                                Text(
                                    text = "₹ ",
                                    style = HisaabMonoTextStyles.HeroDisplay,
                                    color = HisaabColors.primary
                                )
                            },
                            placeholder = {
                                Text(
                                    text = "0",
                                    style = HisaabMonoTextStyles.HeroDisplay,
                                    color = HisaabColors.surfaceMuted.copy(alpha = 0.5f)
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = HisaabColors.surfaceRecessed,
                                unfocusedContainerColor = HisaabColors.surfaceRecessed,
                                focusedBorderColor = HisaabColors.primary,
                                unfocusedBorderColor = HisaabColors.outline
                            )
                        )
                    }

                    // Description Input
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "DESCRIPTION",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = HisaabColors.surfaceMuted
                        )
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it.take(60) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("expense_title_input"),
                            placeholder = {
                                Text(
                                    strings.tr(
                                        en = "e.g., Team Breakfast at Rameshwaram Cafe",
                                        hinglish = "e.g., Team Breakfast at Rameshwaram Cafe",
                                        hi = "उदा., टीम नाश्ता"
                                    ),
                                    color = HisaabColors.surfaceMuted
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = HisaabColors.surfaceRecessed,
                                unfocusedContainerColor = HisaabColors.surfaceRecessed,
                                focusedBorderColor = HisaabColors.primary,
                                unfocusedBorderColor = HisaabColors.outline
                            )
                        )
                    }

                    // Category Pills (Food, Travel, Stay, Shopping)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "CATEGORY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = HisaabColors.surfaceMuted
                        )
                        val categories = listOf("Food", "Travel", "Stay", "Shopping")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categories.forEach { cat ->
                                val isSelected = selectedCategory == cat
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            if (isSelected) HisaabColors.primary
                                            else HisaabColors.surfaceRecessed
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) HisaabColors.primary
                                            else HisaabColors.outline,
                                            shape = RoundedCornerShape(999.dp)
                                        )
                                        .clickable { selectedCategory = cat }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = categoryIconForName(cat),
                                            contentDescription = cat,
                                            tint = if (isSelected) HisaabColors.onPrimary else HisaabColors.surfaceMuted,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = cat,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                            ),
                                            color = if (isSelected) HisaabColors.onPrimary else HisaabColors.surfaceMuted,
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

            // 2. Paid By & Split Type Selectors Row (Preserving `paid_by_selector_card` & `open_split_options_card`)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val payerName = group.members.find { it.id == paidById }?.name ?: "You"
                val paidByDisplayLabel = when (payerMode) {
                    "ALL_EQUAL" -> strings.tr(
                        en = "Paid by All (${group.members.size})",
                        hinglish = "Paid by All (${group.members.size})",
                        hi = "सबने बराबर दिया (${group.members.size})"
                    )
                    "MULTIPLE" -> {
                        val activeCnt = activePayerContributions.count { it.value > 0L }
                        strings.tr(
                            en = "Multiple Payers ($activeCnt)",
                            hinglish = "Multiple Payers ($activeCnt)",
                            hi = "कई भुगतानकर्ता ($activeCnt)"
                        )
                    }
                    else -> if (paidById == currentUserId) "You ($payerName)" else payerName
                }
                HisaabCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("paid_by_selector_card"),
                    onClick = {
                        when (payerMode) {
                            "SINGLE" -> {
                                group.members.forEach { m ->
                                    val isSel = m.id == paidById
                                    multiPayerChecked[m.id] = isSel
                                    multiPayerAmounts[m.id] = if (isSel && totalAmount > 0L) totalAmount.toString() else "0"
                                }
                            }
                            "ALL_EQUAL" -> {
                                val cnt = group.members.size.coerceAtLeast(1)
                                val base = totalAmount / cnt
                                val rem = (totalAmount % cnt).toInt()
                                group.members.forEachIndexed { idx, m ->
                                    multiPayerChecked[m.id] = true
                                    multiPayerAmounts[m.id] = (base + if (idx < rem) 1L else 0L).toString()
                                }
                            }
                            "MULTIPLE" -> {
                                val currentSum = group.members.sumOf { multiPayerAmounts[it.id]?.toLongOrNull() ?: 0L }
                                if (currentSum == 0L && totalAmount > 0L) {
                                    val cnt = group.members.size.coerceAtLeast(1)
                                    val base = totalAmount / cnt
                                    val rem = (totalAmount % cnt).toInt()
                                    group.members.forEachIndexed { idx, m ->
                                        multiPayerChecked[m.id] = true
                                        multiPayerAmounts[m.id] = (base + if (idx < rem) 1L else 0L).toString()
                                    }
                                }
                            }
                        }
                        showMultiPayerSheetInDialog = payerMode == "MULTIPLE"
                        showPaidByDialog = true
                    }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "PAID BY",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.surfaceMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = paidByDisplayLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (payerMode == "SINGLE") HisaabColors.onSurface else HisaabColors.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = "Change Payer",
                                tint = HisaabColors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                HisaabCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_split_options_card"),
                    onClick = openSplitOptionsIfValid
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "SPLIT TYPE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.surfaceMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$splitType (4 modes)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = HisaabColors.primary
                            )
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Configure Split",
                                tint = HisaabColors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 3. Split Among Card (`add_expense_breakfast_16a50aa5.html`)
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SPLIT AMONG (${activeSplits.size} OF ${group.members.size} MEMBERS)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = HisaabColors.surfaceMuted
                        )
                        Text(
                            text = "Customize (Equally / Exact / % / Shares) →",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.primary,
                            modifier = Modifier.clickable(onClick = openSplitOptionsIfValid)
                        )
                    }

                    group.members.forEachIndexed { idx, member ->
                        val isChecked = selectedMemberIds.contains(member.id)
                        val memberSplit = activeSplits.find { it.memberId == member.id }
                        val memberShareDouble = memberSplit?.amountDouble ?: 0.0

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (isChecked && selectedMemberIds.size > 1) {
                                        selectedMemberIds = selectedMemberIds - member.id
                                        splitType = "Equally"
                                    } else if (!isChecked) {
                                        selectedMemberIds = selectedMemberIds + member.id
                                        splitType = "Equally"
                                    }
                                }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        if (!checked && selectedMemberIds.size > 1) {
                                            selectedMemberIds = selectedMemberIds - member.id
                                            splitType = "Equally"
                                        } else if (checked) {
                                            selectedMemberIds = selectedMemberIds + member.id
                                            splitType = "Equally"
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = HisaabColors.primary,
                                        checkmarkColor = HisaabColors.onPrimary,
                                        uncheckedColor = HisaabColors.outline
                                    )
                                )
                                MemberAvatar(
                                    initials = member.avatarInitials,
                                    size = 32.dp,
                                    isPlaceholder = member.isPlaceholder,
                                    accentIndex = idx
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = member.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = HisaabColors.onSurface
                                    )
                                    if (member.isPlaceholder) {
                                        Text(
                                            text = "Not on app yet · Placeholder",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HisaabColors.primary
                                        )
                                    }
                                }
                            }

                            Text(
                                text = DebtSimplifier.formatRupeesDecimal(memberShareDouble),
                                style = HisaabMonoTextStyles.CardAmount,
                                color = if (isChecked) HisaabColors.onSurface else HisaabColors.surfaceMuted
                            )
                        }
                    }
                }
            }
        }

        // Sticky Bottom Save Expense Brushed-Gold CTA
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(HisaabColors.background.copy(alpha = 0.96f))
        ) {
            HorizontalDivider(thickness = 1.dp, color = HisaabColors.outline)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                BrushedGoldButton(
                    text = if (isEditMode) {
                        "✓ ${strings.tr("Save Changes", "Changes Save Karein", "बदलाव सहेजें")} (${DebtSimplifier.formatRupeesDecimal(parsedAmountDouble)})"
                    } else {
                        "✓ ${strings.tr("Save Expense", "Kharch Save Karein", "खर्च सहेजें")} (${DebtSimplifier.formatRupeesDecimal(parsedAmountDouble)})"
                    },
                    onClick = {
                        val multiPaidSum = activePayerContributions.values.sum()
                        if (parsedAmountDouble <= 0.0 || totalAmount <= 0L) {
                            onShowMessage(
                                strings.tr(
                                    en = "Please enter a valid ₹ amount greater than 0",
                                    hinglish = "Kripya ₹0 se bada amount daalein",
                                    hi = "कृपया ₹0 से बड़ी राशि दर्ज करें"
                                )
                            )
                        } else if (totalAmount > 1_000_000L) {
                            onShowMessage(
                                strings.tr(
                                    en = "Max ₹10 Lakh per expense",
                                    hinglish = "Max ₹10 Lakh per expense",
                                    hi = "प्रति खर्च अधिकतम ₹10 लाख"
                                )
                            )
                        } else if (payerMode == "MULTIPLE" && (activePayerContributions.size < 2 || multiPaidSum != totalAmount)) {
                            onShowMessage(
                                strings.tr(
                                    en = "Multiple payers total (${DebtSimplifier.formatRupees(multiPaidSum)}) must equal expense amount (${DebtSimplifier.formatRupees(totalAmount)})",
                                    hinglish = "Multiple payers ka total (${DebtSimplifier.formatRupees(multiPaidSum)}) expense amount (${DebtSimplifier.formatRupees(totalAmount)}) ke barabar hona chahiye",
                                    hi = "सभी भुगतानकर्ताओं का कुल योग (${DebtSimplifier.formatRupees(multiPaidSum)}) खर्च राशि (${DebtSimplifier.formatRupees(totalAmount)}) के बराबर होना चाहिए"
                                )
                            )
                            showMultiPayerSheetInDialog = true
                            showPaidByDialog = true
                        } else {
                            val finalTitle = title.trim().ifBlank { "$selectedCategory Expense" }
                            val resolvedPrimaryPayer = when (payerMode) {
                                "ALL_EQUAL", "MULTIPLE" -> activePayerContributions.maxByOrNull { it.value }?.key ?: paidById
                                else -> paidById
                            }
                            onSaveExpense(
                                existingExpense?.id,
                                group.id,
                                finalTitle,
                                totalAmount,
                                selectedCategory,
                                resolvedPrimaryPayer,
                                splitType,
                                selectedDateLabel,
                                activeSplits,
                                activePayerContributions
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 52.dp,
                    testTag = "save_expense_button"
                )
            }
        }
    }

    // Stitch Material 3 Bottom Sheet: "Who Paid for This Expense? (₹...)"
    if (showPaidByDialog) {
        val multiPaidSum = group.members
            .filter { multiPayerChecked[it.id] == true }
            .sumOf { multiPayerAmounts[it.id]?.trim()?.toLongOrNull() ?: 0L }
        val activeMultiPayerCount = group.members.count {
            multiPayerChecked[it.id] == true && (multiPayerAmounts[it.id]?.trim()?.toLongOrNull() ?: 0L) > 0L
        }
        val targetExpenseTotal = if (totalAmount > 0L) totalAmount else multiPaidSum
        val isMultiPayerValid = when (payerMode) {
            "SINGLE" -> activeMultiPayerCount >= 1 && (totalAmount == 0L || multiPaidSum == targetExpenseTotal)
            "ALL_EQUAL" -> targetExpenseTotal == 0L || multiPaidSum == targetExpenseTotal
            else -> activeMultiPayerCount >= (if (group.members.size >= 2) 2 else 1) &&
                targetExpenseTotal > 0L &&
                multiPaidSum == targetExpenseTotal
        }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = {
                showMultiPayerSheetInDialog = false
                showPaidByDialog = false
            },
            sheetState = sheetState,
            containerColor = HisaabColors.surface,
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(HisaabColors.outline)
                    )
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = strings.tr(
                            en = "Who Paid for This Expense? (${DebtSimplifier.formatRupees(targetExpenseTotal)})",
                            hinglish = "Who Paid for This Expense? (${DebtSimplifier.formatRupees(targetExpenseTotal)})",
                            hi = "यह खर्च किसने चुकाया? (${DebtSimplifier.formatRupees(targetExpenseTotal)})"
                        ),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = HisaabColors.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )

                    TitaniumIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Close payer selection",
                        onClick = {
                            showMultiPayerSheetInDialog = false
                            showPaidByDialog = false
                        },
                        testTag = "close_payer_selection_sheet_button"
                    )
                }

                // Three Quick Mode Pills: Single Payer | Paid by All | Multiple Payers
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(HisaabColors.surfaceRecessed)
                        .border(1.dp, HisaabColors.outline, RoundedCornerShape(10.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val modes = listOf(
                        Triple("SINGLE", strings.tr("Single Payer", "Single Payer", "एकल भुगतानकर्ता"), "payer_mode_pill_single"),
                        Triple("ALL_EQUAL", strings.tr("Paid by All", "Paid by All", "सबने बराबर दिया"), "paid_by_all_equal_option"),
                        Triple("MULTIPLE", strings.tr("Multiple Payers", "Multiple Payers", "एक से अधिक भुगतानकर्ता"), "paid_by_multiple_payers_option")
                    )

                    modes.forEach { (modeKey, modeLabel, tag) ->
                        val isSelected = payerMode == modeKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) HisaabColors.primary
                                    else Color.Transparent
                                )
                                .clickable {
                                    payerMode = modeKey
                                    showMultiPayerSheetInDialog = modeKey == "MULTIPLE"
                                    val baseTotal = if (totalAmount > 0L) totalAmount else multiPaidSum
                                    when (modeKey) {
                                        "SINGLE" -> {
                                            val chosenSingleId = paidById.ifBlank { group.members.firstOrNull()?.id ?: "" }
                                            group.members.forEach { m ->
                                                val isChosen = m.id == chosenSingleId
                                                multiPayerChecked[m.id] = isChosen
                                                multiPayerAmounts[m.id] = if (isChosen) baseTotal.toString() else "0"
                                            }
                                        }
                                        "ALL_EQUAL" -> {
                                            val cnt = group.members.size.coerceAtLeast(1)
                                            val base = baseTotal / cnt
                                            val rem = (baseTotal % cnt).toInt()
                                            group.members.forEachIndexed { idx, m ->
                                                multiPayerChecked[m.id] = true
                                                multiPayerAmounts[m.id] = (base + if (idx < rem) 1L else 0L).toString()
                                            }
                                        }
                                        "MULTIPLE" -> {
                                            val currentSum = group.members
                                                .filter { multiPayerChecked[it.id] == true }
                                                .sumOf { multiPayerAmounts[it.id]?.toLongOrNull() ?: 0L }
                                            val checkedCnt = group.members.count { multiPayerChecked[it.id] == true }
                                            if ((currentSum == 0L || checkedCnt < 2) && baseTotal > 0L) {
                                                val cnt = group.members.size.coerceAtLeast(1)
                                                val base = baseTotal / cnt
                                                val rem = (baseTotal % cnt).toInt()
                                                group.members.forEachIndexed { idx, m ->
                                                    multiPayerChecked[m.id] = true
                                                    multiPayerAmounts[m.id] = (base + if (idx < rem) 1L else 0L).toString()
                                                }
                                            }
                                        }
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag(tag),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = modeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isSelected) HisaabColors.onPrimary
                                else HisaabColors.surfaceMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Stitch Bordered Group Members List with Checkboxes, Circular Avatars, and Right-Aligned ₹ Inputs
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(HisaabColors.surfaceRecessed)
                        .border(1.dp, HisaabColors.outline, RoundedCornerShape(12.dp))
                ) {
                    group.members.forEachIndexed { idx, member ->
                        val isChecked = multiPayerChecked[member.id] == true
                        val currentAmtStr = if (isChecked) (multiPayerAmounts[member.id] ?: "0") else "0"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (payerMode == "SINGLE") {
                                        paidById = member.id
                                        val baseTotal = if (totalAmount > 0L) totalAmount else multiPaidSum
                                        group.members.forEach { m ->
                                            val isChosen = m.id == member.id
                                            multiPayerChecked[m.id] = isChosen
                                            multiPayerAmounts[m.id] = if (isChosen) baseTotal.toString() else "0"
                                        }
                                    } else {
                                        val nextChecked = !isChecked
                                        multiPayerChecked[member.id] = nextChecked
                                        if (!nextChecked) {
                                            multiPayerAmounts[member.id] = "0"
                                        }
                                        payerMode = "MULTIPLE"
                                        showMultiPayerSheetInDialog = true
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("paid_by_member_${member.id}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        if (payerMode == "SINGLE" && checked) {
                                            paidById = member.id
                                            val baseTotal = if (totalAmount > 0L) totalAmount else multiPaidSum
                                            group.members.forEach { m ->
                                                val isChosen = m.id == member.id
                                                multiPayerChecked[m.id] = isChosen
                                                multiPayerAmounts[m.id] = if (isChosen) baseTotal.toString() else "0"
                                            }
                                        } else {
                                            multiPayerChecked[member.id] = checked
                                            if (!checked) {
                                                multiPayerAmounts[member.id] = "0"
                                            }
                                            payerMode = "MULTIPLE"
                                            showMultiPayerSheetInDialog = true
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = HisaabColors.primary,
                                        checkmarkColor = HisaabColors.onPrimary
                                    ),
                                    modifier = Modifier.testTag("multi_payer_checkbox_${member.id}")
                                )

                                MemberAvatar(
                                    initials = member.avatarInitials,
                                    size = 36.dp,
                                    isPlaceholder = member.isPlaceholder,
                                    accentIndex = idx
                                )

                                Text(
                                    text = if (member.id == currentUserId) "${member.name} (You)" else member.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = HisaabColors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            OutlinedTextField(
                                value = currentAmtStr,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(7)
                                    val parsedVal = digits.toLongOrNull() ?: 0L
                                    multiPayerChecked[member.id] = parsedVal > 0L
                                    multiPayerAmounts[member.id] = digits
                                    val activeCountNow = group.members.count {
                                        multiPayerChecked[it.id] == true && (multiPayerAmounts[it.id]?.toLongOrNull() ?: 0L) > 0L
                                    }
                                    if (activeCountNow > 1) {
                                        payerMode = "MULTIPLE"
                                        showMultiPayerSheetInDialog = true
                                    } else if (activeCountNow == 1 && multiPayerChecked[member.id] == true) {
                                        paidById = member.id
                                    }
                                },
                                modifier = Modifier
                                    .width(116.dp)
                                    .testTag("multi_payer_input_${member.id}"),
                                prefix = {
                                    Text(
                                        text = "₹",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = RedditMonoFontFamily),
                                        color = HisaabColors.primary
                                    )
                                },
                                textStyle = HisaabMonoTextStyles.BodyAmount.copy(textAlign = TextAlign.End),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedContainerColor = HisaabColors.surface,
                                    focusedContainerColor = HisaabColors.surface,
                                    focusedBorderColor = HisaabColors.primary,
                                    unfocusedBorderColor = HisaabColors.outline
                                )
                            )
                        }

                        if (idx < group.members.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = HisaabColors.outline
                            )
                        }
                    }
                }

                // Stitch Mint / Red Match Status Bar + Full-Width Confirm Payers Button
                val diffPaid = targetExpenseTotal - multiPaidSum
                val statusBannerText = when {
                    isMultiPayerValid ->
                        "Total Paid: ${DebtSimplifier.formatRupees(multiPaidSum)} / ${DebtSimplifier.formatRupees(targetExpenseTotal)} Matched ✓"
                    payerMode == "MULTIPLE" && activeMultiPayerCount < 2 && group.members.size >= 2 ->
                        "Total Paid: ${DebtSimplifier.formatRupees(multiPaidSum)} / ${DebtSimplifier.formatRupees(targetExpenseTotal)} (Select at least 2 payers)"
                    diffPaid > 0L ->
                        "Total Paid: ${DebtSimplifier.formatRupees(multiPaidSum)} / ${DebtSimplifier.formatRupees(targetExpenseTotal)} (${DebtSimplifier.formatRupees(diffPaid)} left)"
                    diffPaid < 0L ->
                        "Total Paid: ${DebtSimplifier.formatRupees(multiPaidSum)} / ${DebtSimplifier.formatRupees(targetExpenseTotal)} (${DebtSimplifier.formatRupees(kotlin.math.abs(diffPaid))} over)"
                    else ->
                        "Total Paid: ${DebtSimplifier.formatRupees(multiPaidSum)} / ${DebtSimplifier.formatRupees(targetExpenseTotal)}"
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isMultiPayerValid) HisaabColors.receivableContainer else HisaabColors.payableContainer)
                        .border(
                            width = 1.dp,
                            color = if (isMultiPayerValid) HisaabColors.receivable.copy(alpha = 0.3f) else HisaabColors.payable.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("multi_payer_validation_banner"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = statusBannerText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = RedditMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isMultiPayerValid) HisaabColors.receivable else HisaabColors.payable,
                        textAlign = TextAlign.Center
                    )
                }

                BrushedGoldButton(
                    text = strings.tr("Confirm Payers", "Confirm Payers", "भुगतानकर्ता कन्फर्म करें"),
                    onClick = {
                        if (totalAmount == 0L && multiPaidSum > 0L && multiPaidSum <= 1_000_000L) {
                            amountInput = multiPaidSum.toString()
                        }
                        when (payerMode) {
                            "SINGLE" -> {
                                val chosenSingle = group.members.firstOrNull {
                                    multiPayerChecked[it.id] == true && (multiPayerAmounts[it.id]?.toLongOrNull() ?: 0L) > 0L
                                } ?: group.members.firstOrNull { multiPayerChecked[it.id] == true }
                                if (chosenSingle != null) {
                                    paidById = chosenSingle.id
                                }
                            }
                            "ALL_EQUAL", "MULTIPLE" -> {
                                val topPayer = group.members
                                    .filter { multiPayerChecked[it.id] == true }
                                    .maxByOrNull { multiPayerAmounts[it.id]?.toLongOrNull() ?: 0L }
                                if (topPayer != null) {
                                    paidById = topPayer.id
                                }
                            }
                        }
                        showMultiPayerSheetInDialog = false
                        showPaidByDialog = false
                    },
                    enabled = isMultiPayerValid,
                    modifier = Modifier.fillMaxWidth(),
                    height = 50.dp,
                    testTag = "apply_multiple_payers_button"
                )
            }
        }
    }

    // Real Material 3 Calendar DatePickerDialog
    if (showDatePickerDialog) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedMillis = datePickerState.selectedDateMillis ?: System.currentTimeMillis()
                        val todayCal = java.util.Calendar.getInstance()
                        val selCal = java.util.Calendar.getInstance().apply { timeInMillis = selectedMillis }
                        val isSameDay = todayCal.get(java.util.Calendar.YEAR) == selCal.get(java.util.Calendar.YEAR) &&
                            todayCal.get(java.util.Calendar.DAY_OF_YEAR) == selCal.get(java.util.Calendar.DAY_OF_YEAR)
                        selectedDateLabel = if (isSameDay) {
                            "Today"
                        } else {
                            java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.ENGLISH)
                                .format(java.util.Date(selectedMillis))
                        }
                        showDatePickerDialog = false
                    },
                    modifier = Modifier.testTag("confirm_date_picker_button")
                ) {
                    Text(strings.tr("Confirm", "Confirm", "चुनें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerDialog = false }) {
                    Text(strings.tr("Cancel", "Cancel", "रद्द करें"))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

/**
 * Screens 9 & 10: Split Options (`split_options_2_500_3e60abf5.html`)
 */
@Composable
fun SplitOptionsScreen(
    group: HisaabGroup,
    totalAmount: Long,
    initialSplitType: String,
    initialSplits: List<ExpenseSplit>,
    onBack: () -> Unit,
    onApplySplit: (splitMode: String, splits: List<ExpenseSplit>) -> Unit,
    totalExpenseAmount: Double = totalAmount.toDouble()
) {
    val modes = listOf("Equally", "Exact", "%", "Shares")
    var selectedMode by remember { mutableStateOf(if (modes.contains(initialSplitType)) initialSplitType else "Exact") }

    fun formatInputNumber(v: Double): String {
        val cents = kotlin.math.round(v * 100.0).toLong()
        return if (cents % 100L == 0L) (cents / 100L).toString() else String.format(java.util.Locale.US, "%.2f", cents / 100.0)
    }

    val equalChecked = remember(totalExpenseAmount, group.members) {
        mutableStateMapOf<String, Boolean>().apply {
            val hasAnyActive = initialSplits.any { it.amountDouble > 0.0 || it.amount > 0 }
            group.members.forEach { m ->
                put(m.id, if (hasAnyActive) initialSplits.any { it.memberId == m.id && (it.amountDouble > 0.0 || it.amount > 0) } else true)
            }
        }
    }

    val exactAmounts = remember(totalExpenseAmount, group.members) {
        mutableStateMapOf<String, String>().apply {
            val count = group.members.size.coerceAtLeast(1)
            val initialSumDouble = initialSplits.sumOf { it.amountDouble }
            val initialMatchesTotal = kotlin.math.abs(initialSumDouble - totalExpenseAmount) < 0.01 && initialSplits.isNotEmpty()
            val rawDefaults = group.members.map { m ->
                if (initialMatchesTotal) {
                    initialSplits.find { it.memberId == m.id }?.amountDouble ?: 0.0
                } else {
                    totalExpenseAmount / count.toDouble()
                }
            }
            val clampedDefaults = DebtSimplifier.enforceMinOneRupeeShares(rawDefaults, totalExpenseAmount)
            group.members.forEachIndexed { idx, m ->
                val valueDbl = clampedDefaults.getOrElse(idx) { 0.0 }
                put(m.id, formatInputNumber(valueDbl))
            }
        }
    }

    var lastEditedPctMemberId by remember(totalExpenseAmount, group.members) { mutableStateOf<String?>(null) }

    val percentages = remember(totalExpenseAmount, group.members) {
        mutableStateMapOf<String, String>().apply {
            val count = group.members.size.coerceAtLeast(1)
            val basePct = 100 / count
            val remPct = 100 % count
            val hasInitialPcts = initialSplitType == "%" &&
                initialSplits.sumOf { it.percentage.roundToInt() } == 100
            group.members.forEachIndexed { idx, m ->
                val pct = if (hasInitialPcts) {
                    initialSplits.find { it.memberId == m.id }?.percentage?.roundToInt() ?: 0
                } else {
                    basePct + if (idx < remPct) 1 else 0
                }
                put(m.id, pct.toString())
            }
        }
    }

    val floorExpenseShares = kotlin.math.floor(totalExpenseAmount).toInt().coerceAtLeast(1)

    val memberShares = remember(totalExpenseAmount, group.members) {
        mutableStateMapOf<String, Int>().apply {
            val initialMaxCap = maxOf(group.members.size.coerceAtLeast(1), floorExpenseShares)
            var runningShares = 0
            group.members.forEachIndexed { idx, m ->
                val rawExisting = if (initialSplitType == "Shares") {
                    initialSplits.find { it.memberId == m.id }?.shares ?: 1
                } else 1
                val remainingBudget = (initialMaxCap - runningShares - (group.members.size - 1 - idx).coerceAtLeast(0)).coerceAtLeast(1)
                val bounded = rawExisting.coerceIn(0, remainingBudget)
                runningShares += bounded
                put(m.id, bounded)
            }
        }
    }

    fun autoBalanceRemainingPercentages() {
        val anchorId = lastEditedPctMemberId?.takeIf { id -> group.members.any { it.id == id } }
        val anchorPct = anchorId?.let { percentages[it]?.toIntOrNull() }
        val others = if (anchorId != null && anchorPct != null && anchorPct in 0..100) {
            group.members.filter { it.id != anchorId }
        } else {
            emptyList()
        }
        if (others.isNotEmpty() && anchorPct != null) {
            val remaining = (100 - anchorPct).coerceIn(0, 100)
            val base = remaining / others.size
            val rem = remaining % others.size
            others.forEachIndexed { i, m ->
                percentages[m.id] = (base + if (i < rem) 1 else 0).toString()
            }
        } else {
            val cnt = group.members.size.coerceAtLeast(1)
            val base = 100 / cnt
            val rem = 100 % cnt
            group.members.forEachIndexed { i, m ->
                percentages[m.id] = (base + if (i < rem) 1 else 0).toString()
            }
        }
    }

    val liveEqualSharesMap: Map<String, Double> = remember(
        totalExpenseAmount,
        group.members,
        equalChecked.toMap()
    ) {
        val activeCount = group.members.count { equalChecked[it.id] == true }
        if (activeCount <= 0) {
            group.members.associate { it.id to 0.0 }
        } else {
            val raw = group.members.map { m ->
                if (equalChecked[m.id] == true) totalExpenseAmount / activeCount.toDouble() else 0.0
            }
            val clamped = DebtSimplifier.enforceMinOneRupeeShares(raw, totalExpenseAmount)
            group.members.mapIndexed { idx, m -> m.id to clamped.getOrElse(idx) { 0.0 } }.toMap()
        }
    }

    val livePctSharesMap: Map<String, Double> = remember(
        totalExpenseAmount,
        group.members,
        percentages.toMap()
    ) {
        val pctSum = group.members.sumOf { percentages[it.id]?.toIntOrNull() ?: 0 }
        val raw = group.members.map { m ->
            val pct = percentages[m.id]?.toIntOrNull() ?: 0
            (totalExpenseAmount * pct) / 100.0
        }
        val effectiveTarget = if (pctSum == 100) totalExpenseAmount else raw.sum()
        val clamped = DebtSimplifier.enforceMinOneRupeeShares(raw, effectiveTarget)
        group.members.mapIndexed { idx, m -> m.id to clamped.getOrElse(idx) { 0.0 } }.toMap()
    }

    val activeSharesMembersCount = group.members.count { (memberShares[it.id] ?: 0) > 0 }.coerceAtLeast(1)
    val maxAllowedShares = maxOf(activeSharesMembersCount, floorExpenseShares)
    val totalSharesCount = group.members.sumOf { memberShares[it.id] ?: 0 }
    val isMaxSharesReached = totalSharesCount >= maxAllowedShares || totalSharesCount >= floorExpenseShares

    val liveSharesAmountMap: Map<String, Double> = remember(
        totalExpenseAmount,
        group.members,
        memberShares.toMap()
    ) {
        val totS = group.members.sumOf { memberShares[it.id] ?: 0 }
        if (totS <= 0) {
            group.members.associate { it.id to 0.0 }
        } else {
            val raw = group.members.map { m ->
                val s = memberShares[m.id] ?: 0
                (totalExpenseAmount * s) / totS.toDouble()
            }
            val clamped = DebtSimplifier.enforceMinOneRupeeShares(raw, totalExpenseAmount)
            group.members.mapIndexed { idx, m -> m.id to clamped.getOrElse(idx) { 0.0 } }.toMap()
        }
    }

    val strings = LocalHisaabStrings.current
    val currentPctSum: Int
    val isValid: Boolean
    val validationBannerText: String

    when (selectedMode) {
        "Equally" -> {
            val count = equalChecked.values.count { it }
            currentPctSum = 100
            isValid = count > 0
            val perHeadDouble = if (count > 0) totalExpenseAmount / count.toDouble() else 0.0
            validationBannerText = if (isValid) {
                strings.tr(
                    en = "Equally split: ${DebtSimplifier.formatRupeesDecimal(perHeadDouble)} per person ($count members)",
                    hinglish = "Barabar split: ${DebtSimplifier.formatRupeesDecimal(perHeadDouble)} per person ($count members)",
                    hi = "बराबर बंटवारा: ${DebtSimplifier.formatRupeesDecimal(perHeadDouble)} प्रति व्यक्ति ($count सदस्य)"
                )
            } else {
                strings.tr(
                    en = "Select at least 1 member",
                    hinglish = "Kam se kam 1 member select karein",
                    hi = "कम से कम 1 सदस्य चुनें"
                )
            }
        }
        "Exact" -> {
            val rawExactDoubles = group.members.map { exactAmounts[it.id]?.toDoubleOrNull() ?: 0.0 }
            val currentAllocatedDouble = rawExactDoubles.sum()
            currentPctSum = 100
            val diffDouble = totalExpenseAmount - currentAllocatedDouble
            val activeExactCount = rawExactDoubles.count { it > 0.0 }
            val hasSubRupeeViolation = totalExpenseAmount >= activeExactCount && rawExactDoubles.any { it > 0.0 && it < 1.0 }
            isValid = kotlin.math.abs(diffDouble) < 0.005 && !hasSubRupeeViolation
            validationBannerText = when {
                diffDouble > 0.005 -> strings.tr(
                    en = "${DebtSimplifier.formatRupeesDecimal(diffDouble)} remaining — Total ${DebtSimplifier.formatRupeesDecimal(currentAllocatedDouble)} / ${DebtSimplifier.formatRupeesDecimal(totalExpenseAmount)}",
                    hinglish = "${DebtSimplifier.formatRupeesDecimal(diffDouble)} baaki hai — Total ${DebtSimplifier.formatRupeesDecimal(currentAllocatedDouble)} / ${DebtSimplifier.formatRupeesDecimal(totalExpenseAmount)}",
                    hi = "${DebtSimplifier.formatRupeesDecimal(diffDouble)} बाकी है — कुल ${DebtSimplifier.formatRupeesDecimal(currentAllocatedDouble)} / ${DebtSimplifier.formatRupeesDecimal(totalExpenseAmount)}"
                )
                diffDouble < -0.005 -> strings.tr(
                    en = "${DebtSimplifier.formatRupeesDecimal(-diffDouble)} exceeded — Total ${DebtSimplifier.formatRupeesDecimal(currentAllocatedDouble)} / ${DebtSimplifier.formatRupeesDecimal(totalExpenseAmount)}",
                    hinglish = "${DebtSimplifier.formatRupeesDecimal(-diffDouble)} zyada ho gaya — Total ${DebtSimplifier.formatRupeesDecimal(currentAllocatedDouble)} / ${DebtSimplifier.formatRupeesDecimal(totalExpenseAmount)}",
                    hi = "${DebtSimplifier.formatRupeesDecimal(-diffDouble)} अधिक हो गया — कुल ${DebtSimplifier.formatRupeesDecimal(currentAllocatedDouble)} / ${DebtSimplifier.formatRupeesDecimal(totalExpenseAmount)}"
                )
                hasSubRupeeViolation -> strings.tr(
                    en = "Min ₹1.00 required per active member (tap Auto-Fix ₹0)",
                    hinglish = "Har active member ka hissa kam se kam ₹1.00 hona chahiye",
                    hi = "प्रत्येक सक्रिय सदस्य का हिस्सा कम से कम ₹1.00 होना चाहिए"
                )
                else -> strings.tr(
                    en = "Exact match! Total ${DebtSimplifier.formatRupeesDecimal(totalExpenseAmount)} / ${DebtSimplifier.formatRupeesDecimal(totalExpenseAmount)}",
                    hinglish = "Exact match! Total ${DebtSimplifier.formatRupeesDecimal(totalExpenseAmount)} / ${DebtSimplifier.formatRupeesDecimal(totalExpenseAmount)}",
                    hi = "सही मिलान! कुल ${DebtSimplifier.formatRupeesDecimal(totalExpenseAmount)} / ${DebtSimplifier.formatRupeesDecimal(totalExpenseAmount)}"
                )
            }
        }
        "%" -> {
            currentPctSum = group.members.sumOf { percentages[it.id]?.toIntOrNull() ?: 0 }
            val diffPct = 100 - currentPctSum
            isValid = diffPct == 0
            validationBannerText = when {
                diffPct > 0 -> strings.tr(
                    en = "${diffPct}% remaining — Total ${currentPctSum}% / 100%",
                    hinglish = "${diffPct}% baaki hai — Total ${currentPctSum}% / 100%",
                    hi = "${diffPct}% बाकी है — कुल ${currentPctSum}% / 100%"
                )
                diffPct < 0 -> strings.tr(
                    en = "${-diffPct}% exceeded — Total ${currentPctSum}% / 100%",
                    hinglish = "${-diffPct}% zyada ho gaya — Total ${currentPctSum}% / 100%",
                    hi = "${-diffPct}% अधिक हो गया — कुल ${currentPctSum}% / 100%"
                )
                else -> strings.tr(
                    en = "100% allocated (${DebtSimplifier.formatRupeesDecimal(totalExpenseAmount)})",
                    hinglish = "100% allocated (${DebtSimplifier.formatRupeesDecimal(totalExpenseAmount)})",
                    hi = "100% आवंटित (${DebtSimplifier.formatRupeesDecimal(totalExpenseAmount)})"
                )
            }
        }
        else -> { // Shares
            currentPctSum = 100
            isValid = totalSharesCount in 1..maxAllowedShares
            val perShareDouble = if (totalSharesCount > 0) totalExpenseAmount / totalSharesCount.toDouble() else 0.0
            validationBannerText = if (totalSharesCount > 0) {
                strings.tr(
                    en = "$totalSharesCount total shares • ${DebtSimplifier.formatRupeesDecimal(perShareDouble)} per share",
                    hinglish = "$totalSharesCount total shares • ${DebtSimplifier.formatRupeesDecimal(perShareDouble)} per share",
                    hi = "$totalSharesCount कुल हिस्से • ${DebtSimplifier.formatRupeesDecimal(perShareDouble)} प्रति हिस्सा"
                )
            } else {
                strings.tr(
                    en = "Total shares must be at least 1",
                    hinglish = "Kam se kam 1 share hona chahiye",
                    hi = "कम से कम 1 हिस्सा होना चाहिए"
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HisaabColors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HisaabTopBar(
            title = "${strings.tr("Split Options", "Split Options", "बंटवारे के विकल्प")} · ${DebtSimplifier.formatRupeesDecimal(totalExpenseAmount)}",
            onBackClick = onBack,
            trailingContent = {
                if (selectedMode == "Exact" && !isValid) {
                    TextButton(
                        onClick = {
                            val rawCurrent = group.members.map { exactAmounts[it.id]?.toDoubleOrNull() ?: 0.0 }
                            val fallbackEqual = if (rawCurrent.all { it <= 0.0 }) {
                                val cnt = group.members.size.coerceAtLeast(1)
                                List(group.members.size) { totalExpenseAmount / cnt.toDouble() }
                            } else {
                                rawCurrent
                            }
                            val clamped = DebtSimplifier.enforceMinOneRupeeShares(fallbackEqual, totalExpenseAmount)
                            group.members.forEachIndexed { i, m ->
                                exactAmounts[m.id] = formatInputNumber(clamped.getOrElse(i) { 0.0 })
                            }
                        }
                    ) {
                        Text(
                            text = "Auto-Fix ₹0",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.receivable
                        )
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 4-Mode Selector Tabs (Equally | Exact | % | Shares) inside Recessed Well
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(HisaabColors.surfaceRecessed)
                    .border(1.dp, HisaabColors.outline, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                modes.forEach { mode ->
                    val isSelected = selectedMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (isSelected) HisaabColors.primary else Color.Transparent
                            )
                            .clickable { selectedMode = mode }
                            .testTag("split_mode_tab_$mode"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (mode == "Exact") "Exact ₹" else mode,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = if (isSelected) HisaabColors.onPrimary else HisaabColors.surfaceMuted
                        )
                    }
                }
            }

            // Live Validation / Match Banner (`split_options_2_500_3e60abf5.html`)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isValid) HisaabColors.receivableContainer else HisaabColors.payableContainer)
                    .border(
                        width = 1.dp,
                        color = if (isValid) HisaabColors.receivable.copy(alpha = 0.35f) else HisaabColors.payable.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(14.dp)
                    .testTag("split_validation_banner")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isValid) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = "Validation status",
                                tint = if (isValid) HisaabColors.receivable else HisaabColors.payable
                            )
                            Text(
                                text = validationBannerText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = RedditMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isValid) HisaabColors.receivable else HisaabColors.payable
                            )
                        }

                        if (selectedMode == "%" && !isValid && group.members.size >= 3) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(HisaabColors.primary)
                                    .clickable { autoBalanceRemainingPercentages() }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("auto_balance_percentage_chip")
                            ) {
                                Text(
                                    text = "Auto-Balance %",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = HisaabColors.onPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (selectedMode == "Shares" && isMaxSharesReached) {
                        Text(
                            text = "Max $maxAllowedShares shares reached (min ₹1 per share)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = RedditMonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = HisaabColors.surfaceMuted,
                            modifier = Modifier.testTag("max_shares_reached_hint")
                        )
                    }
                }
            }

            // Per-Member Split Input List
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(group.members, key = { it.id }) { member ->
                    val exactValDouble = exactAmounts[member.id]?.toDoubleOrNull() ?: 0.0
                    val exactSharePct = if (totalExpenseAmount > 0.0) {
                        String.format(java.util.Locale.US, "%.1f%%", (exactValDouble * 100.0) / totalExpenseAmount)
                    } else "0%"

                    HisaabCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                MemberAvatar(
                                    initials = member.avatarInitials,
                                    isPlaceholder = member.isPlaceholder
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = member.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = HisaabColors.onSurface
                                    )
                                    Text(
                                        text = if (member.isPlaceholder) {
                                            "Not on app yet · Placeholder"
                                        } else if (selectedMode == "Exact") {
                                            "$exactSharePct of bill"
                                        } else {
                                            "Min ₹1.00 enforced"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (member.isPlaceholder) HisaabColors.primary else HisaabColors.surfaceMuted
                                    )
                                }
                            }

                            when (selectedMode) {
                                "Equally" -> {
                                    val checked = equalChecked[member.id] == true
                                    val shareDouble = liveEqualSharesMap[member.id] ?: 0.0
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = DebtSimplifier.formatRupeesDecimal(shareDouble),
                                            style = HisaabMonoTextStyles.CardAmount,
                                            color = HisaabColors.onSurface
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { equalChecked[member.id] = it },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = HisaabColors.primary,
                                                checkmarkColor = HisaabColors.onPrimary
                                            )
                                        )
                                    }
                                }
                                "Exact" -> {
                                    OutlinedTextField(
                                        value = exactAmounts[member.id] ?: "0",
                                        onValueChange = { v ->
                                            val filtered = v.filter { it.isDigit() || it == '.' }
                                            if (filtered.count { it == '.' } <= 1) {
                                                val parts = filtered.split(".")
                                                val cleaned = if (parts.size == 2) {
                                                    "${parts[0].take(7)}.${parts[1].take(2)}"
                                                } else {
                                                    filtered.take(7)
                                                }
                                                exactAmounts[member.id] = cleaned
                                            }
                                        },
                                        modifier = Modifier
                                            .width(136.dp)
                                            .testTag("exact_input_${member.id}"),
                                        prefix = {
                                            Text(
                                                text = "₹",
                                                fontFamily = RedditMonoFontFamily,
                                                color = HisaabColors.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        textStyle = HisaabMonoTextStyles.BodyAmount.copy(textAlign = TextAlign.End),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = HisaabColors.surfaceRecessed,
                                            unfocusedContainerColor = HisaabColors.surfaceRecessed,
                                            focusedBorderColor = HisaabColors.primary,
                                            unfocusedBorderColor = HisaabColors.outline
                                        )
                                    )
                                }
                                "%" -> {
                                    val calcRupeesDouble = livePctSharesMap[member.id] ?: 0.0
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = DebtSimplifier.formatRupeesDecimal(calcRupeesDouble),
                                            style = HisaabMonoTextStyles.SmallAmount,
                                            color = HisaabColors.surfaceMuted
                                        )
                                        OutlinedTextField(
                                            value = percentages[member.id] ?: "0",
                                            onValueChange = { v ->
                                                val digitsOnly = v.filter { it.isDigit() }.take(3)
                                                val parsedPct = digitsOnly.toIntOrNull()?.coerceIn(0, 100)
                                                val normalizedText = if (digitsOnly.isEmpty()) "" else parsedPct.toString()
                                                percentages[member.id] = normalizedText
                                                lastEditedPctMemberId = member.id
                                                if (group.members.size == 2) {
                                                    val p = parsedPct ?: 0
                                                    val otherMember = group.members.firstOrNull { it.id != member.id }
                                                    if (otherMember != null) {
                                                        percentages[otherMember.id] = (100 - p).coerceIn(0, 100).toString()
                                                    }
                                                }
                                            },
                                            modifier = Modifier
                                                .width(96.dp)
                                                .testTag("pct_input_${member.id}"),
                                            suffix = {
                                                Text(
                                                    text = "%",
                                                    fontFamily = RedditMonoFontFamily,
                                                    color = HisaabColors.primary
                                                )
                                            },
                                            textStyle = HisaabMonoTextStyles.BodyAmount,
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = HisaabColors.surfaceRecessed,
                                                unfocusedContainerColor = HisaabColors.surfaceRecessed,
                                                focusedBorderColor = HisaabColors.primary,
                                                unfocusedBorderColor = HisaabColors.outline
                                            )
                                        )
                                    }
                                }
                                "Shares" -> {
                                    val s = memberShares[member.id] ?: 1
                                    val shareAmtDouble = liveSharesAmountMap[member.id] ?: 0.0
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = DebtSimplifier.formatRupeesDecimal(shareAmtDouble),
                                            style = HisaabMonoTextStyles.SmallAmount,
                                            color = HisaabColors.surfaceMuted
                                        )
                                        IconButton(
                                            onClick = { memberShares[member.id] = (s - 1).coerceAtLeast(0) },
                                            enabled = s > 0,
                                            modifier = Modifier.testTag("decrease_share_${member.id}")
                                        ) {
                                            Icon(
                                                Icons.Default.RemoveCircleOutline,
                                                contentDescription = "Decrease share",
                                                tint = if (s > 0) HisaabColors.primary else HisaabColors.surfaceMuted
                                            )
                                        }
                                        Text(
                                            text = "${s}x",
                                            style = HisaabMonoTextStyles.CardAmount,
                                            color = HisaabColors.onSurface
                                        )
                                        IconButton(
                                            onClick = {
                                                val currentTotal = group.members.sumOf { memberShares[it.id] ?: 0 }
                                                val currentActive = group.members.count { (memberShares[it.id] ?: 0) > 0 }.coerceAtLeast(1)
                                                val cap = maxOf(currentActive, floorExpenseShares)
                                                if (currentTotal < cap && currentTotal < floorExpenseShares) {
                                                    memberShares[member.id] = s + 1
                                                }
                                            },
                                            enabled = !isMaxSharesReached,
                                            modifier = Modifier.testTag("increase_share_${member.id}")
                                        ) {
                                            Icon(
                                                Icons.Default.AddCircleOutline,
                                                contentDescription = "Increase share",
                                                tint = if (!isMaxSharesReached) HisaabColors.primary else HisaabColors.surfaceMuted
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

        // Sticky Bottom Done · Apply Split Brushed-Gold CTA
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(HisaabColors.background.copy(alpha = 0.96f))
        ) {
            HorizontalDivider(thickness = 1.dp, color = HisaabColors.outline)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                BrushedGoldButton(
                    text = if (isValid) "Done · Apply $selectedMode Split"
                    else "Fix split total to enable Done",
                    onClick = {
                        val computedSplits = when (selectedMode) {
                            "Equally" -> {
                                val active = group.members.filter { equalChecked[it.id] == true }
                                val cnt = active.size.coerceAtLeast(1)
                                val rawEqual = List(active.size) { totalExpenseAmount / cnt.toDouble() }
                                val clampedEqual = DebtSimplifier.enforceMinOneRupeeShares(rawEqual, totalExpenseAmount)
                                var runningLong = 0L
                                active.mapIndexed { i, m ->
                                    val dbl = clampedEqual.getOrElse(i) { 0.0 }
                                    val amtLong = if (i == active.lastIndex) {
                                        (totalAmount - runningLong).coerceAtLeast(0L)
                                    } else {
                                        val piece = dbl.roundToLong()
                                        runningLong += piece
                                        piece
                                    }
                                    ExpenseSplit(
                                        memberId = m.id,
                                        memberName = m.name,
                                        amount = amtLong,
                                        percentage = if (totalExpenseAmount > 0.0) (dbl * 100.0 / totalExpenseAmount) else (100.0 / cnt),
                                        shares = 1,
                                        amountDouble = dbl
                                    )
                                }
                            }
                            "Exact" -> {
                                val rawExact = group.members.map { exactAmounts[it.id]?.toDoubleOrNull() ?: 0.0 }
                                val clampedExact = DebtSimplifier.enforceMinOneRupeeShares(rawExact, totalExpenseAmount)
                                var runningLong = 0L
                                group.members.mapIndexed { i, m ->
                                    val dbl = clampedExact.getOrElse(i) { 0.0 }
                                    val amtLong = if (i == group.members.lastIndex) {
                                        (totalAmount - runningLong).coerceAtLeast(0L)
                                    } else {
                                        val piece = dbl.roundToLong()
                                        runningLong += piece
                                        piece
                                    }
                                    ExpenseSplit(
                                        memberId = m.id,
                                        memberName = m.name,
                                        amount = amtLong,
                                        percentage = if (totalExpenseAmount > 0.0) (dbl * 100.0 / totalExpenseAmount) else 0.0,
                                        shares = 1,
                                        amountDouble = dbl
                                    )
                                }
                            }
                            "%" -> {
                                val rawPct = group.members.map { m ->
                                    val pct = percentages[m.id]?.toIntOrNull() ?: 0
                                    (totalExpenseAmount * pct) / 100.0
                                }
                                val clampedPct = DebtSimplifier.enforceMinOneRupeeShares(rawPct, totalExpenseAmount)
                                var runningLong = 0L
                                group.members.mapIndexed { i, m ->
                                    val pct = percentages[m.id]?.toIntOrNull() ?: 0
                                    val dbl = clampedPct.getOrElse(i) { 0.0 }
                                    val amtLong = if (i == group.members.lastIndex) {
                                        (totalAmount - runningLong).coerceAtLeast(0L)
                                    } else {
                                        val piece = dbl.roundToLong()
                                        runningLong += piece
                                        piece
                                    }
                                    ExpenseSplit(
                                        memberId = m.id,
                                        memberName = m.name,
                                        amount = amtLong,
                                        percentage = pct.toDouble(),
                                        shares = 1,
                                        amountDouble = dbl
                                    )
                                }
                            }
                            else -> {
                                val totalS = group.members.sumOf { memberShares[it.id] ?: 0 }.coerceAtLeast(1)
                                val rawShares = group.members.map { m ->
                                    val sh = memberShares[m.id] ?: 0
                                    (totalExpenseAmount * sh) / totalS.toDouble()
                                }
                                val clampedShares = DebtSimplifier.enforceMinOneRupeeShares(rawShares, totalExpenseAmount)
                                var runningLong = 0L
                                group.members.mapIndexed { i, m ->
                                    val sh = memberShares[m.id] ?: 0
                                    val dbl = clampedShares.getOrElse(i) { 0.0 }
                                    val amtLong = if (i == group.members.lastIndex) {
                                        (totalAmount - runningLong).coerceAtLeast(0L)
                                    } else {
                                        val piece = dbl.roundToLong()
                                        runningLong += piece
                                        piece
                                    }
                                    ExpenseSplit(
                                        memberId = m.id,
                                        memberName = m.name,
                                        amount = amtLong,
                                        percentage = if (totalExpenseAmount > 0.0) (dbl * 100.0 / totalExpenseAmount) else ((sh * 100.0) / totalS),
                                        shares = sh,
                                        amountDouble = dbl
                                    )
                                }
                            }
                        }
                        onApplySplit(selectedMode, computedSplits)
                    },
                    enabled = isValid,
                    modifier = Modifier.fillMaxWidth(),
                    height = 52.dp,
                    testTag = "apply_split_options_button"
                )
            }
        }
    }
}

/**
 * Screen 11: Expense Detail (`expense_detail_food_expense_5fcb7e59.html`)
 */
@Composable
fun ExpenseDetailScreen(
    expense: HisaabExpense,
    groupName: String,
    currentUserId: String,
    groupMembers: List<GroupMember> = emptyList(),
    isGroupAdmin: Boolean = false,
    isSettled: Boolean = false,
    remainingOwedAmount: Long = -1L,
    isPartiallySettled: Boolean = false,
    onBack: () -> Unit,
    onEditExpense: () -> Unit,
    onDeleteExpense: () -> Unit,
    onAddComment: (String) -> Unit,
    onSettleExpense: (fromMemberId: String?, toMemberId: String?, owedAmount: Long) -> Unit = { _, _, _ -> }
) {
    val strings = LocalHisaabStrings.current
    var commentText by remember { mutableStateOf("") }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val canEditOrDelete = expense.ownerId == currentUserId ||
        expense.paidById == currentUserId ||
        expense.paidAmountFor(currentUserId) > 0L ||
        isGroupAdmin
    val isSoloPersonal = expense.isSoloPersonalExpense

    val obligations = remember(expense) { expense.computeExpensePairwiseObligations() }
    val myDebtorObligations = obligations.filter { it.first == currentUserId && it.third > 0L }
    val myCreditorObligations = obligations.filter { it.second == currentUserId && it.third > 0L }

    val rawOwedAmountForThisExpense = when {
        myDebtorObligations.isNotEmpty() -> myDebtorObligations.sumOf { it.third }
        myCreditorObligations.isNotEmpty() -> myCreditorObligations.sumOf { it.third }
        else -> obligations.sumOf { it.third }
    }
    val effectiveOwedAmount = if (remainingOwedAmount > 0L) {
        remainingOwedAmount
    } else if (!isSettled) {
        rawOwedAmountForThisExpense
    } else {
        0L
    }

    val settleFromId = currentUserId
    val settleToId = when {
        myDebtorObligations.isNotEmpty() -> myDebtorObligations.maxByOrNull { it.third }?.second ?: expense.paidById
        myCreditorObligations.isNotEmpty() -> myCreditorObligations.maxByOrNull { it.third }?.first ?: ""
        else -> obligations.firstOrNull()?.second ?: expense.paidById
    }

    val auditTimelineEntries = remember(expense.editHistory, expense.dateLabel, expense.paidByName, expense.amount) {
        if (expense.editHistory.isNotEmpty()) {
            expense.editHistory
        } else {
            listOf("${expense.dateLabel} • Created by ${expense.paidByName} (${DebtSimplifier.formatRupees(expense.amount)})")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HisaabColors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HisaabTopBar(
            title = "${strings.tr("Expense Detail", "Expense Detail", "खर्च का विवरण")} · $groupName",
            onBackClick = onBack,
            trailingContent = {
                if (canEditOrDelete) {
                    TitaniumIconButton(
                        icon = Icons.Default.Edit,
                        contentDescription = "Edit Expense",
                        onClick = onEditExpense,
                        iconTint = HisaabColors.primary,
                        testTag = "edit_expense_button"
                    )
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(HisaabColors.payableContainer)
                            .border(1.dp, HisaabColors.payable.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            .clickable { showDeleteConfirmDialog = true }
                            .testTag("delete_expense_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete Expense",
                            tint = HisaabColors.payable,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Hero Expense Card (`expense_detail_food_expense_5fcb7e59.html`)
            HisaabCard(
                modifier = Modifier.fillMaxWidth(),
                showGoldCornerChamfers = true
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(HisaabColors.primaryContainer)
                                .border(1.dp, HisaabColors.primary.copy(alpha = 0.3f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = categoryIconForName(expense.category),
                                contentDescription = expense.category,
                                tint = HisaabColors.onPrimaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${expense.category} · ${expense.splitType} ${strings.tr("split", "split", "बंटवारा")}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = HisaabColors.onPrimaryContainer
                            )
                        }
                        Text(
                            text = expense.dateLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = RedditMonoFontFamily),
                            color = HisaabColors.surfaceMuted
                        )
                    }

                    Text(
                        text = expense.title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = RedHatDisplayFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = HisaabColors.onSurface
                    )

                    RupeeText(
                        amount = expense.amount,
                        style = HisaabMonoTextStyles.HeroDisplay,
                        color = HisaabColors.onSurface
                    )

                    Text(
                        text = "${strings.tr("Paid by", "Paid by", "भुगतान किया:")} ${if (!expense.isMultiPayer && expense.paidById == currentUserId) "${strings.tr("You", "Aap", "आप")} (${expense.paidByName})" else expense.paidByName}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = HisaabColors.surfaceMuted
                    )

                    when {
                        isSoloPersonal -> {
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(HisaabColors.surfaceRecessed)
                                    .border(1.dp, HisaabColors.outline, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("solo_personal_expense_banner"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.tr(
                                        en = "Personal Expense · No Split",
                                        hinglish = "Personal Expense · No Split",
                                        hi = "व्यक्तिगत खर्च · कोई बंटवारा नहीं"
                                    ),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = HisaabColors.surfaceMuted
                                )
                            }
                        }

                        isSettled -> {
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(HisaabColors.receivableContainer)
                                    .border(1.dp, HisaabColors.receivable.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("expense_settled_banner"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.tr("✓ Settled", "✓ Settled", "✓ हिसाब पूरा हो चुका है"),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = HisaabColors.receivable
                                )
                            }
                        }

                        effectiveOwedAmount > 0L && settleToId.isNotBlank() -> {
                            val buttonLabel = if (isPartiallySettled) {
                                strings.tr(
                                    en = "Settle Remaining (${DebtSimplifier.formatRupees(effectiveOwedAmount)})",
                                    hinglish = "Settle Remaining (${DebtSimplifier.formatRupees(effectiveOwedAmount)})",
                                    hi = "बाकी चुकाएं (${DebtSimplifier.formatRupees(effectiveOwedAmount)})"
                                )
                            } else {
                                strings.tr(
                                    en = "Settle Expense (${DebtSimplifier.formatRupees(effectiveOwedAmount)})",
                                    hinglish = "Settle Expense (${DebtSimplifier.formatRupees(effectiveOwedAmount)})",
                                    hi = "खर्च चुकाएं (${DebtSimplifier.formatRupees(effectiveOwedAmount)})"
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    onSettleExpense(settleFromId, settleToId, effectiveOwedAmount)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("settle_this_expense_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HisaabColors.receivable,
                                    contentColor = HisaabColors.onReceivable
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = buttonLabel,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = buttonLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 2. Split Breakdown Card (`expense_detail_food_expense_5fcb7e59.html`)
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "${strings.splitBreakdownLabel.uppercase()} (${expense.splits.size} ${strings.tr("MEMBERS", "MEMBERS", "सदस्य")})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = HisaabColors.surfaceMuted
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = HisaabColors.outline)

                    expense.splits.forEachIndexed { idx, split ->
                        val paidByThisMember = expense.paidAmountFor(split.memberId)
                        val isPayer = paidByThisMember > 0L
                        val resolvedMember = groupMembers.find { it.id == split.memberId }
                        val resolvedName = resolvedMember?.name ?: split.memberName
                        val firstName = resolvedName.trim().substringBefore(" ").ifBlank { resolvedName }
                        val sharePrefix = if (split.memberId == currentUserId) {
                            strings.tr("Your share", "Aapka Hissa", "आपका हिस्सा")
                        } else {
                            strings.tr("${firstName}'s share", "Unka Hissa", "उनका हिस्सा")
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MemberAvatar(
                                    initials = resolvedMember?.avatarInitials ?: DebtSimplifier.initialsFor(resolvedName),
                                    size = 36.dp,
                                    isPlaceholder = resolvedMember?.isPlaceholder ?: false,
                                    accentIndex = idx
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    // Line 1: Member Name
                                    Text(
                                        text = if (split.memberId == currentUserId) "${strings.tr("You", "Aap", "आप")} ($resolvedName)" else resolvedName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = HisaabColors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    // Line 2: Paid ₹...
                                    Text(
                                        text = "${strings.tr("Paid", "Paid", "भुगतान")} ${DebtSimplifier.formatRupees(paidByThisMember)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (isPayer) FontWeight.SemiBold else FontWeight.Normal),
                                        color = if (isPayer) HisaabColors.receivable else HisaabColors.surfaceMuted,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    // Line 3: Aapka Hissa / Unka Hissa ₹...
                                    Text(
                                        text = "$sharePrefix: ${DebtSimplifier.formatRupees(split.amount)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = HisaabColors.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            RupeeText(
                                amount = split.amount,
                                modifier = Modifier.wrapContentWidth(),
                                style = HisaabMonoTextStyles.CardAmount,
                                color = HisaabColors.onSurface
                            )
                        }

                        if (idx < expense.splits.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = HisaabColors.outline)
                        }
                    }
                }
            }

            // 3. Edit History / Audit Log Vertical Timeline Card (`expense_detail_food_expense_5fcb7e59.html`)
            HisaabCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_edit_history_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Edit History / Audit Log",
                            tint = HisaabColors.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = strings.tr(
                                en = "EDIT HISTORY · AUDIT LOG",
                                hinglish = "EDIT HISTORY · AUDIT LOG",
                                hi = "संपादन इतिहास · ऑडिट लॉग"
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = HisaabColors.surfaceMuted
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp)
                    ) {
                        auditTimelineEntries.forEachIndexed { idx, entry ->
                            val isLatest = idx == auditTimelineEntries.lastIndex
                            val isEditedEntry = idx > 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isEditedEntry || isLatest) HisaabColors.primary
                                                else HisaabColors.surfaceMuted
                                            )
                                    )
                                    if (!isLatest) {
                                        Box(
                                            modifier = Modifier
                                                .width(2.dp)
                                                .weight(1f)
                                                .background(HisaabColors.outline)
                                        )
                                    }
                                }

                                Text(
                                    text = entry,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = RedditMonoFontFamily,
                                        fontWeight = if (isEditedEntry) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (isEditedEntry) HisaabColors.onSurface
                                    else HisaabColors.surfaceMuted,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(bottom = if (isLatest) 2.dp else 12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Comments Thread Card
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "${strings.tr("COMMENTS & NOTES", "COMMENTS & NOTES", "टिप्पणियां और नोट्स")} (${expense.comments.size})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = HisaabColors.surfaceMuted
                    )

                    if (expense.comments.isEmpty()) {
                        Text(
                            text = strings.tr(
                                en = "No comments yet. Add a receipt note or balance question below.",
                                hinglish = "Koi comment nahi hai. Receipt note ya hisaab query neeche likhein.",
                                hi = "अभी तक कोई टिप्पणी नहीं है। नीचे रसीद नोट या सवाल लिखें।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = HisaabColors.surfaceMuted
                        )
                    } else {
                        expense.comments.forEach { comment ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(HisaabColors.surfaceRecessed)
                                    .border(1.dp, HisaabColors.outline, RoundedCornerShape(10.dp))
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = comment.authorName,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = HisaabColors.primary
                                    )
                                    Text(
                                        text = comment.timestampLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = RedditMonoFontFamily),
                                        color = HisaabColors.surfaceMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = comment.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HisaabColors.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Frosted Bottom Comment Input Bar (`expense_detail_food_expense_5fcb7e59.html`)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(HisaabColors.background.copy(alpha = 0.96f))
        ) {
            HorizontalDivider(thickness = 1.dp, color = HisaabColors.outline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it.take(160) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("expense_comment_input"),
                    placeholder = {
                        Text(
                            strings.tr(
                                en = "Add a note or query...",
                                hinglish = "Comment likhein (e.g., Bill split checked)...",
                                hi = "टिप्पणी लिखें (उदा. बिल जांच लिया गया)..."
                            ),
                            color = HisaabColors.surfaceMuted
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = HisaabColors.surfaceRecessed,
                        unfocusedContainerColor = HisaabColors.surfaceRecessed,
                        focusedBorderColor = HisaabColors.primary,
                        unfocusedBorderColor = HisaabColors.outline
                    )
                )
                IconButton(
                    onClick = {
                        if (commentText.isNotBlank()) {
                            onAddComment(commentText)
                            commentText = ""
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(HisaabColors.primary)
                        .testTag("send_comment_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send Comment",
                        tint = HisaabColors.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            containerColor = HisaabColors.surface,
            title = {
                Text(
                    text = strings.tr("Delete Expense?", "Expense hatayein?", "खर्च हटाएं?"),
                    style = MaterialTheme.typography.titleMedium,
                    color = HisaabColors.onSurface
                )
            },
            text = {
                Text(
                    text = strings.tr(
                        en = "\"${expense.title}\" (${DebtSimplifier.formatRupees(expense.amount)}) will be removed from the group ledger. Undo is available for 5s on the group screen.",
                        hinglish = "\"${expense.title}\" (${DebtSimplifier.formatRupees(expense.amount)}) group ledger se hataya jayega. Group screen par 5s ke liye Undo milega.",
                        hi = "\"${expense.title}\" (${DebtSimplifier.formatRupees(expense.amount)}) ग्रुप खाते से हटा दिया जाएगा। 5 सेकंड तक वापस लाने का विकल्प उपलब्ध रहेगा।"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HisaabColors.surfaceMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteExpense()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HisaabColors.payable,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_delete_expense_button")
                ) {
                    Text(strings.tr("Delete · Undo 5s", "Hatayein · Undo 5s", "हटाएं · 5s वापसी"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(strings.tr("Cancel", "Cancel", "रद्द करें"))
                }
            }
        )
    }
}
