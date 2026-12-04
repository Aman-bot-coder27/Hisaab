package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DebtSimplifier
import com.example.data.GroupMember
import com.example.data.HisaabGroup
import com.example.ui.components.*
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.HisaabColors
import com.example.ui.theme.HisaabMonoTextStyles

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
    onOpenBuddyChat: () -> Unit,
    onOpenNotifications: () -> Unit,
    onRestoreSampleGroups: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") } // "All", "Unsettled", "Settled"

    val filteredGroups = remember(groups, searchQuery, selectedFilter) {
        groups.filter { grp ->
            val matchesQuery = searchQuery.isBlank() ||
                grp.name.contains(searchQuery.trim(), ignoreCase = true) ||
                grp.type.contains(searchQuery.trim(), ignoreCase = true)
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
                // Screen 4: Home (Empty State — 0 Groups)
                HomeEmptyStateContent(
                    onCreateFirstGroup = onOpenCreateGroup,
                    onRestoreSampleGroups = onRestoreSampleGroups,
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
                                    text = "Search groups (Goa, Flat 4B, Chai...)",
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
                            "All" to "All (${groups.size})",
                            "Unsettled" to "Unsettled ($unsettledCount)",
                            "Settled" to "Settled ($settledCount)"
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
                                        else MaterialTheme.colorScheme.onSurface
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
                                        text = "No matching groups found",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Try clearing your search or switching filter tab.",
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
                        contentDescription = "New Group",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "New Group",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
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
                        text = "Bina jhagde ke",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            color = MaterialTheme.colorScheme.secondary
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
                        text = "OVERALL HISAAB · NET BALANCE",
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
                // Aapko milna hai
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(HisaabColors.successContainer)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Aapko milna hai",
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

                // Aapko dena hai
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(HisaabColors.errorContainer)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Aapko dena hai",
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
                            text = "${group.type} • ${group.members.size} members • Total ${DebtSimplifier.formatRupees(totalSpent)}",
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
                    group.members.take(4).forEachIndexed { idx, m ->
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
                        myNet > 0L -> "Aapko milna hai +${DebtSimplifier.formatRupees(myNet)}"
                        myNet < 0L -> "Aapko dena hai −${DebtSimplifier.formatRupees(kotlin.math.abs(myNet))}"
                        else -> "All settled up · ₹0"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Screen 4: Home (Empty State — 0 Groups)
 */
@Composable
private fun HomeEmptyStateContent(
    onCreateFirstGroup: () -> Unit,
    onRestoreSampleGroups: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Zeroed Overall Hisaab Banner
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
                    text = "Koi hisaab pending nahi!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Apna pehla group banayein — Goa trip, flat rent, ya office chai ka hisaab shuru karein.",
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
                        text = "+ Pehla group banao",
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                TextButton(
                    onClick = onRestoreSampleGroups,
                    modifier = Modifier.testTag("restore_demo_groups_button")
                ) {
                    Text(
                        text = "Restore 4 Sample Demo Groups (Goa, Flat 4B, Chai)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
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
    var groupName by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("Trip") }
    var selectedIcon by remember { mutableStateOf("flight_takeoff") }

    val icons = listOf(
        "flight_takeoff" to "Trip",
        "home" to "Flat",
        "local_cafe" to "Chai",
        "celebration" to "Party",
        "directions_car" to "Drive"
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
            title = "Create New Group",
            subtitle = "Naya group banayein",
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
                                    else MaterialTheme.colorScheme.onSurfaceVariant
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
                        placeholder = { Text("e.g., Manali Backpacking 2026") },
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
                                    else MaterialTheme.colorScheme.onSurface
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
                    val finalName = groupName.trim().ifBlank { "Manali Trip 2026" }
                    val newId = onCreateGroup(finalName, selectedType, selectedIcon)
                    onGroupCreated(newId)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_create_group_button"),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = "Create")
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Create group & add members",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }
}

/**
 * Screen 6: Add Members & Invite
 */
@Composable
fun AddMembersScreen(
    group: HisaabGroup,
    onBack: () -> Unit,
    onAddMember: (name: String, phone: String, isPlaceholder: Boolean) -> Unit,
    onRemoveMember: (memberId: String) -> Unit,
    onDone: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var memberName by remember { mutableStateOf("") }
    var memberPhone by remember { mutableStateOf("") }
    var isPlaceholderMember by remember { mutableStateOf(true) }
    var showQrDialog by remember { mutableStateOf(false) }

    val inviteLink = "https://hisaab.app/join/${group.id}"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HisaabTopBar(
            title = "Add Members · ${group.name}",
            subtitle = "Doston ko invite ya placeholder add karein",
            onBackClick = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Instant Invite Card (WhatsApp Share, Copy Link, QR Modal)
            HisaabCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = HisaabColors.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "INSTANT INVITE LINK",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = inviteLink,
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
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Join our '${group.name}' group on Hisaab (Hisaab kitaab, bina jhagde ke): $inviteLink"
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Hisaab Invite"))
                            },
                            modifier = Modifier
                                .weight(1.4f)
                                .height(48.dp)
                                .testTag("share_whatsapp_invite_button"),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share on WhatsApp",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "WhatsApp Invite",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        // Copy Link
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Hisaab Invite", inviteLink))
                                onShowMessage("Invite link copied to clipboard!")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_invite_link_button"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Link",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy", style = MaterialTheme.typography.labelMedium)
                        }

                        // QR Code Button
                        OutlinedButton(
                            onClick = { showQrDialog = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("show_qr_code_button"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCode2,
                                contentDescription = "QR Code"
                            )
                        }
                    }
                }
            }

            // Add by Phone or Placeholder Member Form
            HisaabCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "ADD MEMBER BY PHONE OR PLACEHOLDER",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = memberName,
                        onValueChange = { memberName = it.take(36) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_member_name_input"),
                        label = { Text("Friend's Name (e.g., Kabir Nair)") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )

                    OutlinedTextField(
                        value = memberPhone,
                        onValueChange = { memberPhone = it.take(15) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_member_phone_input"),
                        label = { Text("Mobile Number (+91 optional)") },
                        placeholder = { Text("+91 98201 11223") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )

                    // Placeholder member switch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(HisaabColors.surfaceContainerLow)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Not on app yet · Placeholder",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Track splits now; they can claim their profile via WhatsApp later",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isPlaceholderMember,
                            onCheckedChange = { isPlaceholderMember = it }
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (memberName.isBlank()) {
                                onShowMessage("Please enter a member name")
                            } else {
                                onAddMember(
                                    memberName,
                                    memberPhone.ifBlank { "+91 98111 22334" },
                                    isPlaceholderMember
                                )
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
                            text = "+ Add to ${group.name}",
                            style = MaterialTheme.typography.labelLarge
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
                        text = "ADDED MEMBERS (${group.members.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    group.members.forEachIndexed { idx, member ->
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
                                        text = member.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (member.isPlaceholder) "Not on app yet · Placeholder"
                                        else "${member.role} • ${member.upiId.ifBlank { member.phone }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (member.isPlaceholder) HisaabColors.warning
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (member.id != "m_aarav") {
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
                    text = "Done (${group.members.size} members)",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }

    if (showQrDialog) {
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = {
                Text(
                    text = "Join ${group.name}",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Simulated crisp QR matrix canvas
                    Box(
                        modifier = Modifier
                            .size(180.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val qrColor = MaterialTheme.colorScheme.onSurface
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cells = 9
                            val cellSize = size.width / cells
                            for (r in 0 until cells) {
                                for (c in 0 until cells) {
                                    val isCorner = (r < 3 && c < 3) || (r < 3 && c >= cells - 3) || (r >= cells - 3 && c < 3)
                                    val isPattern = ((r * 7 + c * 13 + group.id.hashCode()) % 2 == 0)
                                    if (isCorner || isPattern) {
                                        drawRect(
                                            color = qrColor,
                                            topLeft = Offset(c * cellSize, r * cellSize),
                                            size = Size(cellSize * 0.88f, cellSize * 0.88f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = "Scan with any camera or UPI app to join ${group.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showQrDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}
