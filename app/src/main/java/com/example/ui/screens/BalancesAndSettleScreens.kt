package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
    currentUserId: String,
    memberNetBalances: List<MemberNetBalance>,
    suggestedSettlements: List<SuggestedSettlement>,
    onToggleSimplifyDebts: (Boolean) -> Unit,
    onOpenSettleUp: (fromId: String?, toId: String?, amount: Long?) -> Unit,
    onSendReminder: (targetMemberId: String, memberName: String, amount: Long) -> Unit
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
                val isYouPayer = settlement.fromMember.id == currentUserId
                val isYouReceiver = settlement.toMember.id == currentUserId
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
                                            text = if (settlement.toMember.hasValidUpi) {
                                                "Settle ${DebtSimplifier.formatRupees(settlement.amount)} via UPI"
                                            } else {
                                                "Settle ${DebtSimplifier.formatRupees(settlement.amount)}"
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                isYouReceiver && settlement.fromMember.isPlaceholder -> {
                                    OutlinedButton(
                                        onClick = {
                                            val code6 = group.sixCharInviteCode
                                            val msg = "Hi ${settlement.fromMember.name}, humara '${group.name}' ka hisaab ${DebtSimplifier.formatRupees(settlement.amount)} baaki hai.\n6-Digit Invite Code: $code6\nTap to join in app: hisaab://join?code=$code6\nDirect APK Download: https://github.com/Aman-bot-coder27/Hisaab/releases/latest/download/app-debug.apk\n— Hisaab kitaab, bina jhagde ke!"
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
                                        Text(
                                            text = "WhatsApp",
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                isYouReceiver -> {
                                    OutlinedButton(
                                        onClick = {
                                            onSendReminder(
                                                settlement.fromMember.id,
                                                settlement.fromMember.name,
                                                settlement.amount
                                            )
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
                                        Text(
                                            text = "Remind",
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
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
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false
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
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    softWrap = false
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
                                        text = if (item.member.id == currentUserId) "${item.member.name} (You)" else item.member.name,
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

private enum class UpiResultStatus {
    SUCCESS,
    FAILURE,
    AMBIGUOUS
}

private fun parseUpiActivityResponse(data: Intent?, resultCode: Int): Pair<UpiResultStatus, String?> {
    val rawResponse = data?.getStringExtra("response")
        ?: data?.getStringExtra("Status")
        ?: data?.getStringExtra("status")
        ?: ""

    if (rawResponse.isBlank()) {
        return UpiResultStatus.AMBIGUOUS to null
    }

    var statusValue = ""
    var txnRef: String? = null
    rawResponse.split("&").forEach { pair ->
        val kv = pair.split("=")
        if (kv.size == 2) {
            val k = kv[0].trim().lowercase()
            val v = kv[1].trim()
            if (k == "status") statusValue = v.uppercase()
            if (k == "txnid" || k == "txnref" || k == "approvalrefno") {
                if (v.isNotBlank()) txnRef = v
            }
        }
    }

    return when {
        statusValue == "SUCCESS" || rawResponse.equals("SUCCESS", ignoreCase = true) -> {
            UpiResultStatus.SUCCESS to txnRef
        }
        statusValue == "FAILURE" || statusValue == "FAILED" || rawResponse.equals("FAILURE", ignoreCase = true) -> {
            UpiResultStatus.FAILURE to txnRef
        }
        resultCode == Activity.RESULT_OK && statusValue.isEmpty() -> {
            UpiResultStatus.AMBIGUOUS to txnRef
        }
        else -> UpiResultStatus.AMBIGUOUS to txnRef
    }
}

/**
 * Screen 13: Settle Up (Real UPI Intent with Return Confirmation & Separate Cash Payment)
 */
@Composable
fun SettleUpScreen(
    groups: List<HisaabGroup>,
    currentUserId: String,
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
        note: String,
        upiTransactionRef: String?
    ) -> HisaabSettlement,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current

    var selectedGroupId by remember { mutableStateOf(initialGroupId) }
    val currentGroup = groups.find { it.id == selectedGroupId } ?: groups.first()
    val members = currentGroup.parsedMembers()

    val hasEnoughMembers = members.size >= 2

    var fromMemberId by remember(currentGroup) {
        mutableStateOf(
            initialFromMemberId?.takeIf { members.any { m -> m.id == it } }
                ?: members.firstOrNull { it.id == currentUserId }?.id
                ?: members.firstOrNull()?.id
                ?: currentUserId
        )
    }
    var toMemberId by remember(currentGroup) {
        val initialFrom = initialFromMemberId?.takeIf { members.any { m -> m.id == it } }
            ?: members.firstOrNull { it.id == currentUserId }?.id
            ?: members.firstOrNull()?.id
            ?: currentUserId
        val distinctTo = initialToMemberId?.takeIf { it != initialFrom && members.any { m -> m.id == it } }
            ?: members.firstOrNull { it.id != initialFrom }?.id
            ?: initialFrom
        mutableStateOf(distinctTo)
    }
    var amountInput by remember {
        mutableStateOf((initialAmount ?: 500L).toString())
    }
    var note by remember { mutableStateOf("Hisaab Group Settlement") }

    var showGroupDialog by remember { mutableStateOf(false) }
    var showFromDialog by remember { mutableStateOf(false) }
    var showToDialog by remember { mutableStateOf(false) }
    var showAmbiguousUpiConfirmationDialog by remember { mutableStateOf(false) }
    var pendingUpiTxnRef by remember { mutableStateOf<String?>(null) }

    val fromMember = members.find { it.id == fromMemberId }
        ?: members.firstOrNull()
        ?: GroupMember(id = currentUserId, name = "You")
    val toMember = members.find { it.id == toMemberId && it.id != fromMember.id }
        ?: members.firstOrNull { it.id != fromMember.id }
        ?: GroupMember(id = "no_friend_in_group", name = "No friend added", isPlaceholder = true)
    val isDistinctTransfer = hasEnoughMembers && fromMember.id != toMember.id
    val numericAmountDouble = amountInput.trim().toDoubleOrNull() ?: 0.0
    val numericAmount = kotlin.math.round(numericAmountDouble).toLong().coerceAtLeast(if (numericAmountDouble >= 1.0) 1L else 0L)
    val isPayerCurrentUser = fromMember.id == currentUserId
    val canPayViaUpi = isDistinctTransfer && isPayerCurrentUser && toMember.hasValidUpi && numericAmountDouble >= 1.0

    // Real Android UPI Intent ActivityResultLauncher — only marks settled after return
    val upiPaymentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        val (status, returnedTxnRef) = parseUpiActivityResponse(activityResult.data, activityResult.resultCode)
        when (status) {
            UpiResultStatus.SUCCESS -> {
                val recorded = onRecordSettlement(
                    currentGroup.id,
                    fromMember.id,
                    toMember.id,
                    numericAmount,
                    "UPI",
                    note,
                    returnedTxnRef
                )
                onSettlementRecorded(recorded)
            }
            UpiResultStatus.FAILURE -> {
                onShowMessage("UPI payment was cancelled or failed in the UPI app.")
            }
            UpiResultStatus.AMBIGUOUS -> {
                pendingUpiTxnRef = returnedTxnRef
                showAmbiguousUpiConfirmationDialog = true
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showFromDialog = true }
                    ) {
                        MemberAvatar(
                            initials = fromMember.avatarInitials,
                            size = 48.dp,
                            isPlaceholder = fromMember.isPlaceholder,
                            accentIndex = 0
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (fromMember.id == currentUserId) "You (Payer)" else fromMember.name,
                            style = MaterialTheme.typography.titleSmall,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tap to change",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    ) {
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
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (toMember.hasValidUpi) "UPI / CASH" else "CASH ONLY",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showToDialog = true }
                    ) {
                        MemberAvatar(
                            initials = toMember.avatarInitials,
                            size = 48.dp,
                            isPlaceholder = toMember.isPlaceholder,
                            accentIndex = 1
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (toMember.id == currentUserId) "You (Recipient)" else toMember.name,
                            style = MaterialTheme.typography.titleSmall,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (toMember.hasValidUpi) toMember.upiId else "No UPI ID yet",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FiraCodeFontFamily),
                            color = if (toMember.hasValidUpi) MaterialTheme.colorScheme.secondary else HisaabColors.warning,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                        onValueChange = { raw ->
                            val filtered = raw.filter { ch -> ch.isDigit() || ch == '.' }
                            if (filtered.count { ch -> ch == '.' } <= 1) {
                                val parts = filtered.split(".")
                                amountInput = if (parts.size == 2) {
                                    "${parts[0].take(7)}.${parts[1].take(2)}"
                                } else {
                                    filtered.take(7)
                                }
                            }
                        },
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
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(8.dp)
                    )

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(60) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settle_note_input"),
                        label = { Text("Payment Note (included in UPI remarks)") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }

            if (!hasEnoughMembers) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(HisaabColors.warningContainer)
                        .padding(12.dp)
                        .testTag("settle_up_need_friend_banner")
                ) {
                    Text(
                        text = "Add at least one friend to the group to settle up.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = HisaabColors.warning
                    )
                }
            }

            if (isPayerCurrentUser) {
                if (hasEnoughMembers && !toMember.hasValidUpi) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(HisaabColors.warningContainer)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = if (toMember.isPlaceholder) {
                                "${toMember.name} is not registered on Hisaab yet (no UPI ID). Pay via UPI will automatically unlock once they sign in with ${formatIndianPhoneDisplay(toMember.phone)} and add their UPI ID. You can still record a Cash payment below."
                            } else {
                                "${toMember.name} has not added a valid UPI ID (containing '@') in their profile yet. You can record a Cash payment below."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = HisaabColors.warning
                        )
                    }
                }

                // Real UPI Intent Button (shown & enabled ONLY when payer.id == currentUser.uid, recipient != payer, recipient.upiId contains '@', and amount >= 1.0)
                Button(
                    onClick = {
                        if (!hasEnoughMembers || fromMember.id == toMember.id) {
                            onShowMessage("Add at least one friend to the group to settle up.")
                            return@Button
                        }
                        if (numericAmountDouble < 1.0) {
                            onShowMessage("Minimum ₹1.00 required for UPI payment")
                            return@Button
                        }
                        if (!toMember.hasValidUpi) {
                            onShowMessage("Recipient does not have a valid UPI ID containing '@'")
                            return@Button
                        }
                        val formattedUpiAmount = String.format(java.util.Locale.US, "%.2f", numericAmountDouble)
                        val upiUri = Uri.parse("upi://pay").buildUpon()
                            .appendQueryParameter("pa", toMember.upiId.trim())
                            .appendQueryParameter("pn", toMember.name.trim())
                            .appendQueryParameter("am", formattedUpiAmount)
                            .appendQueryParameter("cu", "INR")
                            .appendQueryParameter("tn", note.trim().ifBlank { "Hisaab Settlement" })
                            .build()

                        val upiIntent = Intent(Intent.ACTION_VIEW, upiUri)
                        try {
                            upiPaymentLauncher.launch(upiIntent)
                        } catch (_: Exception) {
                            // If no UPI app is installed on the device/emulator, prompt the user upon return
                            pendingUpiTxnRef = null
                            showAmbiguousUpiConfirmationDialog = true
                        }
                    },
                    enabled = canPayViaUpi,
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
                        text = if (hasEnoughMembers && toMember.hasValidUpi) {
                            "Pay ${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)} via UPI (${toMember.upiId})"
                        } else {
                            "Pay via UPI (Requires recipient UPI ID)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // Separate Record Cash Payment Button
                OutlinedButton(
                    onClick = {
                        if (!hasEnoughMembers || fromMember.id == toMember.id) {
                            onShowMessage("Add at least one friend to the group to settle up.")
                            return@OutlinedButton
                        }
                        if (numericAmountDouble <= 0.0 || numericAmount <= 0L) {
                            onShowMessage("Enter an amount greater than ₹0")
                            return@OutlinedButton
                        }
                        val recorded = onRecordSettlement(
                            currentGroup.id,
                            fromMember.id,
                            toMember.id,
                            numericAmount,
                            "CASH",
                            note,
                            null
                        )
                        onSettlementRecorded(recorded)
                    },
                    enabled = isDistinctTransfer && numericAmountDouble >= 1.0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("record_cash_payment_button"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Icon(imageVector = Icons.Default.CheckCircleOutline, contentDescription = "Record Cash")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Record Cash Payment (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)})",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            } else {
                // Payer is another member (fromMember.id != currentUserId):
                // Hide "Pay via UPI" completely and show "Send Payment Request via WhatsApp" + "Mark Cash Received"
                Button(
                    onClick = {
                        if (!hasEnoughMembers || fromMember.id == toMember.id) {
                            onShowMessage("Add at least one friend to the group to settle up.")
                            return@Button
                        }
                        if (numericAmountDouble <= 0.0) {
                            onShowMessage("Enter an amount greater than ₹0")
                            return@Button
                        }
                        val upiLine = if (toMember.hasValidUpi) {
                            "\nPay via UPI ID: ${toMember.upiId}"
                        } else {
                            ""
                        }
                        val code6 = currentGroup.sixCharInviteCode
                        val requestMsg = "Hi ${fromMember.name}, a friendly reminder from Hisaab (${currentGroup.name}): ${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)} is due to ${toMember.name}.$upiLine\n6-Digit Invite Code: $code6\nTap to join in app: hisaab://join?code=$code6\nDirect APK Download: https://github.com/Aman-bot-coder27/Hisaab/releases/latest/download/app-debug.apk\n— Hisaab kitaab, bina jhagde ke"
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, requestMsg)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Send Payment Request"))
                    },
                    enabled = isDistinctTransfer && numericAmountDouble >= 1.0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("send_payment_request_whatsapp_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = "WhatsApp Request")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Send Payment Request via WhatsApp",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (!hasEnoughMembers || fromMember.id == toMember.id) {
                            onShowMessage("Add at least one friend to the group to settle up.")
                            return@OutlinedButton
                        }
                        if (numericAmountDouble <= 0.0 || numericAmount <= 0L) {
                            onShowMessage("Enter an amount greater than ₹0")
                            return@OutlinedButton
                        }
                        val recorded = onRecordSettlement(
                            currentGroup.id,
                            fromMember.id,
                            toMember.id,
                            numericAmount,
                            "CASH",
                            note,
                            null
                        )
                        onSettlementRecorded(recorded)
                    },
                    enabled = isDistinctTransfer && numericAmountDouble >= 1.0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("mark_cash_received_button"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Icon(imageVector = Icons.Default.CheckCircleOutline, contentDescription = "Mark Cash Received")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Mark Cash Received (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)})",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }

    // Confirmation Dialog when returning from external UPI app with ambiguous status
    if (showAmbiguousUpiConfirmationDialog) {
        AlertDialog(
            onDismissRequest = { showAmbiguousUpiConfirmationDialog = false },
            title = {
                Text("Confirm UPI Payment")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Did your UPI payment of ${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)} to ${toMember.name} (${toMember.upiId}) succeed?"
                    )
                    OutlinedTextField(
                        value = pendingUpiTxnRef ?: "",
                        onValueChange = { pendingUpiTxnRef = it.take(40) },
                        label = { Text("UPI Transaction ID / UTR (Optional)") },
                        placeholder = { Text("e.g. 409283746512") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAmbiguousUpiConfirmationDialog = false
                        val recorded = onRecordSettlement(
                            currentGroup.id,
                            fromMember.id,
                            toMember.id,
                            numericAmount,
                            "UPI",
                            note,
                            pendingUpiTxnRef
                        )
                        onSettlementRecorded(recorded)
                    }
                ) {
                    Text(
                        text = "Yes, Mark Settled",
                        maxLines = 1,
                        softWrap = false
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAmbiguousUpiConfirmationDialog = false
                        onShowMessage("Settlement not recorded.")
                    }
                ) {
                    Text(
                        text = "No, Not Paid",
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        )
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
                    members.forEach { m ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val previousFromId = fromMember.id
                                    fromMemberId = m.id
                                    if (toMember.id == m.id) {
                                        toMemberId = members.firstOrNull { it.id == previousFromId && it.id != m.id }?.id
                                            ?: members.firstOrNull { it.id != m.id }?.id
                                            ?: m.id
                                    }
                                    showFromDialog = false
                                }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(m.name, style = MaterialTheme.typography.titleSmall)
                            if (m.id == fromMember.id) {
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
                    members.forEach { m ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val previousToId = toMember.id
                                    toMemberId = m.id
                                    if (fromMember.id == m.id) {
                                        fromMemberId = members.firstOrNull { it.id == previousToId && it.id != m.id }?.id
                                            ?: members.firstOrNull { it.id != m.id }?.id
                                            ?: m.id
                                    }
                                    showToDialog = false
                                }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (m.hasValidUpi) "${m.name} (${m.upiId})" else "${m.name} (Cash only)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            if (m.id == toMember.id) {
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
                    value = if (settlement.toUpiId.isNotBlank()) "${settlement.toMemberName} (${settlement.toUpiId})" else settlement.toMemberName
                )
                ReceiptRow(label = "Group", value = settlement.groupName)
                ReceiptRow(
                    label = "Reference ID",
                    value = settlement.upiTxId,
                    isMono = true
                )
                ReceiptRow(label = "Date & Time", value = settlement.timestampLabel)
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    val receiptText = "Hisaab Receipt: Paid ${DebtSimplifier.formatRupees(settlement.amount)} to ${settlement.toMemberName} in ${settlement.groupName}. Ref: ${settlement.upiTxId}"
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
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    softWrap = false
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
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    softWrap = false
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
    val members = group.parsedMembers()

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
                        Text(
                            text = "Save group changes",
                            maxLines = 1,
                            softWrap = false
                        )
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
                            text = "MEMBERS & ROLES (${members.size})",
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

                    members.forEachIndexed { idx, member ->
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
                                    val phoneDisplay = formatIndianPhoneDisplay(member.phone)
                                    Text(
                                        text = if (member.isPlaceholder) "Placeholder • Auto-links $phoneDisplay"
                                        else "${member.role} • ${member.upiId.ifBlank { phoneDisplay }}",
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
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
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
                        Text(
                            text = "Export Hisaab (PDF / CSV)",
                            maxLines = 1,
                            softWrap = false
                        )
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
                            text = "Settle all debts in group",
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            softWrap = false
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
                            color = HisaabColors.error,
                            maxLines = 1,
                            softWrap = false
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
