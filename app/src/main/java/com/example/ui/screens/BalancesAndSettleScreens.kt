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
import com.example.ui.theme.LocalHisaabStrings

/**
 * Reusable Stitch-aligned "Pending Payment Verification" Card used across Group Expenses tab,
 * Group Balances tab, and Activity feed.
 */
@Composable
fun PendingPaymentVerificationCard(
    settlement: HisaabSettlement,
    currentUserId: String,
    groupNameLabel: String? = null,
    onApproveSettlement: (String) -> Unit,
    onDisputeSettlement: (String) -> Unit
) {
    val strings = LocalHisaabStrings.current
    val isCurrentUserRecipient = settlement.toMemberId == currentUserId
    val isCashSettlement = settlement.method.equals("CASH", ignoreCase = true)

    HisaabCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_verification_card_${settlement.id}"),
        containerColor = if (settlement.isDisputed) HisaabColors.errorContainer else HisaabColors.surfaceContainerLow,
        borderColor = if (settlement.isDisputed) HisaabColors.error else MaterialTheme.colorScheme.primary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Title Row + Timestamp Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (settlement.isDisputed) Icons.Default.ErrorOutline else Icons.Default.VerifiedUser,
                        contentDescription = "Pending payment verification",
                        tint = if (settlement.isDisputed) HisaabColors.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (settlement.isDisputed) {
                            strings.tr(
                                en = "Disputed Payment Claim",
                                hinglish = "Disputed Payment Claim",
                                hi = "विवादित भुगतान दावा"
                            )
                        } else {
                            strings.tr(
                                en = "Pending Payment Verification",
                                hinglish = "Pending Payment Verification",
                                hi = "लंबित भुगतान सत्यापन"
                            )
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (settlement.isDisputed) HisaabColors.errorContainer else HisaabColors.warningContainer)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = settlement.timestampLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FiraCodeFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (settlement.isDisputed) HisaabColors.error else HisaabColors.warning,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Inner White Claim Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(HisaabColors.surfaceContainerLowest)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isCurrentUserRecipient) {
                            "${settlement.fromMemberName} claims ${DebtSimplifier.formatRupees(settlement.amount)} paid via ${settlement.method}"
                        } else {
                            "${settlement.fromMemberName} → ${settlement.toMemberName}: ${DebtSimplifier.formatRupees(settlement.amount)} via ${settlement.method}"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isCashSettlement) {
                                "Method: Cash (2-Step Verification)"
                            } else {
                                "UTR: ${settlement.cleanUtr.ifBlank { settlement.upiTxId }}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FiraCodeFontFamily,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = groupNameLabel?.takeIf { it.isNotBlank() } ?: settlement.timestampLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (settlement.isPendingVerification && isCurrentUserRecipient) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onApproveSettlement(settlement.id) },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("verify_approve_settlement_${settlement.id}"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HisaabColors.success,
                            contentColor = androidx.compose.ui.graphics.Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = strings.tr(
                                en = "✓ Verify & Approve",
                                hinglish = "✓ Verify & Approve",
                                hi = "✓ सत्यापित करें"
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = { onDisputeSettlement(settlement.id) },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("dispute_settlement_${settlement.id}"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, HisaabColors.error),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = HisaabColors.surfaceContainerLowest,
                            contentColor = HisaabColors.error
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = strings.tr(
                                en = "✕ Dispute / Not Received",
                                hinglish = "✕ Dispute / Not Received",
                                hi = "✕ प्राप्त नहीं हुआ"
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.error,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (settlement.isDisputed) HisaabColors.errorContainer
                            else HisaabColors.warningContainer
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (settlement.isDisputed) {
                            strings.tr(
                                en = "✕ Disputed — Balance not reduced (Check UTR / Cash)",
                                hinglish = "✕ Disputed — Balance kam nahi hua (UTR / Cash check karein)",
                                hi = "✕ विवादित — हिसाब कम नहीं हुआ"
                            )
                        } else {
                            strings.tr(
                                en = "Awaiting ${settlement.toMemberName}'s verification to settle balance",
                                hinglish = "${settlement.toMemberName} ke verify karne ke baad balance kam hoga",
                                hi = "${settlement.toMemberName} द्वारा सत्यापित होने पर हिसाब पूरा होगा"
                            )
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (settlement.isDisputed) HisaabColors.error else HisaabColors.warning,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Screen 12: Group Balances (Simplified Debts Tab inside Group Detail)
 */
@Composable
fun GroupBalancesTabContent(
    group: HisaabGroup,
    currentUserId: String,
    memberNetBalances: List<MemberNetBalance>,
    suggestedSettlements: List<SuggestedSettlement>,
    userBalanceBreakdown: UserGroupBalanceBreakdown = UserGroupBalanceBreakdown(),
    unsettledExpenses: List<UnsettledExpenseItem> = emptyList(),
    groupSettlements: List<HisaabSettlement> = emptyList(),
    onToggleSimplifyDebts: (Boolean) -> Unit,
    onOpenExpenseDetail: (String) -> Unit = {},
    onOpenSettleUp: (fromId: String?, toId: String?, amount: Long?) -> Unit,
    onSendReminder: (targetMemberId: String, memberName: String, amount: Long) -> Unit,
    onApproveSettlement: (String) -> Unit = {},
    onDisputeSettlement: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalHisaabStrings.current
    val members = remember(group) { group.parsedMembers() }
    val pendingOrDisputedSettlements = remember(groupSettlements) {
        groupSettlements.filter { it.isPendingVerification || it.isDisputed }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Separate "You are owed / Aapko Milna Hai (+₹X)" & "You owe / Aapko Dena Hai (−₹Y)" Breakdown Card
        item {
            HisaabCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("balances_milna_dena_summary_card"),
                containerColor = HisaabColors.surfaceContainerLowest
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.tr(
                            en = "YOUR BILL BREAKDOWN (SEPARATE RECEIVABLES & PAYABLES)",
                            hinglish = "AAPKA BILL BREAKDOWN (MILNA AUR DENA ALAG-ALAG)",
                            hi = "आपका बिल विवरण (लेना और देना अलग-अलग)"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(HisaabColors.successContainer)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = strings.youAreOwedLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = HisaabColors.success
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "+${DebtSimplifier.formatRupees(userBalanceBreakdown.milnaHaiTotal)}",
                                style = HisaabMonoTextStyles.CardAmount.copy(fontWeight = FontWeight.Bold),
                                color = HisaabColors.success,
                                modifier = Modifier.testTag("balances_milna_hai_amount")
                            )
                            Text(
                                text = strings.tr(
                                    en = "Bills you paid",
                                    hinglish = "Bills jo aapne pay kiye",
                                    hi = "आपके द्वारा चुकाए गए बिल"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(HisaabColors.errorContainer)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = strings.youOweLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = HisaabColors.error
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "−${DebtSimplifier.formatRupees(userBalanceBreakdown.denaHaiTotal)}",
                                style = HisaabMonoTextStyles.CardAmount.copy(fontWeight = FontWeight.Bold),
                                color = HisaabColors.error,
                                modifier = Modifier.testTag("balances_dena_hai_amount")
                            )
                            Text(
                                text = strings.tr(
                                    en = "Bills others paid",
                                    hinglish = "Bills jo doosron ne pay kiye",
                                    hi = "दूसरों द्वारा चुकाए गए बिल"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 2. Pending UPI / Cash Verification & Disputed Settlements Card
        if (pendingOrDisputedSettlements.isNotEmpty()) {
            item {
                Text(
                    text = strings.tr(
                        en = "PAYMENT VERIFICATION (${pendingOrDisputedSettlements.size})",
                        hinglish = "PAYMENT VERIFICATION (${pendingOrDisputedSettlements.size})",
                        hi = "भुगतान सत्यापन (${pendingOrDisputedSettlements.size})"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(
                pendingOrDisputedSettlements,
                key = { "pending_settlement_${it.id}" }
            ) { settlement ->
                PendingPaymentVerificationCard(
                    settlement = settlement,
                    currentUserId = currentUserId,
                    onApproveSettlement = onApproveSettlement,
                    onDisputeSettlement = onDisputeSettlement
                )
            }
        }

        // 3. Unsettled Bills Individually (Per-Expense Breakdown with Settle button)
        item {
            Text(
                text = strings.tr(
                    en = "UNSETTLED BILLS INDIVIDUALLY (${unsettledExpenses.size})",
                    hinglish = "HAR BILL KA BAAKI HISAAB (${unsettledExpenses.size})",
                    hi = "प्रत्येक बकाया बिल (${unsettledExpenses.size})"
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (unsettledExpenses.isEmpty()) {
            item {
                HisaabCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.tr(
                                en = "No individual unsettled bills pending for you.",
                                hinglish = "Aapka koi bhi bill baaki nahi hai.",
                                hi = "आपका कोई व्यक्तिगत बकाया बिल नहीं है।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(
                unsettledExpenses,
                key = { "unsettled_${it.expense.id}_${it.debtorMember.id}_${it.creditorMember.id}" }
            ) { item ->
                HisaabCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unsettled_bill_card_${item.expense.id}"),
                    onClick = { onOpenExpenseDetail(item.expense.id) }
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
                                text = item.expense.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (item.isCurrentUserCreditor) {
                                    strings.tr(
                                        en = "You paid ${DebtSimplifier.formatRupees(item.expense.amount)} • ${item.debtorMember.name} owes you ${DebtSimplifier.formatRupees(item.unsettledAmount)}",
                                        hinglish = "Aapne ${DebtSimplifier.formatRupees(item.expense.amount)} pay kiya • ${item.debtorMember.name} se ${DebtSimplifier.formatRupees(item.unsettledAmount)} milna hai",
                                        hi = "आपने ${DebtSimplifier.formatRupees(item.expense.amount)} दिए • ${item.debtorMember.name} से ${DebtSimplifier.formatRupees(item.unsettledAmount)} मिलना है"
                                    )
                                } else {
                                    strings.tr(
                                        en = "${item.creditorMember.name} paid ${DebtSimplifier.formatRupees(item.expense.amount)} • You owe ${DebtSimplifier.formatRupees(item.unsettledAmount)}",
                                        hinglish = "${item.creditorMember.name} ne ${DebtSimplifier.formatRupees(item.expense.amount)} pay kiya • Aapko ${DebtSimplifier.formatRupees(item.unsettledAmount)} dena hai",
                                        hi = "${item.creditorMember.name} ने ${DebtSimplifier.formatRupees(item.expense.amount)} दिए • आपको ${DebtSimplifier.formatRupees(item.unsettledAmount)} देना है"
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (item.isCurrentUserCreditor) HisaabColors.success else HisaabColors.error
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Button(
                            onClick = {
                                onOpenSettleUp(
                                    item.debtorMember.id,
                                    item.creditorMember.id,
                                    item.unsettledAmount
                                )
                            },
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("settle_bill_button_${item.expense.id}"),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (item.isCurrentUserDebtor) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                contentColor = if (item.isCurrentUserDebtor) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text(
                                text = "${strings.tr("Settle", "Settle", "चुकाएं")} ${DebtSimplifier.formatRupees(item.unsettledAmount)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // 4. Simplify Debts Toggle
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
                            text = strings.tr(
                                en = "Simplify debts",
                                hinglish = "Simplify debts · Smart Hisaab",
                                hi = "उधार सरल करें · स्मार्ट हिसाब"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.tr(
                                en = "Combines circular group debts into minimum UPI transfers",
                                hinglish = "Group ke ghumavdaar udhaar ko sabse kam UPI transfers mein badalta hai",
                                hi = "समूह के आपसी उधार को कम से कम यूपीआई ट्रांसफर में बदलता है"
                            ),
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

        // 5. Net Suggested Settlements
        item {
            Text(
                text = strings.tr(
                    en = "NET SUGGESTED SETTLEMENTS (${suggestedSettlements.size})",
                    hinglish = "NET SUGGESTED SETTLEMENTS (${suggestedSettlements.size})",
                    hi = "सुझाए गए कुल निपटान (${suggestedSettlements.size})"
                ),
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
                            text = strings.tr(
                                en = "All settled up! (₹0)",
                                hinglish = "Sab hisaab barabar hai! (Settled ₹0)",
                                hi = "सब हिसाब बराबर है! (₹0)"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = HisaabColors.success
                        )
                        Text(
                            text = strings.tr(
                                en = "No pending settlements in ${group.name}.",
                                hinglish = "${group.name} mein koi settlement baaki nahi hai.",
                                hi = "${group.name} में कोई बकाया हिसाब नहीं है।"
                            ),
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
                val youWord = strings.tr("You", "Aap", "आप")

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
                                        text = "${if (isYouPayer) youWord else settlement.fromMember.name} → ${if (isYouReceiver) youWord else settlement.toMember.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = when {
                                            isYouPayer -> "${strings.youOweLabel} (Net)"
                                            isYouReceiver && settlement.fromMember.isPlaceholder -> strings.tr(
                                                en = "${strings.youAreOwedLabel} (Net) • Not on app yet",
                                                hinglish = "${strings.youAreOwedLabel} (Net) • Abhi app par nahi hain",
                                                hi = "${strings.youAreOwedLabel} • अभी ऐप पर नहीं हैं"
                                            )
                                            isYouReceiver -> "${strings.youAreOwedLabel} (Net)"
                                            else -> strings.tr(
                                                en = "3rd party settlement",
                                                hinglish = "Doosre members ka hisaab",
                                                hi = "अन्य सदस्यों का हिसाब"
                                            )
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
                                                "${strings.tr("Settle", "Settle", "चुकाएं")} ${DebtSimplifier.formatRupees(settlement.amount)} via UPI"
                                            } else {
                                                "${strings.tr("Settle", "Settle", "चुकाएं")} ${DebtSimplifier.formatRupees(settlement.amount)}"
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
                                            contentDescription = strings.tr("Remind", "Yaad Dilayein", "याद दिलाएं"),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.tr("Remind", "Yaad Dilayein", "याद दिलाएं"),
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
                                            text = strings.tr("3rd party", "3rd party", "अन्य सदस्य"),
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
                                    text = strings.tr("Record payment →", "Payment record karein →", "भुगतान दर्ज करें →"),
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
                text = strings.tr(
                    en = "NET BALANCE PER MEMBER (ZERO-SUM VERIFIED)",
                    hinglish = "HAR MEMBER KA NET BALANCE (ZERO-SUM VERIFIED)",
                    hi = "प्रत्येक सदस्य का शुद्ध हिसाब"
                ),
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
                    val youSuffix = strings.tr("(You)", "(Aap)", "(आप)")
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
                                        text = if (item.member.id == currentUserId) "${item.member.name} $youSuffix" else item.member.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = when {
                                            item.netAmount > 0L -> "${strings.youAreOwedLabel} (Net)"
                                            item.netAmount < 0L -> "${strings.youOweLabel} (Net)"
                                            else -> strings.settledLabel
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
 * Screen 13: Settle Up (Strict Over-Settlement Cap + 2-Step UPI & 2-Step Cash Verification + UPI Ready ✓ Privacy)
 */
@Composable
fun SettleUpScreen(
    groups: List<HisaabGroup>,
    currentUserId: String,
    initialGroupId: String,
    initialFromMemberId: String?,
    initialToMemberId: String?,
    initialAmount: Long?,
    initialExpenseId: String? = null,
    computeDirectionalOwed: (groupId: String, fromMemberId: String, toMemberId: String) -> Long = { _, _, _ -> 0L },
    onBack: () -> Unit,
    onSettlementRecorded: (HisaabSettlement) -> Unit,
    onRecordSettlement: (
        groupId: String,
        fromMemberId: String,
        toMemberId: String,
        amount: Long,
        method: String,
        note: String,
        upiTransactionRef: String?,
        status: String
    ) -> HisaabSettlement,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalHisaabStrings.current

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

    val fromMember = members.find { it.id == fromMemberId }
        ?: members.firstOrNull()
        ?: GroupMember(id = currentUserId, name = strings.tr("You", "Aap", "आप"))
    val toMember = members.find { it.id == toMemberId && it.id != fromMember.id }
        ?: members.firstOrNull { it.id != fromMember.id }
        ?: GroupMember(
            id = "no_friend_in_group",
            name = strings.tr("No friend added", "Koi dost nahi juda", "कोई दोस्त नहीं जुड़ा"),
            isPlaceholder = true
        )

    val directionalOwedAmount = computeDirectionalOwed(currentGroup.id, fromMember.id, toMember.id)
    val owedBalance = directionalOwedAmount.coerceAtLeast(0L)

    var amountInput by remember {
        val startAmt = if (owedBalance > 0L) {
            (initialAmount ?: owedBalance).coerceIn(0L, owedBalance)
        } else {
            0L
        }
        mutableStateOf(startAmt.toString())
    }
    var hasUsedInitialExplicitAmount by remember { mutableStateOf(false) }

    // Whenever group, payer, or recipient changes, pre-fill ONLY with the exact directional amount payer owes recipient (never abs() across directions, and capped at owedBalance)
    LaunchedEffect(currentGroup.id, fromMember.id, toMember.id, owedBalance) {
        if (!hasUsedInitialExplicitAmount && initialAmount != null &&
            fromMember.id == (initialFromMemberId ?: fromMember.id) &&
            toMember.id == (initialToMemberId ?: toMember.id)
        ) {
            hasUsedInitialExplicitAmount = true
            val dirAmt = computeDirectionalOwed(currentGroup.id, fromMember.id, toMember.id).coerceAtLeast(0L)
            amountInput = (if (dirAmt > 0L) initialAmount.coerceIn(0L, dirAmt) else 0L).toString()
        } else {
            hasUsedInitialExplicitAmount = true
            val dirAmt = computeDirectionalOwed(currentGroup.id, fromMember.id, toMember.id).coerceAtLeast(0L)
            amountInput = dirAmt.toString()
        }
    }

    var note by remember { mutableStateOf("Hisaab Group Settlement") }

    var showGroupDialog by remember { mutableStateOf(false) }
    var showFromDialog by remember { mutableStateOf(false) }
    var showToDialog by remember { mutableStateOf(false) }

    // 2-Step UPI Verification Dialog State
    var showUpiVerificationDialog by remember { mutableStateOf(false) }
    var verifiedActualAmountInput by remember { mutableStateOf("") }
    var utr12DigitInput by remember { mutableStateOf("") }

    val isDistinctTransfer = hasEnoughMembers && fromMember.id != toMember.id
    val numericAmountDouble = amountInput.trim().toDoubleOrNull() ?: 0.0
    val numericAmount = kotlin.math.round(numericAmountDouble).toLong().coerceAtLeast(if (numericAmountDouble >= 1.0) 1L else 0L)
    val isPayerCurrentUser = fromMember.id == currentUserId
    val isZeroOwed = isDistinctTransfer && owedBalance <= 0L
    val isOverSettlement = isDistinctTransfer && owedBalance > 0L && numericAmountDouble > owedBalance.toDouble() + 0.005
    val isValidSettleAmount = isDistinctTransfer && owedBalance > 0L && numericAmountDouble >= 1.0 && !isOverSettlement
    val canPayViaUpi = isValidSettleAmount && isPayerCurrentUser && toMember.hasValidUpi

    // Real Android UPI Intent ActivityResultLauncher — NEVER immediately settles on return!
    // Always opens the 2-Step UPI Verification Dialog requiring exact amount + mandatory 12-digit UTR.
    val upiPaymentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        val (status, returnedTxnRef) = parseUpiActivityResponse(activityResult.data, activityResult.resultCode)
        when (status) {
            UpiResultStatus.FAILURE -> {
                onShowMessage(
                    strings.tr(
                        en = "UPI payment was cancelled or failed in the UPI app.",
                        hinglish = "UPI app mein payment cancel ya fail ho gaya.",
                        hi = "यूपीआई ऐप में भुगतान रद्द या विफल हो गया।"
                    )
                )
            }
            UpiResultStatus.SUCCESS, UpiResultStatus.AMBIGUOUS -> {
                verifiedActualAmountInput = amountInput
                val digitsOnlyRef = returnedTxnRef?.filter { it.isDigit() }?.take(12) ?: ""
                utr12DigitInput = if (digitsOnlyRef.length == 12) digitsOnlyRef else ""
                showUpiVerificationDialog = true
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
            title = strings.settleUpLabel,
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
                            text = if (fromMember.id == currentUserId) {
                                strings.tr("You (Payer)", "Aap (Payer)", "आप (देने वाले)")
                            } else {
                                fromMember.name
                            },
                            style = MaterialTheme.typography.titleSmall,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.tr("Tap to change", "Badalne ke liye tap karein", "बदलने के लिए टैप करें"),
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
                            text = if (toMember.hasValidUpi) {
                                strings.tr("UPI / CASH", "UPI / CASH", "यूपीआई / नकद")
                            } else {
                                strings.tr("CASH ONLY", "SIRF CASH", "केवल नकद")
                            },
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
                            text = if (toMember.id == currentUserId) {
                                strings.tr("You (Recipient)", "Aap (Recipient)", "आप (पाने वाले)")
                            } else {
                                toMember.name
                            },
                            style = MaterialTheme.typography.titleSmall,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        // Privacy & Clean UI: never display raw UPI ID; show "UPI Ready ✓" instead
                        Text(
                            text = if (toMember.hasValidUpi) {
                                "UPI Ready ✓"
                            } else {
                                strings.tr("No UPI ID yet", "Abhi UPI ID nahi hai", "अभी यूपीआई आईडी नहीं है")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (toMember.hasValidUpi) HisaabColors.success else HisaabColors.warning,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("recipient_upi_ready_badge")
                        )
                    }
                }
            }

            // Directional Zero-Owed Info Banner (e.g., "You don't owe Ganesh Meghwal anything" / "Koi hisaab baaki nahi hai")
            if (isZeroOwed) {
                val reverseOwed = computeDirectionalOwed(currentGroup.id, toMember.id, fromMember.id)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(HisaabColors.surfaceContainerHigh)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                        .padding(12.dp)
                        .testTag("directional_zero_owed_banner")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = strings.tr(
                                en = "Koi hisaab baaki nahi hai · No balance owed to settle",
                                hinglish = "Koi hisaab baaki nahi hai",
                                hi = "कोई हिसाब बाकी नहीं है"
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.error
                        )
                        Text(
                            text = if (fromMember.id == currentUserId) {
                                strings.tr(
                                    en = "You don't owe ${toMember.name} anything",
                                    hinglish = "Aapko ${toMember.name} ko kuch nahi dena hai",
                                    hi = "आपको ${toMember.name} को कुछ नहीं देना है"
                                )
                            } else {
                                val targetLabel = if (toMember.id == currentUserId) strings.tr("you", "aapko", "आपको") else toMember.name
                                strings.tr(
                                    en = "${fromMember.name} doesn't owe $targetLabel anything",
                                    hinglish = "${fromMember.name} ko $targetLabel kuch nahi dena hai",
                                    hi = "${fromMember.name} को $targetLabel कुछ नहीं देना है"
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (reverseOwed > 0L) {
                            Text(
                                text = if (toMember.id == currentUserId) {
                                    strings.tr(
                                        en = "You actually owe ${fromMember.name} ${DebtSimplifier.formatRupees(reverseOwed)}.",
                                        hinglish = "Asal mein aapko ${fromMember.name} ko ${DebtSimplifier.formatRupees(reverseOwed)} dena hai.",
                                        hi = "असल में आपको ${fromMember.name} को ${DebtSimplifier.formatRupees(reverseOwed)} देना है।"
                                    )
                                } else {
                                    val targetLabel = if (fromMember.id == currentUserId) strings.tr("you", "aapko", "आपको") else fromMember.name
                                    strings.tr(
                                        en = "${toMember.name} actually owes $targetLabel ${DebtSimplifier.formatRupees(reverseOwed)}. Tap Payer/Recipient above to switch direction.",
                                        hinglish = "Asal mein ${toMember.name} se $targetLabel ${DebtSimplifier.formatRupees(reverseOwed)} milna hai. Upar tap karke direction badlein.",
                                        hi = "असल में ${toMember.name} से $targetLabel ${DebtSimplifier.formatRupees(reverseOwed)} मिलना है। दिशा बदलने के लिए ऊपर टैप करें।"
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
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
                            text = strings.tr("GROUP", "GROUP", "समूह"),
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.amountToSettleLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${strings.tr("Baaki", "Baaki", "बकाया")}: ${DebtSimplifier.formatRupees(owedBalance)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FiraCodeFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (owedBalance > 0L) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
                        enabled = owedBalance > 0L && hasEnoughMembers,
                        isError = isOverSettlement || isZeroOwed,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settle_amount_input"),
                        textStyle = HisaabMonoTextStyles.HeroDisplay.copy(
                            color = if (owedBalance > 0L && !isOverSettlement) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        prefix = {
                            Text(
                                text = "₹ ",
                                style = HisaabMonoTextStyles.HeroDisplay,
                                color = if (owedBalance > 0L && !isOverSettlement) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(8.dp)
                    )

                    // Stitch Over-Settlement Lock Pill: "Max due: ₹{owedBalance} (Over-settlement locked)"
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(HisaabColors.surfaceContainerHigh)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("over_settlement_lock_pill"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Over-settlement locked",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Max due: ${DebtSimplifier.formatRupees(owedBalance)} (Over-settlement locked)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FiraCodeFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isZeroOwed) {
                        Text(
                            text = strings.tr(
                                en = "Koi hisaab baaki nahi hai",
                                hinglish = "Koi hisaab baaki nahi hai",
                                hi = "कोई हिसाब बाकी नहीं है"
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.error,
                            modifier = Modifier.testTag("zero_balance_input_error")
                        )
                    } else if (isOverSettlement) {
                        Text(
                            text = strings.tr(
                                en = "Baaki ${DebtSimplifier.formatRupees(owedBalance)} se zyada settle nahi kar sakte",
                                hinglish = "Baaki ${DebtSimplifier.formatRupees(owedBalance)} se zyada settle nahi kar sakte",
                                hi = "बाकी ${DebtSimplifier.formatRupees(owedBalance)} से ज़्यादा हिसाब नहीं चुका सकते"
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.error,
                            modifier = Modifier.testTag("over_settlement_cap_error")
                        )
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(60) },
                        enabled = owedBalance > 0L && hasEnoughMembers,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settle_note_input"),
                        label = {
                            Text(
                                strings.tr(
                                    en = "Payment Note (included in UPI remarks)",
                                    hinglish = "Payment Note (UPI remarks mein dikhega)",
                                    hi = "भुगतान नोट (यूपीआई रिमार्क्स में शामिल)"
                                )
                            )
                        },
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
                        text = strings.tr(
                            en = "Add at least one friend to the group to settle up.",
                            hinglish = "Hisaab settle karne ke liye group mein kam se kam ek dost jodein.",
                            hi = "हिसाब चुकाने के लिए समूह में कम से कम एक दोस्त जोड़ें।"
                        ),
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
                                strings.tr(
                                    en = "${toMember.name} is not registered on Hisaab yet (no UPI ID). Pay via UPI will automatically unlock once they sign in with ${formatIndianPhoneDisplay(toMember.phone)} and add their UPI ID. You can still record a Cash payment below.",
                                    hinglish = "${toMember.name} abhi Hisaab par registered nahi hain (no UPI ID). Jab woh ${formatIndianPhoneDisplay(toMember.phone)} se sign in karke UPI ID daalenge toh Pay via UPI chalu ho jayega. Aap neeche Cash payment record kar sakte hain.",
                                    hi = "${toMember.name} अभी हिसाब पर पंजीकृत नहीं हैं (कोई यूपीआई आईडी नहीं)। जब वे ${formatIndianPhoneDisplay(toMember.phone)} से साइन इन करके अपनी यूपीआई आईडी जोड़ेंगे तो यूपीआई भुगतान चालू हो जाएगा। आप नीचे नकद भुगतान दर्ज कर सकते हैं।"
                                )
                            } else {
                                strings.tr(
                                    en = "${toMember.name} has not added a valid UPI ID (containing '@') in their profile yet. You can record a Cash payment below.",
                                    hinglish = "${toMember.name} ne abhi apni profile mein valid UPI ID ('@' wali) nahi daali hai. Aap neeche Cash payment record kar sakte hain.",
                                    hi = "${toMember.name} ने अभी अपनी प्रोफ़ाइल में मान्य यूपीआई आईडी ('@' वाली) नहीं जोड़ी है। आप नीचे नकद भुगतान दर्ज कर सकते हैं।"
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = HisaabColors.warning
                        )
                    }
                }

                // Real UPI Intent Button (Hides raw UPI ID -> shows "UPI Ready ✓")
                Button(
                    onClick = {
                        if (!hasEnoughMembers || fromMember.id == toMember.id) {
                            onShowMessage(
                                strings.tr(
                                    en = "Add at least one friend to the group to settle up.",
                                    hinglish = "Hisaab settle karne ke liye group mein kam se kam ek dost jodein.",
                                    hi = "हिसाब चुकाने के लिए समूह में कम से कम एक दोस्त जोड़ें।"
                                )
                            )
                            return@Button
                        }
                        if (owedBalance <= 0L) {
                            onShowMessage("Koi hisaab baaki nahi hai")
                            return@Button
                        }
                        if (isOverSettlement) {
                            onShowMessage("Baaki ${DebtSimplifier.formatRupees(owedBalance)} se zyada settle nahi kar sakte")
                            return@Button
                        }
                        if (numericAmountDouble < 1.0) {
                            onShowMessage(
                                strings.tr(
                                    en = "Minimum ₹1.00 required for UPI payment",
                                    hinglish = "UPI payment ke liye kam se kam ₹1.00 hona chahiye",
                                    hi = "यूपीआई भुगतान के लिए कम से कम ₹1.00 आवश्यक है"
                                )
                            )
                            return@Button
                        }
                        if (!toMember.hasValidUpi) {
                            onShowMessage(
                                strings.tr(
                                    en = "Recipient does not have a valid UPI ID containing '@'",
                                    hinglish = "Recipient ke paas '@' wali valid UPI ID nahi hai",
                                    hi = "प्राप्तकर्ता के पास '@' वाली मान्य यूपीआई आईडी नहीं है"
                                )
                            )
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
                            verifiedActualAmountInput = amountInput
                            utr12DigitInput = ""
                            showUpiVerificationDialog = true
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
                            strings.tr(
                                en = "Pay ${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)} via UPI (UPI Ready ✓)",
                                hinglish = "UPI se ${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)} Pay karein (UPI Ready ✓)",
                                hi = "यूपीआई से ${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)} चुकाएं (UPI Ready ✓)"
                            )
                        } else {
                            strings.tr(
                                en = "Pay via UPI (Requires recipient UPI ID)",
                                hinglish = "Pay via UPI (Recipient ki UPI ID chahiye)",
                                hi = "यूपीआई से भुगतान करें (प्राप्तकर्ता की यूपीआई आईडी आवश्यक)"
                            )
                        },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // Separate Record Cash Payment Button (2-Step Cash Verification for registered users; instant for Placeholder)
                OutlinedButton(
                    onClick = {
                        if (!hasEnoughMembers || fromMember.id == toMember.id) {
                            onShowMessage(
                                strings.tr(
                                    en = "Add at least one friend to the group to settle up.",
                                    hinglish = "Hisaab settle karne ke liye group mein kam se kam ek dost jodein.",
                                    hi = "हिसाब चुकाने के लिए समूह में कम से कम एक दोस्त जोड़ें।"
                                )
                            )
                            return@OutlinedButton
                        }
                        if (owedBalance <= 0L) {
                            onShowMessage("Koi hisaab baaki nahi hai")
                            return@OutlinedButton
                        }
                        if (isOverSettlement) {
                            onShowMessage("Baaki ${DebtSimplifier.formatRupees(owedBalance)} se zyada settle nahi kar sakte")
                            return@OutlinedButton
                        }
                        if (numericAmountDouble <= 0.0 || numericAmount <= 0L) {
                            onShowMessage(
                                strings.tr(
                                    en = "Enter an amount greater than ₹0",
                                    hinglish = "₹0 se bada amount daalein",
                                    hi = "₹0 से अधिक राशि दर्ज करें"
                                )
                            )
                            return@OutlinedButton
                        }
                        val cashStatus = if (toMember.isPlaceholder) "VERIFIED" else "PENDING_VERIFICATION"
                        val cashRef = if (toMember.isPlaceholder) "PLACEHOLDER_CASH/${System.currentTimeMillis() % 1000000}" else null
                        val recorded = onRecordSettlement(
                            currentGroup.id,
                            fromMember.id,
                            toMember.id,
                            numericAmount,
                            "CASH",
                            note,
                            cashRef,
                            cashStatus
                        )
                        onSettlementRecorded(recorded)
                    },
                    enabled = isValidSettleAmount,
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
                        text = if (toMember.isPlaceholder) {
                            strings.tr(
                                en = "Record Cash (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)}) · Recorded (Placeholder)",
                                hinglish = "Cash Record Karein (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)}) · Recorded (Placeholder)",
                                hi = "नकद दर्ज करें (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)}) · Recorded (Placeholder)"
                            )
                        } else {
                            strings.tr(
                                en = "Record Cash Payment (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)})",
                                hinglish = "Cash Payment Record Karein (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)})",
                                hi = "नकद भुगतान दर्ज करें (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)})"
                            )
                        },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (hasEnoughMembers && !toMember.isPlaceholder) {
                    Text(
                        text = strings.tr(
                            en = "2-Step Cash Verification: Group balance updates after ${toMember.name} taps 'Confirm Cash Received' in their app.",
                            hinglish = "2-Step Cash Verification: Jab ${toMember.name} apne app mein 'Confirm Cash Received' dabayenge tab group balance kam hoga.",
                            hi = "2-चरणीय नकद सत्यापन: जब ${toMember.name} अपने ऐप में 'नकद प्राप्ति की पुष्टि करें' दबाएंगे तब समूह का हिसाब अपडेट होगा।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // Payer is another member (fromMember.id != currentUserId)
                Button(
                    onClick = {
                        if (!hasEnoughMembers || fromMember.id == toMember.id) {
                            onShowMessage(
                                strings.tr(
                                    en = "Add at least one friend to the group to settle up.",
                                    hinglish = "Hisaab settle karne ke liye group mein kam se kam ek dost jodein.",
                                    hi = "हिसाब चुकाने के लिए समूह में कम से कम एक दोस्त जोड़ें।"
                                )
                            )
                            return@Button
                        }
                        if (owedBalance <= 0L) {
                            onShowMessage("Koi hisaab baaki nahi hai")
                            return@Button
                        }
                        if (isOverSettlement) {
                            onShowMessage("Baaki ${DebtSimplifier.formatRupees(owedBalance)} se zyada settle nahi kar sakte")
                            return@Button
                        }
                        val code6 = currentGroup.sixCharInviteCode
                        val requestMsg = "Hi ${fromMember.name}, a friendly reminder from Hisaab (${currentGroup.name}): ${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)} is due to ${toMember.name}.\n6-Digit Invite Code: $code6\nTap to join in app: hisaab://join?code=$code6\nDirect APK Download: https://github.com/Aman-bot-coder27/Hisaab/releases/latest/download/app-debug.apk\n— Hisaab kitaab, bina jhagde ke"
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, requestMsg)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Send Payment Request"))
                    },
                    enabled = isValidSettleAmount,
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
                        text = strings.tr(
                            en = "Send Payment Request via WhatsApp",
                            hinglish = "WhatsApp par Payment Request Bhejein",
                            hi = "व्हाट्सएप पर भुगतान अनुरोध भेजें"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (!hasEnoughMembers || fromMember.id == toMember.id) {
                            onShowMessage(
                                strings.tr(
                                    en = "Add at least one friend to the group to settle up.",
                                    hinglish = "Hisaab settle karne ke liye group mein kam se kam ek dost jodein.",
                                    hi = "हिसाब चुकाने के लिए समूह में कम से कम एक दोस्त जोड़ें।"
                                )
                            )
                            return@OutlinedButton
                        }
                        if (owedBalance <= 0L) {
                            onShowMessage("Koi hisaab baaki nahi hai")
                            return@OutlinedButton
                        }
                        if (isOverSettlement) {
                            onShowMessage("Baaki ${DebtSimplifier.formatRupees(owedBalance)} se zyada settle nahi kar sakte")
                            return@OutlinedButton
                        }
                        // If the current user IS the recipient confirming cash received directly, or recording for a placeholder recipient, mark VERIFIED; otherwise PENDING_VERIFICATION
                        val cashStatus = if (toMember.id == currentUserId || toMember.isPlaceholder) "VERIFIED" else "PENDING_VERIFICATION"
                        val cashRef = if (toMember.isPlaceholder) "PLACEHOLDER_CASH/${System.currentTimeMillis() % 1000000}" else null
                        val recorded = onRecordSettlement(
                            currentGroup.id,
                            fromMember.id,
                            toMember.id,
                            numericAmount,
                            "CASH",
                            note,
                            cashRef,
                            cashStatus
                        )
                        onSettlementRecorded(recorded)
                    },
                    enabled = isValidSettleAmount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("mark_cash_received_button"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Icon(imageVector = Icons.Default.CheckCircleOutline, contentDescription = "Confirm Cash Received")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (toMember.id == currentUserId) {
                            strings.tr(
                                en = "Confirm Cash Received (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)})",
                                hinglish = "Confirm Cash Received (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)})",
                                hi = "नकद प्राप्ति की पुष्टि करें (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)})"
                            )
                        } else if (toMember.isPlaceholder) {
                            strings.tr(
                                en = "Record Cash (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)}) · Recorded (Placeholder)",
                                hinglish = "Cash Record (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)}) · Recorded (Placeholder)",
                                hi = "नकद दर्ज करें (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)}) · Recorded (Placeholder)"
                            )
                        } else {
                            strings.tr(
                                en = "Record Cash Payment (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)})",
                                hinglish = "Cash Payment Record Karein (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)})",
                                hi = "नकद भुगतान दर्ज करें (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)})"
                            )
                        },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }

    // 2-Step UPI Verification Dialog (Mandatory 12-Digit UTR + Exact Actual Amount Transferred <= owedBalance)
    if (showUpiVerificationDialog) {
        val verifiedAmtDouble = verifiedActualAmountInput.trim().toDoubleOrNull() ?: 0.0
        val verifiedAmtLong = kotlin.math.round(verifiedAmtDouble).toLong().coerceAtLeast(if (verifiedAmtDouble >= 1.0) 1L else 0L)
        val isVerifiedOverOwed = owedBalance > 0L && verifiedAmtDouble > owedBalance.toDouble() + 0.005
        val isValid12DigitUtr = utr12DigitInput.length == 12 && utr12DigitInput.all { it.isDigit() }
        val canSubmitUpiVerification = isValid12DigitUtr && verifiedAmtDouble >= 1.0 && !isVerifiedOverOwed && owedBalance > 0L

        AlertDialog(
            onDismissRequest = { showUpiVerificationDialog = false },
            title = {
                Text(
                    strings.tr(
                        en = "2-Step UPI Payment Verification",
                        hinglish = "2-Step UPI Payment Verification",
                        hi = "2-चरणीय यूपीआई भुगतान सत्यापन"
                    )
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.tr(
                            en = "To prevent fake or partial settlement claims, enter the exact amount you transferred to ${toMember.name} (UPI Ready ✓) and the 12-digit UPI UTR / Transaction Reference Number.",
                            hinglish = "Galat ya adhure settlement se bachne ke liye, ${toMember.name} (UPI Ready ✓) ko bheja gaya exact amount aur 12-digit UPI UTR / Reference Number daalein.",
                            hi = "गलत या अधूरे भुगतान दावों को रोकने के लिए, ${toMember.name} (UPI Ready ✓) को भेजी गई सटीक राशि और 12-अंकीय यूपीआई UTR नंबर दर्ज करें।"
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )

                    OutlinedTextField(
                        value = verifiedActualAmountInput,
                        onValueChange = { raw ->
                            val filtered = raw.filter { ch -> ch.isDigit() || ch == '.' }
                            if (filtered.count { ch -> ch == '.' } <= 1) {
                                verifiedActualAmountInput = filtered.take(10)
                            }
                        },
                        isError = isVerifiedOverOwed,
                        label = {
                            Text(
                                strings.tr(
                                    en = "Exact Actual Amount Transferred (Max ${DebtSimplifier.formatRupees(owedBalance)})",
                                    hinglish = "Asli Transferred Amount (Max ${DebtSimplifier.formatRupees(owedBalance)})",
                                    hi = "भेजी गई सटीक राशि (अधिकतम ${DebtSimplifier.formatRupees(owedBalance)})"
                                )
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upi_verify_actual_amount_input"),
                        shape = RoundedCornerShape(8.dp)
                    )

                    if (isVerifiedOverOwed) {
                        Text(
                            text = "Baaki ${DebtSimplifier.formatRupees(owedBalance)} se zyada settle nahi kar sakte",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.error
                        )
                    }

                    OutlinedTextField(
                        value = utr12DigitInput,
                        onValueChange = { raw ->
                            utr12DigitInput = raw.filter { it.isDigit() }.take(12)
                        },
                        label = {
                            Text(
                                strings.tr(
                                    en = "Mandatory 12-Digit UPI UTR (${utr12DigitInput.length}/12)",
                                    hinglish = "12-Digit UPI UTR Zaroori (${utr12DigitInput.length}/12)",
                                    hi = "अनिवार्य 12-अंकीय यूपीआई UTR (${utr12DigitInput.length}/12)"
                                )
                            )
                        },
                        placeholder = { Text("e.g. 409283746512") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upi_verify_12digit_utr_input"),
                        shape = RoundedCornerShape(8.dp)
                    )

                    Text(
                        text = strings.tr(
                            en = "Note: Group balance will stay unchanged until ${toMember.name} taps 'Verify & Approve' in their app.",
                            hinglish = "Note: Jab tak ${toMember.name} apne app mein 'Verify & Approve' nahi karte, group balance kam nahi hoga.",
                            hi = "नोट: जब तक ${toMember.name} अपने ऐप में 'सत्यापित और स्वीकृत करें' नहीं दबाते, समूह का हिसाब नहीं बदलेगा।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = HisaabColors.warning
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUpiVerificationDialog = false
                        val recorded = onRecordSettlement(
                            currentGroup.id,
                            fromMember.id,
                            toMember.id,
                            verifiedAmtLong,
                            "UPI",
                            note,
                            utr12DigitInput,
                            "PENDING_VERIFICATION"
                        )
                        onSettlementRecorded(recorded)
                    },
                    enabled = canSubmitUpiVerification,
                    modifier = Modifier.testTag("submit_upi_verification_button")
                ) {
                    Text(
                        text = strings.tr(
                            en = "Submit for Verification",
                            hinglish = "Verification ke liye Submit karein",
                            hi = "सत्यापन के लिए जमा करें"
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showUpiVerificationDialog = false
                        onShowMessage(
                            strings.tr(
                                en = "UPI settlement not submitted.",
                                hinglish = "UPI settlement submit nahi kiya gaya.",
                                hi = "यूपीआई भुगतान जमा नहीं किया गया।"
                            )
                        )
                    }
                ) {
                    Text(
                        text = strings.tr(
                            en = "Cancel / Not Paid",
                            hinglish = "Cancel / Payment Nahi Hua",
                            hi = "रद्द करें / भुगतान नहीं हुआ"
                        ),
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
            title = { Text(strings.tr("Select Group", "Group Chunein", "समूह चुनें")) },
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
                TextButton(onClick = { showGroupDialog = false }) {
                    Text(strings.tr("Close", "Band Karein", "बंद करें"))
                }
            }
        )
    }

    if (showFromDialog) {
        AlertDialog(
            onDismissRequest = { showFromDialog = false },
            title = { Text(strings.tr("Select Payer (From)", "Payer Chunein (Kaun de raha hai)", "देने वाला चुनें")) },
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
                TextButton(onClick = { showFromDialog = false }) {
                    Text(strings.tr("Close", "Band Karein", "बंद करें"))
                }
            }
        )
    }

    if (showToDialog) {
        AlertDialog(
            onDismissRequest = { showToDialog = false },
            title = { Text(strings.tr("Select Recipient (To)", "Recipient Chunein (Kisko mil raha hai)", "प्राप्तकर्ता चुनें")) },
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
                                text = if (m.hasValidUpi) {
                                    "${m.name} (UPI Ready ✓)"
                                } else {
                                    "${m.name} (${strings.tr("Cash only", "Sirf Cash", "केवल नकद")})"
                                },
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
                TextButton(onClick = { showToDialog = false }) {
                    Text(strings.tr("Close", "Band Karein", "बंद करें"))
                }
            }
        )
    }
}

/**
 * Screen 14: Payment Receipt (Right-Aligned Rows + UPI Ready ✓ Privacy + Placeholder Badge)
 */
@Composable
fun PaymentReceiptScreen(
    settlement: HisaabSettlement,
    onBackToGroup: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalHisaabStrings.current
    val isPending = settlement.isPendingVerification
    val isDisputed = settlement.isDisputed
    val isPlaceholderCash = settlement.isPlaceholderInstantSettlement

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
                        .background(
                            when {
                                isDisputed -> HisaabColors.errorContainer
                                isPending -> HisaabColors.warningContainer
                                else -> MaterialTheme.colorScheme.secondaryContainer
                            }
                        )
                        .border(
                            1.dp,
                            when {
                                isDisputed -> HisaabColors.error
                                isPending -> HisaabColors.warning
                                else -> MaterialTheme.colorScheme.secondary
                            },
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isDisputed -> Icons.Default.ErrorOutline
                            isPending -> Icons.Default.HourglassTop
                            else -> Icons.Default.Verified
                        },
                        contentDescription = "Settlement Status",
                        tint = when {
                            isDisputed -> HisaabColors.error
                            isPending -> HisaabColors.warning
                            else -> MaterialTheme.colorScheme.secondary
                        },
                        modifier = Modifier.size(36.dp)
                    )
                }

                Text(
                    text = when {
                        isDisputed -> strings.tr("Payment Disputed", "Payment Disputed", "भुगतान विवादित")
                        isPending && settlement.method.equals("CASH", ignoreCase = true) ->
                            strings.tr("Cash Recorded (Pending Confirmation)", "Cash Recorded (Pending Confirmation)", "नकद दर्ज (पुष्टि बाकी)")
                        isPending ->
                            strings.tr("UPI Submitted (${settlement.method})", "UPI Submitted (${settlement.method})", "यूपीआई जमा किया गया (${settlement.method})")
                        else ->
                            strings.tr("Settled via ${settlement.method}", "${settlement.method} se Settled", "${settlement.method} द्वारा चुकाया गया")
                    },
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    color = when {
                        isDisputed -> HisaabColors.error
                        isPending -> HisaabColors.warning
                        else -> MaterialTheme.colorScheme.secondary
                    }
                )

                RupeeText(
                    amount = settlement.amount,
                    style = HisaabMonoTextStyles.HeroDisplay,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            when {
                                isDisputed -> HisaabColors.errorContainer
                                isPending -> HisaabColors.warningContainer
                                else -> HisaabColors.successContainer
                            }
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = when {
                            isDisputed -> strings.tr("Disputed · Wrong Amount", "Disputed · Galat Amount", "विवादित · गलत राशि")
                            isPending && settlement.method.equals("CASH", ignoreCase = true) ->
                                strings.tr("Pending 'Confirm Cash Received'", "Pending 'Confirm Cash Received'", "नकद प्राप्ति पुष्टि बाकी")
                            isPending ->
                                strings.tr("Pending Recipient Verification", "Pending Recipient Verification", "प्राप्तकर्ता सत्यापन बाकी")
                            isPlaceholderCash ->
                                strings.tr("Recorded (Placeholder)", "Recorded (Placeholder)", "दर्ज किया गया (प्लेसहोल्डर)")
                            else ->
                                strings.tr("Settled · Balance Updated", "Settled · Hisaab Updated", "चुकाया गया · हिसाब अपडेट हुआ")
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = when {
                            isDisputed -> HisaabColors.error
                            isPending -> HisaabColors.warning
                            else -> HisaabColors.success
                        }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(6.dp))

                ReceiptRow(label = strings.tr("Paid By", "Kisne Diya", "भुगतानकर्ता"), value = settlement.fromMemberName)
                ReceiptRow(
                    label = strings.tr("Paid To", "Kisko Mila", "प्राप्तकर्ता"),
                    value = if (settlement.toUpiId.isNotBlank()) "${settlement.toMemberName} (UPI Ready ✓)" else settlement.toMemberName
                )
                ReceiptRow(label = strings.tr("Group", "Group", "समूह"), value = settlement.groupName)
                ReceiptRow(
                    label = strings.tr("12-Digit UTR / Ref", "12-Digit UTR / Ref", "12-अंकीय UTR / संदर्भ"),
                    value = settlement.cleanUtr.ifBlank { settlement.upiTxId },
                    isMono = true
                )
                ReceiptRow(label = strings.tr("Date & Time", "Tareekh aur Samay", "तारीख और समय"), value = settlement.timestampLabel)
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    val statusTag = if (isPending) " (Pending Verification)" else ""
                    val receiptText = "Hisaab Receipt$statusTag: Paid ${DebtSimplifier.formatRupees(settlement.amount)} to ${settlement.toMemberName} in ${settlement.groupName}. Ref: ${settlement.cleanUtr.ifBlank { settlement.upiTxId }}"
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
                    text = strings.tr(
                        en = "Share receipt on WhatsApp",
                        hinglish = "WhatsApp par receipt share karein",
                        hi = "व्हाट्सएप पर रसीद साझा करें"
                    ),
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
                    text = strings.tr("Back to group", "Group par wapas jayein", "समूह पर वापस जाएं"),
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
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
            textAlign = TextAlign.End,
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
 * Screen 19: Group Settings & Members (All-Member PDF Statement Download + Admin-Only History/Group Deletion)
 */
@Composable
fun GroupSettingsScreen(
    group: HisaabGroup,
    currentUserId: String = "",
    myNetBalance: Long,
    exportCsvText: String,
    onBack: () -> Unit,
    onSaveGroupSettings: (name: String, iconName: String, simplifyDebts: Boolean) -> Unit,
    onOpenAddMembers: () -> Unit,
    onRemoveMember: (String) -> Unit,
    onSettleAllAndArchive: () -> Unit,
    onLeaveGroup: () -> Unit,
    onDownloadGroupPdf: () -> Unit = {},
    onClearGroupHistoryAdmin: () -> Unit = {},
    onDeleteGroupAdmin: () -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalHisaabStrings.current
    var groupName by remember(group.name) { mutableStateOf(group.name) }
    var selectedIcon by remember(group.iconName) { mutableStateOf(group.iconName) }
    var simplifyDebts by remember(group.simplifyDebts) { mutableStateOf(group.simplifyDebts) }

    var showConfirmClearHistoryDialog by remember { mutableStateOf(false) }
    var showConfirmDeleteGroupDialog by remember { mutableStateOf(false) }

    val icons = listOf("flight_takeoff", "home", "local_cafe", "celebration", "directions_car")
    val members = group.parsedMembers()
    val isGroupAdmin = group.ownerId.isBlank() || group.ownerId == currentUserId

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HisaabTopBar(
            title = strings.tr("Group Settings & Members", "Group Settings & Members", "समूह सेटिंग्स और सदस्य"),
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
                        text = strings.tr("GROUP IDENTITY", "GROUP IDENTITY", "समूह की पहचान"),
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
                        label = { Text(strings.tr("Group Name", "Group ka Naam", "समूह का नाम")) },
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
                                text = strings.tr("Simplify group debts", "Group debts simplify karein", "समूह के उधार सरल करें"),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = strings.tr(
                                    en = "Automatically minimize number of UPI transfers",
                                    hinglish = "UPI transfers ki sankhya apne aap kam karein",
                                    hi = "यूपीआई ट्रांसफर की संख्या स्वचालित रूप से कम करें"
                                ),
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
                            text = strings.tr("Save group changes", "Group changes save karein", "समूह परिवर्तन सहेजें"),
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
                            text = strings.tr(
                                en = "MEMBERS & ROLES (${members.size})",
                                hinglish = "MEMBERS & ROLES (${members.size})",
                                hi = "सदस्य और भूमिकाएं (${members.size})"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = strings.tr("+ Add member", "+ Member jodein", "+ सदस्य जोड़ें"),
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
                                        text = if (member.isPlaceholder) {
                                            strings.tr(
                                                en = "Placeholder • Auto-links $phoneDisplay",
                                                hinglish = "Placeholder • Auto-links $phoneDisplay",
                                                hi = "प्लेसहोल्डर • $phoneDisplay से स्वतः जुड़ेगा"
                                            )
                                        } else if (member.hasValidUpi) {
                                            "${member.role} • UPI Ready ✓"
                                        } else {
                                            "${member.role} • $phoneDisplay"
                                        },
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
                                    text = if (member.id == group.ownerId || member.role.equals("Admin", ignoreCase = true)) "Admin" else member.role,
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

            // PDF Statement & Export Actions (Available to ALL group members anytime)
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.tr(
                            en = "PDF STATEMENT & GROUP ACTIONS (ALL MEMBERS)",
                            hinglish = "PDF STATEMENT & GROUP ACTIONS (SABHI MEMBERS)",
                            hi = "पीडीएफ विवरण और समूह कार्रवाइयां (सभी सदस्य)"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = onDownloadGroupPdf,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("download_group_pdf_statement_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    ) {
                        Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = "Download PDF")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.tr(
                                en = "Download Group PDF Statement",
                                hinglish = "Download Group PDF Statement",
                                hi = "समूह पीडीएफ विवरण डाउनलोड करें"
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Hisaab Summary - ${group.name}")
                                putExtra(Intent.EXTRA_TEXT, exportCsvText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Clean WhatsApp Summary"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_group_hisaab_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = "Share Summary")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.tr(
                                en = "Share Clean WhatsApp Summary",
                                hinglish = "Clean WhatsApp Summary Share Karein",
                                hi = "व्हाट्सएप सारांश साझा करें"
                            ),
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
                            text = strings.tr("Settle all debts in group", "Group ka saara hisaab settle karein", "समूह के सभी उधार चुकाएं"),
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
                            text = strings.tr("Leave group", "Group chhodein", "समूह छोड़ें"),
                            color = HisaabColors.error,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Text(
                        text = strings.tr(
                            en = "Note: You can only leave the group when your balance is ₹0 settled. (Your current balance: ${DebtSimplifier.formatSignedRupees(myNetBalance)})",
                            hinglish = "Note: Sirf ₹0 settled balance par hi group chhod sakte hain. (Your current balance: ${DebtSimplifier.formatSignedRupees(myNetBalance)})",
                            hi = "नोट: केवल ₹0 बराबर हिसाब होने पर ही आप समूह छोड़ सकते हैं। (आपका वर्तमान हिसाब: ${DebtSimplifier.formatSignedRupees(myNetBalance)})"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (myNetBalance == 0L) HisaabColors.success else HisaabColors.error
                    )
                }
            }

            // Admin-Only History / Group Deletion Card
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.tr(
                            en = "ADMIN-ONLY HISTORY & GROUP DELETION",
                            hinglish = "ADMIN-ONLY HISTORY & GROUP DELETION",
                            hi = "केवल एडमिन: इतिहास और समूह हटाना"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (isGroupAdmin) {
                        OutlinedButton(
                            onClick = { showConfirmClearHistoryDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_clear_group_history_button"),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, HisaabColors.error)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear History",
                                tint = HisaabColors.error
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.tr(
                                    en = "Clear Group History (Admin Only)",
                                    hinglish = "Group History Clear Karein (Admin Only)",
                                    hi = "समूह इतिहास साफ़ करें (केवल एडमिन)"
                                ),
                                color = HisaabColors.error,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Button(
                            onClick = { showConfirmDeleteGroupDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_delete_group_button"),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HisaabColors.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteForever,
                                contentDescription = "Delete Group"
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.tr(
                                    en = "Delete Group Permanently (Admin Only)",
                                    hinglish = "Group Permanently Delete Karein (Admin Only)",
                                    hi = "समूह स्थायी रूप से हटाएं (केवल एडमिन)"
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(HisaabColors.surfaceContainerLow)
                                .padding(12.dp)
                                .testTag("non_admin_delete_restricted_banner")
                        ) {
                            Text(
                                text = strings.tr(
                                    en = "Only the Group Admin can clear group history or delete this group. All group members can view and download PDF statements anytime.",
                                    hinglish = "Sirf Group Admin hi group history clear ya group delete kar sakte hain. Sabhi members kisi bhi samay PDF statement download kar sakte hain.",
                                    hi = "केवल समूह एडमिन ही समूह का इतिहास साफ़ कर सकते हैं या समूह हटा सकते हैं। सभी सदस्य किसी भी समय पीडीएफ विवरण डाउनलोड कर सकते हैं।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showConfirmClearHistoryDialog && isGroupAdmin) {
        AlertDialog(
            onDismissRequest = { showConfirmClearHistoryDialog = false },
            title = {
                Text(
                    strings.tr(
                        en = "Clear Group History?",
                        hinglish = "Group History Clear Karein?",
                        hi = "समूह इतिहास साफ़ करें?"
                    )
                )
            },
            text = {
                Text(
                    strings.tr(
                        en = "This will permanently remove all expenses and settlements in '${group.name}'. You can download the PDF statement first before clearing.",
                        hinglish = "Isse '${group.name}' ke saare expenses aur settlements hat jayenge. Clear karne se pehle aap PDF statement download kar sakte hain.",
                        hi = "इससे '${group.name}' के सभी खर्च और निपटान हट जाएंगे। साफ़ करने से पहले आप पीडीएफ विवरण डाउनलोड कर सकते हैं।"
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmClearHistoryDialog = false
                        onClearGroupHistoryAdmin()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HisaabColors.error)
                ) {
                    Text(strings.tr("Clear History", "History Clear Karein", "इतिहास साफ़ करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClearHistoryDialog = false }) {
                    Text(strings.tr("Cancel", "Cancel", "रद्द करें"))
                }
            }
        )
    }

    if (showConfirmDeleteGroupDialog && isGroupAdmin) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteGroupDialog = false },
            title = {
                Text(
                    strings.tr(
                        en = "Delete Group Permanently?",
                        hinglish = "Group Permanently Delete Karein?",
                        hi = "समूह स्थायी रूप से हटाएं?"
                    )
                )
            },
            text = {
                Text(
                    strings.tr(
                        en = "Are you sure you want to permanently delete '${group.name}'? Only the Group Admin can perform this action.",
                        hinglish = "Kya aap '${group.name}' ko hamesha ke liye delete karna chahte hain? Yeh sirf Group Admin kar sakte hain.",
                        hi = "क्या आप '${group.name}' को स्थायी रूप से हटाना चाहते हैं? यह केवल समूह एडमिन कर सकते हैं।"
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDeleteGroupDialog = false
                        onDeleteGroupAdmin()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HisaabColors.error)
                ) {
                    Text(strings.tr("Delete Group", "Group Delete Karein", "समूह हटाएं"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteGroupDialog = false }) {
                    Text(strings.tr("Cancel", "Cancel", "रद्द करें"))
                }
            }
        )
    }
}
