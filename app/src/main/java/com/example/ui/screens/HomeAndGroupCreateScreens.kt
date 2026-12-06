package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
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
import com.example.data.DebtSimplifier
import com.example.data.HisaabGroup
import com.example.data.formatIndianPhoneDisplay
import com.example.ui.components.*
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.HisaabColors
import com.example.ui.theme.HisaabMonoTextStyles
import com.example.ui.theme.LocalHisaabStrings
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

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
                    if (bitMatrix.get(x, y)) android.graphics.Color.parseColor("#1D1B17")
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
 * Screen 3 & Screen 4: Home (Groups List + Overall Hisaab Banner + Empty State when 0 groups exist)
 */
@Composable
fun HomeGroupsScreen(
    groups: List<HisaabGroup>,
    overallNet: Long,
    totalMilna: Long,
    totalDena: Long,
    unreadNotificationsCount: Int,
    computeMyNetInGroup: (String) -> Long,
    computeGroupTotalSpent: (String) -> Long,
    onOpenGroup: (String) -> Unit,
    onOpenCreateGroup: () -> Unit,
    onJoinGroupByCode: (String) -> Unit,
    onOpenBuddyChat: () -> Unit,
    onOpenNotifications: () -> Unit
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
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Top Header
            HomeTopHeader(
                unreadNotificationsCount = unreadNotificationsCount,
                onOpenBuddyChat = onOpenBuddyChat,
                onOpenNotifications = onOpenNotifications
            )

            if (groups.isEmpty()) {
                // Screen 4: Home (Empty State — 0 Groups: "Koi hisaab pending nahi!")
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
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Overall Hisaab Summary Banner
                    item {
                        OverallHisaabBanner(
                            overallNet = overallNet,
                            totalMilna = totalMilna,
                            totalDena = totalDena
                        )
                    }

                    // Join Group via Code Action Row
                    item {
                        OutlinedButton(
                            onClick = { showJoinByCodeDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("home_join_group_code_button"),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Key,
                                contentDescription = "Join Group via Code",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.joinGroupViaCodeCta,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Search Bar
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_search_input"),
                            placeholder = {
                                Text(
                                    text = strings.searchGroupsPlaceholder,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search"
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear search"
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = HisaabColors.surfaceContainerLowest,
                                focusedContainerColor = HisaabColors.surfaceContainerLowest
                            )
                        )
                    }

                    // Filter Chips Row (All, Unsettled, Settled)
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
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary
                                            else HisaabColors.surfaceContainerLowest
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(999.dp)
                                        )
                                        .clickable { selectedFilter = key }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                        .testTag("filter_chip_${key.lowercase()}")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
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
                                containerColor = HisaabColors.surfaceContainerLow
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
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = strings.tr(
                                            en = "Try clearing your search or switching filter tab.",
                                            hinglish = "Search clear karein ya doosra filter tab chunein.",
                                            hi = "खोज साफ़ करें या दूसरा फ़िल्टर टैब चुनें।"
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
        }

        // Pill Floating Action Button (+ New Group) with 0.dp shadow
        if (groups.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(onClick = onOpenCreateGroup)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .testTag("new_group_fab")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = strings.newGroupFabLabel,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.newGroupFabLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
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
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp)),
            shape = RoundedCornerShape(12.dp),
            color = HisaabColors.surfaceContainerLowest,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = "Invite Code",
                            tint = MaterialTheme.colorScheme.secondary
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        fontFamily = FiraCodeFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("cancel_join_group_code_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = strings.tr("Cancel", "Cancel", "रद्द करें"),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Button(
                        onClick = { onJoinCodeSubmitted(codeInput) },
                        enabled = codeInput.trim().length >= 4,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("confirm_join_group_code_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = strings.tr("Join Group", "Group Join Karein", "ग्रुप से जुड़ें"),
                            style = MaterialTheme.typography.titleSmall,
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
    val strings = LocalHisaabStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "₹",
                        fontFamily = FiraCodeFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Hisaab",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = strings.tagline,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Buddy AI Assistant Pill Button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .border(1.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenBuddyChat)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("header_buddy_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Buddy AI",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Buddy",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Notifications Bell with Unread Terracotta Dot
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(HisaabColors.surfaceContainerLowest)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenNotifications)
                        .testTag("header_notifications_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = "Notifications",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                    if (unreadNotificationsCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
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
        containerColor = HisaabColors.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.netHisaabSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    RupeeText(
                        amount = overallNet,
                        signed = true,
                        style = HisaabMonoTextStyles.HeroDisplay,
                        color = when {
                            overallNet > 0L -> HisaabColors.success
                            overallNet < 0L -> HisaabColors.error
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
                SemanticBalanceBadge(netAmount = overallNet, showAmount = false)
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Total Milna hai
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(HisaabColors.successContainer)
                        .padding(10.dp)
                ) {
                    Text(
                        text = strings.totalMilnaHai,
                        style = MaterialTheme.typography.labelSmall,
                        color = HisaabColors.success
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "+${DebtSimplifier.formatRupees(totalMilna)}",
                        style = HisaabMonoTextStyles.CardAmount,
                        color = HisaabColors.success
                    )
                }

                // Total Dena hai
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(HisaabColors.errorContainer)
                        .padding(10.dp)
                ) {
                    Text(
                        text = strings.totalDenaHai,
                        style = MaterialTheme.typography.labelSmall,
                        color = HisaabColors.error
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (totalDena > 0) "−${DebtSimplifier.formatRupees(totalDena)}" else "₹0",
                        style = HisaabMonoTextStyles.CardAmount,
                        color = HisaabColors.error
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
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = groupIconForName(group.iconName),
                            contentDescription = group.type,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = group.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${group.type} • ${members.size} $membersLabel • $totalLabel ${DebtSimplifier.formatRupees(totalSpent)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    RupeeText(
                        amount = myNet,
                        signed = true,
                        style = HisaabMonoTextStyles.CardAmount,
                        color = when {
                            myNet > 0L -> HisaabColors.success
                            myNet < 0L -> HisaabColors.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    SemanticBalanceBadge(netAmount = myNet, showAmount = false)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            // Member avatars preview + status line
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    members.take(4).forEachIndexed { idx, m ->
                        MemberAvatar(
                            initials = m.avatarInitials,
                            size = 26.dp,
                            isPlaceholder = m.isPlaceholder,
                            accentIndex = idx
                        )
                    }
                }

                Text(
                    text = when {
                        myNet > 0L -> "${strings.youAreOwedLabel} +${DebtSimplifier.formatRupees(myNet)}"
                        myNet < 0L -> "${strings.youOweLabel} −${DebtSimplifier.formatRupees(kotlin.math.abs(myNet))}"
                        else -> "${strings.settledLabel} · ₹0"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Screen 4: Home (Empty State — 0 Groups: "Koi hisaab pending nahi!")
 * Zero fake pre-loaded demo buttons.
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
            containerColor = HisaabColors.surfaceContainerLowest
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
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.GroupAdd,
                        contentDescription = "No groups",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Text(
                    text = strings.emptyGroupsTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = strings.emptyGroupsSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onCreateFirstGroup,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("empty_state_create_group_button"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Create")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.createFirstGroupCta,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                OutlinedButton(
                    onClick = onOpenJoinByCode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("empty_state_join_group_code_button"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = "Join Group via Code",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.joinGroupViaCodeCta,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/**
 * Screen 5: Create Group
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
            .background(MaterialTheme.colorScheme.background)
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Icon Picker Card
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "CHOOSE GROUP ICON",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                    .clickable { selectedIcon = iconKey }
                                    .padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = groupIconForName(iconKey),
                                    contentDescription = label,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Group Name Input with 40-char counter
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${groupName.length}/40",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FiraCodeFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        shape = RoundedCornerShape(8.dp)
                    )

                    Text(
                        text = "GROUP TYPE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else HisaabColors.surfaceContainerLow
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                    .clickable { selectedType = type }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = type,
                                    style = MaterialTheme.typography.labelMedium.copy(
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

            // Locked INR Currency Info Card
            HisaabCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = HisaabColors.surfaceContainerLow
            ) {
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Indian Rupee (₹ INR)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(HisaabColors.surfaceContainerHigh)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "₹ INR · Locked",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FiraCodeFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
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
                    .height(52.dp)
                    .testTag("submit_create_group_button"),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = "Create")
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.tr(
                        en = "Create group & add members",
                        hinglish = "Group banayein & members jodein",
                        hi = "ग्रुप बनाएं और सदस्य जोड़ें"
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Screen 6: Add Members & Invite
 * - No manual "Not on app yet · Placeholder" toggle.
 * - Automatic phone lookup in Firestore `/users` by normalized E.164 `+91XXXXXXXXXX`.
 * - Prevents duplicate `+91` phone numbers in the same group ("Yeh member pehle se group mein hai").
 * - Rectangular 12.dp dialog with a real scannable ZXing QR matrix and a "Close" button.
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

    val sixCharCode = group.sixCharInviteCode
    val inviteLink = group.deepLinkInviteUri // "hisaab://join?code=$sixCharCode"
    val qrBitmap = remember(inviteLink) { generateZxingQrBitmap(inviteLink, 512) }
    val members = group.parsedMembers()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HisaabTopBar(
            title = "${strings.addMembersTitle} · ${group.name}",
            subtitle = "Invite via 6-digit code $sixCharCode or +91 number",
            onBackClick = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Instant Invite Card (6-Digit Code + hisaab://join Deep Link + WhatsApp Share, Copy, QR Modal)
            HisaabCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = HisaabColors.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "6-DIGIT GROUP INVITE CODE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = sixCharCode,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = FiraCodeFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("group_six_digit_invite_code")
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Hisaab Group Code", sixCharCode))
                                onShowMessage("6-digit code $sixCharCode copied!")
                            },
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("copy_invite_code_only_button"),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy 6-Digit Code",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Copy Code",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "DEEP LINK: $inviteLink\nAPK DOWNLOAD: https://github.com/Aman-bot-coder27/Hisaab/releases/latest/download/app-debug.apk",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FiraCodeFontFamily),
                        color = MaterialTheme.colorScheme.secondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Share via WhatsApp / Android Share Sheet
                        Button(
                            onClick = {
                                val fullInviteText = "Join our '${group.name}' group on Hisaab (Hisaab kitaab, bina jhagde ke)!\n6-Digit Invite Code: $sixCharCode\nTap to join in app: $inviteLink\nDirect APK Download: https://github.com/Aman-bot-coder27/Hisaab/releases/latest/download/app-debug.apk"
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, fullInviteText)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Hisaab Invite"))
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("share_whatsapp_invite_button"),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share on WhatsApp",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "WhatsApp",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        // Copy Link
                        OutlinedButton(
                            onClick = {
                                val fullInviteText = "Join our '${group.name}' group on Hisaab!\n6-Digit Invite Code: $sixCharCode\nTap to join in app: $inviteLink\nDirect APK Download: https://github.com/Aman-bot-coder27/Hisaab/releases/latest/download/app-debug.apk"
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Hisaab Invite", fullInviteText))
                                onShowMessage("Invite code $sixCharCode & link copied!")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_invite_link_button"),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Link",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Copy",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        // QR Code Button
                        OutlinedButton(
                            onClick = { showQrDialog = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("show_qr_code_button"),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCode2,
                                contentDescription = "QR Code",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "QR",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Automatic Phone Lookup & Auto-Placeholder Member Form (Zero Manual Switch)
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.addMemberSectionTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = memberName,
                        onValueChange = { memberName = it.take(36) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_member_name_input"),
                        label = { Text(strings.friendNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .height(52.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(HisaabColors.surfaceContainerLow)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "🇮🇳 +91",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = FiraCodeFontFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        OutlinedTextField(
                            value = memberPhone,
                            onValueChange = { input ->
                                memberPhone = input.filter { it.isDigit() || it == ' ' || it == '+' }.take(15)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_member_phone_input"),
                            label = { Text(strings.mobileNumberLabel) },
                            placeholder = { Text("98111 22233") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(HisaabColors.surfaceContainerLow)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = strings.autoDetectHelperText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            onAddMemberWithAutoDetect(memberName, memberPhone) {
                                memberName = ""
                                memberPhone = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_member_submit_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(imageVector = Icons.Default.PersonAdd, contentDescription = "Add")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.addMemberButton,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Added Members List
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "ADDED MEMBERS (${members.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    members.forEachIndexed { idx, member ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                MemberAvatar(
                                    initials = member.avatarInitials,
                                    isPlaceholder = member.isPlaceholder,
                                    accentIndex = idx
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = if (member.id == currentUserId) "${member.name} (You)" else member.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val phoneFormatted = formatIndianPhoneDisplay(member.phone)
                                    Text(
                                        text = if (member.isPlaceholder) {
                                            "Not on app yet · Auto-links $phoneFormatted on signup"
                                        } else {
                                            "${member.role} • ${member.upiId.ifBlank { phoneFormatted }}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (member.isPlaceholder) HisaabColors.warning
                                        else MaterialTheme.colorScheme.onSurfaceVariant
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
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("done_adding_members_button"),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "${strings.finishAndOpenGroup} (${members.size})",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }

    // Rectangular 12.dp Dialog containing a real scannable ZXing QR Matrix, 6-Digit Invite Code, and a "Close" button
    if (showQrDialog) {
        Dialog(onDismissRequest = { showQrDialog = false }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                color = HisaabColors.surfaceContainerLowest,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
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

                    // Prominent 6-Digit Invite Code Badge inside QR Dialog
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(HisaabColors.surfaceContainerLow)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            .clickable {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Hisaab Group Code", sixCharCode))
                                onShowMessage("6-digit code $sixCharCode copied!")
                            }
                            .padding(vertical = 10.dp, horizontal = 14.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "6-DIGIT INVITE CODE (TAP TO COPY)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = sixCharCode,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = FiraCodeFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Text(
                        text = "$inviteLink\nDirect APK Download: https://github.com/Aman-bot-coder27/Hisaab/releases/latest/download/app-debug.apk",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FiraCodeFontFamily),
                        color = MaterialTheme.colorScheme.secondary,
                        textAlign = TextAlign.Center
                    )

                    OutlinedButton(
                        onClick = {
                            val fullInviteText = "Join our '${group.name}' group on Hisaab (Hisaab kitaab, bina jhagde ke)!\n6-Digit Invite Code: $sixCharCode\nTap to join in app: $inviteLink\nDirect APK Download: https://github.com/Aman-bot-coder27/Hisaab/releases/latest/download/app-debug.apk"
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, fullInviteText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Hisaab Invite"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("qr_dialog_share_whatsapp_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Invite",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Share Invite on WhatsApp",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Button(
                        onClick = { showQrDialog = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("close_qr_dialog_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Close",
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
