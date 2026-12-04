package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.HisaabColors
import com.example.ui.theme.HisaabMonoTextStyles

/**
 * Screen 12: Group Balances (Simplified Debts Tab inside Group Detail)
 */
@Composable
fun GroupBalancesTabContent(
    group: HisaabGroup,
    memberNetBalances: List<MemberNetBalance>,
    suggestedSettlements: List<SuggestedSettlement>,
    onToggleSimplifyDebts: (Boolean) -> Unit,
    onOpenSettleUp: (fromId: String?, toId: String?, amount: Long?) -> Unit,
    onSendReminder: (memberName: String, amount: Long) -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HisaabCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = HisaabColors.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Simplify debts · Smart Hisaab",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Combines circular group debts into minimum UPI transfers",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = group.simplifyDebts,
                        onCheckedChange = onToggleSimplifyDebts,
                        modifier = Modifier.testTag("simplify_debts_switch")
                    )
                }
            }
        }

        item {
            Text(
                text = "SUGGESTED SETTLEMENTS (${suggestedSettlements.size})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (suggestedSettlements.isEmpty()) {
            item {
                HisaabCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Sab hisaab barabar hai! (Settled ₹0)",
                            style = MaterialTheme.typography.titleSmall,
                            color = HisaabColors.success
                        )
                        Text(
                            text = "No pending settlements in ${group.name}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(
                suggestedSettlements,
                key = { "${it.fromMember.id}_${it.toMember.id}_${it.amount}" }
            ) { settlement ->
                val isYouPayer = settlement.fromMember.id == "m_aarav"
                val isYouReceiver = settlement.toMember.id == "m_aarav"
                val isThirdParty = !isYouPayer && !isYouReceiver

                HisaabCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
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
                                    initials = settlement.fromMember.avatarInitials,
                                    size = 34.dp,
                                    isPlaceholder = settlement.fromMember.isPlaceholder
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "${if (isYouPayer) "You" else settlement.fromMember.name} → ${if (isYouReceiver) "You" else settlement.toMember.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = when {
                                            isYouPayer -> "Aapko dena hai"
                                            isYouReceiver && settlement.fromMember.isPlaceholder -> "Milna hai • Not on app yet"
                                            isYouReceiver -> "Aapko milna hai"
                                            else -> "3rd party settlement"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = when {
                                            isYouPayer -> HisaabColors.error
                                            isYouReceiver -> HisaabColors.success
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }

                            RupeeText(
                                amount = settlement.amount,
                                style = HisaabMonoTextStyles.CardAmount,
                                color = when {
                                    isYouPayer -> HisaabColors.error
                                    isYouReceiver -> HisaabColors.success
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when {
                                isYouPayer -> {
                                    Button(
                                        onClick = {
                                            onOpenSettleUp(
                                                settlement.fromMember.id,
                                                settlement.toMember.id,
                                                settlement.amount
                                            )
                                        },
                                        modifier = Modifier.height(40.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.secondary,
                                            contentColor = MaterialTheme.colorScheme.onSecondary
                                        )
                                    ) {
                                        Text(
                                            text = "Settle ${DebtSimplifier.formatRupees(settlement.amount)} via UPI",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                                isYouReceiver && settlement.fromMember.isPlaceholder -> {
                                    OutlinedButton(
                                        onClick = {
                                            val msg = "Hi ${settlement.fromMember.name}, humara '${group.name}' ka hisaab ${DebtSimplifier.formatRupees(settlement.amount)} baaki hai. Pay via UPI to aarav@okicici — Hisaab kitaab, bina jhagde ke!"
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, msg)
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Send WhatsApp Hisaab"))
                                        },
                                        modifier = Modifier.height(40.dp),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = "WhatsApp",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("WhatsApp", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                isYouReceiver -> {
                                    OutlinedButton(
                                        onClick = {
                                            onSendReminder(settlement.fromMember.name, settlement.amount)
                                        },
                                        modifier = Modifier.height(40.dp),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsActive,
                                            contentDescription = "Remind",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Remind", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                isThirdParty -> {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(HisaabColors.surfaceContainerHigh)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "3rd party",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            TextButton(
                                onClick = {
                                    onOpenSettleUp(
                                        settlement.fromMember.id,
                                        settlement.toMember.id,
                                        settlement.amount
                                    )
                                }
                            ) {
                                Text(
                                    text = "Record payment →",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "NET BALANCE PER MEMBER (ZERO-SUM VERIFIED)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    memberNetBalances.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MemberAvatar(
                                    initials = item.member.avatarInitials,
                                    size = 32.dp,
                                    isPlaceholder = item.member.isPlaceholder,
                                    accentIndex = idx
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = item.member.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = when {
                                            item.netAmount > 0L -> "Milna hai"
                                            item.netAmount < 0L -> "Dena hai"
                                            else -> "Settled"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            item.netAmount > 0L -> HisaabColors.success
                                            item.netAmount < 0L -> HisaabColors.error
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }

                            RupeeText(
                                amount = item.netAmount,
                                signed = true,
                                style = HisaabMonoTextStyles.CardAmount,
                                color = when {
                                    item.netAmount > 0L -> HisaabColors.success
                                    item.netAmount < 0L -> HisaabColors.error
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
 * Screen 13: Settle Up (UPI Payment & Manual Record)
 */
@Composable
fun SettleUpScreen(
    groups: List<HisaabGroup>,
    initialGroupId: String,
    initialFromMemberId: String?,
    initialToMemberId: String?,
    initialAmount: Long?,
    onBack: () -> Unit,
    onSettlementRecorded: (HisaabSettlement) -> Unit,
    onRecordSettlement: (
        groupId: String,
        fromMemberId: String,
        toMemberId: String,
        amount: Long,
        method: String,
        note: String
    ) -> HisaabSettlement,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current

    var selectedGroupId by remember { mutableStateOf(initialGroupId) }
    val currentGroup = groups.find { it.id == selectedGroupId } ?: groups.first()

    var fromMemberId by remember(currentGroup) {
        mutableStateOf(initialFromMemberId ?: "m_aarav")
    }
    var toMemberId by remember(currentGroup) {
        mutableStateOf(
            initialToMemberId
                ?: currentGroup.members.firstOrNull { it.id != fromMemberId }?.id
                ?: "m_priya"
        )
    }
    var amountInput by remember {
        mutableStateOf((initialAmount ?: 820L).toString())
    }
    var selectedMethod by remember { mutableStateOf("UPI") }
    var note by remember { mutableStateOf("WiFi & Utilities Hisaab Settlement") }

    var showGroupDialog by remember { mutableStateOf(false) }
    var showFromDialog by remember { mutableStateOf(false) }
    var showToDialog by remember { mutableStateOf(false) }

    val fromMember = currentGroup.members.find { it.id == fromMemberId } ?: currentGroup.members.first()
    val toMember = currentGroup.members.find { it.id == toMemberId }
        ?: currentGroup.members.lastOrNull()
        ?: fromMember
    val numericAmount = amountInput.toLongOrNull() ?: 0L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HisaabTopBar(
            title = "Settle up · Hisaab chukayein",
            subtitle = currentGroup.name,
            onBackClick = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HisaabCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = HisaabColors.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { showFromDialog = true }
                    ) {
                        MemberAvatar(
                            initials = fromMember.avatarInitials,
                            size = 48.dp,
                            accentIndex = 0
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (fromMember.id == "m_aarav") "You (Payer)" else fromMember.name,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Tap to change",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Pays",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = selectedMethod,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { showToDialog = true }
                    ) {
                        MemberAvatar(
                            initials = toMember.avatarInitials,
                            size = 48.dp,
                            accentIndex = 1
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (toMember.id == "m_aarav") "You (Recipient)" else toMember.name,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = toMember.upiId.ifBlank { "Cash / Manual" },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FiraCodeFontFamily),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            HisaabCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { showGroupDialog = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "GROUP",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = currentGroup.name,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Icon(Icons.Default.ExpandMore, contentDescription = "Change Group")
                }
            }

            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "AMOUNT TO SETTLE (PARTIAL ALLOWED)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it.filter { ch -> ch.isDigit() }.take(7) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settle_amount_input"),
                        textStyle = HisaabMonoTextStyles.HeroDisplay.copy(
                            color = MaterialTheme.colorScheme.secondary
                        ),
                        prefix = {
                            Text(
                                text = "₹ ",
                                style = HisaabMonoTextStyles.HeroDisplay,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }

            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "PAYMENT METHOD",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("UPI", "Cash", "Other").forEach { method ->
                            val isSelected = selectedMethod == method
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.secondary
                                        else HisaabColors.surfaceContainerLow
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                    .clickable { selectedMethod = method }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = method,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.onSecondary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(60) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settle_note_input"),
                        label = { Text("Optional Note") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }

            Button(
                onClick = {
                    if (numericAmount <= 0L) {
                        onShowMessage("Enter an amount greater than ₹0")
                        return@Button
                    }
                    val upiId = toMember.upiId.ifBlank { "priya@okaxis" }
                    val upiUri = Uri.parse(
                        "upi://pay?pa=$upiId&pn=${Uri.encode(toMember.name)}&am=$numericAmount&cu=INR&tn=${Uri.encode(note)}"
                    )
                    val upiIntent = Intent(Intent.ACTION_VIEW, upiUri)
                    if (upiIntent.resolveActivity(context.packageManager) != null) {
                        try {
                            context.startActivity(Intent.createChooser(upiIntent, "Pay via UPI app"))
                        } catch (_: Exception) {
                        }
                    }
                    val recorded = onRecordSettlement(
                        currentGroup.id,
                        fromMember.id,
                        toMember.id,
                        numericAmount,
                        "UPI",
                        note
                    )
                    onSettlementRecorded(recorded)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("pay_via_upi_button"),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Icon(imageVector = Icons.Default.QrCodeScanner, contentDescription = "UPI")
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pay ${DebtSimplifier.formatRupees(numericAmount)} via UPI (GPay / PhonePe)",
                    style = MaterialTheme.typography.titleSmall
                )
            }

            OutlinedButton(
                onClick = {
                    if (numericAmount <= 0L) {
                        onShowMessage("Enter an amount greater than ₹0")
                        return@OutlinedButton
                    }
                    val recorded = onRecordSettlement(
                        currentGroup.id,
                        fromMember.id,
                        toMember.id,
                        numericAmount,
                        selectedMethod,
                        note
                    )
                    onSettlementRecorded(recorded)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("record_manual_payment_button"),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Icon(imageVector = Icons.Default.CheckCircleOutline, contentDescription = "Record")
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Record payment manually ($selectedMethod)",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }

    if (showGroupDialog) {
        AlertDialog(
            onDismissRequest = { showGroupDialog = false },
            title = { Text("Select Group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    groups.forEach { g ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedGroupId = g.id
                                    showGroupDialog = false
                                }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(g.name, style = MaterialTheme.typography.titleSmall)
                            if (g.id == selectedGroupId) {
                                Icon(Icons.Default.Check, contentDescription = "Selected")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGroupDialog = false }) { Text("Close") }
            }
        )
    }

    if (showFromDialog) {
        AlertDialog(
            onDismissRequest = { showFromDialog = false },
            title = { Text("Select Payer (From)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    currentGroup.members.forEach { m ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    fromMemberId = m.id
                                    showFromDialog = false
                                }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(m.name, style = MaterialTheme.typography.titleSmall)
                            if (m.id == fromMemberId) {
                                Icon(Icons.Default.Check, contentDescription = "Selected")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFromDialog = false }) { Text("Close") }
            }
        )
    }

    if (showToDialog) {
        AlertDialog(
            onDismissRequest = { showToDialog = false },
            title = { Text("Select Recipient (To)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    currentGroup.members.forEach { m ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    toMemberId = m.id
                                    showToDialog = false
                                }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(m.name, style = MaterialTheme.typography.titleSmall)
                            if (m.id == toMemberId) {
                                Icon(Icons.Default.Check, contentDescription = "Selected")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showToDialog = false }) { Text("Close") }
            }
        )
    }
}

/**
 * Screen 14: Payment Receipt (Settled Confirmation)
 */
@Composable
fun PaymentReceiptScreen(
    settlement: HisaabSettlement,
    onBackToGroup: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        HisaabCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = HisaabColors.surfaceContainerLowest
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .border(1.dp, MaterialTheme.colorScheme.secondary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = "Settled",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Text(
                    text = "Settled via ${settlement.method}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.secondary
                )

                RupeeText(
                    amount = settlement.amount,
                    style = HisaabMonoTextStyles.HeroDisplay,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(HisaabColors.successContainer)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Settled · Hisaab Updated",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = HisaabColors.success
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(6.dp))

                ReceiptRow(label = "Paid By", value = settlement.fromMemberName)
                ReceiptRow(
                    label = "Paid To",
                    value = "${settlement.toMemberName} (${settlement.toUpiId})"
                )
                ReceiptRow(label = "Group", value = settlement.groupName)
                ReceiptRow(
                    label = "UPI Transaction ID",
                    value = settlement.upiTxId,
                    isMono = true
                )
                ReceiptRow(label = "Date & Time", value = settlement.timestampLabel)
                ReceiptRow(label = "Note", value = settlement.note)
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    val receiptText = "Hisaab Receipt: Paid ${DebtSimplifier.formatRupees(settlement.amount)} to ${settlement.toMemberName} (${settlement.toUpiId}) in ${settlement.groupName}. Ref: ${settlement.upiTxId}"
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, receiptText)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share Payment Receipt"))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("share_receipt_whatsapp_button"),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Icon(imageVector = Icons.Default.Share, contentDescription = "Share Receipt")
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Share receipt on WhatsApp",
                    style = MaterialTheme.typography.titleSmall
                )
            }

            OutlinedButton(
                onClick = onBackToGroup,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("receipt_back_to_group_button"),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "Back to group",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }
}

@Composable
private fun ReceiptRow(
    label: String,
    value: String,
    isMono: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (isMono) {
                MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FiraCodeFontFamily,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            },
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Screen 19: Group Settings & Members
 */
@Composable
fun GroupSettingsScreen(
    group: HisaabGroup,
    myNetBalance: Long,
    exportCsvText: String,
    onBack: () -> Unit,
    onSaveGroupSettings: (name: String, iconName: String, simplifyDebts: Boolean) -> Unit,
    onOpenAddMembers: () -> Unit,
    onRemoveMember: (String) -> Unit,
    onSettleAllAndArchive: () -> Unit,
    onLeaveGroup: () -> Unit
) {
    val context = LocalContext.current
    var groupName by remember(group.name) { mutableStateOf(group.name) }
    var selectedIcon by remember(group.iconName) { mutableStateOf(group.iconName) }
    var simplifyDebts by remember(group.simplifyDebts) { mutableStateOf(group.simplifyDebts) }

    val icons = listOf("flight_takeoff", "home", "local_cafe", "celebration", "directions_car")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HisaabTopBar(
            title = "Group Settings & Members",
            subtitle = group.name,
            onBackClick = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "GROUP IDENTITY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        icons.forEach { iconKey ->
                            val isSelected = selectedIcon == iconKey
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else HisaabColors.surfaceContainerLow
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { selectedIcon = iconKey },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = groupIconForName(iconKey),
                                    contentDescription = iconKey,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { if (it.length <= 40) groupName = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_group_name_input"),
                        label = { Text("Group Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Simplify group debts",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Automatically minimize number of UPI transfers",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = simplifyDebts,
                            onCheckedChange = { simplifyDebts = it }
                        )
                    }

                    Button(
                        onClick = { onSaveGroupSettings(groupName, selectedIcon, simplifyDebts) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_group_settings_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Save group changes")
                    }
                }
            }

            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MEMBERS & ROLES (${group.members.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "+ Add member",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable(onClick = onOpenAddMembers)
                        )
                    }

                    group.members.forEachIndexed { idx, member ->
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
                                    initials = member.avatarInitials,
                                    size = 36.dp,
                                    isPlaceholder = member.isPlaceholder,
                                    accentIndex = idx
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = member.name,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (member.isPlaceholder) "Placeholder • Not on app yet"
                                        else "${member.role} • ${member.upiId.ifBlank { member.phone }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (member.isPlaceholder) HisaabColors.warning
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(HisaabColors.surfaceContainerLow)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = member.role,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "EXPORT & GROUP ACTIONS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Hisaab Export - ${group.name}")
                                putExtra(Intent.EXTRA_TEXT, exportCsvText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Export Group Hisaab"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_group_hisaab_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Download, contentDescription = "Export")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export Hisaab (PDF / CSV)")
                    }

                    OutlinedButton(
                        onClick = onSettleAllAndArchive,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settle_all_archive_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = "Archive",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Settle all & archive group",
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    OutlinedButton(
                        onClick = onLeaveGroup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("leave_group_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, HisaabColors.error)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ExitToApp,
                            contentDescription = "Leave Group",
                            tint = HisaabColors.error
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Leave group",
                            color = HisaabColors.error
                        )
                    }

                    Text(
                        text = "Note: Sirf ₹0 settled balance par hi group chhod sakte hain. (Your current balance: ${DebtSimplifier.formatSignedRupees(myNetBalance)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (myNetBalance == 0L) HisaabColors.success else HisaabColors.error
                    )
                }
            }
        }
    }
}
