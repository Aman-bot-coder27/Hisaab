package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.data.DebtSimplifier
import com.example.data.HisaabGroup
import com.example.data.HisaabSettlement
import com.example.data.UserProfile
import com.example.data.formatIndianPhoneDisplay
import com.example.data.normalizeIndianPhone
import com.example.ui.components.*
import com.example.ui.theme.BrushedGoldOnPrimary
import com.example.ui.theme.BrushedGoldPrimary
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.HisaabColors
import com.example.ui.theme.HisaabMonoTextStyles
import com.example.ui.theme.LocalHisaabStrings
import com.example.ui.theme.Neutral50
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.RecessedOnSurface
import com.example.ui.theme.RecessedSurface
import com.example.ui.theme.RedditMonoFontFamily
import com.example.ui.theme.TitaniumOutline
import com.example.ui.theme.TitaniumSurface
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

/**
 * Resolves a picked contact URI (`ActivityResultContracts.PickContact()`) into `(fullName, tenDigitIndianPhone)`.
 */
private fun resolvePickedContactNameAndPhone(context: Context, contactUri: Uri): Pair<String, String> {
    var displayName = ""
    var rawPhone = ""
    try {
        val resolver = context.contentResolver
        var contactId: String? = null
        resolver.query(
            contactUri,
            arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idIdx = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                if (idIdx >= 0) contactId = cursor.getString(idIdx)
                if (nameIdx >= 0) displayName = cursor.getString(nameIdx).orEmpty()
            }
        }

        if (!contactId.isNullOrBlank()) {
            resolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                arrayOf(contactId),
                null
            )?.use { phoneCursor ->
                while (phoneCursor.moveToNext()) {
                    val numIdx = phoneCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val candidate = if (numIdx >= 0) phoneCursor.getString(numIdx).orEmpty() else ""
                    if (candidate.any { it.isDigit() }) {
                        rawPhone = candidate
                        if (normalizeIndianPhone(candidate) != null) break
                    }
                }
            }
        }
    } catch (_: Exception) {
    }

    val digitsOnly = rawPhone.filter { it.isDigit() }
    val normalizedTenDigits = when {
        digitsOnly.length == 12 && digitsOnly.startsWith("91") -> digitsOnly.substring(2)
        digitsOnly.length == 11 && digitsOnly.startsWith("0") -> digitsOnly.substring(1)
        digitsOnly.length > 10 -> digitsOnly.takeLast(10)
        else -> digitsOnly
    }
    return displayName.trim() to normalizedTenDigits
}

/**
 * Generates a real scannable QR code Bitmap using ZXing (`com.google.zxing:core`).
 */
fun generateZxingQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
    return try {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bmp.setPixel(
                    x,
                    y,
                    if (bitMatrix.get(x, y)) android.graphics.Color.parseColor("#0B0D11")
                    else android.graphics.Color.WHITE
                )
            }
        }
        bmp
    } catch (_: Exception) {
        null
    }
}

/**
 * Stitch Tab 0: Home Screen (home.html)
 * - Circular user avatar with thin gold ring, language pill (EN/HI), notification bell with dot badge
 * - "NET BALANCE" titanium hero card with chamfered gold top corners and recessed "Aapko Milna Hai" (mint emerald) & "Aapko Dena Hai" (coral red) tiles
 * - "Your Groups" elevated cards
 * - Floating brushed-gold "+ Add Expense" pill
 */
@Composable
fun HomeDashboardScreen(
    profile: UserProfile,
    groups: List<HisaabGroup>,
    overallNet: Long,
    totalMilna: Long,
    totalDena: Long,
    unreadNotificationsCount: Int,
    pendingSettlements: List<HisaabSettlement> = emptyList(),
    currentUserId: String = "",
    computeMyNetInGroup: (String) -> Long,
    computeGroupTotalSpent: (String) -> Long,
    onCycleLanguage: () -> Unit,
    onOpenGroup: (String) -> Unit,
    onOpenCreateGroup: () -> Unit,
    onOpenQuickAddExpense: () -> Unit,
    onJoinGroupByCode: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onApproveSettlement: (String) -> Unit = {},
    onDisputeSettlement: (String) -> Unit = {},
    onDismissDisputedSettlement: (String) -> Unit = {}
) {
    val strings = LocalHisaabStrings.current
    var showJoinByCodeDialog by remember { mutableStateOf(false) }

    val shortLangBadge = when (strings.languageCode.lowercase()) {
        "english" -> "EN"
        "hindi" -> "HI"
        else -> "HI·EN"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header (home.html lines 115-135)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    MemberAvatar(
                        initials = profile.avatarInitials,
                        size = 40.dp,
                        hasGoldRing = true
                    )
                    Text(
                        text = profile.name.ifBlank { "Hisaab Member" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Language Pill (EN / HI·EN / HI)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(TitaniumSurface)
                            .border(1.dp, TitaniumOutline, RoundedCornerShape(999.dp))
                            .clickable(onClick = onCycleLanguage)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("home_language_pill"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = shortLangBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = HisaabColors.surfaceMuted
                        )
                    }

                    // Notification Bell with gold dot badge
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(TitaniumSurface)
                            .border(1.dp, TitaniumOutline, CircleShape)
                            .clickable(onClick = onOpenNotifications)
                            .testTag("header_notifications_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Notifications",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                        if (unreadNotificationsCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(9.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(BrushedGoldPrimary)
                            )
                        }
                    }
                }
            }

            if (groups.isEmpty() && pendingSettlements.isEmpty()) {
                HomeEmptyStateContent(
                    onCreateFirstGroup = onOpenCreateGroup,
                    onOpenJoinByCode = { showJoinByCodeDialog = true },
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Hero Balance Card ("NET BALANCE" with chamfered gold top corners)
                    item {
                        HisaabCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 20.dp,
                            showGoldCornerChamfers = true
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = strings.tr("NET BALANCE", "NET BALANCE", "कुल शेष"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HisaabColors.surfaceMuted
                                    )
                                    RupeeText(
                                        amount = overallNet,
                                        signed = true,
                                        style = HisaabMonoTextStyles.HeroDisplay,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Receivable Well
                                    HisaabRecessedWell(
                                        modifier = Modifier.weight(1f),
                                        cornerRadius = 12.dp
                                    ) {
                                        Text(
                                            text = strings.totalMilnaHai,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = HisaabColors.surfaceMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "+${DebtSimplifier.formatRupees(totalMilna)}",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = HisaabColors.receivable,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    // Payable Well
                                    HisaabRecessedWell(
                                        modifier = Modifier.weight(1f),
                                        cornerRadius = 12.dp
                                    ) {
                                        Text(
                                            text = strings.totalDenaHai,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = HisaabColors.surfaceMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (totalDena > 0L) "-${DebtSimplifier.formatRupees(totalDena)}" else "₹0",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = HisaabColors.payable,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Pending Verification Cards
                    items(pendingSettlements, key = { "home_dash_pending_${it.id}" }) { pending ->
                        PendingPaymentVerificationCard(
                            settlement = pending,
                            currentUserId = currentUserId,
                            onApproveSettlement = onApproveSettlement,
                            onDisputeSettlement = onDisputeSettlement,
                            onDismissDisputedSettlement = onDismissDisputedSettlement
                        )
                    }

                    // Your Groups Section
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.tr("Your Groups", "Your Groups", "आपके ग्रुप्स"),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "+ ${strings.newGroupFabLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = BrushedGoldPrimary,
                                modifier = Modifier
                                    .clickable(onClick = onOpenCreateGroup)
                                    .padding(vertical = 4.dp)
                            )
                        }
                    }

                    items(groups, key = { "dash_grp_${it.id}" }) { group ->
                        val myNet = computeMyNetInGroup(group.id)
                        val totalSpent = computeGroupTotalSpent(group.id)
                        val membersCount = group.parsedMembers().size
                        val isSettled = myNet == 0L
                        HisaabCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("group_card_${group.id}"),
                            cornerRadius = 16.dp,
                            onClick = { onOpenGroup(group.id) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isSettled) RecessedSurface else HisaabColors.primaryContainer
                                            )
                                            .border(
                                                1.dp,
                                                if (isSettled) TitaniumOutline else BrushedGoldPrimary.copy(alpha = 0.35f),
                                                RoundedCornerShape(12.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = groupIconForName(group.iconName),
                                            contentDescription = group.type,
                                            tint = if (isSettled) HisaabColors.surfaceMuted else BrushedGoldPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = group.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isSettled) {
                                                "$membersCount members · ${strings.settledLabel}"
                                            } else {
                                                "$membersCount members · Total ${DebtSimplifier.formatRupees(totalSpent)}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = HisaabColors.surfaceMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Text(
                                    text = when {
                                        myNet > 0L -> "+${DebtSimplifier.formatRupees(myNet)}"
                                        myNet < 0L -> "-${DebtSimplifier.formatRupees(kotlin.math.abs(myNet))}"
                                        else -> "₹0"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = when {
                                        myNet > 0L -> HisaabColors.receivable
                                        myNet < 0L -> HisaabColors.payable
                                        else -> HisaabColors.surfaceMuted
                                    },
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating "+ Add Expense" Chamfered Brushed-Gold Pill (home.html lines 214-219)
        if (groups.isNotEmpty()) {
            BrushedGoldButton(
                onClick = onOpenQuickAddExpense,
                isPill = true,
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
                    .testTag("home_add_expense_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Expense",
                    tint = BrushedGoldOnPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.tr("Add Expense", "Add Expense", "खर्च जोड़ें"),
                    style = MaterialTheme.typography.labelLarge,
                    color = BrushedGoldOnPrimary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }

    if (showJoinByCodeDialog) {
        JoinGroupByCodeDialog(
            onDismiss = { showJoinByCodeDialog = false },
            onJoinCodeSubmitted = { code ->
                showJoinByCodeDialog = false
                onJoinGroupByCode(code)
            }
        )
    }
}

/**
 * Stitch Tab 1: Groups Screen (groups.html)
 * - Top bar with gold ₹ badge + "Hisaab" + "+ Buddy AI" brushed-gold pill + notification bell
 * - "TOTAL GROUP BALANCE" card with chamfered gold corners & semantic status badge
 * - "Join via 6-Digit Invite Code" button + recessed search bar
 * - Filter pills (All, Unsettled, Settled)
 * - Elevated group cards with stacked member avatar rings
 * - Floating centered brushed-gold "+ New Group" pill
 */
@Composable
fun HomeGroupsScreen(
    groups: List<HisaabGroup>,
    overallNet: Long,
    totalMilna: Long,
    totalDena: Long,
    unreadNotificationsCount: Int,
    pendingSettlements: List<HisaabSettlement> = emptyList(),
    currentUserId: String = "",
    computeMyNetInGroup: (String) -> Long,
    computeGroupTotalSpent: (String) -> Long,
    onOpenGroup: (String) -> Unit,
    onOpenCreateGroup: () -> Unit,
    onJoinGroupByCode: (String) -> Unit,
    onOpenBuddyChat: () -> Unit,
    onOpenNotifications: () -> Unit,
    onApproveSettlement: (String) -> Unit = {},
    onDisputeSettlement: (String) -> Unit = {},
    onDismissDisputedSettlement: (String) -> Unit = {}
) {
    val strings = LocalHisaabStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") } // "All", "Unsettled", "Settled"
    var showJoinByCodeDialog by remember { mutableStateOf(false) }

    val filteredGroups = remember(groups, searchQuery, selectedFilter) {
        groups.filter { grp ->
            val matchesQuery = searchQuery.isBlank() ||
                grp.name.contains(searchQuery.trim(), ignoreCase = true) ||
                grp.type.contains(searchQuery.trim(), ignoreCase = true) ||
                grp.sixCharInviteCode.contains(searchQuery.trim(), ignoreCase = true)
            val net = computeMyNetInGroup(grp.id)
            val matchesFilter = when (selectedFilter) {
                "Unsettled" -> net != 0L
                "Settled" -> net == 0L
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Top Header (groups.html lines 122-141)
            HomeTopHeader(
                unreadNotificationsCount = unreadNotificationsCount,
                onOpenBuddyChat = onOpenBuddyChat,
                onOpenNotifications = onOpenNotifications
            )

            if (groups.isEmpty() && pendingSettlements.isEmpty()) {
                HomeEmptyStateContent(
                    onCreateFirstGroup = onOpenCreateGroup,
                    onOpenJoinByCode = { showJoinByCodeDialog = true },
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // TOTAL GROUP BALANCE Hero Card (groups.html lines 147-173)
                    item {
                        OverallHisaabBanner(
                            overallNet = overallNet,
                            totalMilna = totalMilna,
                            totalDena = totalDena
                        )
                    }

                    // Retroactive & Live Pending Payment Verification Cards
                    items(pendingSettlements, key = { "home_pending_${it.id}" }) { pending ->
                        PendingPaymentVerificationCard(
                            settlement = pending,
                            currentUserId = currentUserId,
                            onApproveSettlement = onApproveSettlement,
                            onDisputeSettlement = onDisputeSettlement,
                            onDismissDisputedSettlement = onDismissDisputedSettlement
                        )
                    }

                    // Join via 6-Digit Invite Code Button (groups.html lines 177-180)
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TitaniumSurface)
                                .border(1.dp, TitaniumOutline, RoundedCornerShape(12.dp))
                                .clickable { showJoinByCodeDialog = true }
                                .testTag("home_join_group_code_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCode2,
                                    contentDescription = "Join Group via Code",
                                    tint = BrushedGoldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = strings.tr(
                                        en = "Join via 6-Digit Invite Code",
                                        hinglish = "Join via 6-Digit Invite Code",
                                        hi = "6-अंकों के कोड से ग्रुप से जुड़ें"
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Recessed Search Bar (groups.html lines 182-188)
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(RecessedSurface)
                                .border(1.dp, TitaniumOutline, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = HisaabColors.surfaceMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_search_input"),
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = RecessedOnSurface
                                ),
                                cursorBrush = SolidColor(BrushedGoldPrimary),
                                decorationBox = { innerTextField ->
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = strings.searchGroupsPlaceholder,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Neutral50,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    innerTextField()
                                }
                            )
                            if (searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = HisaabColors.surfaceMuted,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { searchQuery = "" }
                                )
                            }
                        }
                    }

                    // Filter Pills Row (All, Unsettled, Settled)
                    item {
                        val unsettledCount = groups.count { computeMyNetInGroup(it.id) != 0L }
                        val settledCount = groups.count { computeMyNetInGroup(it.id) == 0L }
                        val filters = listOf(
                            "All" to "${strings.filterAll} (${groups.size})",
                            "Unsettled" to "${strings.filterUnsettled} ($unsettledCount)",
                            "Settled" to "${strings.filterSettled} ($settledCount)"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            filters.forEach { (key, label) ->
                                val isSelected = selectedFilter == key
                                if (isSelected) {
                                    BrushedGoldButton(
                                        onClick = { selectedFilter = key },
                                        isPill = true,
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("filter_chip_${key.lowercase()}")
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BrushedGoldOnPrimary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(TitaniumSurface)
                                            .border(1.dp, TitaniumOutline, RoundedCornerShape(999.dp))
                                            .clickable { selectedFilter = key }
                                            .padding(horizontal = 16.dp, vertical = 8.dp)
                                            .testTag("filter_chip_${key.lowercase()}")
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = HisaabColors.surfaceMuted,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Groups List
                    items(filteredGroups, key = { it.id }) { group ->
                        val myNet = computeMyNetInGroup(group.id)
                        val totalSpent = computeGroupTotalSpent(group.id)
                        GroupListItemCard(
                            group = group,
                            myNet = myNet,
                            totalSpent = totalSpent,
                            onClick = { onOpenGroup(group.id) }
                        )
                    }

                    if (filteredGroups.isEmpty()) {
                        item {
                            HisaabCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 16.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = strings.tr(
                                            en = "No matching groups found",
                                            hinglish = "Koi matching group nahi mila",
                                            hi = "कोई मिलता-जुलता ग्रुप नहीं मिला"
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = strings.tr(
                                            en = "Groups with zero pending balances or matching search appear here.",
                                            hinglish = "Search clear karein ya doosra filter tab chunein.",
                                            hi = "खोज साफ़ करें या दूसरा फ़िल्टर टैब चुनें।"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HisaabColors.surfaceMuted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating "+ New Group" Brushed-Gold Pill (groups.html lines 283-288)
        if (groups.isNotEmpty()) {
            BrushedGoldButton(
                onClick = onOpenCreateGroup,
                isPill = true,
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
                    .testTag("new_group_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = strings.newGroupFabLabel,
                    tint = BrushedGoldOnPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.newGroupFabLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = BrushedGoldOnPrimary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }

    if (showJoinByCodeDialog) {
        JoinGroupByCodeDialog(
            onDismiss = { showJoinByCodeDialog = false },
            onJoinCodeSubmitted = { code ->
                showJoinByCodeDialog = false
                onJoinGroupByCode(code)
            }
        )
    }
}

@Composable
private fun JoinGroupByCodeDialog(
    onDismiss: () -> Unit,
    onJoinCodeSubmitted: (String) -> Unit
) {
    val strings = LocalHisaabStrings.current
    var codeInput by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        HisaabCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            showGoldCornerChamfers = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(HisaabColors.primaryContainer)
                            .border(1.dp, BrushedGoldPrimary.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = "Invite Code",
                            tint = BrushedGoldPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = strings.joinGroupViaCodeCta,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.tr(
                                en = "Enter 6-digit invite code or paste hisaab://join link",
                                hinglish = "6-digit invite code daalein ya hisaab://join link paste karein",
                                hi = "6-अंकों का आमंत्रण कोड दर्ज करें या लिंक पेस्ट करें"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = HisaabColors.surfaceMuted
                        )
                    }
                }

                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { raw ->
                        codeInput = raw.uppercase().take(60)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("join_group_code_input"),
                    label = {
                        Text(
                            strings.tr(
                                en = "6-Digit Invite Code",
                                hinglish = "6-Digit Invite Code",
                                hi = "6-अंकों का आमंत्रण कोड"
                            )
                        )
                    },
                    placeholder = { Text("e.g. KOT482") },
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = RedditMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = RecessedSurface,
                        focusedContainerColor = RecessedSurface,
                        unfocusedBorderColor = TitaniumOutline,
                        focusedBorderColor = BrushedGoldPrimary
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(HisaabColors.surfaceElevated)
                            .border(1.dp, TitaniumOutline, RoundedCornerShape(12.dp))
                            .clickable(onClick = onDismiss)
                            .testTag("cancel_join_group_code_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.tr("Cancel", "Cancel", "रद्द करें"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    BrushedGoldButton(
                        onClick = { onJoinCodeSubmitted(codeInput) },
                        enabled = codeInput.trim().length >= 4,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("confirm_join_group_code_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = strings.tr("Join Group", "Group Join Karein", "ग्रुप से जुड़ें"),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (codeInput.trim().length >= 4) BrushedGoldOnPrimary else HisaabColors.surfaceMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopHeader(
    unreadNotificationsCount: Int,
    onOpenBuddyChat: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianBackground)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BrushedGoldRupeeBadge(size = 34.dp)
            Text(
                text = "Hisaab",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // "+ Buddy AI" Brushed-Gold Pill Button
            BrushedGoldButton(
                onClick = onOpenBuddyChat,
                isPill = true,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("header_buddy_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Buddy AI",
                    tint = BrushedGoldOnPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Buddy AI",
                    style = MaterialTheme.typography.labelMedium,
                    color = BrushedGoldOnPrimary,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // Notifications Bell with Unread Brushed-Gold Dot
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(TitaniumSurface)
                    .border(1.dp, TitaniumOutline, CircleShape)
                    .clickable(onClick = onOpenNotifications)
                    .testTag("header_notifications_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Notifications",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
                if (unreadNotificationsCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(9.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(BrushedGoldPrimary)
                    )
                }
            }
        }
    }
}

@Composable
private fun OverallHisaabBanner(
    overallNet: Long,
    totalMilna: Long,
    totalDena: Long
) {
    val strings = LocalHisaabStrings.current
    HisaabCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        showGoldCornerChamfers = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.tr("TOTAL GROUP BALANCE", "TOTAL GROUP BALANCE", "कुल ग्रुप शेष"),
                        style = MaterialTheme.typography.labelSmall,
                        color = HisaabColors.surfaceMuted
                    )
                    RupeeText(
                        amount = overallNet,
                        signed = true,
                        style = HisaabMonoTextStyles.HeroDisplay,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                SemanticBalanceBadge(netAmount = overallNet, showAmount = false)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Receivable Well
                HisaabRecessedWell(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 12.dp
                ) {
                    Text(
                        text = strings.totalMilnaHai,
                        style = MaterialTheme.typography.bodySmall,
                        color = HisaabColors.surfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "+${DebtSimplifier.formatRupees(totalMilna)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = HisaabColors.receivable,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // Payable Well
                HisaabRecessedWell(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 12.dp
                ) {
                    Text(
                        text = strings.totalDenaHai,
                        style = MaterialTheme.typography.bodySmall,
                        color = HisaabColors.surfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (totalDena > 0) "-${DebtSimplifier.formatRupees(totalDena)}" else "₹0",
                        style = MaterialTheme.typography.titleMedium,
                        color = HisaabColors.payable,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupListItemCard(
    group: HisaabGroup,
    myNet: Long,
    totalSpent: Long,
    onClick: () -> Unit
) {
    val strings = LocalHisaabStrings.current
    val members = group.parsedMembers()
    val membersLabel = strings.tr("members", "members", "सदस्य")
    val totalLabel = strings.tr("Total", "Total", "कुल")
    HisaabCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("group_card_${group.id}"),
        cornerRadius = 16.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (myNet != 0L) HisaabColors.primaryContainer else RecessedSurface
                        )
                        .border(
                            1.dp,
                            if (myNet != 0L) BrushedGoldPrimary.copy(alpha = 0.35f) else TitaniumOutline,
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = groupIconForName(group.iconName),
                        contentDescription = group.type,
                        tint = if (myNet != 0L) BrushedGoldPrimary else HisaabColors.surfaceMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${members.size} $membersLabel · $totalLabel ${DebtSimplifier.formatRupees(totalSpent)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = HisaabColors.surfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Stacked Member Avatar Rings (groups.html lines 217-220)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy((-5).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        members.take(3).forEachIndexed { idx, m ->
                            MemberAvatar(
                                initials = m.avatarInitials,
                                size = 22.dp,
                                isPlaceholder = m.isPlaceholder,
                                accentIndex = idx,
                                hasGoldRing = idx == 0
                            )
                        }
                        if (members.size > 3) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(RecessedSurface)
                                    .border(1.dp, TitaniumOutline, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+${members.size - 3}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = HisaabColors.surfaceMuted
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                RupeeText(
                    amount = myNet,
                    signed = true,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = when {
                        myNet > 0L -> HisaabColors.receivable
                        myNet < 0L -> HisaabColors.payable
                        else -> HisaabColors.surfaceMuted
                    }
                )
            }
        }
    }
}

/**
 * Screen 4: Home (Empty State — 0 Groups: "Koi hisaab pending nahi!")
 */
@Composable
private fun HomeEmptyStateContent(
    onCreateFirstGroup: () -> Unit,
    onOpenJoinByCode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalHisaabStrings.current
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OverallHisaabBanner(
            overallNet = 0L,
            totalMilna = 0L,
            totalDena = 0L
        )

        HisaabCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(HisaabColors.primaryContainer)
                        .border(1.dp, BrushedGoldPrimary.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.GroupAdd,
                        contentDescription = "No groups",
                        tint = BrushedGoldPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Text(
                    text = strings.emptyGroupsTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = strings.emptyGroupsSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = HisaabColors.surfaceMuted,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                BrushedGoldButton(
                    onClick = onCreateFirstGroup,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("empty_state_create_group_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Create",
                        tint = BrushedGoldOnPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.createFirstGroupCta,
                        style = MaterialTheme.typography.labelLarge,
                        color = BrushedGoldOnPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(HisaabColors.surfaceElevated)
                        .border(1.dp, TitaniumOutline, RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenJoinByCode)
                        .testTag("empty_state_join_group_code_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = "Join Group via Code",
                            tint = BrushedGoldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.joinGroupViaCodeCta,
                            style = MaterialTheme.typography.labelLarge,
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

/**
 * Screen 5: Create Group (Tactile Obsidian & Brushed Gold)
 */
@Composable
fun CreateGroupScreen(
    onBack: () -> Unit,
    onGroupCreated: (groupId: String) -> Unit,
    onCreateGroup: (name: String, type: String, iconName: String) -> String
) {
    val strings = LocalHisaabStrings.current
    var groupName by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("Trip") }
    var selectedIcon by remember { mutableStateOf("flight_takeoff") }

    val icons = listOf(
        "flight_takeoff" to strings.tr("Trip", "Trip", "यात्रा"),
        "home" to strings.tr("Flat", "Flat", "घर"),
        "local_cafe" to strings.tr("Chai", "Chai", "चाय"),
        "celebration" to strings.tr("Party", "Party", "पार्टी"),
        "directions_car" to strings.tr("Drive", "Drive", "सफ़र")
    )
    val types = listOf("Trip", "Flat", "Office", "Other")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HisaabTopBar(
            title = strings.createGroupTitle,
            subtitle = strings.createGroupSubtitle,
            onBackClick = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Icon Picker Card
            HisaabCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "CHOOSE GROUP ICON",
                        style = MaterialTheme.typography.labelSmall,
                        color = HisaabColors.surfaceMuted
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        icons.forEach { (iconKey, label) ->
                            val isSelected = selectedIcon == iconKey
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) HisaabColors.primaryContainer else RecessedSurface
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) BrushedGoldPrimary else TitaniumOutline,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedIcon = iconKey }
                                    .padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = groupIconForName(iconKey),
                                    contentDescription = label,
                                    tint = if (isSelected) BrushedGoldPrimary else HisaabColors.surfaceMuted
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) BrushedGoldPrimary else HisaabColors.surfaceMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Group Name Input with 40-char counter
            HisaabCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "GROUP NAME",
                            style = MaterialTheme.typography.labelSmall,
                            color = HisaabColors.surfaceMuted
                        )
                        Text(
                            text = "${groupName.length}/40",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = RedditMonoFontFamily),
                            color = HisaabColors.surfaceMuted
                        )
                    }

                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { if (it.length <= 40) groupName = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_group_name_input"),
                        placeholder = { Text("e.g., Goa Trip 2026 or Flat 4B") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = RecessedSurface,
                            focusedContainerColor = RecessedSurface,
                            unfocusedBorderColor = TitaniumOutline,
                            focusedBorderColor = BrushedGoldPrimary
                        )
                    )

                    Text(
                        text = "GROUP TYPE",
                        style = MaterialTheme.typography.labelSmall,
                        color = HisaabColors.surfaceMuted
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        types.forEach { type ->
                            val isSelected = selectedType == type
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (isSelected) BrushedGoldPrimary else RecessedSurface
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) BrushedGoldPrimary else TitaniumOutline,
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                    .clickable { selectedType = type }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = type,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) BrushedGoldOnPrimary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Locked INR Currency Info Card
            HisaabCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "DEFAULT CURRENCY",
                            style = MaterialTheme.typography.labelSmall,
                            color = HisaabColors.surfaceMuted
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Indian Rupee (₹ INR)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(RecessedSurface)
                            .border(1.dp, TitaniumOutline, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "₹ INR · Locked",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = RedditMonoFontFamily),
                            color = BrushedGoldPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            BrushedGoldButton(
                onClick = {
                    val finalName = groupName.trim()
                    if (finalName.isNotBlank()) {
                        val newId = onCreateGroup(finalName, selectedType, selectedIcon)
                        onGroupCreated(newId)
                    }
                },
                enabled = groupName.trim().isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_create_group_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Create",
                    tint = if (groupName.trim().isNotBlank()) BrushedGoldOnPrimary else HisaabColors.surfaceMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.tr(
                        en = "Create group & add members",
                        hinglish = "Group banayein & members jodein",
                        hi = "ग्रुप बनाएं और सदस्य जोड़ें"
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Screen 6: Stitch "Members Jodein" Screen (members_jodein.html)
 * - Prominent GROUP INVITE CODE card (recessed gold code + Copy Code, WhatsApp, Copy Link, QR Code)
 * - Pick from Phone Contacts brushed-gold container action card
 * - Manual Name & +91 Mobile Number inputs + "+ Add Member to Group" brushed-gold CTA
 * - ADDED MEMBERS (N) list card with Admin/UPI Ready & Placeholder badges
 * - Sticky bottom "Done · Open Group (N)" CTA
 */
@Composable
fun AddMembersScreen(
    group: HisaabGroup,
    currentUserId: String,
    onBack: () -> Unit,
    onAddMemberWithAutoDetect: (name: String, phone: String, onSuccess: () -> Unit) -> Unit,
    onRemoveMember: (memberId: String) -> Unit,
    onDone: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalHisaabStrings.current
    var memberName by remember { mutableStateOf("") }
    var memberPhone by remember { mutableStateOf("") }
    var showQrDialog by remember { mutableStateOf(false) }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { pickedUri: Uri? ->
        if (pickedUri != null) {
            val (pickedName, pickedTenDigits) = resolvePickedContactNameAndPhone(context, pickedUri)
            if (pickedName.isNotBlank()) {
                memberName = pickedName.take(36)
            }
            if (pickedTenDigits.isNotBlank()) {
                memberPhone = pickedTenDigits
                if (normalizeIndianPhone(pickedTenDigits) == null) {
                    onShowMessage(
                        strings.tr(
                            en = "Picked contact number must be a valid 10-digit +91 mobile starting with 6, 7, 8, or 9.",
                            hinglish = "Contact ka number 10-digit +91 mobile (6, 7, 8, ya 9 se shuru) hona chahiye.",
                            hi = "चुने गए संपर्क का नंबर 6, 7, 8 या 9 से शुरू होने वाला 10-अंकीय +91 नंबर होना चाहिए।"
                        )
                    )
                } else {
                    onShowMessage(
                        strings.tr(
                            en = "Auto-filled ${pickedName.ifBlank { "contact" }} (+91 $pickedTenDigits)",
                            hinglish = "${pickedName.ifBlank { "Contact" }} (+91 $pickedTenDigits) auto-fill ho gaya!",
                            hi = "${pickedName.ifBlank { "संपर्क" }} (+91 $pickedTenDigits) स्वतः भर दिया गया!"
                        )
                    )
                }
            } else {
                onShowMessage(
                    strings.tr(
                        en = "No mobile number found for ${pickedName.ifBlank { "this contact" }}.",
                        hinglish = "${pickedName.ifBlank { "Is contact" }} ka mobile number nahi mila.",
                        hi = "${pickedName.ifBlank { "इस संपर्क" }} का मोबाइल नंबर नहीं मिला।"
                    )
                )
            }
        }
    }

    val readContactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            contactPickerLauncher.launch(null)
        } else {
            onShowMessage(
                strings.tr(
                    en = "Contacts permission is needed to pick a friend from your phonebook.",
                    hinglish = "Contacts se dost chunne ke liye Contacts permission allow karein.",
                    hi = "फ़ोन संपर्कों से मित्र चुनने के लिए संपर्क अनुमति आवश्यक है।"
                )
            )
        }
    }

    val launchContactPicker: () -> Unit = {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            contactPickerLauncher.launch(null)
        } else {
            readContactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    val sixCharCode = group.sixCharInviteCode
    val inviteLink = group.deepLinkInviteUri
    val qrBitmap = remember(inviteLink) { generateZxingQrBitmap(inviteLink, 512) }
    val members = group.parsedMembers()

    Scaffold(
        containerColor = ObsidianBackground,
        contentWindowInsets = WindowInsets.systemBars,
        topBar = {
            HisaabTopBar(
                title = strings.tr(
                    en = "Add Members · ${group.name}",
                    hinglish = "Members Jodein",
                    hi = "सदस्य जोड़ें"
                ),
                onBackClick = onBack
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianBackground.copy(alpha = 0.94f))
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(thickness = 1.dp, color = TitaniumOutline)
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    BrushedGoldButton(
                        onClick = onDone,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("done_adding_members_button")
                    ) {
                        Text(
                            text = "${strings.finishAndOpenGroup} (${members.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrushedGoldOnPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Group Invite Code Card (members_jodein.html lines 129-156)
            HisaabCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.tr("GROUP INVITE CODE", "GROUP INVITE CODE", "ग्रुप आमंत्रण कोड"),
                        style = MaterialTheme.typography.labelSmall,
                        color = HisaabColors.surfaceMuted
                    )

                    HisaabRecessedWell(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sixCharCode,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = RedditMonoFontFamily,
                                    letterSpacing = 3.sp
                                ),
                                color = BrushedGoldPrimary,
                                modifier = Modifier.testTag("group_six_digit_invite_code")
                            )

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(HisaabColors.surfaceElevated)
                                    .border(1.dp, TitaniumOutline, RoundedCornerShape(10.dp))
                                    .clickable {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Hisaab Group Code", sixCharCode))
                                        onShowMessage("6-digit code $sixCharCode copied!")
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("copy_invite_code_only_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy Code",
                                        tint = BrushedGoldPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Copy Code",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // WhatsApp Share (Mint Emerald Container)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(HisaabColors.receivableContainer)
                                .border(1.dp, HisaabColors.receivable.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable {
                                    val fullInviteText = "Join our '${group.name}' group on Hisaab (Hisaab kitaab, bina jhagde ke)!\n6-Digit Invite Code: $sixCharCode\nTap to join in app: $inviteLink\nDirect APK Download: https://github.com/Aman-bot-coder27/Hisaab/releases/latest/download/app-debug.apk"
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, fullInviteText)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Hisaab Invite"))
                                }
                                .testTag("share_whatsapp_invite_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "WhatsApp",
                                    tint = HisaabColors.receivable,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "WhatsApp",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HisaabColors.receivable,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Copy Link
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(HisaabColors.surfaceElevated)
                                .border(1.dp, TitaniumOutline, RoundedCornerShape(10.dp))
                                .clickable {
                                    val fullInviteText = "Join our '${group.name}' group on Hisaab!\n6-Digit Invite Code: $sixCharCode\nTap to join in app: $inviteLink\nDirect APK Download: https://github.com/Aman-bot-coder27/Hisaab/releases/latest/download/app-debug.apk"
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Hisaab Invite", fullInviteText))
                                    onShowMessage("Invite code $sixCharCode & link copied!")
                                }
                                .testTag("copy_invite_link_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Link,
                                    contentDescription = "Copy Link",
                                    tint = HisaabColors.surfaceMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Copy Link",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // QR Code
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(HisaabColors.surfaceElevated)
                                .border(1.dp, TitaniumOutline, RoundedCornerShape(10.dp))
                                .clickable { showQrDialog = true }
                                .testTag("show_qr_code_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCode2,
                                    contentDescription = "QR Code",
                                    tint = BrushedGoldPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "QR Code",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // 2. Contacts & Manual Entry Card (members_jodein.html lines 159-200)
            HisaabCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Pick from Phone Contacts Action Card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(HisaabColors.primaryContainer)
                            .border(1.dp, BrushedGoldPrimary.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .clickable(onClick = launchContactPicker)
                            .padding(12.dp)
                            .testTag("pick_from_contacts_button"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(TitaniumSurface)
                                    .border(1.dp, BrushedGoldPrimary.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Contacts,
                                    contentDescription = "Pick from Phone Contacts",
                                    tint = BrushedGoldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = strings.tr(
                                        en = "Pick from Phone Contacts",
                                        hinglish = "Pick from Phone Contacts",
                                        hi = "फ़ोन संपर्कों से चुनें"
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = HisaabColors.onPrimaryContainer
                                )
                                Text(
                                    text = strings.tr(
                                        en = "Auto-fill name & verified WhatsApp number",
                                        hinglish = "Auto-fill name & verified WhatsApp number",
                                        hi = "नाम और सत्यापित WhatsApp नंबर स्वतः भरें"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RecessedOnSurface
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Open Contacts",
                            tint = BrushedGoldPrimary
                        )
                    }

                    // Manual Name Input
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.tr("NAME", "NAME", "नाम"),
                            style = MaterialTheme.typography.labelSmall,
                            color = HisaabColors.surfaceMuted
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(RecessedSurface)
                                .border(1.dp, TitaniumOutline, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            BasicTextField(
                                value = memberName,
                                onValueChange = { memberName = it.take(36) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_member_name_input"),
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = RecessedOnSurface
                                ),
                                cursorBrush = SolidColor(BrushedGoldPrimary),
                                decorationBox = { innerTextField ->
                                    if (memberName.isEmpty()) {
                                        Text(
                                            text = "e.g. Rohan Verma",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Neutral50
                                        )
                                    }
                                    innerTextField()
                                }
                            )
                        }
                    }

                    // Manual +91 Mobile Input
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.tr("MOBILE NUMBER (+91)", "MOBILE NUMBER (+91)", "मोबाइल नंबर (+91)"),
                            style = MaterialTheme.typography.labelSmall,
                            color = HisaabColors.surfaceMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HisaabRecessedWell(
                                cornerRadius = 12.dp,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    text = "+91",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = RedditMonoFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RecessedSurface)
                                    .border(1.dp, TitaniumOutline, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                BasicTextField(
                                    value = memberPhone,
                                    onValueChange = { input ->
                                        memberPhone = input.filter { it.isDigit() || it == ' ' || it == '+' }.take(15)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("add_member_phone_input"),
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = RecessedOnSurface
                                    ),
                                    cursorBrush = SolidColor(BrushedGoldPrimary),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    decorationBox = { innerTextField ->
                                        if (memberPhone.isEmpty()) {
                                            Text(
                                                text = "10-digit mobile number",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Neutral50
                                            )
                                        }
                                        innerTextField()
                                    }
                                )
                            }
                        }
                    }

                    val phoneDigitsOnly = remember(memberPhone) {
                        val rawDigits = memberPhone.filter { it.isDigit() }
                        if (rawDigits.length == 12 && rawDigits.startsWith("91")) rawDigits.substring(2)
                        else if (rawDigits.length == 11 && rawDigits.startsWith("0")) rawDigits.substring(1)
                        else rawDigits
                    }
                    val hasInvalidIndianPrefix = phoneDigitsOnly.isNotEmpty() && phoneDigitsOnly.first() !in listOf('6', '7', '8', '9')
                    val isPhoneValid = normalizeIndianPhone(memberPhone) != null

                    if (hasInvalidIndianPrefix) {
                        Text(
                            text = strings.tr(
                                en = "Indian +91 mobile numbers must start with 6, 7, 8, or 9 (10 digits).",
                                hinglish = "Valid 10-digit +91 mobile number 6, 7, 8, ya 9 se shuru hona chahiye.",
                                hi = "+91 मोबाइल नंबर 6, 7, 8 या 9 से शुरू होना चाहिए (10 अंक)।"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = HisaabColors.payable,
                            modifier = Modifier.testTag("add_member_phone_prefix_error")
                        )
                    }

                    Text(
                        text = strings.tr(
                            en = "Sahi WhatsApp number daalein taaki dost join karte hi auto-link ho sake (10 digits starting with 6, 7, 8, or 9).",
                            hinglish = "Sahi WhatsApp number daalein taaki dost join karte hi auto-link ho sake",
                            hi = "सही WhatsApp नंबर डालें ताकि दोस्त जॉइन करते ही ऑटो-लिंक हो सके"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = HisaabColors.surfaceMuted,
                        modifier = Modifier.testTag("add_member_whatsapp_reminder_text")
                    )

                    // + Add Member to Group Brushed-Gold CTA
                    BrushedGoldButton(
                        onClick = {
                            if (!isPhoneValid) {
                                onShowMessage("Valid 10-digit +91 mobile number daalein (6, 7, 8, ya 9 se shuru). Sahi WhatsApp number daalein taaki dost join karte hi auto-link ho sake")
                                return@BrushedGoldButton
                            }
                            onAddMemberWithAutoDetect(memberName, memberPhone) {
                                memberName = ""
                                memberPhone = ""
                            }
                        },
                        enabled = memberName.trim().isNotBlank() && !hasInvalidIndianPrefix,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_member_submit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = "Add Member",
                            tint = if (memberName.trim().isNotBlank() && !hasInvalidIndianPrefix) BrushedGoldOnPrimary else HisaabColors.surfaceMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.tr(
                                en = "+ Add Member to Group",
                                hinglish = "+ Add Member to Group",
                                hi = "+ ग्रुप में सदस्य जोड़ें"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // 3. Added Members List (members_jodein.html lines 203-224)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ADDED MEMBERS (${members.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = HisaabColors.surfaceMuted
                )

                HisaabCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        members.forEachIndexed { idx, member ->
                            if (idx > 0) {
                                HorizontalDivider(thickness = 1.dp, color = TitaniumOutline)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    MemberAvatar(
                                        initials = member.avatarInitials,
                                        size = 40.dp,
                                        isPlaceholder = member.isPlaceholder,
                                        accentIndex = idx,
                                        hasGoldRing = member.id == currentUserId || idx == 0
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = if (member.id == currentUserId) "${member.name} (You)" else member.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val phoneFormatted = formatIndianPhoneDisplay(member.phone)
                                        Text(
                                            text = if (member.isPlaceholder) {
                                                "Placeholder · Auto-links $phoneFormatted on signup"
                                            } else {
                                                "${member.role} · ${if (member.hasValidUpi) "UPI Ready ✓" else phoneFormatted}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (member.isPlaceholder) HisaabColors.surfaceMuted else HisaabColors.receivable
                                        )
                                    }
                                }

                                if (member.id != currentUserId) {
                                    IconButton(
                                        onClick = { onRemoveMember(member.id) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove ${member.name}",
                                            tint = HisaabColors.surfaceMuted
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

    // Scannable ZXing QR Code Modal
    if (showQrDialog) {
        Dialog(onDismissRequest = { showQrDialog = false }) {
            HisaabCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                showGoldCornerChamfers = true
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Join ${group.name}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = "Scan QR or enter the 6-digit invite code in Hisaab",
                        style = MaterialTheme.typography.bodySmall,
                        color = HisaabColors.surfaceMuted,
                        textAlign = TextAlign.Center
                    )

                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .border(1.dp, TitaniumOutline, RoundedCornerShape(14.dp))
                            .padding(12.dp)
                            .testTag("zxing_qr_code_box"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Scannable QR code for $inviteLink",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    HisaabRecessedWell(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Hisaab Group Code", sixCharCode))
                                onShowMessage("Code $sixCharCode copied!")
                            },
                        cornerRadius = 12.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "6-DIGIT INVITE CODE (TAP TO COPY)",
                                style = MaterialTheme.typography.labelSmall,
                                color = HisaabColors.surfaceMuted
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = sixCharCode,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = RedditMonoFontFamily,
                                    letterSpacing = 3.sp
                                ),
                                color = BrushedGoldPrimary
                            )
                        }
                    }

                    BrushedGoldButton(
                        onClick = { showQrDialog = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("close_qr_dialog_button")
                    ) {
                        Text(
                            text = "Close",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrushedGoldOnPrimary
                        )
                    }
                }
            }
        }
    }
}
