package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class HisaabViewModel(
    private val repository: HisaabRepository
) : ViewModel() {

    private val auth = FirebaseAuth.getInstance()

    // App theme preference: "Light", "Dark", "System"
    private val _themeMode = MutableStateFlow("Light")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    // Onboarding & Login navigation state
    private val _hasCompletedOnboarding = MutableStateFlow(false)
    val hasCompletedOnboarding: StateFlow<Boolean> = _hasCompletedOnboarding.asStateFlow()

    private val _isLoggedIn = MutableStateFlow(auth.currentUser != null)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _currentUserId = MutableStateFlow(auth.currentUser?.uid ?: "demo_aarav")
    val currentUserId: StateFlow<String> = _currentUserId.asStateFlow()

    // Reactive collections
    private val _profile = MutableStateFlow(SampleDataSeeder.createProfile("demo_aarav"))
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    private val _groups = MutableStateFlow(SampleDataSeeder.createGroups("demo_aarav"))
    val groups: StateFlow<List<HisaabGroup>> = _groups.asStateFlow()

    private val _expenses = MutableStateFlow(SampleDataSeeder.createExpenses("demo_aarav"))
    val expenses: StateFlow<List<HisaabExpense>> = _expenses.asStateFlow()

    private val _settlements = MutableStateFlow(SampleDataSeeder.createSettlements("demo_aarav"))
    val settlements: StateFlow<List<HisaabSettlement>> = _settlements.asStateFlow()

    private val _activities = MutableStateFlow(SampleDataSeeder.createActivities("demo_aarav"))
    val activities: StateFlow<List<HisaabActivity>> = _activities.asStateFlow()

    private val _notifications = MutableStateFlow(SampleDataSeeder.createNotifications("demo_aarav"))
    val notifications: StateFlow<List<HisaabNotification>> = _notifications.asStateFlow()

    // 5-second undo buffer for deleted expense
    private val _pendingUndoExpense = MutableStateFlow<HisaabExpense?>(null)
    val pendingUndoExpense: StateFlow<HisaabExpense?> = _pendingUndoExpense.asStateFlow()

    private val _undoSecondsRemaining = MutableStateFlow(0)
    val undoSecondsRemaining: StateFlow<Int> = _undoSecondsRemaining.asStateFlow()

    private var undoJob: Job? = null

    // Last recorded settlement for Receipt screen
    private val _lastSettlementReceipt = MutableStateFlow<HisaabSettlement?>(
        _settlements.value.firstOrNull()
    )
    val lastSettlementReceipt: StateFlow<HisaabSettlement?> = _lastSettlementReceipt.asStateFlow()

    // Toast/Banner feedback message
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var firestoreListenersJob: Job? = null

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        if (user != null) {
            _currentUserId.value = user.uid
            _isLoggedIn.value = true
            _hasCompletedOnboarding.value = true
            startFirestoreSync(user.uid, user.displayName, user.email)
        }
    }

    init {
        auth.addAuthStateListener(authStateListener)
        auth.currentUser?.let { user ->
            startFirestoreSync(user.uid, user.displayName, user.email)
        }
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authStateListener)
        firestoreListenersJob?.cancel()
    }

    private fun startFirestoreSync(uid: String, displayName: String?, email: String?) {
        firestoreListenersJob?.cancel()
        firestoreListenersJob = viewModelScope.launch {
            repository.seedDemoDataIfNeeded(uid, displayName, email)

            launch {
                repository.observeProfile(uid).collect { prof ->
                    if (prof != null) {
                        _profile.value = prof
                        _themeMode.value = prof.themeMode.ifBlank { "Light" }
                    }
                }
            }
            launch {
                repository.observeGroups(uid).collect { list ->
                    _groups.value = list
                }
            }
            launch {
                repository.observeExpenses(uid).collect { list ->
                    _expenses.value = list
                }
            }
            launch {
                repository.observeSettlements(uid).collect { list ->
                    _settlements.value = list
                    if (_lastSettlementReceipt.value == null && list.isNotEmpty()) {
                        _lastSettlementReceipt.value = list.first()
                    }
                }
            }
            launch {
                repository.observeActivities(uid).collect { list ->
                    _activities.value = list
                }
            }
            launch {
                repository.observeNotifications(uid).collect { list ->
                    _notifications.value = list
                }
            }
        }
    }

    fun completeOnboarding() {
        _hasCompletedOnboarding.value = true
    }

    fun loginWithOtpDemo(phone: String, name: String) {
        val cleanName = name.trim().ifBlank { "Aarav Mehta" }
        val cleanPhone = if (phone.startsWith("+91")) phone else "+91 ${phone.trim()}"
        val updatedProfile = _profile.value.copy(
            name = cleanName,
            phone = cleanPhone,
            avatarInitials = DebtSimplifier.initialsFor(cleanName)
        )
        _profile.value = updatedProfile
        _hasCompletedOnboarding.value = true
        _isLoggedIn.value = true

        // Update user's display name in current groups if needed
        _groups.value = _groups.value.map { group ->
            group.copy(
                members = group.members.map { member ->
                    if (member.id == "m_aarav") {
                        member.copy(name = cleanName, phone = cleanPhone, avatarInitials = DebtSimplifier.initialsFor(cleanName))
                    } else member
                }
            )
        }
        if (auth.currentUser != null) {
            viewModelScope.launch {
                repository.saveProfile(auth.currentUser!!.uid, updatedProfile)
            }
        }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
        viewModelScope.launch {
            delay(3200)
            if (_toastMessage.value == message) {
                _toastMessage.value = null
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun setThemeMode(mode: String) {
        _themeMode.value = mode
        val updated = _profile.value.copy(themeMode = mode)
        _profile.value = updated
        syncProfileIfCloud(updated)
    }

    fun updateProfile(
        name: String,
        phone: String,
        upiId: String,
        language: String,
        pushNotifications: Boolean,
        whatsappReminders: Boolean
    ) {
        val cleanName = name.trim().ifBlank { _profile.value.name }
        val updated = _profile.value.copy(
            name = cleanName,
            phone = phone.trim().ifBlank { _profile.value.phone },
            upiId = upiId.trim().ifBlank { _profile.value.upiId },
            avatarInitials = DebtSimplifier.initialsFor(cleanName),
            language = language,
            pushNotifications = pushNotifications,
            whatsappReminders = whatsappReminders
        )
        _profile.value = updated
        syncProfileIfCloud(updated)
        showToast("Profile updated (${updated.upiId})")
    }

    // ------------------------------------------------------------------------
    // Balance Calculations
    // ------------------------------------------------------------------------

    fun computeGroupMemberBalances(groupId: String): List<MemberNetBalance> {
        val group = _groups.value.find { it.id == groupId } ?: return emptyList()
        val groupExp = _expenses.value.filter { it.groupId == groupId }
        val groupSet = _settlements.value.filter { it.groupId == groupId }
        return DebtSimplifier.computeMemberNetBalances(group, groupExp, groupSet)
    }

    fun computeMyNetInGroup(groupId: String): Long {
        return computeGroupMemberBalances(groupId)
            .find { it.member.id == "m_aarav" }
            ?.netAmount ?: 0L
    }

    fun computeGroupTotalSpent(groupId: String): Long {
        return _expenses.value
            .filter { it.groupId == groupId }
            .sumOf { it.amount }
    }

    fun computeSuggestedSettlements(groupId: String): List<SuggestedSettlement> {
        val group = _groups.value.find { it.id == groupId } ?: return emptyList()
        val groupExp = _expenses.value.filter { it.groupId == groupId }
        val groupSet = _settlements.value.filter { it.groupId == groupId }
        return if (group.simplifyDebts) {
            val net = DebtSimplifier.computeMemberNetBalances(group, groupExp, groupSet)
            DebtSimplifier.computeSimplifiedDebts(net)
        } else {
            DebtSimplifier.computePairwiseDebts(group, groupExp, groupSet)
        }
    }

    fun computeOverallHisaab(): Triple<Long, Long, Long> {
        var totalMilna = 0L
        var totalDena = 0L
        _groups.value.filter { !it.archived }.forEach { grp ->
            val net = computeMyNetInGroup(grp.id)
            if (net > 0) totalMilna += net
            else if (net < 0) totalDena += (-net)
        }
        val overallNet = totalMilna - totalDena
        return Triple(overallNet, totalMilna, totalDena)
    }

    // ------------------------------------------------------------------------
    // Group Operations
    // ------------------------------------------------------------------------

    fun createGroup(
        name: String,
        type: String,
        iconName: String,
        initialMembers: List<GroupMember> = emptyList()
    ): String {
        val uid = _currentUserId.value
        val newGroupId = "grp_${UUID.randomUUID().toString().take(8)}"
        val selfMember = GroupMember(
            id = "m_aarav",
            name = _profile.value.name,
            phone = _profile.value.phone,
            upiId = _profile.value.upiId,
            avatarInitials = _profile.value.avatarInitials,
            role = "Admin",
            isPlaceholder = false
        )
        val allMembers = buildList {
            add(selfMember)
            initialMembers.filter { it.id != "m_aarav" }.forEach { add(it) }
        }
        val group = HisaabGroup(
            id = newGroupId,
            userId = uid,
            ownerId = uid,
            name = name.trim(),
            type = type,
            iconName = iconName,
            currency = "INR",
            simplifyDebts = true,
            archived = false,
            membersJson = encodeMembersJson(allMembers),
            members = allMembers
        )
        _groups.value = listOf(group) + _groups.value
        syncGroupIfCloud(group)
        showToast("Group '${group.name}' created!")
        return newGroupId
    }

    fun updateGroupDetails(groupId: String, newName: String, newIcon: String, simplifyDebts: Boolean) {
        val group = _groups.value.find { it.id == groupId } ?: return
        val updated = group.copy(
            name = newName.trim().ifBlank { group.name },
            iconName = newIcon,
            simplifyDebts = simplifyDebts
        )
        _groups.value = _groups.value.map { if (it.id == groupId) updated else it }
        syncGroupIfCloud(updated)
        showToast("Group settings saved")
    }

    fun toggleGroupSimplifyDebts(groupId: String, simplify: Boolean) {
        val group = _groups.value.find { it.id == groupId } ?: return
        val updated = group.copy(simplifyDebts = simplify)
        _groups.value = _groups.value.map { if (it.id == groupId) updated else it }
        syncGroupIfCloud(updated)
    }

    fun addMemberToGroup(
        groupId: String,
        name: String,
        phone: String,
        isPlaceholder: Boolean
    ) {
        val group = _groups.value.find { it.id == groupId } ?: return
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val memberId = "m_${UUID.randomUUID().toString().take(6)}"
        val newMember = GroupMember(
            id = memberId,
            name = cleanName,
            phone = phone.trim(),
            upiId = if (isPlaceholder) "" else "${cleanName.lowercase().replace(" ", "")}@upi",
            avatarInitials = DebtSimplifier.initialsFor(cleanName),
            role = if (isPlaceholder) "Placeholder" else "Member",
            isPlaceholder = isPlaceholder
        )
        val updatedMembers = group.members + newMember
        val updated = group.copy(
            members = updatedMembers,
            membersJson = encodeMembersJson(updatedMembers)
        )
        _groups.value = _groups.value.map { if (it.id == groupId) updated else it }
        syncGroupIfCloud(updated)
        showToast("${cleanName} added to ${group.name}")
    }

    fun removeMemberFromGroup(groupId: String, memberId: String) {
        if (memberId == "m_aarav") {
            showToast("Admin cannot remove self. Use Leave Group instead.")
            return
        }
        val group = _groups.value.find { it.id == groupId } ?: return
        val memberBalance = computeGroupMemberBalances(groupId).find { it.member.id == memberId }?.netAmount ?: 0L
        if (memberBalance != 0L) {
            showToast("Sirf ₹0 settled balance wale member ko hata sakte hain")
            return
        }
        val updatedMembers = group.members.filterNot { it.id == memberId }
        val updated = group.copy(
            members = updatedMembers,
            membersJson = encodeMembersJson(updatedMembers)
        )
        _groups.value = _groups.value.map { if (it.id == groupId) updated else it }
        syncGroupIfCloud(updated)
        showToast("Member removed")
    }

    fun settleAllAndArchiveGroup(groupId: String) {
        val group = _groups.value.find { it.id == groupId } ?: return
        val suggestions = computeSuggestedSettlements(groupId)
        suggestions.forEach { s ->
            recordSettlement(
                groupId = groupId,
                fromMemberId = s.fromMember.id,
                toMemberId = s.toMember.id,
                amount = s.amount,
                method = "UPI",
                note = "Auto-settled on group archive"
            )
        }
        val updated = group.copy(archived = true)
        _groups.value = _groups.value.map { if (it.id == groupId) updated else it }
        syncGroupIfCloud(updated)
        showToast("${group.name} settled & archived")
    }

    fun leaveGroup(groupId: String): Boolean {
        val myNet = computeMyNetInGroup(groupId)
        if (myNet != 0L) {
            showToast("Sirf ₹0 settled balance par hi group chhod sakte hain")
            return false
        }
        _groups.value = _groups.value.filterNot { it.id == groupId }
        if (auth.currentUser != null) {
            viewModelScope.launch {
                repository.deleteGroup(auth.currentUser!!.uid, groupId)
            }
        }
        showToast("You left the group")
        return true
    }

    // ------------------------------------------------------------------------
    // Expense Operations
    // ------------------------------------------------------------------------

    fun saveExpense(
        existingExpenseId: String?,
        groupId: String,
        title: String,
        amount: Long,
        category: String,
        paidById: String,
        splitType: String,
        dateLabel: String,
        splits: List<ExpenseSplit>
    ): String {
        val uid = _currentUserId.value
        val group = _groups.value.find { it.id == groupId }
        val payer = group?.members?.find { it.id == paidById }
        val payerName = payer?.name ?: _profile.value.name
        val existing = existingExpenseId?.let { id -> _expenses.value.find { it.id == id } }

        val expenseId = existing?.id ?: "exp_${UUID.randomUUID().toString().take(8)}"
        val splitsMap = splits.associate { it.memberId to it.amount.toInt() }
        val expense = HisaabExpense(
            id = expenseId,
            userId = uid,
            ownerId = uid,
            groupId = groupId,
            title = title.trim().ifBlank { "Group Expense" },
            amount = amount,
            category = category,
            paidByMemberId = paidById,
            paidById = paidById,
            addedByName = payerName,
            paidByName = payerName,
            splitType = splitType,
            splitsJson = encodeIntMapJson(splitsMap),
            splitRawJson = encodeIntMapJson(splitsMap),
            commentsJson = encodeCommentsJson(existing?.comments ?: emptyList()),
            dateGroupLabel = dateLabel,
            dateLabel = dateLabel,
            splits = splits,
            comments = existing?.comments ?: emptyList()
        )

        if (existing != null) {
            _expenses.value = _expenses.value.map { if (it.id == expenseId) expense else it }
            showToast("Expense '${expense.title}' updated")
        } else {
            _expenses.value = listOf(expense) + _expenses.value
            showToast("Expense '${expense.title}' (${DebtSimplifier.formatRupees(amount)}) saved!")
        }
        syncExpenseIfCloud(expense)

        // Add activity item
        val myShare = splits.find { it.memberId == "m_aarav" }?.amount ?: 0L
        val myDelta = if (paidById == "m_aarav") (amount - myShare) else -myShare
        val statusText = when {
            myDelta > 0 -> "Milna hai · +${DebtSimplifier.formatRupees(myDelta)}"
            myDelta < 0 -> "Dena hai · ${DebtSimplifier.formatRupees(myDelta)}"
            else -> "Settled · ₹0"
        }
        val act = HisaabActivity(
            id = "act_${UUID.randomUUID().toString().take(8)}",
            userId = uid,
            ownerId = uid,
            groupId = groupId,
            groupName = group?.name ?: "Group",
            eventType = "EXPENSE_ADDED",
            type = "EXPENSE_ADDED",
            title = "${if (paidById == "m_aarav") "You" else payerName} ${if (existing != null) "updated" else "added"} \"${expense.title}\"",
            subtitle = "${group?.name ?: ""} • Paid ${DebtSimplifier.formatRupees(amount)} (${splitType} split)",
            amount = kotlin.math.abs(myDelta),
            amountImpact = myDelta,
            statusLabel = statusText,
            targetId = expenseId,
            referenceId = expenseId,
            timeLabel = "Just now",
            timestampLabel = "Just now"
        )
        _activities.value = listOf(act) + _activities.value
        syncActivityIfCloud(act)
        return expenseId
    }

    fun deleteExpenseWithUndo(expenseId: String) {
        val target = _expenses.value.find { it.id == expenseId } ?: return
        _expenses.value = _expenses.value.filterNot { it.id == expenseId }
        _pendingUndoExpense.value = target
        _undoSecondsRemaining.value = 5

        undoJob?.cancel()
        undoJob = viewModelScope.launch {
            while (_undoSecondsRemaining.value > 0) {
                delay(1000)
                _undoSecondsRemaining.value -= 1
            }
            val finalToDelete = _pendingUndoExpense.value
            _pendingUndoExpense.value = null
            if (finalToDelete != null) {
                if (auth.currentUser != null) {
                    repository.deleteExpense(auth.currentUser!!.uid, finalToDelete.id)
                }
                val group = _groups.value.find { it.id == finalToDelete.groupId }
                val act = HisaabActivity(
                    id = "act_${UUID.randomUUID().toString().take(8)}",
                    userId = _currentUserId.value,
                    ownerId = _currentUserId.value,
                    groupId = finalToDelete.groupId,
                    groupName = group?.name ?: "Group",
                    eventType = "EXPENSE_DELETED",
                    type = "EXPENSE_DELETED",
                    title = "You deleted \"${finalToDelete.title}\"",
                    subtitle = "${group?.name ?: ""} • Removed ${DebtSimplifier.formatRupees(finalToDelete.amount)} entry",
                    amount = 0L,
                    amountImpact = 0L,
                    statusLabel = "Removed",
                    targetId = finalToDelete.id,
                    referenceId = finalToDelete.id,
                    timeLabel = "Just now",
                    timestampLabel = "Just now"
                )
                _activities.value = listOf(act) + _activities.value
                syncActivityIfCloud(act)
            }
        }
    }

    fun undoDeleteExpense() {
        val restored = _pendingUndoExpense.value ?: return
        undoJob?.cancel()
        _pendingUndoExpense.value = null
        _undoSecondsRemaining.value = 0
        _expenses.value = listOf(restored) + _expenses.value
        showToast("Restored '${restored.title}'")
    }

    fun addCommentToExpense(expenseId: String, text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val exp = _expenses.value.find { it.id == expenseId } ?: return
        val timeStr = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
        val newComment = ExpenseComment(
            id = "c_${UUID.randomUUID().toString().take(6)}",
            authorId = "m_aarav",
            authorName = "You (${_profile.value.name.substringBefore(" ")})",
            text = clean,
            timeLabel = timeStr,
            timestampLabel = timeStr
        )
        val updatedComments = exp.parsedComments() + newComment
        val updated = exp.copy(
            comments = updatedComments,
            commentsJson = encodeCommentsJson(updatedComments)
        )
        _expenses.value = _expenses.value.map { if (it.id == expenseId) updated else it }
        syncExpenseIfCloud(updated)
    }

    // ------------------------------------------------------------------------
    // Settlement & UPI Operations
    // ------------------------------------------------------------------------

    fun recordSettlement(
        groupId: String,
        fromMemberId: String,
        toMemberId: String,
        amount: Long,
        method: String,
        note: String
    ): HisaabSettlement {
        val uid = _currentUserId.value
        val group = _groups.value.find { it.id == groupId }
        val fromMember = group?.members?.find { it.id == fromMemberId }
        val toMember = group?.members?.find { it.id == toMemberId }

        val dateFormat = SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.US)
        val txRef = if (method == "UPI") "UPI/${(400000000000L..499999999999L).random()}" else "CASH/${(100000..999999).random()}"
        val tsLabel = dateFormat.format(Date())
        val settlement = HisaabSettlement(
            id = "set_${UUID.randomUUID().toString().take(8)}",
            userId = uid,
            ownerId = uid,
            groupId = groupId,
            groupName = group?.name ?: "Group",
            fromMemberId = fromMemberId,
            fromMemberName = fromMember?.name ?: "Member",
            toMemberId = toMemberId,
            toMemberName = toMember?.name ?: "Member",
            toUpiId = toMember?.upiId?.ifBlank { "member@upi" } ?: "member@upi",
            amount = amount,
            method = method,
            note = note.trim().ifBlank { "Group settlement" },
            upiTxnId = txRef,
            upiTxId = txRef,
            dateTimeLabel = tsLabel,
            timestampLabel = tsLabel
        )

        _settlements.value = listOf(settlement) + _settlements.value
        _lastSettlementReceipt.value = settlement
        syncSettlementIfCloud(settlement)

        val act = HisaabActivity(
            id = "act_${UUID.randomUUID().toString().take(8)}",
            userId = uid,
            ownerId = uid,
            groupId = groupId,
            groupName = group?.name ?: "Group",
            eventType = "SETTLEMENT",
            type = "SETTLED_UPI",
            title = "${if (fromMemberId == "m_aarav") "You" else settlement.fromMemberName} settled up with ${if (toMemberId == "m_aarav") "You" else settlement.toMemberName}",
            subtitle = "${group?.name ?: ""} • Paid via ${method} (Ref: #${settlement.upiTxId.takeLast(4)})",
            amount = amount,
            amountImpact = amount,
            statusLabel = "Settled · ${DebtSimplifier.formatRupees(amount)}",
            targetId = settlement.id,
            referenceId = settlement.id,
            timeLabel = "Just now",
            timestampLabel = "Just now"
        )
        _activities.value = listOf(act) + _activities.value
        syncActivityIfCloud(act)
        return settlement
    }

    fun selectSettlementReceipt(settlementId: String) {
        _settlements.value.find { it.id == settlementId }?.let {
            _lastSettlementReceipt.value = it
        }
    }

    // ------------------------------------------------------------------------
    // Notifications & Reminders
    // ------------------------------------------------------------------------

    fun sendPaymentReminder(groupId: String, memberName: String, amount: Long) {
        val group = _groups.value.find { it.id == groupId }
        val bodyStr = "Sent gentle reminder for ${DebtSimplifier.formatRupees(amount)} in ${group?.name ?: "group"} • 'Hisaab kitaab bina jhagde ke'"
        val notif = HisaabNotification(
            id = "not_${UUID.randomUUID().toString().take(8)}",
            userId = _currentUserId.value,
            ownerId = _currentUserId.value,
            groupId = groupId,
            groupName = group?.name ?: "Group",
            notifType = "REMINDER",
            type = "REMINDER",
            actorName = memberName,
            title = "Reminder sent to $memberName",
            message = bodyStr,
            body = bodyStr,
            amount = amount,
            timeLabel = "Just now",
            timestampLabel = "Just now",
            unread = true,
            isUnread = true
        )
        _notifications.value = listOf(notif) + _notifications.value
        syncNotificationIfCloud(notif)
        showToast("Reminder sent to $memberName for ${DebtSimplifier.formatRupees(amount)}")
    }

    fun markAllNotificationsRead() {
        val updated = _notifications.value.map { it.copy(unread = false, isUnread = false) }
        _notifications.value = updated
        if (auth.currentUser != null) {
            viewModelScope.launch {
                repository.markAllNotificationsRead(auth.currentUser!!.uid, _notifications.value)
            }
        }
        showToast("All notifications marked as read")
    }

    // ------------------------------------------------------------------------
    // Demo Data Reset / Clear / Export
    // ------------------------------------------------------------------------

    fun resetDemoData() {
        val uid = _currentUserId.value
        _profile.value = SampleDataSeeder.createProfile(uid)
        _groups.value = SampleDataSeeder.createGroups(uid)
        _expenses.value = SampleDataSeeder.createExpenses(uid)
        _settlements.value = SampleDataSeeder.createSettlements(uid)
        _activities.value = SampleDataSeeder.createActivities(uid)
        _notifications.value = SampleDataSeeder.createNotifications(uid)
        _lastSettlementReceipt.value = _settlements.value.firstOrNull()

        if (auth.currentUser != null) {
            viewModelScope.launch {
                repository.resetToDemoData(auth.currentUser!!.uid)
            }
        }
        showToast("Pre-loaded Hisaab sample data restored!")
    }

    fun clearAllGroupsForEmptyState() {
        _groups.value = emptyList()
        _expenses.value = emptyList()
        _settlements.value = emptyList()
        _activities.value = emptyList()
        if (auth.currentUser != null) {
            viewModelScope.launch {
                repository.clearAllData(auth.currentUser!!.uid)
            }
        }
        showToast("Cleared all groups (Empty state active)")
    }

    fun logoutSession() {
        _isLoggedIn.value = false
    }

    fun buildExportCsvText(groupId: String? = null): String {
        val targetGroups = if (groupId != null) {
            _groups.value.filter { it.id == groupId }
        } else {
            _groups.value
        }
        val sb = StringBuilder()
        sb.appendLine("HISAAB LEDGER EXPORT - Bina Jhagde Ke")
        sb.appendLine("User,${_profile.value.name} (${_profile.value.phone}),UPI: ${_profile.value.upiId}")
        sb.appendLine()
        targetGroups.forEach { grp ->
            val myNet = computeMyNetInGroup(grp.id)
            val totalSpent = computeGroupTotalSpent(grp.id)
            sb.appendLine("Group: ${grp.name} (${grp.type}) | Total Spent: ${DebtSimplifier.formatRupees(totalSpent)} | Your Net: ${DebtSimplifier.formatSignedRupees(myNet)}")
            sb.appendLine("Date,Expense Title,Category,Amount (INR),Paid By,Split Mode")
            _expenses.value.filter { it.groupId == grp.id }.forEach { exp ->
                sb.appendLine("${exp.dateLabel},\"${exp.title}\",${exp.category},${exp.amount},${exp.paidByName},${exp.splitType}")
            }
            sb.appendLine()
        }
        return sb.toString()
    }

    fun buildLiveContextForBuddy(): String {
        val (overallNet, totalMilna, totalDena) = computeOverallHisaab()
        val sb = StringBuilder()
        sb.appendLine("CURRENT LOGGED-IN USER: ${_profile.value.name} (Member ID: m_aarav, Phone: ${_profile.value.phone}, UPI: ${_profile.value.upiId})")
        sb.appendLine("OVERALL HISAAB SUMMARY:")
        sb.appendLine("- Net Balance: ${DebtSimplifier.formatSignedRupees(overallNet)}")
        sb.appendLine("- Total Aapko milna hai (To receive): +${DebtSimplifier.formatRupees(totalMilna)}")
        sb.appendLine("- Total Aapko dena hai (To pay): −${DebtSimplifier.formatRupees(totalDena)}")
        sb.appendLine()
        sb.appendLine("ACTIVE GROUPS & EXACT BALANCES:")
        _groups.value.forEach { grp ->
            val myNet = computeMyNetInGroup(grp.id)
            val total = computeGroupTotalSpent(grp.id)
            val status = when {
                myNet > 0 -> "Milna hai +${DebtSimplifier.formatRupees(myNet)}"
                myNet < 0 -> "Dena hai −${DebtSimplifier.formatRupees(kotlin.math.abs(myNet))}"
                else -> "Settled ₹0"
            }
            sb.appendLine("Group [${grp.id}] \"${grp.name}\" (${grp.type}): Total group spend = ${DebtSimplifier.formatRupees(total)} | User status = $status")
            val suggestions = computeSuggestedSettlements(grp.id)
            if (suggestions.isNotEmpty()) {
                suggestions.forEach { s ->
                    sb.appendLine("   * Settlement due: ${s.fromMember.name} owes ${s.toMember.name} ${DebtSimplifier.formatRupees(s.amount)} (Recipient UPI: ${s.toMember.upiId.ifBlank { "Not on app" }})")
                }
            }
            val exps = _expenses.value.filter { it.groupId == grp.id }.take(5)
            exps.forEach { e ->
                sb.appendLine("   * Expense: \"${e.title}\" (${e.category}, ${e.dateLabel}) = ${DebtSimplifier.formatRupees(e.amount)} paid by ${e.paidByName} (${e.splitType})")
            }
        }
        return sb.toString()
    }

    // ------------------------------------------------------------------------
    // Cloud Sync Helpers
    // ------------------------------------------------------------------------

    private fun syncProfileIfCloud(profile: UserProfile) {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch { repository.saveProfile(uid, profile) }
    }

    private fun syncGroupIfCloud(group: HisaabGroup) {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch { repository.saveGroup(uid, group.copy(ownerId = uid)) }
    }

    private fun syncExpenseIfCloud(expense: HisaabExpense) {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch { repository.saveExpense(uid, expense.copy(ownerId = uid)) }
    }

    private fun syncSettlementIfCloud(settlement: HisaabSettlement) {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch { repository.saveSettlement(uid, settlement.copy(ownerId = uid)) }
    }

    private fun syncActivityIfCloud(activity: HisaabActivity) {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch { repository.saveActivity(uid, activity.copy(ownerId = uid)) }
    }

    private fun syncNotificationIfCloud(notification: HisaabNotification) {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch { repository.saveNotification(uid, notification.copy(ownerId = uid)) }
    }
}
