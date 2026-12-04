package com.example.data

/**
 * Pre-loaded sample data for Aarav Mehta (+91 98765 43210, aarav@okicici)
 * matching exact numbers from the specification:
 * 1. Goa Trip 2026: +₹1,850 (Total spent: ₹10,140 across 4 expenses)
 * 2. Koramangala Flat 4B: −₹820
 * 3. Office Chai & Snacks: +₹600
 * 4. Lonavala Weekend: Settled ₹0
 * Overall Hisaab: Net +₹1,630 | Aapko milna hai +₹2,450 | Aapko dena hai −₹820
 */
object SampleDataSeeder {

    val memberAarav = GroupMember(
        id = "m_aarav",
        name = "Aarav Mehta",
        phone = "+91 98765 43210",
        upiId = "aarav@okicici",
        avatarInitials = "AM",
        role = "Admin",
        avatarColorKey = "primary",
        isPlaceholder = false
    )
    val memberRahul = GroupMember(
        id = "m_rahul",
        name = "Rahul Sharma",
        phone = "+91 98112 34091",
        upiId = "rahul@okhdfcbank",
        avatarInitials = "RS",
        role = "Member",
        avatarColorKey = "secondary",
        isPlaceholder = false
    )
    val memberPriya = GroupMember(
        id = "m_priya",
        name = "Priya Verma",
        phone = "+91 97401 88210",
        upiId = "priya@okaxis",
        avatarInitials = "PV",
        role = "Member",
        avatarColorKey = "tertiary",
        isPlaceholder = false
    )
    val memberAman = GroupMember(
        id = "m_aman",
        name = "Aman Gupta",
        phone = "+91 99204 11580",
        upiId = "aman@ybl",
        avatarInitials = "AG",
        role = "Member",
        avatarColorKey = "neutral",
        isPlaceholder = false
    )
    val memberSneha = GroupMember(
        id = "m_sneha",
        name = "Sneha Joshi",
        phone = "+91 98450 77312",
        upiId = "sneha@okicici",
        avatarInitials = "SJ",
        role = "Member",
        avatarColorKey = "neutral",
        isPlaceholder = false
    )
    val memberKabir = GroupMember(
        id = "m_kabir",
        name = "Kabir Nair",
        phone = "+91 98201 11990",
        upiId = "",
        avatarInitials = "KN",
        role = "Placeholder",
        avatarColorKey = "neutral",
        isPlaceholder = true
    )

    fun createProfile(userId: String): UserProfile = defaultProfile(userId)
    fun createGroups(userId: String): List<HisaabGroup> = defaultGroups(userId)
    fun createExpenses(userId: String): List<ExpenseItem> = defaultExpenses(userId)
    fun createSettlements(userId: String): List<SettlementRecord> = defaultSettlements(userId)
    fun createActivities(userId: String): List<ActivityEvent> = defaultActivities(userId)
    fun createNotifications(userId: String): List<AppNotification> = defaultNotifications(userId)

    fun defaultProfile(userId: String) = UserProfile(
        id = userId,
        userId = userId,
        name = "Aarav Mehta",
        phone = "+91 98765 43210",
        upiId = "aarav@okicici",
        avatarInitials = "AM",
        language = "English + Hinglish",
        themeMode = "Light",
        notifyNewExpense = true,
        notifyReminders = true,
        pushNotifications = true,
        whatsappReminders = true
    )

    fun defaultGroups(userId: String): List<HisaabGroup> {
        val goaMembers = listOf(memberAarav, memberRahul, memberPriya, memberAman, memberSneha, memberKabir)
        val flatMembers = listOf(memberAarav, memberPriya, memberRahul, memberAman)
        val officeMembers = listOf(memberAarav, memberRahul, memberPriya, memberAman)
        val lonavalaMembers = listOf(memberAarav, memberRahul, memberPriya, memberSneha)

        return listOf(
            HisaabGroup(
                id = "grp_goa_2026",
                userId = userId,
                ownerId = userId,
                name = "Goa Trip 2026",
                type = "Trip",
                iconName = "flight_takeoff",
                currency = "INR",
                simplifyDebts = true,
                archived = false,
                lastActivityLabel = "Today",
                membersJson = encodeMembersJson(goaMembers),
                members = goaMembers
            ),
            HisaabGroup(
                id = "grp_flat_4b",
                userId = userId,
                ownerId = userId,
                name = "Koramangala Flat 4B",
                type = "Flat",
                iconName = "home",
                currency = "INR",
                simplifyDebts = true,
                archived = false,
                lastActivityLabel = "Yesterday",
                membersJson = encodeMembersJson(flatMembers),
                members = flatMembers
            ),
            HisaabGroup(
                id = "grp_office_chai",
                userId = userId,
                ownerId = userId,
                name = "Office Chai & Snacks",
                type = "Office",
                iconName = "local_cafe",
                currency = "INR",
                simplifyDebts = true,
                archived = false,
                lastActivityLabel = "3 days ago",
                membersJson = encodeMembersJson(officeMembers),
                members = officeMembers
            ),
            HisaabGroup(
                id = "grp_lonavala",
                userId = userId,
                ownerId = userId,
                name = "Lonavala Weekend",
                type = "Trip",
                iconName = "directions_car",
                currency = "INR",
                simplifyDebts = true,
                archived = false,
                lastActivityLabel = "Nov 18",
                membersJson = encodeMembersJson(lonavalaMembers),
                members = lonavalaMembers
            )
        )
    }

    private fun buildExpenseSplits(members: List<GroupMember>, perPerson: Long): List<ExpenseSplit> {
        return members.map { m ->
            ExpenseSplit(
                memberId = m.id,
                memberName = m.name,
                amount = perPerson,
                percentage = 100.0 / members.size.coerceAtLeast(1),
                shares = 1
            )
        }
    }

    fun defaultExpenses(userId: String): List<ExpenseItem> {
        val goaMembers = listOf(memberAarav, memberRahul, memberPriya, memberAman, memberSneha, memberKabir)
        val flatMembers = listOf(memberAarav, memberPriya, memberRahul, memberAman)
        val chaiMembers = listOf(memberAarav, memberRahul, memberPriya, memberAman)

        val goaIds = goaMembers.map { it.id }
        val split800 = goaIds.associateWith { 800 }
        val split450 = goaIds.associateWith { 450 }
        val split300 = goaIds.associateWith { 300 }
        val split140 = goaIds.associateWith { 140 }

        val thalassaComments = listOf(
            ExpenseComment(
                id = "c_1",
                authorId = "m_priya",
                authorName = "Priya Verma",
                text = "Starter mera nahi tha, par theek hai is baar chalega!",
                timeLabel = "10:05 PM",
                timestampLabel = "10:05 PM"
            )
        )

        val flatIds = flatMembers.map { it.id }
        val splitFlat820 = flatIds.associateWith { 820 }

        val chaiIds = chaiMembers.map { it.id }
        val splitChai200 = chaiIds.associateWith { 200 }

        return listOf(
            ExpenseItem(
                id = "exp_goa_thalassa",
                userId = userId,
                ownerId = userId,
                groupId = "grp_goa_2026",
                title = "Beach Shack Dinner at Thalassa",
                amount = 4800L,
                category = "Food",
                paidByMemberId = "m_rahul",
                paidById = "m_rahul",
                addedByName = "Rahul Sharma",
                paidByName = "Rahul Sharma",
                splitType = "Equally",
                splitsJson = encodeIntMapJson(split800),
                splitRawJson = encodeIntMapJson(split800),
                commentsJson = encodeCommentsJson(thalassaComments),
                dateGroupLabel = "14 Mar 2026",
                dateLabel = "14 Mar 2026",
                timeLabel = "14 Mar, 9:42 PM",
                splits = buildExpenseSplits(goaMembers, 800L),
                comments = thalassaComments
            ),
            ExpenseItem(
                id = "exp_goa_scooter",
                userId = userId,
                ownerId = userId,
                groupId = "grp_goa_2026",
                title = "Scooter Rental & Fuel (3 days)",
                amount = 2700L,
                category = "Travel",
                paidByMemberId = "m_aarav",
                paidById = "m_aarav",
                addedByName = "Aarav Mehta",
                paidByName = "Aarav Mehta",
                splitType = "Equally",
                splitsJson = encodeIntMapJson(split450),
                splitRawJson = encodeIntMapJson(split450),
                commentsJson = "[]",
                dateGroupLabel = "14 Mar 2026",
                dateLabel = "14 Mar 2026",
                timeLabel = "14 Mar, 2:15 PM",
                splits = buildExpenseSplits(goaMembers, 450L)
            ),
            ExpenseItem(
                id = "exp_goa_baga",
                userId = userId,
                ownerId = userId,
                groupId = "grp_goa_2026",
                title = "Baga Beach Shack Lunch",
                amount = 1800L,
                category = "Food",
                paidByMemberId = "m_priya",
                paidById = "m_priya",
                addedByName = "Priya Verma",
                paidByName = "Priya Verma",
                splitType = "Equally",
                splitsJson = encodeIntMapJson(split300),
                splitRawJson = encodeIntMapJson(split300),
                commentsJson = "[]",
                dateGroupLabel = "13 Mar 2026",
                dateLabel = "13 Mar 2026",
                timeLabel = "13 Mar, 6:30 PM",
                splits = buildExpenseSplits(goaMembers, 300L)
            ),
            ExpenseItem(
                id = "exp_goa_ferry",
                userId = userId,
                ownerId = userId,
                groupId = "grp_goa_2026",
                title = "Ferry & Water Sports",
                amount = 840L,
                category = "Travel",
                paidByMemberId = "m_aarav",
                paidById = "m_aarav",
                addedByName = "Aarav Mehta",
                paidByName = "Aarav Mehta",
                splitType = "Equally",
                splitsJson = encodeIntMapJson(split140),
                splitRawJson = encodeIntMapJson(split140),
                commentsJson = "[]",
                dateGroupLabel = "13 Mar 2026",
                dateLabel = "13 Mar 2026",
                timeLabel = "13 Mar, 11:20 AM",
                splits = buildExpenseSplits(goaMembers, 140L)
            ),
            ExpenseItem(
                id = "exp_flat_wifi_maid",
                userId = userId,
                ownerId = userId,
                groupId = "grp_flat_4b",
                title = "ACT Fibernet & Maid Salary",
                amount = 3280L,
                category = "Stay",
                paidByMemberId = "m_priya",
                paidById = "m_priya",
                addedByName = "Priya Verma",
                paidByName = "Priya Verma",
                splitType = "Equally",
                splitsJson = encodeIntMapJson(splitFlat820),
                splitRawJson = encodeIntMapJson(splitFlat820),
                commentsJson = "[]",
                dateGroupLabel = "12 Mar 2026",
                dateLabel = "12 Mar 2026",
                timeLabel = "12 Mar, 8:00 PM",
                splits = buildExpenseSplits(flatMembers, 820L)
            ),
            ExpenseItem(
                id = "exp_office_samosa",
                userId = userId,
                ownerId = userId,
                groupId = "grp_office_chai",
                title = "Masala Chai & Samosa Party",
                amount = 800L,
                category = "Food",
                paidByMemberId = "m_aarav",
                paidById = "m_aarav",
                addedByName = "Aarav Mehta",
                paidByName = "Aarav Mehta",
                splitType = "Equally",
                splitsJson = encodeIntMapJson(splitChai200),
                splitRawJson = encodeIntMapJson(splitChai200),
                commentsJson = "[]",
                dateGroupLabel = "10 Mar 2026",
                dateLabel = "10 Mar 2026",
                timeLabel = "10 Mar, 4:30 PM",
                splits = buildExpenseSplits(chaiMembers, 200L)
            )
        )
    }

    fun defaultSettlements(userId: String): List<SettlementRecord> = listOf(
        SettlementRecord(
            id = "set_priya_450",
            userId = userId,
            ownerId = userId,
            groupId = "grp_lonavala",
            groupName = "Lonavala Weekend",
            fromMemberId = "m_priya",
            fromMemberName = "Priya Verma",
            toMemberId = "m_rahul",
            toMemberName = "Rahul Sharma",
            toUpiId = "rahul@okhdfcbank",
            amount = 450L,
            method = "UPI",
            note = "Toll & Fuel share",
            upiTxnId = "UPI/433819204512",
            upiTxId = "UPI/433819204512",
            dateTimeLabel = "12 Mar 2026 • 7:15 PM",
            timestampLabel = "12 Mar 2026 • 7:15 PM"
        )
    )

    fun defaultActivities(userId: String): List<ActivityEvent> = listOf(
        ActivityEvent(
            id = "act_1",
            userId = userId,
            ownerId = userId,
            groupId = "grp_goa_2026",
            groupName = "Goa Trip 2026",
            eventType = "EXPENSE_ADDED",
            type = "EXPENSE_ADDED",
            actorName = "Rahul",
            title = "Rahul added \"Beach Shack Dinner at Thalassa\"",
            subtitle = "Goa Trip 2026 • Paid ₹4,800 (Equally split)",
            amount = 4800L,
            amountImpact = -800L,
            statusLabel = "Dena hai · −₹800",
            targetId = "exp_goa_thalassa",
            referenceId = "exp_goa_thalassa",
            timeLabel = "Today, 9:42 PM",
            timestampLabel = "Today, 9:42 PM"
        ),
        ActivityEvent(
            id = "act_2",
            userId = userId,
            ownerId = userId,
            groupId = "grp_lonavala",
            groupName = "Lonavala Weekend",
            eventType = "SETTLED_UPI",
            type = "SETTLED_UPI",
            actorName = "Priya",
            title = "Priya Verma settled up with Rahul Sharma",
            subtitle = "Lonavala Weekend • Paid via UPI (Ref: #4512)",
            amount = 450L,
            amountImpact = 450L,
            statusLabel = "Settled · ₹450",
            targetId = "set_priya_450",
            referenceId = "set_priya_450",
            timeLabel = "Yesterday",
            timestampLabel = "Yesterday"
        ),
        ActivityEvent(
            id = "act_3",
            userId = userId,
            ownerId = userId,
            groupId = "grp_goa_2026",
            groupName = "Goa Trip 2026",
            eventType = "EXPENSE_DELETED",
            type = "EXPENSE_DELETED",
            actorName = "Aarav",
            title = "Ye expense hata diya gaya (\"Cab to Airport\")",
            subtitle = "Goa Trip 2026 • Removed ₹1,200 duplicate entry",
            amount = 0L,
            amountImpact = 0L,
            statusLabel = "Removed",
            targetId = "",
            referenceId = "",
            timeLabel = "12 Mar",
            timestampLabel = "12 Mar"
        )
    )

    fun defaultNotifications(userId: String): List<AppNotification> = listOf(
        AppNotification(
            id = "notif_1",
            userId = userId,
            ownerId = userId,
            notifType = "REMINDER",
            type = "REMINDER",
            actorName = "Priya",
            title = "Priya Verma sent a ₹820 reminder",
            message = "Koramangala Flat 4B • ACT Fibernet & Maid Salary share (−₹820 Dena hai)",
            body = "Koramangala Flat 4B • ACT Fibernet & Maid Salary share (−₹820 Dena hai)",
            amount = 820L,
            groupId = "grp_flat_4b",
            groupName = "Koramangala Flat 4B",
            targetId = "grp_flat_4b",
            timeLabel = "10 min ago",
            timestampLabel = "10 min ago",
            unread = true,
            isUnread = true
        ),
        AppNotification(
            id = "notif_2",
            userId = userId,
            ownerId = userId,
            notifType = "COMMENT",
            type = "COMMENT",
            actorName = "Priya",
            title = "Priya commented on Thalassa Dinner",
            message = "\"Starter mera nahi tha, par theek hai is baar chalega!\"",
            body = "\"Starter mera nahi tha, par theek hai is baar chalega!\"",
            amount = 0L,
            groupId = "grp_goa_2026",
            groupName = "Goa Trip 2026",
            targetId = "exp_goa_thalassa",
            timeLabel = "25 min ago",
            timestampLabel = "25 min ago",
            unread = true,
            isUnread = true
        ),
        AppNotification(
            id = "notif_3",
            userId = userId,
            ownerId = userId,
            notifType = "EXPENSE",
            type = "EXPENSE",
            actorName = "Rahul",
            title = "Rahul added 'Dinner at Thalassa' (₹4,800)",
            message = "Goa Trip 2026 • Split equally (₹800/each)",
            body = "Goa Trip 2026 • Split equally (₹800/each)",
            amount = 4800L,
            groupId = "grp_goa_2026",
            groupName = "Goa Trip 2026",
            targetId = "exp_goa_thalassa",
            timeLabel = "Today, 9:42 PM",
            timestampLabel = "Today, 9:42 PM",
            unread = false,
            isUnread = false
        ),
        AppNotification(
            id = "notif_4",
            userId = userId,
            ownerId = userId,
            notifType = "SETTLED",
            type = "SETTLED",
            actorName = "Priya",
            title = "Priya settled ₹450 via UPI",
            message = "Lonavala Weekend • Paid to Rahul Sharma",
            body = "Lonavala Weekend • Paid to Rahul Sharma",
            amount = 450L,
            groupId = "grp_lonavala",
            groupName = "Lonavala Weekend",
            targetId = "set_priya_450",
            timeLabel = "Yesterday",
            timestampLabel = "Yesterday",
            unread = false,
            isUnread = false
        )
    )
}
