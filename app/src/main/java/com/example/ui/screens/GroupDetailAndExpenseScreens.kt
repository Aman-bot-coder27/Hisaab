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
    onUndoDelete: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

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
            subtitle = "${group.type} • ${group.members.size} members",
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
                    text = "Deleted \"${pendingUndoExpense.title}\" (${undoSecondsRemaining}s left)",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = HisaabColors.error
                )
                TextButton(
                    onClick = onUndoDelete,
                    modifier = Modifier.testTag("undo_delete_expense_button")
                ) {
                    Text(
                        text = "UNDO",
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = when {
                                    myNetBalance > 0L -> "AAPKO MILNA HAI"
                                    myNetBalance < 0L -> "AAPKO DENA HAI"
                                    else -> "YOUR GROUP BALANCE"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            RupeeText(
                                amount = myNetBalance,
                                signed = true,
                                style = HisaabMonoTextStyles.ScreenStat,
                                color = when {
                                    myNetBalance > 0L -> HisaabColors.success
                                    myNetBalance < 0L -> HisaabColors.error
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "TOTAL GROUP SPEND",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                text = "+ Add member",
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
                val tabs = listOf("Expenses (${expenses.size})", "Balances")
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
                    onToggleSimplifyDebts = onToggleSimplifyDebts,
                    onOpenSettleUp = onOpenSettleUp,
                    onSendReminder = onSendReminder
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
                        contentDescription = "Settle up",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Settle up",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Button(
                    onClick = onOpenAddExpense,
                    modifier = Modifier
                        .weight(1.3f)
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
                        text = "+ Add expense",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        softWrap = false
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
    onOpenExpenseDetail: (String) -> Unit,
    onOpenAddExpense: () -> Unit
) {
    if (expenses.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Abhi tak koi expense nahi hai",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tap '+ Add expense' below to split your first bill.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(onClick = onOpenAddExpense) {
                Text("+ Add first expense")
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
                                    text = "Paid by ${if (expense.paidById == currentUserId) "You" else expense.paidByName} (${DebtSimplifier.formatRupees(expense.amount)}) • ${expense.splitType}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(horizontalAlignment = Alignment.End) {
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
                                    myDelta > 0L -> "Milna hai"
                                    myDelta < 0L -> "Dena hai"
                                    else -> "Settled"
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

/**
 * Screens 8 & 20: Add / Edit Expense Screen (Plus inline trigger for Screens 9 & 10 Split Options)
 */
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
            onShowMessage("Pehle expense amount daalein")
        } else {
            showSplitOptionsModal = true
        }
    }

    // Live computed splits
    val activeSplits = remember(totalAmount, splitType, selectedMemberIds, customSplits, group.members) {
        if (splitType == "%" && customSplits != null && customSplits!!.isNotEmpty()) {
            var running = 0L
            customSplits!!.mapIndexed { idx, sp ->
                val amt = if (idx == customSplits!!.lastIndex) {
                    (totalAmount - running).coerceAtLeast(0L)
                } else {
                    val piece = ((totalAmount * sp.percentage) / 100.0).roundToLong()
                    running += piece
                    piece
                }
                sp.copy(amount = amt)
            }
        } else if (splitType == "Shares" && customSplits != null && customSplits!!.isNotEmpty()) {
            val totalS = customSplits!!.sumOf { it.shares }.coerceAtLeast(1)
            var running = 0L
            customSplits!!.mapIndexed { idx, sp ->
                val amt = if (idx == customSplits!!.lastIndex) {
                    (totalAmount - running).coerceAtLeast(0L)
                } else {
                    val piece = (totalAmount * sp.shares) / totalS
                    running += piece
                    piece
                }
                sp.copy(amount = amt)
            }
        } else if (splitType != "Equally" && customSplits != null && customSplits!!.sumOf { it.amount } == totalAmount) {
            customSplits!!
        } else {
            val activeMembers = group.members.filter { selectedMemberIds.contains(it.id) }
            val count = activeMembers.size.coerceAtLeast(1)
            val baseShare = totalAmount / count
            val remainder = totalAmount % count
            activeMembers.mapIndexed { idx, member ->
                val amt = baseShare + if (idx == 0) remainder else 0L
                ExpenseSplit(
                    memberId = member.id,
                    memberName = member.name,
                    amount = amt,
                    percentage = if (totalAmount > 0) (amt * 100.0 / totalAmount) else 0.0,
                    shares = 1
                )
            }
        }
    }

    if (showSplitOptionsModal) {
        SplitOptionsScreen(
            group = group,
            totalAmount = totalAmount,
            initialSplitType = splitType,
            initialSplits = activeSplits,
            onBack = { showSplitOptionsModal = false },
            onApplySplit = { chosenMode, newSplits ->
                splitType = chosenMode
                customSplits = newSplits
                selectedMemberIds = newSplits.filter { it.amount > 0 || it.percentage > 0.0 || it.shares > 0 }.map { it.memberId }.toSet()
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
            title = if (isEditMode) "Edit Expense · ${group.name}" else "Add Expense · ${group.name}",
            subtitle = if (smartDraft != null) "Pre-filled by Buddy Smart Draft" else "Naya kharch jodein",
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
                        text = "ENTER AMOUNT (₹ INR)",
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
                        label = { Text("Kis cheez ka kharch? (Description)") },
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
                        val memberShare = activeSplits.find { it.memberId == member.id }?.amount ?: 0L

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

                            RupeeText(
                                amount = memberShare,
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
                    if (totalAmount <= 0L) {
                        onShowMessage("Please enter a valid ₹ amount greater than 0")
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
                    text = if (isEditMode) "Save changes (${DebtSimplifier.formatRupees(totalAmount)})"
                    else "Save expense (${DebtSimplifier.formatRupees(totalAmount)})",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }

    // Paid By Member Selector Dialog
    if (showPaidByDialog) {
        AlertDialog(
            onDismissRequest = { showPaidByDialog = false },
            title = { Text("Kisne pay kiya? (Paid by)") },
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

    // Quick Date Picker Dialog
    if (showDatePickerDialog) {
        val dates = listOf("14 Mar 2026", "13 Mar 2026", "12 Mar 2026", "10 Mar 2026", "05 Mar 2026")
        AlertDialog(
            onDismissRequest = { showDatePickerDialog = false },
            title = { Text("Select Expense Date") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    dates.forEach { d ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    selectedDateLabel = d
                                    showDatePickerDialog = false
                                }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(d, style = MaterialTheme.typography.bodyMedium)
                            if (selectedDateLabel == d) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDatePickerDialog = false }) {
                    Text("Close")
                }
            }
        )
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
    onApplySplit: (splitMode: String, splits: List<ExpenseSplit>) -> Unit
) {
    val modes = listOf("Equally", "Exact", "%", "Shares")
    var selectedMode by remember { mutableStateOf(if (modes.contains(initialSplitType)) initialSplitType else "Exact") }

    // State maps per member, keyed on totalAmount and group.members so the real entered amount is always used
    val equalChecked = remember(totalAmount, group.members) {
        mutableStateMapOf<String, Boolean>().apply {
            val hasAnyActive = initialSplits.any { it.amount > 0 }
            group.members.forEach { m ->
                put(m.id, if (hasAnyActive) initialSplits.any { it.memberId == m.id && it.amount > 0 } else true)
            }
        }
    }

    val exactAmounts = remember(totalAmount, group.members) {
        mutableStateMapOf<String, String>().apply {
            val count = group.members.size.coerceAtLeast(1)
            val base = totalAmount / count
            val rem = totalAmount % count
            val initialMatchesTotal = initialSplits.sumOf { it.amount } == totalAmount
            group.members.forEachIndexed { idx, m ->
                val existing = if (initialMatchesTotal) {
                    initialSplits.find { it.memberId == m.id }?.amount ?: 0L
                } else {
                    base + if (idx == 0) rem else 0L
                }
                put(m.id, existing.toString())
            }
        }
    }

    var lastEditedPctMemberId by remember(totalAmount, group.members) { mutableStateOf<String?>(null) }

    val percentages = remember(totalAmount, group.members) {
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

    val memberShares = remember(totalAmount, group.members) {
        mutableStateMapOf<String, Int>().apply {
            group.members.forEach { m ->
                val existingShares = if (initialSplitType == "Shares") {
                    initialSplits.find { it.memberId == m.id }?.shares ?: 1
                } else 1
                put(m.id, existingShares)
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

    // Calculate live validation & resulting splits
    val currentAllocatedSum: Long
    val currentPctSum: Int
    val isValid: Boolean
    val validationBannerText: String

    when (selectedMode) {
        "Equally" -> {
            val count = equalChecked.values.count { it }
            currentAllocatedSum = if (count > 0) totalAmount else 0L
            currentPctSum = 100
            isValid = count > 0
            val perHead = if (count > 0) totalAmount / count else 0L
            validationBannerText = if (isValid) {
                "Equally split: ${DebtSimplifier.formatRupees(perHead)} per person ($count members)"
            } else {
                "Kam se kam 1 member select karein"
            }
        }
        "Exact" -> {
            currentAllocatedSum = group.members.sumOf { exactAmounts[it.id]?.toLongOrNull() ?: 0L }
            currentPctSum = 100
            val diff = totalAmount - currentAllocatedSum
            isValid = diff == 0L
            validationBannerText = when {
                diff > 0L -> "${DebtSimplifier.formatRupees(diff)} baaki hai — Total ${DebtSimplifier.formatRupees(currentAllocatedSum)} / ${DebtSimplifier.formatRupees(totalAmount)}"
                diff < 0L -> "${DebtSimplifier.formatRupees(-diff)} zyada ho gaya — Total ${DebtSimplifier.formatRupees(currentAllocatedSum)} / ${DebtSimplifier.formatRupees(totalAmount)}"
                else -> "Exact match! Total ${DebtSimplifier.formatRupees(totalAmount)} / ${DebtSimplifier.formatRupees(totalAmount)}"
            }
        }
        "%" -> {
            currentPctSum = group.members.sumOf { percentages[it.id]?.toIntOrNull() ?: 0 }
            currentAllocatedSum = (totalAmount * currentPctSum) / 100L
            val diffPct = 100 - currentPctSum
            isValid = diffPct == 0
            validationBannerText = when {
                diffPct > 0 -> "${diffPct}% baaki hai — Total ${currentPctSum}% / 100%"
                diffPct < 0 -> "${-diffPct}% zyada ho gaya — Total ${currentPctSum}% / 100%"
                else -> "100% allocated (${DebtSimplifier.formatRupees(totalAmount)})"
            }
        }
        else -> { // Shares
            val totalShares = group.members.sumOf { memberShares[it.id] ?: 0 }
            currentAllocatedSum = if (totalShares > 0) totalAmount else 0L
            currentPctSum = 100
            isValid = totalShares > 0
            val perShare = if (totalShares > 0) totalAmount / totalShares else 0L
            validationBannerText = if (isValid) {
                "$totalShares total shares • ${DebtSimplifier.formatRupees(perShare)} per share"
            } else {
                "Total shares must be at least 1"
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
            title = "Split Options · ${DebtSimplifier.formatRupees(totalAmount)}",
            subtitle = "Equally, Exact ₹, Percentage %, ya Shares",
            onBackClick = onBack,
            trailingContent = {
                if (selectedMode == "Exact" && !isValid) {
                    TextButton(
                        onClick = {
                            val count = group.members.size.coerceAtLeast(1)
                            val base = totalAmount / count
                            val rem = totalAmount % count
                            group.members.forEachIndexed { i, m ->
                                exactAmounts[m.id] = (base + if (i == 0) rem else 0L).toString()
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

            // Live Validation / Error State Banner (with "Auto-Balance %" chip for 3+ members when % != 100%)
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
                                    val count = equalChecked.values.count { it }.coerceAtLeast(1)
                                    val share = if (checked) totalAmount / count else 0L
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RupeeText(amount = share, style = HisaabMonoTextStyles.CardAmount)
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
                                            exactAmounts[member.id] = v.filter { it.isDigit() }.take(7)
                                        },
                                        modifier = Modifier
                                            .width(136.dp)
                                            .testTag("exact_input_${member.id}"),
                                        prefix = { Text("₹", fontFamily = FiraCodeFontFamily) },
                                        textStyle = HisaabMonoTextStyles.BodyAmount,
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                }
                                "%" -> {
                                    val pct = percentages[member.id]?.toIntOrNull() ?: 0
                                    val calcRupees = ((totalAmount * pct) / 100.0).roundToLong()
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = DebtSimplifier.formatRupees(calcRupees),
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
                                    val totalS = group.members.sumOf { memberShares[it.id] ?: 0 }.coerceAtLeast(1)
                                    val shareAmt = (totalAmount * s) / totalS
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = DebtSimplifier.formatRupees(shareAmt),
                                            style = HisaabMonoTextStyles.SmallAmount,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        IconButton(
                                            onClick = { memberShares[member.id] = (s - 1).coerceAtLeast(0) }
                                        ) {
                                            Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Decrease share")
                                        }
                                        Text(
                                            text = "${s}x",
                                            style = HisaabMonoTextStyles.CardAmount
                                        )
                                        IconButton(
                                            onClick = { memberShares[member.id] = (s + 1).coerceAtMost(20) }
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
                            val base = totalAmount / cnt
                            val rem = totalAmount % cnt
                            active.mapIndexed { i, m ->
                                ExpenseSplit(
                                    memberId = m.id,
                                    memberName = m.name,
                                    amount = base + if (i == 0) rem else 0L,
                                    percentage = 100.0 / cnt,
                                    shares = 1
                                )
                            }
                        }
                        "Exact" -> {
                            group.members.map { m ->
                                val amt = exactAmounts[m.id]?.toLongOrNull() ?: 0L
                                ExpenseSplit(
                                    memberId = m.id,
                                    memberName = m.name,
                                    amount = amt,
                                    percentage = if (totalAmount > 0) (amt * 100.0 / totalAmount) else 0.0,
                                    shares = 1
                                )
                            }
                        }
                        "%" -> {
                            var running = 0L
                            group.members.mapIndexed { i, m ->
                                val pct = percentages[m.id]?.toIntOrNull() ?: 0
                                val amt = if (i == group.members.lastIndex) {
                                    (totalAmount - running).coerceAtLeast(0L)
                                } else {
                                    val piece = ((totalAmount * pct) / 100.0).roundToLong()
                                    running += piece
                                    piece
                                }
                                ExpenseSplit(
                                    memberId = m.id,
                                    memberName = m.name,
                                    amount = amt,
                                    percentage = pct.toDouble(),
                                    shares = 1
                                )
                            }
                        }
                        else -> {
                            val totalS = group.members.sumOf { memberShares[it.id] ?: 0 }.coerceAtLeast(1)
                            var running = 0L
                            group.members.mapIndexed { i, m ->
                                val sh = memberShares[m.id] ?: 0
                                val amt = if (i == group.members.lastIndex) {
                                    (totalAmount - running).coerceAtLeast(0L)
                                } else {
                                    val piece = (totalAmount * sh) / totalS
                                    running += piece
                                    piece
                                }
                                ExpenseSplit(
                                    memberId = m.id,
                                    memberName = m.name,
                                    amount = amt,
                                    percentage = (sh * 100.0) / totalS,
                                    shares = sh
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
    onBack: () -> Unit,
    onEditExpense: () -> Unit,
    onDeleteExpense: () -> Unit,
    onAddComment: (String) -> Unit
) {
    var commentText by remember { mutableStateOf("") }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HisaabTopBar(
            title = "Expense Detail",
            subtitle = "$groupName • ${expense.dateLabel}",
            onBackClick = onBack,
            trailingContent = {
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
                                text = "${expense.category} • ${expense.splitType} split",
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
                        text = "Paid by ${if (expense.paidById == currentUserId) "You (${expense.paidByName})" else expense.paidByName}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Payer & Member Shares Breakdown Card
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "SPLIT BREAKDOWN (${expense.splits.size} MEMBERS)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    expense.splits.forEachIndexed { idx, split ->
                        val isPayer = split.memberId == expense.paidById
                        val resolvedMember = groupMembers.find { it.id == split.memberId }
                        val resolvedName = resolvedMember?.name ?: split.memberName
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
                                        text = if (split.memberId == currentUserId) "You ($resolvedName)" else resolvedName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isPayer) "Paid ${DebtSimplifier.formatRupees(expense.amount)} • Owes ${DebtSimplifier.formatRupees(split.amount)}"
                                        else "Owes ${DebtSimplifier.formatRupees(split.amount)}",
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

            // Comments Thread Card
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "COMMENTS & NOTES (${expense.comments.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (expense.comments.isEmpty()) {
                        Text(
                            text = "Koi comment nahi hai. Receipt note ya hisaab query neeche likhein.",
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
                    placeholder = { Text("Add a comment (e.g., Bill split checked)...") },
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

    // Delete Confirmation Dialog ("Expense hatayein? Undo available for 5s")
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = {
                Text(
                    text = "Expense hatayein? (Delete Expense)",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    text = "\"${expense.title}\" (${DebtSimplifier.formatRupees(expense.amount)}) group ledger se hataya jayega. Undo available for 5s on the group screen.",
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
                    Text("Delete · Undo 5s")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
