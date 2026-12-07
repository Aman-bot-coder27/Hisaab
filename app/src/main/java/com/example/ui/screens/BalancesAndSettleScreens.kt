package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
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

/**
 * Reusable Stitch-aligned "Pending Payment Verification" Card (`group_detail_breakfast_b0e6f2cb.html`)
 * used across Home, Groups, Group Expenses tab, Group Balances tab, and Activity feed.
 */
@Composable
fun PendingPaymentVerificationCard(
    settlement: HisaabSettlement,
    currentUserId: String,
    groupNameLabel: String? = null,
    onApproveSettlement: (String) -> Unit,
    onDisputeSettlement: (String) -> Unit,
    onDismissDisputedSettlement: (String) -> Unit = {}
) {
    val strings = LocalHisaabStrings.current
    val isCurrentUserRecipient = settlement.toMemberId == currentUserId
    val isCashSettlement = settlement.method.equals("CASH", ignoreCase = true)

    HisaabCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_verification_card_${settlement.id}"),
        containerColor = if (settlement.isDisputed) HisaabColors.payableContainer else HisaabColors.primaryContainer.copy(alpha = 0.75f),
        borderColor = if (settlement.isDisputed) HisaabColors.payable else HisaabColors.primary.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Title Row + Timestamp Pill + Dismiss (✕) icon on Disputed banners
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
                        tint = if (settlement.isDisputed) HisaabColors.payable else HisaabColors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (settlement.isDisputed) {
                            strings.tr(
                                en = "Disputed Payment Claim",
                                hinglish = "Disputed Payment Claim",
                                hi = "विवादित भुगतान दावा"
                            ).uppercase()
                        } else {
                            strings.tr(
                                en = "Pending Payment Verification",
                                hinglish = "Pending Payment Verification",
                                hi = "लंबित भुगतान सत्यापन"
                            ).uppercase()
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = if (settlement.isDisputed) HisaabColors.payable else HisaabColors.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(HisaabColors.surfaceRecessed)
                            .border(1.dp, HisaabColors.outline, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = settlement.timestampLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = RedditMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            ),
                            color = HisaabColors.surfaceMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    if (settlement.isDisputed) {
                        IconButton(
                            onClick = { onDismissDisputedSettlement(settlement.id) },
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("dismiss_disputed_settlement_${settlement.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.tr("Dismiss disputed banner", "Dismiss", "हटाएं"),
                                tint = HisaabColors.payable,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Claim Summary & UTR / Method line
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isCurrentUserRecipient) {
                        "${settlement.fromMemberName} recorded ${DebtSimplifier.formatRupees(settlement.amount)} via ${settlement.method}"
                    } else {
                        "${settlement.fromMemberName} → ${settlement.toMemberName}: ${DebtSimplifier.formatRupees(settlement.amount)} via ${settlement.method}"
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = HisaabColors.onSurface
                )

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
                            fontFamily = RedditMonoFontFamily,
                            fontWeight = FontWeight.Medium
                        ),
                        color = HisaabColors.surfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!groupNameLabel.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = groupNameLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = HisaabColors.primary,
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
                    // Solid Mint Emerald "✓ Verify & Approve" button (`#2CEAA3` with `#002113` text)
                    Button(
                        onClick = { onApproveSettlement(settlement.id) },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("verify_approve_settlement_${settlement.id}"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HisaabColors.receivable,
                            contentColor = HisaabColors.onReceivable
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isCashSettlement) {
                                strings.tr(
                                    en = "✓ Confirm Cash Received",
                                    hinglish = "✓ Confirm Cash Received",
                                    hi = "✓ नकद प्राप्ति पुष्टि करें"
                                )
                            } else {
                                strings.tr(
                                    en = "✓ Verify & Approve",
                                    hinglish = "✓ Verify & Approve",
                                    hi = "✓ सत्यापित करें"
                                )
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Coral Red Container "✕ Dispute" button (`#2A1217` with `#FF5A65` border & text)
                    OutlinedButton(
                        onClick = { onDisputeSettlement(settlement.id) },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("dispute_settlement_${settlement.id}"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, HisaabColors.payable.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = HisaabColors.payableContainer,
                            contentColor = HisaabColors.payable
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = strings.tr(
                                en = "✕ Dispute",
                                hinglish = "✕ Dispute",
                                hi = "✕ प्राप्त नहीं हुआ"
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.payable,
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
                        .clip(RoundedCornerShape(8.dp))
                        .background(HisaabColors.surfaceRecessed)
                        .border(
                            1.dp,
                            if (settlement.isDisputed) HisaabColors.payable.copy(alpha = 0.4f) else HisaabColors.primary.copy(alpha = 0.4f),
                            RoundedCornerShape(8.dp)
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
                        color = if (settlement.isDisputed) HisaabColors.payable else HisaabColors.onPrimaryContainer,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Screen 12: Group Balances (`group_balances_breakfast_ffdbf711.html`)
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
    onDisputeSettlement: (String) -> Unit = {},
    onDismissDisputedSettlement: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalHisaabStrings.current
    val pendingOrDisputedSettlements = remember(groupSettlements) {
        groupSettlements.filter { it.isPendingVerification || it.isDisputed }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Separate "Aapko Milna Hai (+₹X)" & "Aapko Dena Hai (−₹Y)" Split Breakdown Card (`group_balances_breakfast_ffdbf711.html`)
        item {
            HisaabCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("balances_milna_dena_summary_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.tr(
                            en = "SPLIT BREAKDOWN · SEPARATE RECEIVABLES & PAYABLES",
                            hinglish = "SPLIT BREAKDOWN · MILNA AUR DENA ALAG-ALAG",
                            hi = "आपका बिल विवरण (लेना और देना अलग-अलग)"
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = HisaabColors.surfaceMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HisaabRecessedWell(
                            modifier = Modifier.weight(1f),
                            borderColor = HisaabColors.receivable.copy(alpha = 0.25f),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Text(
                                text = strings.youAreOwedLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = HisaabColors.surfaceMuted
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "+${DebtSimplifier.formatRupees(userBalanceBreakdown.milnaHaiTotal)}",
                                style = HisaabMonoTextStyles.CardAmount.copy(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = HisaabColors.receivable,
                                modifier = Modifier.testTag("balances_milna_hai_amount")
                            )
                        }

                        HisaabRecessedWell(
                            modifier = Modifier.weight(1f),
                            borderColor = if (userBalanceBreakdown.denaHaiTotal > 0L) HisaabColors.payable.copy(alpha = 0.25f) else HisaabColors.outline,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Text(
                                text = strings.youOweLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = HisaabColors.surfaceMuted
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (userBalanceBreakdown.denaHaiTotal > 0L) {
                                    "−${DebtSimplifier.formatRupees(userBalanceBreakdown.denaHaiTotal)}"
                                } else {
                                    "₹0"
                                },
                                style = HisaabMonoTextStyles.CardAmount.copy(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (userBalanceBreakdown.denaHaiTotal > 0L) HisaabColors.payable else HisaabColors.surfaceMuted,
                                modifier = Modifier.testTag("balances_dena_hai_amount")
                            )
                        }
                    }
                }
            }
        }

        // 2. Pending UPI / Cash Verification & Disputed Settlements Card
        if (pendingOrDisputedSettlements.isNotEmpty()) {
            items(
                pendingOrDisputedSettlements,
                key = { "pending_settlement_${it.id}" }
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

        // 3. Simplify Debts · Smart Hisaab Toggle Card (`group_balances_breakfast_ffdbf711.html`)
        item {
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(HisaabColors.primaryContainer)
                                .border(1.dp, HisaabColors.primary.copy(alpha = 0.25f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesomeMotion,
                                contentDescription = "Simplify Debts",
                                tint = HisaabColors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = strings.tr(
                                    en = "Simplify Debts · Smart Hisaab",
                                    hinglish = "Simplify Debts · Smart Hisaab",
                                    hi = "उधार सरल करें · स्मार्ट हिसाब"
                                ),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = HisaabColors.onSurface
                            )
                            Text(
                                text = strings.tr(
                                    en = "Minimizes total group transactions",
                                    hinglish = "Group ke ghumavdaar udhaar ko sabse kam transfers mein badalta hai",
                                    hi = "समूह के आपसी उधार को कम से कम ट्रांसफर में बदलता है"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = HisaabColors.surfaceMuted
                            )
                        }
                    }
                    Switch(
                        checked = group.simplifyDebts,
                        onCheckedChange = onToggleSimplifyDebts,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = HisaabColors.onPrimary,
                            checkedTrackColor = HisaabColors.primary,
                            uncheckedThumbColor = HisaabColors.surfaceMuted,
                            uncheckedTrackColor = HisaabColors.surfaceRecessed,
                            uncheckedBorderColor = HisaabColors.outline
                        ),
                        modifier = Modifier.testTag("simplify_debts_switch")
                    )
                }
            }
        }

        // 4. Net Suggested Settlements Card (`group_balances_breakfast_ffdbf711.html`)
        item {
            Text(
                text = strings.tr(
                    en = "SUGGESTED SETTLEMENT (${suggestedSettlements.size})",
                    hinglish = "SUGGESTED SETTLEMENT (${suggestedSettlements.size})",
                    hi = "सुझाए गए कुल निपटान (${suggestedSettlements.size})"
                ),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                color = HisaabColors.surfaceMuted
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
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.receivable
                        )
                        Text(
                            text = strings.tr(
                                en = "No pending settlements in ${group.name}.",
                                hinglish = "${group.name} mein koi settlement baaki nahi hai.",
                                hi = "${group.name} में कोई बकाया हिसाब नहीं है।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = HisaabColors.surfaceMuted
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
                                    size = 38.dp,
                                    isPlaceholder = settlement.fromMember.isPlaceholder,
                                    accentIndex = 1
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (isYouPayer) youWord else settlement.fromMember.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = HisaabColors.onSurface
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = "Pays",
                                            tint = HisaabColors.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (isYouReceiver) youWord else settlement.toMember.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = HisaabColors.primary
                                        )
                                    }
                                    Text(
                                        text = when {
                                            isYouPayer -> "${strings.youOweLabel} (Net)"
                                            isYouReceiver && settlement.fromMember.isPlaceholder -> strings.tr(
                                                en = "Pending friend confirmation · Not on app yet",
                                                hinglish = "Pending friend confirmation · Abhi app par nahi hain",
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
                                            isYouPayer -> HisaabColors.payable
                                            isYouReceiver -> HisaabColors.receivable
                                            else -> HisaabColors.surfaceMuted
                                        }
                                    )
                                }
                            }

                            RupeeText(
                                amount = settlement.amount,
                                style = HisaabMonoTextStyles.CardAmount.copy(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = when {
                                    isYouPayer -> HisaabColors.payable
                                    isYouReceiver -> HisaabColors.receivable
                                    else -> HisaabColors.onSurface
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Side-by-side "WhatsApp Reminder" / "Remind" + Brushed-Gold "Record Payment →" buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (isYouReceiver && !settlement.fromMember.isPlaceholder) {
                                        onSendReminder(
                                            settlement.fromMember.id,
                                            settlement.fromMember.name,
                                            settlement.amount
                                        )
                                    } else {
                                        val code6 = group.sixCharInviteCode
                                        val msg = "Hi ${settlement.fromMember.name}, humara '${group.name}' ka hisaab ${DebtSimplifier.formatRupees(settlement.amount)} baaki hai.\n6-Digit Invite Code: $code6\nTap to join in app: hisaab://join?code=$code6\nDirect APK Download: https://github.com/Aman-bot-coder27/Hisaab/releases/latest/download/app-debug.apk\n— Hisaab kitaab, bina jhagde ke!"
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, msg)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Send WhatsApp Hisaab"))
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, HisaabColors.outline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = HisaabColors.surfaceRecessed,
                                    contentColor = HisaabColors.onSurface
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Chat,
                                    contentDescription = "WhatsApp Reminder",
                                    tint = HisaabColors.receivable,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.tr("WhatsApp Reminder", "WhatsApp Reminder", "याद दिलाएं"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            BrushedGoldButton(
                                text = strings.tr("Record Payment →", "Record Payment →", "भुगतान दर्ज करें →"),
                                onClick = {
                                    onOpenSettleUp(
                                        settlement.fromMember.id,
                                        settlement.toMember.id,
                                        settlement.amount
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                height = 38.dp
                            )
                        }
                    }
                }
            }
        }

        // 5. Unsettled Bills Individually (Per-Expense Breakdown with Settle button)
        if (unsettledExpenses.isNotEmpty()) {
            item {
                Text(
                    text = strings.tr(
                        en = "UNSETTLED BILLS INDIVIDUALLY (${unsettledExpenses.size})",
                        hinglish = "HAR BILL KA BAAKI HISAAB (${unsettledExpenses.size})",
                        hi = "प्रत्येक बकाया बिल (${unsettledExpenses.size})"
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = HisaabColors.surfaceMuted
                )
            }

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
                                color = HisaabColors.onSurface,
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
                                color = if (item.isCurrentUserCreditor) HisaabColors.receivable else HisaabColors.payable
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
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (item.isCurrentUserDebtor) HisaabColors.receivable else HisaabColors.primary,
                                contentColor = if (item.isCurrentUserDebtor) HisaabColors.onReceivable else HisaabColors.onPrimary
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

        // 6. Member Net Balances List Card (`group_balances_breakfast_ffdbf711.html`)
        item {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = strings.tr(
                    en = "MEMBER NET BALANCES",
                    hinglish = "MEMBER NET BALANCES",
                    hi = "प्रत्येक सदस्य का शुद्ध हिसाब"
                ),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                color = HisaabColors.surfaceMuted
            )
        }

        item {
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val youSuffix = strings.tr("(You)", "(Aap)", "(आप)")
                    memberNetBalances.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MemberAvatar(
                                    initials = item.member.avatarInitials,
                                    size = 34.dp,
                                    isPlaceholder = item.member.isPlaceholder,
                                    accentIndex = idx
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (item.member.id == currentUserId) "${item.member.name} $youSuffix" else item.member.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = HisaabColors.onSurface
                                    )
                                    Text(
                                        text = when {
                                            item.netAmount > 0L -> "${strings.youAreOwedLabel} (Net)"
                                            item.netAmount < 0L -> "${strings.youOweLabel} (Net)"
                                            else -> strings.settledLabel
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            item.netAmount > 0L -> HisaabColors.receivable
                                            item.netAmount < 0L -> HisaabColors.payable
                                            else -> HisaabColors.surfaceMuted
                                        }
                                    )
                                }
                            }

                            RupeeText(
                                amount = item.netAmount,
                                signed = true,
                                style = HisaabMonoTextStyles.CardAmount,
                                color = when {
                                    item.netAmount > 0L -> HisaabColors.receivable
                                    item.netAmount < 0L -> HisaabColors.payable
                                    else -> HisaabColors.surfaceMuted
                                }
                            )
                        }

                        if (idx < memberNetBalances.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = HisaabColors.outline)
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
 * Screen 13: Settle Up (`settle_up_breakfast_10907c59.html`)
 * - Strict Over-Settlement Cap + 2-Step UPI & 2-Step Cash Verification + UPI Ready ✓ Privacy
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
    hasPendingVerificationBetween: (groupId: String, fromMemberId: String, toMemberId: String) -> Boolean = { _, _, _ -> false },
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
    val strings = LocalHisaabStrings.current
    val npciUpiMaxPerTransfer = 100_000L

    var selectedGroupId by remember { mutableStateOf(initialGroupId) }
    val currentGroup = groups.find { it.id == selectedGroupId } ?: groups.first()
    val members = currentGroup.parsedMembers()

    val hasEnoughMembers = members.size >= 2

    val lockedPayerId = members.firstOrNull { it.id == currentUserId }?.id
        ?: currentUserId.ifBlank { members.firstOrNull()?.id ?: "" }

    val resolvedInitialRecipientId = remember(currentGroup, lockedPayerId, initialToMemberId, initialFromMemberId) {
        initialToMemberId?.takeIf { it != lockedPayerId && members.any { m -> m.id == it } }
            ?: initialFromMemberId?.takeIf { it != lockedPayerId && members.any { m -> m.id == it } }
            ?: members.firstOrNull { it.id != lockedPayerId }?.id
            ?: lockedPayerId
    }

    var toMemberId by remember(currentGroup) {
        mutableStateOf(resolvedInitialRecipientId)
    }

    val fromMember = members.find { it.id == lockedPayerId }
        ?: GroupMember(id = currentUserId, name = strings.tr("You", "Aap", "आप"))
    val toMember = members.find { it.id == toMemberId && it.id != fromMember.id }
        ?: members.firstOrNull { it.id != fromMember.id }
        ?: GroupMember(
            id = "no_friend_in_group",
            name = strings.tr("No friend added", "Koi dost nahi juda", "कोई दोस्त नहीं जुड़ा"),
            isPlaceholder = true
        )

    val isTargetingInitialExpense = !initialExpenseId.isNullOrBlank() &&
        (initialAmount ?: 0L) > 0L &&
        currentGroup.id == initialGroupId &&
        toMember.id == resolvedInitialRecipientId

    val directionalOwedAmount = computeDirectionalOwed(currentGroup.id, fromMember.id, toMember.id)
    val owedBalance = if (isTargetingInitialExpense) {
        (initialAmount ?: directionalOwedAmount).coerceAtLeast(0L)
    } else {
        directionalOwedAmount.coerceAtLeast(0L)
    }

    val defaultPreFillAmount = remember(owedBalance, toMember.hasValidUpi) {
        if (owedBalance <= 0L) {
            0L
        } else if (owedBalance > npciUpiMaxPerTransfer && toMember.hasValidUpi) {
            npciUpiMaxPerTransfer
        } else {
            owedBalance
        }
    }

    var amountInput by remember {
        mutableStateOf(defaultPreFillAmount.toString())
    }

    LaunchedEffect(currentGroup.id, fromMember.id, toMember.id, owedBalance) {
        val targetDefault = if (owedBalance <= 0L) {
            0L
        } else if (owedBalance > npciUpiMaxPerTransfer && toMember.hasValidUpi) {
            npciUpiMaxPerTransfer
        } else {
            owedBalance
        }
        amountInput = targetDefault.toString()
    }

    var note by remember { mutableStateOf("Hisaab Group Settlement") }

    var showGroupDialog by remember { mutableStateOf(false) }
    var showToDialog by remember { mutableStateOf(false) }

    var showUpiVerificationDialog by remember { mutableStateOf(false) }
    var verifiedActualAmountInput by remember { mutableStateOf("") }
    var utr12DigitInput by remember { mutableStateOf("") }

    val isDistinctTransfer = hasEnoughMembers && fromMember.id != toMember.id
    val hasPendingClaim = isDistinctTransfer && hasPendingVerificationBetween(currentGroup.id, fromMember.id, toMember.id)
    val numericAmountDouble = amountInput.trim().toDoubleOrNull() ?: 0.0
    val numericAmount = kotlin.math.round(numericAmountDouble).toLong().coerceAtLeast(if (numericAmountDouble >= 1.0) 1L else 0L)
    val isZeroOwed = isDistinctTransfer && owedBalance <= 0L
    val isOverSettlement = isDistinctTransfer && owedBalance > 0L && numericAmountDouble > owedBalance.toDouble() + 0.005
    val isOverUpiPerTransferCap = numericAmountDouble > npciUpiMaxPerTransfer.toDouble() + 0.005
    val isValidSettleAmount = isDistinctTransfer && !hasPendingClaim && owedBalance > 0L && numericAmountDouble >= 1.0 && !isOverSettlement
    val canPayViaUpi = isValidSettleAmount && toMember.hasValidUpi && !isOverUpiPerTransferCap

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
            .background(HisaabColors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HisaabTopBar(
            title = "${strings.settleUpLabel} · ${currentGroup.name}",
            onBackClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Payer -> Recipient Transfer Card (`settle_up_breakfast_10907c59.html`)
            HisaabCard(
                modifier = Modifier.fillMaxWidth(),
                showGoldCornerChamfers = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Locked Payer Column (Always Current Logged-In User)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("locked_payer_column")
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            MemberAvatar(
                                initials = fromMember.avatarInitials,
                                size = 48.dp,
                                isPlaceholder = fromMember.isPlaceholder,
                                accentIndex = 0
                            )
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(HisaabColors.surfaceRecessed)
                                    .border(1.dp, HisaabColors.outline, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Locked",
                                    tint = HisaabColors.primary,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "PAYER",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = HisaabColors.surfaceMuted
                        )
                        Text(
                            text = strings.tr("${fromMember.name} (You)", "${fromMember.name} (Aap)", "${fromMember.name} (आप)"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Center Brushed-Gold Circular Arrow
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(HisaabColors.primaryContainer)
                            .border(1.dp, HisaabColors.primary.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Pays",
                            tint = HisaabColors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Recipient Column
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = members.count { it.id != fromMember.id } > 1) { showToDialog = true }
                            .testTag("select_recipient_column")
                    ) {
                        MemberAvatar(
                            initials = toMember.avatarInitials,
                            size = 48.dp,
                            isPlaceholder = toMember.isPlaceholder,
                            accentIndex = 1
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "RECIPIENT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = HisaabColors.surfaceMuted
                        )
                        Text(
                            text = toMember.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        // Privacy & Clean UI: never display raw UPI ID; show "UPI Ready ✓" pill instead
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (toMember.hasValidUpi) HisaabColors.receivableContainer else HisaabColors.primaryContainer)
                                .border(
                                    1.dp,
                                    if (toMember.hasValidUpi) HisaabColors.receivable.copy(alpha = 0.35f) else HisaabColors.primary.copy(alpha = 0.35f),
                                    RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                .testTag("recipient_upi_ready_badge")
                        ) {
                            Text(
                                text = if (toMember.hasValidUpi) {
                                    "UPI Ready ✓"
                                } else {
                                    strings.tr("Cash Only", "Sirf Cash", "केवल नकद")
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (toMember.hasValidUpi) HisaabColors.receivable else HisaabColors.onPrimaryContainer,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Duplicate Pending Claim Blocker Banner
            if (hasPendingClaim) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(HisaabColors.primaryContainer)
                        .border(1.dp, HisaabColors.primary.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(12.dp)
                        .testTag("duplicate_pending_claim_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.HourglassTop,
                            contentDescription = "Pending verification",
                            tint = HisaabColors.primary
                        )
                        Text(
                            text = strings.tr(
                                en = "Ek payment pehle se verification ke liye pending hai (Wait for ${toMember.name} to verify or dispute first)",
                                hinglish = "Ek payment pehle se verification ke liye pending hai",
                                hi = "एक भुगतान पहले से सत्यापन के लिए लंबित है"
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.onPrimaryContainer
                        )
                    }
                }
            }

            // Directional Zero-Owed Info Banner
            if (isZeroOwed) {
                val reverseOwed = computeDirectionalOwed(currentGroup.id, toMember.id, fromMember.id)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(HisaabColors.surfaceRecessed)
                        .border(1.dp, HisaabColors.outline, RoundedCornerShape(10.dp))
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
                            color = HisaabColors.payable
                        )
                        Text(
                            text = strings.tr(
                                en = "You don't owe ${toMember.name} anything",
                                hinglish = "Aapko ${toMember.name} ko kuch nahi dena hai",
                                hi = "आपको ${toMember.name} को कुछ नहीं देना है"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = HisaabColors.onSurface
                        )
                        if (reverseOwed > 0L) {
                            Text(
                                text = strings.tr(
                                    en = "${toMember.name} actually owes you ${DebtSimplifier.formatRupees(reverseOwed)}. Only ${toMember.name} can record their payment from their account.",
                                    hinglish = "Asal mein ${toMember.name} se aapko ${DebtSimplifier.formatRupees(reverseOwed)} milna hai.",
                                    hi = "असल में ${toMember.name} से आपको ${DebtSimplifier.formatRupees(reverseOwed)} मिलना है।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = HisaabColors.receivable
                            )
                        }
                    }
                }
            }

            // Group Selector Card (when multiple groups exist)
            if (groups.size > 1) {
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
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = HisaabColors.surfaceMuted
                            )
                            Text(
                                text = currentGroup.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = HisaabColors.onSurface
                            )
                        }
                        Icon(
                            Icons.Default.ExpandMore,
                            contentDescription = "Change Group",
                            tint = HisaabColors.primary
                        )
                    }
                }
            }

            // 2. Settlement Amount & Cap Lock Card (`settle_up_breakfast_10907c59.html`)
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                                text = strings.amountToSettleLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                color = HisaabColors.surfaceMuted
                            )
                            Text(
                                text = "${strings.tr("Baaki", "Baaki", "बकाया")}: ${DebtSimplifier.formatRupees(owedBalance)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RedditMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (owedBalance > 0L) HisaabColors.primary else HisaabColors.surfaceMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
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
                            enabled = owedBalance > 0L && hasEnoughMembers && !hasPendingClaim,
                            isError = isOverSettlement || isZeroOwed,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settle_amount_input"),
                            textStyle = HisaabMonoTextStyles.HeroDisplay.copy(
                                color = if (owedBalance > 0L && !isOverSettlement) HisaabColors.onSurface else HisaabColors.surfaceMuted
                            ),
                            prefix = {
                                Text(
                                    text = "₹ ",
                                    style = HisaabMonoTextStyles.HeroDisplay,
                                    color = if (owedBalance > 0L && !isOverSettlement) HisaabColors.primary else HisaabColors.surfaceMuted
                                )
                            },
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

                    // Stitch Over-Settlement Lock Pill: "Max due: ₹{owedBalance} (Over-settlement locked)"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(HisaabColors.surfaceRecessed)
                            .border(1.dp, HisaabColors.outline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("over_settlement_lock_pill"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Over-settlement locked",
                            tint = HisaabColors.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Max due: ${DebtSimplifier.formatRupees(owedBalance)} (Over-settlement locked)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = RedditMonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = HisaabColors.surfaceMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // NPCI ₹1,00,000 Per-Transfer UPI Cap Note & Quick Installment/Cash Chips
                    if (owedBalance > npciUpiMaxPerTransfer) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(HisaabColors.primaryContainer)
                                .border(1.dp, HisaabColors.primary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .padding(10.dp)
                                .testTag("upi_one_lakh_limit_banner")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = strings.tr(
                                        en = "UPI per-transfer limit is ₹1 Lakh — pay in multiple ₹1 Lakh installments or settle full amount via Cash.",
                                        hinglish = "UPI per-transfer limit is ₹1 Lakh — pay in multiple ₹1 Lakh installments or settle full amount via Cash.",
                                        hi = "यूपीआई प्रति ट्रांसफर सीमा ₹1 लाख है — ₹1 लाख की किस्तों में भुगतान करें या नकद द्वारा पूरी राशि चुकाएं।"
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = HisaabColors.onPrimaryContainer
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                if (numericAmount == npciUpiMaxPerTransfer) HisaabColors.primary
                                                else HisaabColors.surfaceRecessed
                                            )
                                            .border(1.dp, HisaabColors.primary, RoundedCornerShape(999.dp))
                                            .clickable { amountInput = npciUpiMaxPerTransfer.toString() }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                            .testTag("upi_cap_1_lakh_chip")
                                    ) {
                                        Text(
                                            text = "₹1 Lakh (UPI Max)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (numericAmount == npciUpiMaxPerTransfer) HisaabColors.onPrimary else HisaabColors.primary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                if (numericAmount == owedBalance) HisaabColors.receivable
                                                else HisaabColors.surfaceRecessed
                                            )
                                            .border(1.dp, HisaabColors.receivable, RoundedCornerShape(999.dp))
                                            .clickable { amountInput = owedBalance.toString() }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                            .testTag("full_cash_amount_chip")
                                    ) {
                                        Text(
                                            text = "Full ${DebtSimplifier.formatRupees(owedBalance)} (Cash)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (numericAmount == owedBalance) HisaabColors.onReceivable else HisaabColors.receivable
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isZeroOwed) {
                        Text(
                            text = strings.tr(
                                en = "Koi hisaab baaki nahi hai",
                                hinglish = "Koi hisaab baaki nahi hai",
                                hi = "कोई हिसाब बाकी नहीं है"
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.payable,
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
                            color = HisaabColors.payable,
                            modifier = Modifier.testTag("over_settlement_cap_error")
                        )
                    }

                    // Optional Payment Note
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "PAYMENT NOTE (OPTIONAL)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = HisaabColors.surfaceMuted
                        )
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it.take(60) },
                            enabled = owedBalance > 0L && hasEnoughMembers && !hasPendingClaim,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settle_note_input"),
                            placeholder = {
                                Text(
                                    strings.tr(
                                        en = "Hisaab settlement",
                                        hinglish = "Hisaab settlement",
                                        hi = "हिसाब निपटान"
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
                }
            }

            if (!hasEnoughMembers) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(HisaabColors.primaryContainer)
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
                        color = HisaabColors.onPrimaryContainer
                    )
                }
            }

            if (hasEnoughMembers && !toMember.hasValidUpi) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(HisaabColors.primaryContainer)
                        .border(1.dp, HisaabColors.primary.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (toMember.isPlaceholder) {
                            strings.tr(
                                en = "${toMember.name} is not registered on Hisaab yet (no UPI ID). Pay via UPI will automatically unlock once they sign in with ${formatIndianPhoneDisplay(toMember.phone)} and add their UPI ID. You can still record a Cash payment below (Pending Friend Confirmation).",
                                hinglish = "${toMember.name} abhi Hisaab par registered nahi hain (no UPI ID). Jab woh ${formatIndianPhoneDisplay(toMember.phone)} se sign in karke UPI ID daalenge toh Pay via UPI chalu ho jayega. Aap neeche Cash payment record kar sakte hain (Pending Friend Confirmation).",
                                hi = "${toMember.name} अभी हिसाब पर पंजीकृत नहीं हैं (कोई यूपीआई आईडी नहीं)। आप नीचे नकद भुगतान दर्ज कर सकते हैं।"
                            )
                        } else {
                            strings.tr(
                                en = "${toMember.name} has not added a valid UPI ID (containing '@') in their profile yet. You can record a Cash payment below.",
                                hinglish = "${toMember.name} ne abhi apni profile mein valid UPI ID ('@' wali) nahi daali hai. Aap neeche Cash payment record kar sakte hain.",
                                hi = "${toMember.name} ने अभी अपनी प्रोफ़ाइल में मान्य यूपीआई आईडी ('@' वाली) नहीं जोड़ी है। आप नीचे नकद भुगतान दर्ज कर सकते हैं।"
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = HisaabColors.onPrimaryContainer
                    )
                }
            }
        }

        // Frosted Sticky Bottom Action Bar: Brushed-Gold "Pay ₹... via UPI" + Titanium "Cash Record Karein (₹...)"
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(HisaabColors.background.copy(alpha = 0.96f))
        ) {
            HorizontalDivider(thickness = 1.dp, color = HisaabColors.outline)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BrushedGoldButton(
                    text = when {
                        hasEnoughMembers && toMember.hasValidUpi && isOverUpiPerTransferCap ->
                            strings.tr(
                                en = "Pay via UPI (Max ₹1 Lakh per transfer)",
                                hinglish = "Pay via UPI (Max ₹1 Lakh per transfer)",
                                hi = "यूपीआई भुगतान (अधिकतम ₹1 लाख प्रति ट्रांसफर)"
                            )
                        hasEnoughMembers && toMember.hasValidUpi ->
                            strings.tr(
                                en = "Pay ${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)} via UPI (UPI Ready ✓)",
                                hinglish = "Pay ${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)} via UPI (UPI Ready ✓)",
                                hi = "यूपीआई से ${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)} चुकाएं (UPI Ready ✓)"
                            )
                        else ->
                            strings.tr(
                                en = "Pay via UPI (Requires recipient UPI ID)",
                                hinglish = "Pay via UPI (Recipient ki UPI ID chahiye)",
                                hi = "यूपीआई से भुगतान करें (प्राप्तकर्ता की यूपीआई आईडी आवश्यक)"
                            )
                    },
                    onClick = {
                        if (!hasEnoughMembers || fromMember.id == toMember.id) {
                            onShowMessage(
                                strings.tr(
                                    en = "Add at least one friend to the group to settle up.",
                                    hinglish = "Hisaab settle karne ke liye group mein kam se kam ek dost jodein.",
                                    hi = "हिसाब चुकाने के लिए समूह में कम से कम एक दोस्त जोड़ें।"
                                )
                            )
                            return@BrushedGoldButton
                        }
                        if (hasPendingClaim) {
                            onShowMessage("Ek payment pehle se verification ke liye pending hai")
                            return@BrushedGoldButton
                        }
                        if (owedBalance <= 0L) {
                            onShowMessage("Koi hisaab baaki nahi hai")
                            return@BrushedGoldButton
                        }
                        if (isOverSettlement) {
                            onShowMessage("Baaki ${DebtSimplifier.formatRupees(owedBalance)} se zyada settle nahi kar sakte")
                            return@BrushedGoldButton
                        }
                        if (isOverUpiPerTransferCap) {
                            onShowMessage("UPI per-transfer limit is ₹1 Lakh — pay in multiple ₹1 Lakh installments or settle full amount via Cash.")
                            return@BrushedGoldButton
                        }
                        if (numericAmountDouble < 1.0) {
                            onShowMessage(
                                strings.tr(
                                    en = "Minimum ₹1.00 required for UPI payment",
                                    hinglish = "UPI payment ke liye kam se kam ₹1.00 hona chahiye",
                                    hi = "यूपीआई भुगतान के लिए कम से कम ₹1.00 आवश्यक है"
                                )
                            )
                            return@BrushedGoldButton
                        }
                        if (!toMember.hasValidUpi) {
                            onShowMessage(
                                strings.tr(
                                    en = "Recipient does not have a valid UPI ID containing '@'",
                                    hinglish = "Recipient ke paas '@' wali valid UPI ID nahi hai",
                                    hi = "प्राप्तकर्ता के पास '@' वाली मान्य यूपीआई आईडी नहीं है"
                                )
                            )
                            return@BrushedGoldButton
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
                    modifier = Modifier.fillMaxWidth(),
                    height = 50.dp,
                    icon = Icons.Default.QrCodeScanner,
                    testTag = "pay_via_upi_button"
                )

                // Separate Record Cash Payment Button (Shortened label: "Cash Record Karein (₹{amount})")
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
                        if (hasPendingClaim) {
                            onShowMessage("Ek payment pehle se verification ke liye pending hai")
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
                        val cashStatus = if (toMember.isPlaceholder) "UNVERIFIED_PLACEHOLDER" else "PENDING_VERIFICATION"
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
                        .height(48.dp)
                        .testTag("record_cash_payment_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HisaabColors.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = HisaabColors.surface,
                        contentColor = HisaabColors.onSurface
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Payments,
                        contentDescription = "Record Cash",
                        tint = HisaabColors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.tr(
                            en = "Record Cash (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)})",
                            hinglish = "Cash Record Karein (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)})",
                            hi = "नकद दर्ज करें (${DebtSimplifier.formatRupeesDecimal(numericAmountDouble)})"
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // 2-Step UPI Verification Dialog
    if (showUpiVerificationDialog) {
        val maxUpiAllowed = minOf(owedBalance, npciUpiMaxPerTransfer)
        val verifiedAmtDouble = verifiedActualAmountInput.trim().toDoubleOrNull() ?: 0.0
        val verifiedAmtLong = kotlin.math.round(verifiedAmtDouble).toLong().coerceAtLeast(if (verifiedAmtDouble >= 1.0) 1L else 0L)
        val isVerifiedOverOwed = maxUpiAllowed > 0L && verifiedAmtDouble > maxUpiAllowed.toDouble() + 0.005
        val isValid12DigitUtr = utr12DigitInput.length == 12 && utr12DigitInput.all { it.isDigit() }
        val canSubmitUpiVerification = isValid12DigitUtr && verifiedAmtDouble >= 1.0 && !isVerifiedOverOwed && owedBalance > 0L

        AlertDialog(
            onDismissRequest = { showUpiVerificationDialog = false },
            containerColor = HisaabColors.surface,
            title = {
                Text(
                    strings.tr(
                        en = "2-Step UPI Payment Verification",
                        hinglish = "2-Step UPI Payment Verification",
                        hi = "2-चरणीय यूपीआई भुगतान सत्यापन"
                    ),
                    color = HisaabColors.onSurface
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
                        style = MaterialTheme.typography.bodySmall,
                        color = HisaabColors.surfaceMuted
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
                                    en = "Exact Actual Amount Transferred (Max ${DebtSimplifier.formatRupees(maxUpiAllowed)})",
                                    hinglish = "Asli Transferred Amount (Max ${DebtSimplifier.formatRupees(maxUpiAllowed)})",
                                    hi = "भेजी गई सटीक राशि (अधिकतम ${DebtSimplifier.formatRupees(maxUpiAllowed)})"
                                )
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upi_verify_actual_amount_input"),
                        shape = RoundedCornerShape(10.dp)
                    )

                    if (isVerifiedOverOwed) {
                        Text(
                            text = "Max ${DebtSimplifier.formatRupees(maxUpiAllowed)} allowed per UPI transfer",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.payable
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
                        shape = RoundedCornerShape(10.dp)
                    )

                    Text(
                        text = strings.tr(
                            en = "Note: Group balance will stay unchanged until ${toMember.name} taps 'Verify & Approve' in their app.",
                            hinglish = "Note: Jab tak ${toMember.name} apne app mein 'Verify & Approve' nahi karte, group balance kam nahi hoga.",
                            hi = "नोट: जब तक ${toMember.name} अपने ऐप में 'सत्यापित और स्वीकृत करें' नहीं दबाते, समूह का हिसाब नहीं बदलेगा।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = HisaabColors.primary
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HisaabColors.primary,
                        contentColor = HisaabColors.onPrimary
                    ),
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
            containerColor = HisaabColors.surface,
            title = { Text(strings.tr("Select Group", "Group Chunein", "समूह चुनें"), color = HisaabColors.onSurface) },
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
                            Text(g.name, style = MaterialTheme.typography.titleSmall, color = HisaabColors.onSurface)
                            if (g.id == selectedGroupId) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = HisaabColors.primary)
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

    if (showToDialog) {
        AlertDialog(
            onDismissRequest = { showToDialog = false },
            containerColor = HisaabColors.surface,
            title = { Text(strings.tr("Select Recipient (To)", "Recipient Chunein (Kisko mil raha hai)", "प्राप्तकर्ता चुनें"), color = HisaabColors.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    members.filter { it.id != fromMember.id }.forEach { m ->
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
                            Text(
                                text = if (m.hasValidUpi) {
                                    "${m.name} (UPI Ready ✓)"
                                } else {
                                    "${m.name} (${strings.tr("Cash only", "Sirf Cash", "केवल नकद")})"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = HisaabColors.onSurface
                            )
                            if (m.id == toMember.id) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = HisaabColors.primary)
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
 * Screen 14: Payment Receipt (`settlement_receipt_e6db6612.html`)
 * - Ticket-style titanium card with perforated dashed divider and semi-circular side cutouts,
 *   "✓ VERIFIED SETTLEMENT" / status badge, hero ₹ amount, Payer -> Recipient row, metadata rows,
 *   and "Verified by Hisaab Ledger" seal.
 */
@Composable
fun PaymentReceiptScreen(
    settlement: HisaabSettlement,
    recipientPhone: String = "",
    onBackToGroup: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalHisaabStrings.current
    val isPending = settlement.isPendingVerification
    val isDisputed = settlement.isDisputed
    val isUnverifiedPlaceholder = settlement.isUnverifiedPlaceholder
    val isPlaceholderCash = settlement.isPlaceholderInstantSettlement
    val isPlaceholderCashReceipt = settlement.method.equals("CASH", ignoreCase = true) &&
        (isUnverifiedPlaceholder || isPlaceholderCash || settlement.toMemberId.startsWith("placeholder_"))

    val waDigits = remember(recipientPhone, settlement.toMemberId) {
        val rawSource = recipientPhone.ifBlank {
            if (settlement.toMemberId.startsWith("placeholder_")) {
                settlement.toMemberId.removePrefix("placeholder_")
            } else ""
        }
        val digitsOnly = rawSource.filter { it.isDigit() }
        when {
            digitsOnly.length == 10 -> "91$digitsOnly"
            digitsOnly.length == 12 && digitsOnly.startsWith("91") -> digitsOnly
            digitsOnly.length == 11 && digitsOnly.startsWith("0") -> "91${digitsOnly.substring(1)}"
            else -> digitsOnly
        }
    }

    val placeholderWaMessage = remember(settlement) {
        val apkUrl = "https://github.com/Aman-bot-coder27/Hisaab/releases/latest/download/app-debug.apk"
        "Hi ${settlement.toMemberName}! ${settlement.fromMemberName} recorded a Cash payment of ${DebtSimplifier.formatRupees(settlement.amount)} to you in '${settlement.groupName}' on ${settlement.timestampLabel} (Pending Friend Confirmation). Download Hisaab & sign in with your +91 mobile number to confirm or dispute: $apkUrl"
    }

    val launchDirectWhatsAppToPlaceholder: () -> Unit = {
        try {
            val encodedText = Uri.encode(placeholderWaMessage)
            val targetUrl = if (waDigits.isNotBlank()) {
                "https://wa.me/$waDigits?text=$encodedText"
            } else {
                "https://wa.me/?text=$encodedText"
            }
            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(waIntent)
        } catch (_: Exception) {
            try {
                val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, placeholderWaMessage)
                }
                context.startActivity(Intent.createChooser(fallbackIntent, "Send Confirmation on WhatsApp"))
            } catch (_: Exception) {
            }
        }
    }

    var hasAutoLaunchedWa by remember(settlement.id) { mutableStateOf(false) }
    LaunchedEffect(settlement.id, isPlaceholderCashReceipt, waDigits) {
        if (isPlaceholderCashReceipt && waDigits.isNotBlank() && !hasAutoLaunchedWa) {
            hasAutoLaunchedWa = true
            launchDirectWhatsAppToPlaceholder()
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
            title = strings.tr("Settlement Receipt", "Settlement Receipt", "भुगतान रसीद"),
            onBackClick = onBackToGroup
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Ticket-Style Receipt Card (`settlement_receipt_e6db6612.html`)
            HisaabCard(
                modifier = Modifier.fillMaxWidth(),
                showGoldCornerChamfers = true
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Top Ticket Section
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Status Badge Pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    when {
                                        isDisputed -> HisaabColors.payableContainer
                                        isPending || isUnverifiedPlaceholder -> HisaabColors.primaryContainer
                                        else -> HisaabColors.receivableContainer
                                    }
                                )
                                .border(
                                    1.dp,
                                    when {
                                        isDisputed -> HisaabColors.payable.copy(alpha = 0.35f)
                                        isPending || isUnverifiedPlaceholder -> HisaabColors.primary.copy(alpha = 0.35f)
                                        else -> HisaabColors.receivable.copy(alpha = 0.35f)
                                    },
                                    RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("receipt_status_badge")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        isDisputed -> Icons.Default.ErrorOutline
                                        isPending || isUnverifiedPlaceholder -> Icons.Default.HourglassTop
                                        else -> Icons.Default.Verified
                                    },
                                    contentDescription = "Settlement Status",
                                    tint = when {
                                        isDisputed -> HisaabColors.payable
                                        isPending || isUnverifiedPlaceholder -> HisaabColors.onPrimaryContainer
                                        else -> HisaabColors.receivable
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = when {
                                        isDisputed -> strings.tr("Disputed · Wrong Amount", "Disputed · Galat Amount", "विवादित · गलत राशि")
                                        isUnverifiedPlaceholder || isPlaceholderCash ->
                                            strings.tr("Pending Friend Confirmation", "Pending Friend Confirmation", "मित्र की पुष्टि बाकी")
                                        isPending && settlement.method.equals("CASH", ignoreCase = true) ->
                                            strings.tr("Pending 'Confirm Cash Received'", "Pending 'Confirm Cash Received'", "नकद प्राप्ति पुष्टि बाकी")
                                        isPending ->
                                            strings.tr("Pending Recipient Verification", "Pending Recipient Verification", "प्राप्तकर्ता सत्यापन बाकी")
                                        else ->
                                            strings.tr("VERIFIED SETTLEMENT", "VERIFIED SETTLEMENT", "सत्यापित भुगतान")
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = when {
                                        isDisputed -> HisaabColors.payable
                                        isPending || isUnverifiedPlaceholder -> HisaabColors.onPrimaryContainer
                                        else -> HisaabColors.receivable
                                    }
                                )
                            }
                        }

                        // Hero Amount
                        RupeeText(
                            amount = settlement.amount,
                            style = HisaabMonoTextStyles.HeroDisplay.copy(fontSize = 38.sp),
                            color = HisaabColors.onSurface
                        )

                        Text(
                            text = when {
                                isDisputed -> strings.tr("Payment Disputed", "Payment Disputed", "भुगतान विवादित")
                                isUnverifiedPlaceholder ->
                                    strings.tr("Cash Recorded (Pending Friend Confirmation)", "Cash Recorded (Pending Friend Confirmation)", "नकद दर्ज (मित्र की पुष्टि बाकी)")
                                isPending && settlement.method.equals("CASH", ignoreCase = true) ->
                                    strings.tr("Cash Recorded (Pending Confirmation)", "Cash Recorded (Pending Confirmation)", "नकद दर्ज (पुष्टि बाकी)")
                                isPending ->
                                    strings.tr("UPI Submitted (${settlement.method})", "UPI Submitted (${settlement.method})", "यूपीआई जमा किया गया (${settlement.method})")
                                else ->
                                    strings.tr("Settled via ${settlement.method} · ${settlement.groupName}", "${settlement.method} se Settled · ${settlement.groupName}", "${settlement.method} द्वारा चुकाया गया")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = HisaabColors.surfaceMuted,
                            textAlign = TextAlign.Center
                        )

                        // Payer -> Recipient Avatar Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MemberAvatar(
                                    initials = DebtSimplifier.initialsFor(settlement.fromMemberName),
                                    size = 34.dp,
                                    accentIndex = 0
                                )
                                Column(horizontalAlignment = Alignment.Start) {
                                    Text(
                                        text = "PAID BY",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = HisaabColors.surfaceMuted
                                    )
                                    Text(
                                        text = settlement.fromMemberName,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = HisaabColors.onSurface
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "To",
                                tint = HisaabColors.primary,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .size(16.dp)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MemberAvatar(
                                    initials = DebtSimplifier.initialsFor(settlement.toMemberName),
                                    size = 34.dp,
                                    accentIndex = 1
                                )
                                Column(horizontalAlignment = Alignment.Start) {
                                    Text(
                                        text = "PAID TO",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = HisaabColors.surfaceMuted
                                    )
                                    Text(
                                        text = settlement.toMemberName,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = HisaabColors.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Perforated Ticket Divider with Semi-Circular Cutouts
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val dashColor = HisaabColors.outline
                        val cutoutColor = HisaabColors.background
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawLine(
                                color = dashColor,
                                start = Offset(16.dp.toPx(), size.height / 2f),
                                end = Offset(size.width - 16.dp.toPx(), size.height / 2f),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                            )
                            drawCircle(
                                color = cutoutColor,
                                radius = 10.dp.toPx(),
                                center = Offset(0f, size.height / 2f)
                            )
                            drawCircle(
                                color = cutoutColor,
                                radius = 10.dp.toPx(),
                                center = Offset(size.width, size.height / 2f)
                            )
                        }
                    }

                    // Bottom Metadata Section
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ReceiptRow(
                            label = strings.tr("Reference ID / UTR", "12-Digit UTR / Ref", "12-अंकीय UTR / संदर्भ"),
                            value = settlement.cleanUtr.ifBlank { settlement.upiTxId },
                            isMono = true
                        )
                        ReceiptRow(
                            label = strings.tr("Payment Mode", "Payment Mode", "भुगतान माध्यम"),
                            value = if (settlement.toUpiId.isNotBlank()) "${settlement.method} (UPI Ready ✓)" else settlement.method
                        )
                        ReceiptRow(
                            label = strings.tr("Group", "Group", "समूह"),
                            value = settlement.groupName
                        )
                        ReceiptRow(
                            label = strings.tr("Date & Time", "Tareekh aur Samay", "तारीख और समय"),
                            value = settlement.timestampLabel,
                            isMono = true
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        HorizontalDivider(thickness = 1.dp, color = HisaabColors.outline)
                        Spacer(modifier = Modifier.height(4.dp))

                        // Verified by Hisaab Ledger Seal
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BrushedGoldRupeeBadge(size = 18.dp, cornerRadius = 4.dp, fontSizeSp = 10)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "VERIFIED BY HISAAB LEDGER",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    fontSize = 10.sp
                                ),
                                color = HisaabColors.surfaceMuted
                            )
                        }
                    }
                }
            }
        }

        // Frosted Sticky Bottom Actions (`settlement_receipt_e6db6612.html`)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(HisaabColors.background.copy(alpha = 0.96f))
        ) {
            HorizontalDivider(thickness = 1.dp, color = HisaabColors.outline)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isPlaceholderCashReceipt) {
                    BrushedGoldButton(
                        text = strings.tr(
                            en = "Send Confirmation & App Link to ${settlement.toMemberName}",
                            hinglish = "Send Confirmation & App Link to ${settlement.toMemberName}",
                            hi = "${settlement.toMemberName} को पुष्टि और ऐप लिंक भेजें"
                        ),
                        onClick = launchDirectWhatsAppToPlaceholder,
                        modifier = Modifier.fillMaxWidth(),
                        height = 50.dp,
                        icon = Icons.AutoMirrored.Filled.Send,
                        testTag = "send_placeholder_whatsapp_confirmation_button"
                    )
                }

                BrushedGoldButton(
                    text = strings.tr(
                        en = "Share Receipt on WhatsApp",
                        hinglish = "WhatsApp par Receipt Share Karein",
                        hi = "व्हाट्सएप पर रसीद साझा करें"
                    ),
                    onClick = {
                        if (isPlaceholderCashReceipt) {
                            launchDirectWhatsAppToPlaceholder()
                        } else {
                            val statusTag = if (isPending) " (Pending Verification)" else ""
                            val receiptText = "Hisaab Receipt$statusTag: Paid ${DebtSimplifier.formatRupees(settlement.amount)} to ${settlement.toMemberName} in ${settlement.groupName}. Ref: ${settlement.cleanUtr.ifBlank { settlement.upiTxId }}"
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, receiptText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Payment Receipt"))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 50.dp,
                    icon = Icons.Default.Share,
                    testTag = "share_receipt_whatsapp_button"
                )

                OutlinedButton(
                    onClick = onBackToGroup,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("receipt_back_to_group_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HisaabColors.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = HisaabColors.surface,
                        contentColor = HisaabColors.onSurface
                    )
                ) {
                    Text(
                        text = strings.tr("Back to Group", "Group par Wapas Jayein", "समूह पर वापस जाएं"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        softWrap = false
                    )
                }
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
            color = HisaabColors.surfaceMuted
        )
        Text(
            text = value,
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
            textAlign = TextAlign.End,
            style = if (isMono) {
                MaterialTheme.typography.bodySmall.copy(
                    fontFamily = RedditMonoFontFamily,
                    fontWeight = FontWeight.Bold
                )
            } else {
                MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
            },
            color = HisaabColors.onSurface
        )
    }
}

/**
 * Screen 19: Group Settings & Members — Tactile Obsidian & Brushed Gold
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
            .background(HisaabColors.background)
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
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = HisaabColors.surfaceMuted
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
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) HisaabColors.primaryContainer
                                        else HisaabColors.surfaceRecessed
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) HisaabColors.primary
                                        else HisaabColors.outline,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedIcon = iconKey },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = groupIconForName(iconKey),
                                    contentDescription = iconKey,
                                    tint = if (isSelected) HisaabColors.primary
                                    else HisaabColors.surfaceMuted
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
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = HisaabColors.surfaceRecessed,
                            unfocusedContainerColor = HisaabColors.surfaceRecessed,
                            focusedBorderColor = HisaabColors.primary,
                            unfocusedBorderColor = HisaabColors.outline
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.tr("Simplify group debts", "Group debts simplify karein", "समूह के उधार सरल करें"),
                                style = MaterialTheme.typography.titleSmall,
                                color = HisaabColors.onSurface
                            )
                            Text(
                                text = strings.tr(
                                    en = "Automatically minimize number of UPI transfers",
                                    hinglish = "UPI transfers ki sankhya apne aap kam karein",
                                    hi = "यूपीआई ट्रांसफर की संख्या स्वचालित रूप से कम करें"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = HisaabColors.surfaceMuted
                            )
                        }
                        Switch(
                            checked = simplifyDebts,
                            onCheckedChange = { simplifyDebts = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = HisaabColors.onPrimary,
                                checkedTrackColor = HisaabColors.primary,
                                uncheckedThumbColor = HisaabColors.surfaceMuted,
                                uncheckedTrackColor = HisaabColors.surfaceRecessed,
                                uncheckedBorderColor = HisaabColors.outline
                            )
                        )
                    }

                    BrushedGoldButton(
                        text = strings.tr("Save group changes", "Group changes save karein", "समूह परिवर्तन सहेजें"),
                        onClick = { onSaveGroupSettings(groupName, selectedIcon, simplifyDebts) },
                        modifier = Modifier.fillMaxWidth(),
                        height = 48.dp,
                        testTag = "save_group_settings_button"
                    )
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
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.surfaceMuted
                        )
                        Text(
                            text = strings.tr("+ Add member", "+ Member jodein", "+ सदस्य जोड़ें"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = HisaabColors.primary,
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
                                        style = MaterialTheme.typography.titleSmall,
                                        color = HisaabColors.onSurface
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
                                        color = if (member.isPlaceholder) HisaabColors.primary
                                        else HisaabColors.surfaceMuted
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(HisaabColors.surfaceRecessed)
                                    .border(1.dp, HisaabColors.outline, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (member.id == group.ownerId || member.role.equals("Admin", ignoreCase = true)) "Admin" else member.role,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = HisaabColors.primary,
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
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = HisaabColors.surfaceMuted
                    )

                    BrushedGoldButton(
                        text = strings.tr(
                            en = "Download Group PDF Statement",
                            hinglish = "Download Group PDF Statement",
                            hi = "समूह पीडीएफ विवरण डाउनलोड करें"
                        ),
                        onClick = onDownloadGroupPdf,
                        modifier = Modifier.fillMaxWidth(),
                        height = 48.dp,
                        icon = Icons.Default.PictureAsPdf,
                        testTag = "download_group_pdf_statement_button"
                    )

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
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HisaabColors.outline)
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = "Share Summary", tint = HisaabColors.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.tr(
                                en = "Share Clean WhatsApp Summary",
                                hinglish = "Clean WhatsApp Summary Share Karein",
                                hi = "व्हाट्सएप सारांश साझा करें"
                            ),
                            color = HisaabColors.onSurface,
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
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HisaabColors.receivable.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = "Archive",
                            tint = HisaabColors.receivable
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.tr("Settle all debts in group", "Group ka saara hisaab settle karein", "समूह के सभी उधार चुकाएं"),
                            color = HisaabColors.receivable,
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
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HisaabColors.payable.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.ExitToApp,
                            contentDescription = "Leave Group",
                            tint = HisaabColors.payable
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.tr("Leave group", "Group chhodein", "समूह छोड़ें"),
                            color = HisaabColors.payable,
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
                        color = if (myNetBalance == 0L) HisaabColors.receivable else HisaabColors.payable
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
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = HisaabColors.surfaceMuted
                    )

                    if (isGroupAdmin) {
                        OutlinedButton(
                            onClick = { showConfirmClearHistoryDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_clear_group_history_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HisaabColors.payable.copy(alpha = 0.45f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear History",
                                tint = HisaabColors.payable
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.tr(
                                    en = "Clear Group History (Admin Only)",
                                    hinglish = "Group History Clear Karein (Admin Only)",
                                    hi = "समूह इतिहास साफ़ करें (केवल एडमिन)"
                                ),
                                color = HisaabColors.payable,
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
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HisaabColors.payable,
                                contentColor = Color.White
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
                                .clip(RoundedCornerShape(10.dp))
                                .background(HisaabColors.surfaceRecessed)
                                .border(1.dp, HisaabColors.outline, RoundedCornerShape(10.dp))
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
                                color = HisaabColors.surfaceMuted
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
            containerColor = HisaabColors.surface,
            title = {
                Text(
                    strings.tr(
                        en = "Clear Group History?",
                        hinglish = "Group History Clear Karein?",
                        hi = "समूह इतिहास साफ़ करें?"
                    ),
                    color = HisaabColors.onSurface
                )
            },
            text = {
                Text(
                    strings.tr(
                        en = "This will permanently remove all expenses and settlements in '${group.name}'. You can download the PDF statement first before clearing.",
                        hinglish = "Isse '${group.name}' ke saare expenses aur settlements hat jayenge. Clear karne se pehle aap PDF statement download kar sakte hain.",
                        hi = "इससे '${group.name}' के सभी खर्च और निपटान हट जाएंगे। साफ़ करने से पहले आप पीडीएफ विवरण डाउनलोड कर सकते हैं।"
                    ),
                    color = HisaabColors.surfaceMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmClearHistoryDialog = false
                        onClearGroupHistoryAdmin()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HisaabColors.payable)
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
            containerColor = HisaabColors.surface,
            title = {
                Text(
                    strings.tr(
                        en = "Delete Group Permanently?",
                        hinglish = "Group Permanently Delete Karein?",
                        hi = "समूह स्थायी रूप से हटाएं?"
                    ),
                    color = HisaabColors.onSurface
                )
            },
            text = {
                Text(
                    strings.tr(
                        en = "Are you sure you want to permanently delete '${group.name}'? Only the Group Admin can perform this action.",
                        hinglish = "Kya aap '${group.name}' ko hamesha ke liye delete karna chahte hain? Yeh sirf Group Admin kar sakte hain.",
                        hi = "क्या आप '${group.name}' को स्थायी रूप से हटाना चाहते हैं? यह केवल समूह एडमिन कर सकते हैं।"
                    ),
                    color = HisaabColors.surfaceMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDeleteGroupDialog = false
                        onDeleteGroupAdmin()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HisaabColors.payable)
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
