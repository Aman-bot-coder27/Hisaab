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
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Screen 7: Group Detail (Expenses Tab & Balances Tab + Sticky Bottom Action Bar + 5s Undo Banner)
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
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header with Buddy & Group Settings icons
        HisaabTopBar(
            title = group.name,
            subtitle = buildString {
                append("${group.type} • ${group.members.size} ${strings.tr("members", "members", "सदस्य")}")
                if (pendingVerifications.isNotEmpty()) {
                    append(" · ${pendingVerifications.size} ${strings.tr("pending check", "pending check", "लंबित जांच")}")
                }
            },
            onBackClick = onBack,
            trailingContent = {
                IconButton(
                    onClick = onOpenBuddyChat,
                    modifier = Modifier.testTag("group_buddy_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Ask Buddy AI",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                IconButton(
                    onClick = onOpenGroupSettings,
                    modifier = Modifier.testTag("group_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Group Settings",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        )

        // 5-second Undo Banner when an expense was just deleted
        if (pendingUndoExpense != null && undoSecondsRemaining > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HisaabColors.errorContainer)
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
                    color = HisaabColors.error
                )
                TextButton(
                    onClick = onUndoDelete,
                    modifier = Modifier.testTag("undo_delete_expense_button")
                ) {
                    Text(
                        text = strings.tr("UNDO", "UNDO", "वापस लाएं"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = HisaabColors.error
                    )
                }
            }
        }

        // Group Summary Banner + 2 Clean Tabs (Expenses | Balances)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HisaabCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = HisaabColors.surfaceContainerLow
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.youAreOwedLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "+${DebtSimplifier.formatRupees(userBalanceBreakdown.milnaHaiTotal)}",
                                style = HisaabMonoTextStyles.CardAmount.copy(fontWeight = FontWeight.Bold),
                                color = if (userBalanceBreakdown.milnaHaiTotal > 0L) HisaabColors.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = strings.youOweLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "−${DebtSimplifier.formatRupees(userBalanceBreakdown.denaHaiTotal)}",
                                style = HisaabMonoTextStyles.CardAmount.copy(fontWeight = FontWeight.Bold),
                                color = if (userBalanceBreakdown.denaHaiTotal > 0L) HisaabColors.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = strings.tr("TOTAL SPEND", "TOTAL SPEND", "कुल खर्च"),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            RupeeText(
                                amount = totalGroupSpend,
                                signed = false,
                                style = HisaabMonoTextStyles.CardAmount,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))

                    // Member Avatars Row + "+ Add" button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            group.members.forEachIndexed { idx, member ->
                                MemberAvatar(
                                    initials = member.avatarInitials,
                                    size = 30.dp,
                                    isPlaceholder = member.isPlaceholder,
                                    accentIndex = idx
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(HisaabColors.surfaceContainerLowest)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenAddMembers)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("group_add_member_chip")
                        ) {
                            Text(
                                text = strings.tr("+ Add member", "+ Member jodein", "+ सदस्य जोड़ें"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 2 Clean Tabs: Expenses | Balances
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(HisaabColors.surfaceContainerLow)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    .padding(4.dp)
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
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else androidx.compose.ui.graphics.Color.Transparent
                            )
                            .clickable { selectedTab = index }
                            .padding(vertical = 10.dp)
                            .testTag("group_tab_$index"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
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
                    onDisputeSettlement = onDisputeSettlement
                )
            }
        }

        // Sticky Bottom Action Bar: Settle up + Add expense
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(HisaabColors.surfaceContainerLowest)
        ) {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { onOpenSettleUp(null, null, null) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("group_settle_up_button"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(
                        imageVector = Icons.Default.CurrencyRupee,
                        contentDescription = strings.tr("Settle Up", "Hisaab Karein", "हिसाब करें"),
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.tr("Settle Up", "Hisaab Karein", "हिसाब करें"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onOpenAddExpense,
                    modifier = Modifier
                        .weight(1.25f)
                        .height(50.dp)
                        .testTag("group_add_expense_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add expense",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.tr("Add expense", "Kharch jodein", "खर्च जोड़ें"),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = strings.tr(
                    en = "Tap 'Add expense' below to split your first bill.",
                    hinglish = "Pehla bill split karne ke liye neeche 'Kharch jodein' dabayein.",
                    hi = "अपना पहला बिल बांटने के लिए नीचे 'खर्च जोड़ें' दबाएं।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(onClick = onOpenAddExpense) {
                Text(strings.tr("+ Add first expense", "+ Pehla kharch jodein", "+ पहला खर्च जोड़ें"))
            }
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
                    onDisputeSettlement = onDisputeSettlement
                )
            }
        }

        groupedByDate.forEach { (dateLabel, dateExpenses) ->
            item(key = "header_$dateLabel") {
                Text(
                    text = dateLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                )
            }
            items(dateExpenses, key = { it.id }) { expense ->
                val myShare = expense.splits.find { it.memberId == currentUserId }?.amount ?: 0L
                val myDelta = if (expense.paidById == currentUserId) {
                    expense.amount - myShare
                } else {
                    -myShare
                }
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
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(HisaabColors.surfaceContainerLow)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIconForName(expense.category),
                                    contentDescription = expense.category,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = expense.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${strings.tr("Paid by", "Paid by", "भुगतान:")} ${if (expense.paidById == currentUserId) strings.tr("You", "Aap", "आप") else expense.paidByName} (${DebtSimplifier.formatRupees(expense.amount)}) • ${expense.splitType}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = strings.tr("Personal · No Split", "Personal · No Split", "व्यक्तिगत खर्च"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                isSettled -> {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(HisaabColors.successContainer)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .testTag("expense_settled_badge_${expense.id}")
                                    ) {
                                        Text(
                                            text = strings.tr("✓ Settled", "✓ Settled", "✓ हिसाब पूरा"),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = HisaabColors.success,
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
                                            myDelta > 0L -> HisaabColors.success
                                            myDelta < 0L -> HisaabColors.error
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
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
                                            myDelta > 0L -> HisaabColors.success
                                            myDelta < 0L -> HisaabColors.error
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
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
 * Screens 8 & 20: Add / Edit Expense Screen (Plus inline trigger for Screens 9 & 10 Split Options)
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
        splits: List<ExpenseSplit>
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

    val parsedAmountDouble = amountInput.trim().toDoubleOrNull() ?: 0.0
    val totalAmount = parsedAmountDouble.roundToLong()

    // Track selected member IDs for Equal split and custom splits from SplitOptions modal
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
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HisaabTopBar(
            title = if (isEditMode) {
                "${strings.tr("Edit Expense", "Expense Edit Karein", "खर्च संपादित करें")} · ${group.name}"
            } else {
                "${strings.tr("Add Expense", "Kharch Jodein", "खर्च जोड़ें")} · ${group.name}"
            },
            subtitle = if (smartDraft != null) {
                strings.tr("Pre-filled by Buddy Smart Draft", "Buddy Smart Draft se bhara gaya", "बडी स्मार्ट ड्राफ्ट द्वारा भरा गया")
            } else {
                strings.tr("Split a new bill with your group", "Naya kharch jodein", "नया खर्च जोड़ें")
            },
            onBackClick = onBack,
            trailingContent = {
                // Date chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(HisaabColors.surfaceContainerLow)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                        .clickable { showDatePickerDialog = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "Date",
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = selectedDateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Large Fira Code ₹ Amount Card
            HisaabCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = HisaabColors.surfaceContainerLowest
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.tr("ENTER AMOUNT (₹ INR)", "AMOUNT DAALEIN (₹ INR)", "राशि दर्ज करें (₹ INR)"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() || it == '.' }
                            if (filtered.count { it == '.' } <= 1) {
                                amountInput = filtered.take(9)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("expense_amount_input"),
                        textStyle = HisaabMonoTextStyles.HeroDisplay.copy(
                            color = MaterialTheme.colorScheme.primary
                        ),
                        prefix = {
                            Text(
                                text = "₹ ",
                                style = HisaabMonoTextStyles.HeroDisplay,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(8.dp)
                    )

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(60) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("expense_title_input"),
                        label = {
                            Text(
                                strings.tr(
                                    en = "What was this expense for? (Description)",
                                    hinglish = "Kis cheez ka kharch? (Description)",
                                    hi = "यह खर्च किस लिए था? (विवरण)"
                                )
                            )
                        },
                        placeholder = { Text("e.g., Beach Shack Dinner at Thalassa") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }

            // Category Chips (Food, Travel, Stay, Shopping)
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "CATEGORY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else HisaabColors.surfaceContainerLow
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                    .clickable { selectedCategory = cat }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelMedium.copy(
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

            // Paid By & Split Type Selectors Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val payerName = group.members.find { it.id == paidById }?.name ?: "You"
                HisaabCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("paid_by_selector_card"),
                    onClick = { showPaidByDialog = true }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "PAID BY",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (paidById == currentUserId) "You ($payerName)" else payerName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = "Change Payer",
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
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$splitType (4 modes)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Configure Split",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Member Checkboxes & Live Per-Person Calculation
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
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Customize Exact / % / Shares →",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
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
                                .clip(RoundedCornerShape(8.dp))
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
                                    }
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
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (member.isPlaceholder) {
                                        Text(
                                            text = "Not on app yet · Placeholder",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HisaabColors.warning
                                        )
                                    }
                                }
                            }

                            Text(
                                text = DebtSimplifier.formatRupeesDecimal(memberShareDouble),
                                style = HisaabMonoTextStyles.CardAmount,
                                color = if (isChecked) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (parsedAmountDouble <= 0.0 || totalAmount <= 0L) {
                        onShowMessage(
                            strings.tr(
                                en = "Please enter a valid ₹ amount greater than 0",
                                hinglish = "Kripya ₹0 se bada amount daalein",
                                hi = "कृपया ₹0 से बड़ी राशि दर्ज करें"
                            )
                        )
                    } else {
                        val finalTitle = title.trim().ifBlank { "$selectedCategory Expense" }
                        onSaveExpense(
                            existingExpense?.id,
                            group.id,
                            finalTitle,
                            totalAmount,
                            selectedCategory,
                            paidById,
                            splitType,
                            selectedDateLabel,
                            activeSplits
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_expense_button"),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = "Save")
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isEditMode) {
                        "${strings.tr("Save changes", "Changes save karein", "बदलाव सहेजें")} (${DebtSimplifier.formatRupeesDecimal(parsedAmountDouble)})"
                    } else {
                        "${strings.tr("Save expense", "Kharch save karein", "खर्च सहेजें")} (${DebtSimplifier.formatRupeesDecimal(parsedAmountDouble)})"
                    },
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }

    // Paid By Member Selector Dialog
    if (showPaidByDialog) {
        AlertDialog(
            onDismissRequest = { showPaidByDialog = false },
            title = {
                Text(
                    strings.tr(
                        en = "Who paid for this bill?",
                        hinglish = "Kisne pay kiya?",
                        hi = "यह बिल किसने चुकाया?"
                    )
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    group.members.forEach { member ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    paidById = member.id
                                    showPaidByDialog = false
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = member.name,
                                style = MaterialTheme.typography.titleSmall
                            )
                            if (paidById == member.id) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPaidByDialog = false }) {
                    Text("Close")
                }
            }
        )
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
 * Screens 9 & 10: Split Options (4 Modes: Equally, Exact, %, Shares + Live Validation Error State)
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

    // State maps per member, keyed on totalExpenseAmount and group.members so the real entered amount is always used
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

    // Live per-member share map (Double) with min ₹1.00 non-zero share rule applied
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
    // Calculate live validation & resulting splits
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
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HisaabTopBar(
            title = "${strings.tr("Split Options", "Split Options", "बंटवारे के विकल्प")} · ${DebtSimplifier.formatRupeesDecimal(totalExpenseAmount)}",
            subtitle = strings.tr(
                en = "Equally, Exact ₹, Percentage %, or Shares",
                hinglish = "Equally, Exact ₹, Percentage %, ya Shares",
                hi = "बराबर, निश्चित ₹, प्रतिशत %, या हिस्से"
            ),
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
                            color = HisaabColors.success
                        )
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 4-Mode Selector Tabs (Equally | Exact | % | Shares)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(HisaabColors.surfaceContainerLow)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    .padding(4.dp)
            ) {
                modes.forEach { mode ->
                    val isSelected = selectedMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else androidx.compose.ui.graphics.Color.Transparent
                            )
                            .clickable { selectedMode = mode }
                            .padding(vertical = 10.dp)
                            .testTag("split_mode_tab_$mode"),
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

            // Live Validation / Error State Banner (with "Auto-Balance %" chip for 3+ members when % != 100%, and Max Shares hint)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isValid) HisaabColors.successContainer else HisaabColors.errorContainer)
                    .border(
                        width = 1.dp,
                        color = if (isValid) HisaabColors.success else HisaabColors.error,
                        shape = RoundedCornerShape(8.dp)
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
                                tint = if (isValid) HisaabColors.success else HisaabColors.error
                            )
                            Text(
                                text = validationBannerText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FiraCodeFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (isValid) HisaabColors.success else HisaabColors.error
                            )
                        }

                        if (selectedMode == "%" && !isValid && group.members.size >= 3) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                                    .clickable { autoBalanceRemainingPercentages() }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("auto_balance_percentage_chip")
                            ) {
                                Text(
                                    text = "Auto-Balance %",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary,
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
                                fontFamily = FiraCodeFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (member.isPlaceholder) {
                                        Text(
                                            text = "Not on app yet · Placeholder",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HisaabColors.warning
                                        )
                                    }
                                }
                            }

                            when (selectedMode) {
                                "Equally" -> {
                                    val checked = equalChecked[member.id] == true
                                    val shareDouble = liveEqualSharesMap[member.id] ?: 0.0
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = DebtSimplifier.formatRupeesDecimal(shareDouble),
                                            style = HisaabMonoTextStyles.CardAmount
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { equalChecked[member.id] = it }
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
                                        prefix = { Text("₹", fontFamily = FiraCodeFontFamily) },
                                        textStyle = HisaabMonoTextStyles.BodyAmount,
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(8.dp)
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
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                            suffix = { Text("%", fontFamily = FiraCodeFontFamily) },
                                            textStyle = HisaabMonoTextStyles.BodyAmount,
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            shape = RoundedCornerShape(8.dp)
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
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        IconButton(
                                            onClick = { memberShares[member.id] = (s - 1).coerceAtLeast(0) },
                                            enabled = s > 0,
                                            modifier = Modifier.testTag("decrease_share_${member.id}")
                                        ) {
                                            Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Decrease share")
                                        }
                                        Text(
                                            text = "${s}x",
                                            style = HisaabMonoTextStyles.CardAmount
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
                                            Icon(Icons.Default.AddCircleOutline, contentDescription = "Increase share")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Done · Apply Split CTA (Disabled until validation passes)
            Button(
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("apply_split_options_button"),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (isValid) "Done · Apply $selectedMode split"
                    else "Fix split total to enable Done",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }
}

/**
 * Screen 11: Expense Detail + Comments Thread + Edit & Delete Confirmation
 */
@Composable
fun ExpenseDetailScreen(
    expense: HisaabExpense,
    groupName: String,
    currentUserId: String,
    groupMembers: List<GroupMember> = emptyList(),
    isGroupAdmin: Boolean = false,
    isSettled: Boolean = false,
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
        isGroupAdmin
    val isSoloPersonal = expense.isSoloPersonalExpense

    val myShareOnBill = expense.splits.find { it.memberId == currentUserId }?.amount ?: 0L
    val isPaidByCurrentUser = expense.paidById == currentUserId
    val otherMemberSplits = expense.splits.filter { it.memberId != expense.paidById && it.amount > 0L }
    val owedAmountForThisExpense = if (isPaidByCurrentUser) {
        otherMemberSplits.sumOf { it.amount }
    } else {
        myShareOnBill
    }
    val settleFromId = if (isPaidByCurrentUser) {
        otherMemberSplits.firstOrNull()?.memberId
    } else {
        currentUserId
    }
    val settleToId = expense.paidById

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
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HisaabTopBar(
            title = strings.tr("Expense Detail", "Expense Detail", "खर्च का विवरण"),
            subtitle = "$groupName • ${expense.dateLabel}",
            onBackClick = onBack,
            trailingContent = {
                if (canEditOrDelete) {
                    IconButton(
                        onClick = onEditExpense,
                        modifier = Modifier.testTag("edit_expense_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Expense",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { showDeleteConfirmDialog = true },
                        modifier = Modifier.testTag("delete_expense_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete Expense",
                            tint = HisaabColors.error
                        )
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Expense Card
            HisaabCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = HisaabColors.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${expense.category} • ${expense.splitType} ${strings.tr("split", "split", "बंटवारा")}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = expense.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = expense.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    RupeeText(
                        amount = expense.amount,
                        style = HisaabMonoTextStyles.HeroDisplay,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = "${strings.tr("Paid by", "Paid by", "भुगतान किया:")} ${if (expense.paidById == currentUserId) "${strings.tr("You", "Aap", "आप")} (${expense.paidByName})" else expense.paidByName}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    when {
                        isSoloPersonal -> {
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(HisaabColors.surfaceContainerLowest)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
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
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        isSettled -> {
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(HisaabColors.successContainer)
                                    .border(1.dp, HisaabColors.success, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("expense_settled_banner"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.tr("✓ Settled", "✓ Settled", "✓ हिसाब पूरा हो चुका है"),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = HisaabColors.success
                                )
                            }
                        }

                        owedAmountForThisExpense > 0L && settleFromId != null && settleToId.isNotBlank() -> {
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    onSettleExpense(settleFromId, settleToId, owedAmountForThisExpense)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("settle_this_expense_button"),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CurrencyRupee,
                                    contentDescription = strings.settleThisExpenseLabel,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${strings.settleThisExpenseLabel} (${DebtSimplifier.formatRupees(owedAmountForThisExpense)})",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Payer & Member Shares Breakdown Card
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "${strings.splitBreakdownLabel.uppercase()} (${expense.splits.size} ${strings.tr("MEMBERS", "MEMBERS", "सदस्य")})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    expense.splits.forEachIndexed { idx, split ->
                        val isPayer = split.memberId == expense.paidById
                        val resolvedMember = groupMembers.find { it.id == split.memberId }
                        val resolvedName = resolvedMember?.name ?: split.memberName
                        val firstName = resolvedName.trim().substringBefore(" ").ifBlank { resolvedName }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MemberAvatar(
                                    initials = resolvedMember?.avatarInitials ?: DebtSimplifier.initialsFor(resolvedName),
                                    size = 32.dp,
                                    isPlaceholder = resolvedMember?.isPlaceholder ?: false,
                                    accentIndex = idx
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (split.memberId == currentUserId) "${strings.tr("You", "Aap", "आप")} ($resolvedName)" else resolvedName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isPayer) {
                                            val paidPrefix = strings.tr("Paid", "Paid", "भुगतान")
                                            val sharePrefix = if (split.memberId == currentUserId) {
                                                strings.yourShareLabel
                                            } else {
                                                strings.tr("${firstName}'s share", "Unka Hissa", "उनका हिस्सा")
                                            }
                                            "$paidPrefix ${DebtSimplifier.formatRupees(expense.amount)} · $sharePrefix ${DebtSimplifier.formatRupees(split.amount)}"
                                        } else {
                                            val owesPrefix = strings.tr("Owes", "Dena Hai", "देना है")
                                            "$owesPrefix ${DebtSimplifier.formatRupees(split.amount)}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isPayer) HisaabColors.success else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            RupeeText(
                                amount = split.amount,
                                style = HisaabMonoTextStyles.CardAmount,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Vertical Timeline Card: "Edit History / Audit Log" (matching Stitch Expense Detail layout)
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
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.tr(
                                en = "Edit History / Audit Log",
                                hinglish = "Edit History / Audit Log",
                                hi = "संपादन इतिहास / ऑडिट लॉग"
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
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
                                // Left Timeline Column (Node + Vertical connector line)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isEditedEntry || isLatest) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outlineVariant
                                            )
                                    )
                                    if (!isLatest) {
                                        Box(
                                            modifier = Modifier
                                                .width(2.dp)
                                                .weight(1f)
                                                .background(MaterialTheme.colorScheme.outlineVariant)
                                        )
                                    }
                                }

                                // Right Audit Log Text
                                Text(
                                    text = entry,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = FiraCodeFontFamily,
                                        fontWeight = if (isEditedEntry) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (isEditedEntry) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(bottom = if (isLatest) 2.dp else 12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Comments Thread Card
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "${strings.tr("COMMENTS & NOTES", "COMMENTS & NOTES", "टिप्पणियां और नोट्स")} (${expense.comments.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (expense.comments.isEmpty()) {
                        Text(
                            text = strings.tr(
                                en = "No comments yet. Add a receipt note or balance question below.",
                                hinglish = "Koi comment nahi hai. Receipt note ya hisaab query neeche likhein.",
                                hi = "अभी तक कोई टिप्पणी नहीं है। नीचे रसीद नोट या सवाल लिखें।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        expense.comments.forEach { comment ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(HisaabColors.surfaceContainerLow)
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = comment.authorName,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = comment.timestampLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = comment.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Comment Input Bar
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
                    value = commentText,
                    onValueChange = { commentText = it.take(160) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("expense_comment_input"),
                    placeholder = {
                        Text(
                            strings.tr(
                                en = "Add a comment (e.g., Bill split checked)...",
                                hinglish = "Comment likhein (e.g., Bill split checked)...",
                                hi = "टिप्पणी लिखें (उदा. बिल जांच लिया गया)..."
                            )
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp)
                )
                IconButton(
                    onClick = {
                        if (commentText.isNotBlank()) {
                            onAddComment(commentText)
                            commentText = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("send_comment_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send Comment",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = {
                Text(
                    text = strings.tr("Delete Expense?", "Expense hatayein?", "खर्च हटाएं?"),
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    text = strings.tr(
                        en = "\"${expense.title}\" (${DebtSimplifier.formatRupees(expense.amount)}) will be removed from the group ledger. Undo is available for 5s on the group screen.",
                        hinglish = "\"${expense.title}\" (${DebtSimplifier.formatRupees(expense.amount)}) group ledger se hataya jayega. Group screen par 5s ke liye Undo milega.",
                        hi = "\"${expense.title}\" (${DebtSimplifier.formatRupees(expense.amount)}) ग्रुप खाते से हटा दिया जाएगा। 5 सेकंड तक वापस लाने का विकल्प उपलब्ध रहेगा।"
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteExpense()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HisaabColors.error,
                        contentColor = MaterialTheme.colorScheme.onError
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
