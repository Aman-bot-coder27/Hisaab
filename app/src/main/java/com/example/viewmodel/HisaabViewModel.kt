package com.example.viewmodel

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
    private val _hasCompletedOnboarding = MutableStateFlow(auth.currentUser != null)
    val hasCompletedOnboarding: StateFlow<Boolean> = _hasCompletedOnboarding.asStateFlow()

    private val _isLoggedIn = MutableStateFlow(auth.currentUser != null)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    // True when a Google Sign-In or Phone OTP user still needs to save their +91 mobile number & UPI ID
    private val _needsProfileCompletion = MutableStateFlow(false)
    val needsProfileCompletion: StateFlow<Boolean> = _needsProfileCompletion.asStateFlow()

    private val _currentUserId = MutableStateFlow(auth.currentUser?.uid ?: "")
    val currentUserId: StateFlow<String> = _currentUserId.asStateFlow()

    // Reactive collections — 0 pre-loaded fake groups
    private val _profile = MutableStateFlow(SampleDataSeeder.emptyProfile(auth.currentUser?.uid ?: ""))
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    private val _groups = MutableStateFlow<List<HisaabGroup>>(emptyList())
    val groups: StateFlow<List<HisaabGroup>> = _groups.asStateFlow()

    private val _expenses = MutableStateFlow<List<HisaabExpense>>(emptyList())
    val expenses: StateFlow<List<HisaabExpense>> = _expenses.asStateFlow()

    private val _settlements = MutableStateFlow<List<HisaabSettlement>>(emptyList())
    val settlements: StateFlow<List<HisaabSettlement>> = _settlements.asStateFlow()

    private val _activities = MutableStateFlow<List<HisaabActivity>>(emptyList())
    val activities: StateFlow<List<HisaabActivity>> = _activities.asStateFlow()

    private val _notifications = MutableStateFlow<List<HisaabNotification>>(emptyList())
    val notifications: StateFlow<List<HisaabNotification>> = _notifications.asStateFlow()

    // 5-second undo buffer for deleted expense
    private val _pendingUndoExpense = MutableStateFlow<HisaabExpense?>(null)
    val pendingUndoExpense: StateFlow<HisaabExpense?> = _pendingUndoExpense.asStateFlow()

    private val _undoSecondsRemaining = MutableStateFlow(0)
    val undoSecondsRemaining: StateFlow<Int> = _undoSecondsRemaining.asStateFlow()

    private var undoJob: Job? = null

    // Last recorded settlement for Receipt screen
    private val _lastSettlementReceipt = MutableStateFlow<HisaabSettlement?>(null)
    val lastSettlementReceipt: StateFlow<HisaabSettlement?> = _lastSettlementReceipt.asStateFlow()

    // Toast/Banner feedback message
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Pending deep-link invite code from hisaab://join?code=XXXXXX
    private val _pendingDeepLinkInviteCode = MutableStateFlow<String?>(null)
    val pendingDeepLinkInviteCode: StateFlow<String?> = _pendingDeepLinkInviteCode.asStateFlow()

    // Emits newly arrived unread notifications so MainActivity can fire a real Android system notification
    private val _latestIncomingNotification = MutableStateFlow<HisaabNotification?>(null)
    val latestIncomingNotification: StateFlow<HisaabNotification?> = _latestIncomingNotification.asStateFlow()

    private val seenNotificationIds = mutableSetOf<String>()
    private var initialNotificationsLoaded = false

    fun clearLatestIncomingNotification() {
        _latestIncomingNotification.value = null
    }

    fun setPendingDeepLinkInviteCode(rawCode: String?) {
        val cleaned = rawCode?.let { normalizeInviteCode(it) }?.takeIf { it.isNotBlank() }
        _pendingDeepLinkInviteCode.value = cleaned
    }

    private var firestoreListenersJob: Job? = null

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        if (user != null) {
            _currentUserId.value = user.uid
            _isLoggedIn.value = true
            _hasCompletedOnboarding.value = true
            startFirestoreSync(
                uid = user.uid,
                authDisplayName = user.displayName,
                authPhone = user.phoneNumber
            )
        } else {
            firestoreListenersJob?.cancel()
            _currentUserId.value = ""
            _isLoggedIn.value = false
            _needsProfileCompletion.value = false
            _profile.value = SampleDataSeeder.emptyProfile("")
            _groups.value = emptyList()
            _expenses.value = emptyList()
            _settlements.value = emptyList()
            _activities.value = emptyList()
            _notifications.value = emptyList()
            _lastSettlementReceipt.value = null
            seenNotificationIds.clear()
            initialNotificationsLoaded = false
        }
    }

    init {
        auth.addAuthStateListener(authStateListener)
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authStateListener)
        firestoreListenersJob?.cancel()
    }

    private fun startFirestoreSync(uid: String, authDisplayName: String?, authPhone: String?) {
        firestoreListenersJob?.cancel()
        initialNotificationsLoaded = false
        seenNotificationIds.clear()
        firestoreListenersJob = viewModelScope.launch {
            val existingProfile = repository.getProfileOnce(uid)
            val normalizedAuthPhone = authPhone?.let { normalizeIndianPhone(it) }

            if (existingProfile != null && existingProfile.hasVerifiedIndianPhone && existingProfile.name.isNotBlank()) {
                _profile.value = existingProfile
                _themeMode.value = if (existingProfile.darkMode) "Dark" else "Light"
                _needsProfileCompletion.value = false
                // Run idempotent placeholder auto-merge in case new groups added this phone while logged out
                val migrated = repository.migratePlaceholderToRealUser(
                    realUid = uid,
                    realName = existingProfile.name,
                    realUpiId = existingProfile.upiId,
                    rawPhone = existingProfile.phone
                ).getOrDefault(0)
                if (migrated > 0) {
                    showToast("Auto-linked $migrated group(s) matched to ${formatIndianPhoneDisplay(existingProfile.phone)}!")
                }
            } else {
                val prefilledProfile = UserProfile(
                    id = uid,
                    name = existingProfile?.name?.ifBlank { authDisplayName ?: "" } ?: (authDisplayName ?: ""),
                    phone = existingProfile?.phone?.ifBlank { normalizedAuthPhone ?: "" } ?: (normalizedAuthPhone ?: ""),
                    upiId = existingProfile?.upiId ?: "",
                    language = existingProfile?.language ?: "Hinglish",
                    darkMode = existingProfile?.darkMode ?: false,
                    updatedAt = System.currentTimeMillis()
                )
                _profile.value = prefilledProfile
                _needsProfileCompletion.value = !prefilledProfile.hasVerifiedIndianPhone || prefilledProfile.name.isBlank()
            }

            launch {
                repository.observeProfile(uid).collect { prof ->
                    if (prof != null) {
                        _profile.value = prof
                        _themeMode.value = if (prof.darkMode) "Dark" else "Light"
                        _needsProfileCompletion.value = !prof.hasVerifiedIndianPhone || prof.name.isBlank()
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
                    if (!initialNotificationsLoaded) {
                        seenNotificationIds.addAll(list.map { it.id })
                        initialNotificationsLoaded = true
                    } else {
                        val newlyArrived = list.firstOrNull { !it.isRead && it.id !in seenNotificationIds }
                        list.forEach { seenNotificationIds.add(it.id) }
                        if (newlyArrived != null && _profile.value.pushNotifications) {
                            _latestIncomingNotification.value = newlyArrived
                        }
                    }
                }
            }
        }
    }

    fun completeOnboarding() {
        _hasCompletedOnboarding.value = true
    }

    /**
     * Called after Firebase Phone Auth or Google Sign-In profile completion to save
     * the user's real profile (`uid`, `name`, E.164 `+91XXXXXXXXXX` `phone`, `upiId`)
     * and run the automatic placeholder-to-real account batch migration.
     */
    fun completeRegistrationAndLinkPlaceholders(
        rawName: String,
        rawPhone: String,
        rawUpiId: String,
        onComplete: () -> Unit = {}
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            showToast("Please sign in with Phone OTP or Google first")
            return
        }
        val cleanName = rawName.trim()
        if (cleanName.isBlank()) {
            showToast("Please enter your full name")
            return
        }
        val normalizedPhone = normalizeIndianPhone(rawPhone)
        if (normalizedPhone == null) {
            showToast("Please enter a valid 10-digit +91 mobile number")
            return
        }
        val cleanUpi = rawUpiId.trim().lowercase()
        if (cleanUpi.isNotEmpty() && !isValidUpiId(cleanUpi)) {
            showToast("Enter a valid UPI ID (e.g. name@okicici) or leave blank")
            return
        }

        viewModelScope.launch {
            val newProfile = _profile.value.copy(
                id = uid,
                name = cleanName,
                phone = normalizedPhone,
                upiId = cleanUpi,
                updatedAt = System.currentTimeMillis()
            )
            val saveRes = repository.saveUserProfile(newProfile)
            saveRes.onSuccess { saved ->
                _profile.value = saved
                _needsProfileCompletion.value = false
                val migratedRes = repository.migratePlaceholderToRealUser(
                    realUid = uid,
                    realName = saved.name,
                    realUpiId = saved.upiId,
                    rawPhone = normalizedPhone
                )
                val migratedCount = migratedRes.getOrDefault(0)
                if (migratedCount > 0) {
                    showToast("Welcome ${saved.name}! Auto-linked $migratedCount existing group(s) & balances.")
                } else {
                    showToast("Welcome to Hisaab, ${saved.name}!")
                }
                onComplete()
            }.onFailure { err ->
                _needsProfileCompletion.value = true
                showToast(err.message ?: "Could not save profile. Please try again.")
            }
        }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
        viewModelScope.launch {
            delay(3400)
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
        val updated = _profile.value.copy(darkMode = mode.equals("Dark", ignoreCase = true))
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
        val normalizedPhone = normalizeIndianPhone(phone)
        if (phone.isNotBlank() && normalizedPhone == null) {
            showToast("Please enter a valid 10-digit +91 mobile number")
            return
        }
        val cleanUpi = upiId.trim().lowercase()
        if (cleanUpi.isNotEmpty() && !isValidUpiId(cleanUpi)) {
            showToast("Invalid UPI ID — must contain '@' (e.g. name@okicici)")
            return
        }
        val finalPhone = normalizedPhone ?: _profile.value.phone
        val candidateProfile = _profile.value.copy(
            name = cleanName,
            phone = finalPhone,
            upiId = cleanUpi,
            language = language,
            pushNotifications = pushNotifications,
            whatsappReminders = whatsappReminders,
            updatedAt = System.currentTimeMillis()
        )

        val uid = auth.currentUser?.uid
        if (uid != null) {
            viewModelScope.launch {
                val saveRes = repository.saveUserProfile(candidateProfile)
                saveRes.onSuccess { saved ->
                    _profile.value = saved
                    if (normalizedPhone != null) {
                        val migrated = repository.migratePlaceholderToRealUser(
                            realUid = uid,
                            realName = saved.name,
                            realUpiId = saved.upiId,
                            rawPhone = normalizedPhone
                        ).getOrDefault(0)
                        if (migrated > 0) {
                            showToast("Profile updated & auto-linked $migrated group(s)!")
                            return@onSuccess
                        }
                    }
                    showToast("Profile & language updated (${saved.language})")
                }.onFailure { err ->
                    showToast(err.message ?: "Could not update profile")
                }
            }
        } else {
            _profile.value = candidateProfile
        }
    }

    // ------------------------------------------------------------------------
    // Balance Calculations (Using Real currentUserId)
    // ------------------------------------------------------------------------

    fun computeGroupMemberBalances(groupId: String): List<MemberNetBalance> {
        val group = _groups.value.find { it.id == groupId } ?: return emptyList()
        val groupExp = _expenses.value.filter { it.groupId == groupId }
        val groupSet = _settlements.value.filter { it.groupId == groupId }
        return DebtSimplifier.computeMemberNetBalances(group, groupExp, groupSet)
    }

    fun computeUserGroupBalanceBreakdown(groupId: String): Pair<UserGroupBalanceBreakdown, List<UnsettledExpenseItem>> {
        val group = _groups.value.find { it.id == groupId }
            ?: return UserGroupBalanceBreakdown() to emptyList()
        val groupExp = _expenses.value.filter { it.groupId == groupId }
        val groupSet = _settlements.value.filter { it.groupId == groupId }
        val myUid = _currentUserId.value
        return DebtSimplifier.computeUserBalanceAndUnsettledExpenses(group, groupExp, groupSet, myUid)
    }

    fun computeDirectionalOwedAmount(
        groupId: String,
        fromMemberId: String,
        toMemberId: String
    ): Long {
        val group = _groups.value.find { it.id == groupId } ?: return 0L
        val groupExp = _expenses.value.filter { it.groupId == groupId }
        val groupSet = _settlements.value.filter { it.groupId == groupId }
        return DebtSimplifier.computeDirectionalOwedAmount(
            group = group,
            expenses = groupExp,
            settlements = groupSet,
            fromMemberId = fromMemberId,
            toMemberId = toMemberId
        )
    }

    fun computeMyNetInGroup(groupId: String): Long {
        val myUid = _currentUserId.value
        val myPhone = normalizeIndianPhone(_profile.value.phone)
        val myPlaceholderId = myPhone?.let { "placeholder_$it" }
        return computeGroupMemberBalances(groupId)
            .find { it.member.id == myUid || (myPlaceholderId != null && it.member.id == myPlaceholderId) }
            ?.netAmount ?: 0L
    }

    fun computeGroupTotalSpent(groupId: String): Long {
        return _expenses.value
            .filter { it.groupId == groupId }
            .sumOf { it.amount }
    }

    fun computeSuggestedSettlements(groupId: String): List<SuggestedSettlement> {
        val myUid = _currentUserId.value
        val group = _groups.value.find { it.id == groupId } ?: return emptyList()
        val groupExp = _expenses.value.filter { it.groupId == groupId }
        val groupSet = _settlements.value.filter { it.groupId == groupId }
        return if (group.simplifyDebts) {
            val net = DebtSimplifier.computeMemberNetBalances(group, groupExp, groupSet)
            DebtSimplifier.computeSimplifiedDebts(net, myUid)
        } else {
            DebtSimplifier.computePairwiseDebts(group, groupExp, groupSet, myUid)
        }
    }

    fun computeOverallHisaab(): Triple<Long, Long, Long> {
        var totalMilna = 0L
        var totalDena = 0L
        _groups.value.filter { !it.archived }.forEach { grp ->
            val (breakdown, _) = computeUserGroupBalanceBreakdown(grp.id)
            totalMilna += breakdown.milnaHaiTotal
            totalDena += breakdown.denaHaiTotal
        }
        val overallNet = totalMilna - totalDena
        return Triple(overallNet, totalMilna, totalDena)
    }

    // ------------------------------------------------------------------------
    // Group & Auto-Detect Member Operations
    // ------------------------------------------------------------------------

    fun createGroup(
        name: String,
        type: String,
        iconName: String
    ): String {
        val uid = _currentUserId.value
        val newGroupId = "grp_${UUID.randomUUID().toString().take(8)}"
        val myName = _profile.value.name.ifBlank { "You" }
        val selfMember = GroupMember(
            id = uid,
            name = myName,
            phone = _profile.value.phone,
            upiId = _profile.value.upiId,
            avatarInitials = DebtSimplifier.initialsFor(myName),
            role = "Admin",
            avatarColorKey = "primary",
            isPlaceholder = false
        )
        val allMembers = listOf(selfMember)
        val now = System.currentTimeMillis()
        val sixCharCode = generateSixCharInviteCode(newGroupId)
        val group = HisaabGroup(
            id = newGroupId,
            ownerId = uid,
            name = name.trim().ifBlank { "New Group" },
            category = type,
            emoji = iconName,
            inviteCode = sixCharCode,
            simplifyDebts = true,
            defaultSplitType = "EQUAL",
            memberIds = listOf(uid),
            membersJson = encodeMembersJson(allMembers),
            createdAt = now,
            updatedAt = now
        )
        _groups.value = listOf(group) + _groups.value
        viewModelScope.launch {
            repository.createOrUpdateGroup(group)
            val act = HisaabActivity(
                id = "act_${UUID.randomUUID().toString().take(8)}",
                ownerId = uid,
                type = "GROUP",
                title = "${myName} created group \"${group.name}\"",
                subtitle = "${group.category} group • Code: $sixCharCode",
                amount = 0L,
                isPositive = true,
                groupId = newGroupId,
                expenseId = "",
                memberIds = listOf(uid),
                createdAt = now
            )
            repository.logActivity(act, listOf(uid))
        }
        showToast("Group '${group.name}' created! Invite code: $sixCharCode")
        return newGroupId
    }

    fun joinGroupByInviteCode(
        rawCode: String,
        onJoinedGroup: (groupId: String) -> Unit = {}
    ) {
        val normalized = normalizeInviteCode(rawCode)
        if (normalized.length < 4) {
            showToast("Please enter a valid 6-digit invite code (e.g. KOT482)")
            return
        }
        viewModelScope.launch {
            when (val res = repository.joinGroupByInviteCode(normalized, _profile.value)) {
                is JoinGroupResult.Joined -> {
                    val joinedGroup = res.group
                    _groups.value = listOf(joinedGroup) + _groups.value.filterNot { it.id == joinedGroup.id }
                    val uid = _currentUserId.value
                    val myName = _profile.value.name.ifBlank { "Member" }
                    val act = HisaabActivity(
                        id = "act_${UUID.randomUUID().toString().take(8)}",
                        ownerId = uid,
                        type = "GROUP",
                        title = "$myName joined \"${joinedGroup.name}\" via code ${joinedGroup.sixCharInviteCode}",
                        subtitle = "${joinedGroup.category} group • ${joinedGroup.members.size} members",
                        amount = 0L,
                        isPositive = true,
                        groupId = joinedGroup.id,
                        expenseId = "",
                        memberIds = joinedGroup.memberIds,
                        createdAt = System.currentTimeMillis()
                    )
                    repository.logActivity(act, joinedGroup.memberIds)
                    showToast("Joined '${joinedGroup.name}'!")
                    onJoinedGroup(joinedGroup.id)
                }
                is JoinGroupResult.AlreadyMember -> {
                    val existingGroup = res.group
                    if (_groups.value.none { it.id == existingGroup.id }) {
                        _groups.value = listOf(existingGroup) + _groups.value
                    }
                    showToast("You are already in '${existingGroup.name}'")
                    onJoinedGroup(existingGroup.id)
                }
                is JoinGroupResult.NotFound -> {
                    showToast(res.message)
                }
                is JoinGroupResult.InvalidCode -> {
                    showToast(res.message)
                }
                is JoinGroupResult.Failure -> {
                    showToast(res.message)
                }
            }
        }
    }

    fun updateGroupDetails(groupId: String, newName: String, newIcon: String, simplifyDebts: Boolean) {
        val group = _groups.value.find { it.id == groupId } ?: return
        val uid = _currentUserId.value
        val actorName = _profile.value.name.ifBlank { "Member" }.substringBefore(" ")
        val updated = group.copy(
            name = newName.trim().ifBlank { group.name },
            emoji = newIcon,
            simplifyDebts = simplifyDebts,
            updatedAt = System.currentTimeMillis()
        )
        _groups.value = _groups.value.map { if (it.id == groupId) updated else it }
        viewModelScope.launch {
            repository.createOrUpdateGroup(updated)
            repository.broadcastGroupNotification(
                memberIds = updated.memberIds.ifEmpty { listOf(uid) },
                type = "GROUP",
                title = "Group Updated: ${updated.name}",
                body = "$actorName updated settings in ${updated.name} (Simplify Debts: ${if (simplifyDebts) "ON" else "OFF"}).",
                groupId = groupId
            )
        }
        showToast("Group settings saved")
    }

    fun toggleGroupSimplifyDebts(groupId: String, simplify: Boolean) {
        val group = _groups.value.find { it.id == groupId } ?: return
        val updated = group.copy(
            simplifyDebts = simplify,
            updatedAt = System.currentTimeMillis()
        )
        _groups.value = _groups.value.map { if (it.id == groupId) updated else it }
        viewModelScope.launch {
            repository.createOrUpdateGroup(updated)
        }
    }

    /**
     * Admin-only clear group history: only the Group Admin (`group.ownerId == currentUserId`)
     * can clear/delete group expenses and settlement history.
     */
    fun clearGroupHistoryAsAdmin(groupId: String) {
        val uid = _currentUserId.value
        val group = _groups.value.find { it.id == groupId } ?: return
        if (group.ownerId.isNotBlank() && group.ownerId != uid) {
            showToast("Only the Group Admin can clear group history")
            return
        }
        val actorName = _profile.value.name.ifBlank { "Admin" }.substringBefore(" ")
        _expenses.value = _expenses.value.filterNot { it.groupId == groupId }
        _settlements.value = _settlements.value.filterNot { it.groupId == groupId }
        viewModelScope.launch {
            repository.clearGroupHistoryAdminOnly(groupId)
            repository.broadcastGroupNotification(
                memberIds = group.memberIds.ifEmpty { listOf(uid) },
                type = "GROUP",
                title = "History Cleared in ${group.name}",
                body = "Group Admin $actorName cleared the expense & settlement history in ${group.name}.",
                groupId = groupId
            )
        }
        showToast("Group history cleared by Admin")
    }

    /**
     * Admin-only group deletion: only the Group Admin (`group.ownerId == currentUserId`)
     * can permanently delete the group.
     */
    fun deleteGroupAsAdmin(groupId: String, onDeleted: () -> Unit = {}) {
        val uid = _currentUserId.value
        val group = _groups.value.find { it.id == groupId } ?: return
        if (group.ownerId.isNotBlank() && group.ownerId != uid) {
            showToast("Only the Group Admin can delete the group")
            return
        }
        val actorName = _profile.value.name.ifBlank { "Admin" }.substringBefore(" ")
        val memberIds = group.memberIds.ifEmpty { listOf(uid) }
        _groups.value = _groups.value.filterNot { it.id == groupId }
        _expenses.value = _expenses.value.filterNot { it.groupId == groupId }
        _settlements.value = _settlements.value.filterNot { it.groupId == groupId }
        viewModelScope.launch {
            repository.broadcastGroupNotification(
                memberIds = memberIds,
                type = "GROUP",
                title = "Group Deleted: ${group.name}",
                body = "Group Admin $actorName deleted the group '${group.name}'.",
                groupId = groupId
            )
            repository.deleteGroup(groupId)
        }
        showToast("Group '${group.name}' deleted")
        onDeleted()
    }

    /**
     * Automatic Placeholder Detection & Auto-Lookup on clicking Add Member.
     */
    fun addMemberWithAutoDetect(
        groupId: String,
        friendName: String,
        rawPhone: String,
        onAddedSuccess: () -> Unit = {}
    ) {
        val group = _groups.value.find { it.id == groupId } ?: return
        viewModelScope.launch {
            when (val result = repository.addMemberWithAutoDetect(group, friendName, rawPhone)) {
                is AddMemberResult.AddedRealUser -> {
                    val m = result.member
                    val updatedMembers = group.parsedMembers() + m
                    val updatedGroup = group.copy(
                        memberIds = updatedMembers.map { it.id }.distinct(),
                        membersJson = encodeMembersJson(updatedMembers),
                        updatedAt = System.currentTimeMillis()
                    )
                    _groups.value = _groups.value.map { if (it.id == groupId) updatedGroup else it }
                    showToast("Added registered Hisaab user ${m.name} (${formatIndianPhoneDisplay(m.phone)})!")
                    onAddedSuccess()
                }
                is AddMemberResult.AddedPlaceholder -> {
                    val m = result.member
                    val updatedMembers = group.parsedMembers() + m
                    val updatedGroup = group.copy(
                        memberIds = updatedMembers.map { it.id }.distinct(),
                        membersJson = encodeMembersJson(updatedMembers),
                        updatedAt = System.currentTimeMillis()
                    )
                    _groups.value = _groups.value.map { if (it.id == groupId) updatedGroup else it }
                    showToast("Added ${m.name} (${formatIndianPhoneDisplay(m.phone)}) — auto-links when they join Hisaab!")
                    onAddedSuccess()
                }
                is AddMemberResult.DuplicateMember -> {
                    showToast(result.message)
                }
                is AddMemberResult.InvalidInput -> {
                    showToast(result.message)
                }
                is AddMemberResult.Failure -> {
                    showToast(result.message)
                }
            }
        }
    }

    fun removeMemberFromGroup(groupId: String, memberId: String) {
        val myUid = _currentUserId.value
        if (memberId == myUid) {
            showToast("Admin cannot remove self. Use Leave Group instead.")
            return
        }
        val group = _groups.value.find { it.id == groupId } ?: return
        val memberBalance = computeGroupMemberBalances(groupId).find { it.member.id == memberId }?.netAmount ?: 0L
        if (memberBalance != 0L) {
            showToast("Sirf ₹0 settled balance wale member ko hata sakte hain")
            return
        }
        val updatedMembers = group.parsedMembers().filterNot { it.id == memberId }
        val updated = group.copy(
            memberIds = updatedMembers.map { it.id }.distinct(),
            membersJson = encodeMembersJson(updatedMembers),
            updatedAt = System.currentTimeMillis()
        )
        _groups.value = _groups.value.map { if (it.id == groupId) updated else it }
        viewModelScope.launch {
            repository.createOrUpdateGroup(updated)
        }
        showToast("Member removed")
    }

    fun settleAllAndArchiveGroup(groupId: String) {
        val group = _groups.value.find { it.id == groupId } ?: return
        val suggestions = computeSuggestedSettlements(groupId)
        suggestions.forEach { s ->
            val isRecipientPlaceholder = s.toMember.isPlaceholder || s.toMember.id.startsWith("placeholder_")
            recordSettlement(
                groupId = groupId,
                fromMemberId = s.fromMember.id,
                toMemberId = s.toMember.id,
                amount = s.amount,
                method = "CASH",
                note = "Settled on group archive",
                status = if (isRecipientPlaceholder) "UNVERIFIED_PLACEHOLDER" else "PENDING_VERIFICATION"
            )
        }
        showToast("${group.name} settlement recorded!")
    }

    fun leaveGroup(groupId: String): Boolean {
        val myNet = computeMyNetInGroup(groupId)
        if (myNet != 0L) {
            showToast("Sirf ₹0 settled balance par hi group chhod sakte hain")
            return false
        }
        val group = _groups.value.find { it.id == groupId } ?: return false
        val myUid = _currentUserId.value
        val remainingMembers = group.parsedMembers().filterNot { it.id == myUid }
        _groups.value = _groups.value.filterNot { it.id == groupId }

        viewModelScope.launch {
            if (remainingMembers.isEmpty() && group.ownerId == myUid) {
                repository.deleteGroup(groupId)
            } else if (remainingMembers.isNotEmpty()) {
                val updated = group.copy(
                    memberIds = remainingMembers.map { it.id }.distinct(),
                    membersJson = encodeMembersJson(remainingMembers),
                    updatedAt = System.currentTimeMillis()
                )
                repository.createOrUpdateGroup(updated)
            }
        }
        showToast("You left the group")
        return true
    }

    // ------------------------------------------------------------------------
    // Expense Operations & Audit History
    // ------------------------------------------------------------------------

    /**
     * Returns `(isFullySettled, remainingOwedAmount, isPartiallySettled)` for an expense.
     * - Only marks an expense as `✓ Settled` when `confirmedSettlementsForExpense >= expenseOwedShare`
     *   (or when the group's net owed balance is ₹0 and zero unsettled share remains).
     * - If an expense was settled at ₹500 and later edited so the new owed share is ₹5,000,
     *   returns `(isFullySettled = false, remainingOwedAmount = 4500L, isPartiallySettled = true)`
     *   so the UI switches from `✓ Settled` back to active `"Settle Remaining (₹4,500)"`.
     */
    fun computeExpenseSettlementStatus(expense: HisaabExpense): Triple<Boolean, Long, Boolean> {
        if (expense.isSoloPersonalExpense) return Triple(false, 0L, false)
        val group = _groups.value.find { it.id == expense.groupId } ?: return Triple(false, 0L, false)
        val uid = _currentUserId.value

        val obligations = expense.computeExpensePairwiseObligations()
        val totalOwedOnExpense = obligations.sumOf { it.third }
        if (totalOwedOnExpense <= 0L) return Triple(true, 0L, false)

        val userObligations = obligations.filter { it.first == uid || it.second == uid }
        val targetRawOwed = if (userObligations.isNotEmpty()) {
            userObligations.sumOf { it.third }
        } else {
            totalOwedOnExpense
        }

        val groupSettlements = _settlements.value.filter { it.groupId == expense.groupId }
        val explicitConfirmedForExpense = groupSettlements
            .filter { it.countsTowardBalance && it.expenseId == expense.id }
            .filter { set ->
                if (userObligations.isNotEmpty()) {
                    set.fromMemberId == uid || set.toMemberId == uid
                } else {
                    true
                }
            }
            .sumOf { it.amount }

        val groupExpenses = _expenses.value.filter { it.groupId == expense.groupId }
        val (_, unsettledList) = DebtSimplifier.computeUserBalanceAndUnsettledExpenses(
            group = group,
            expenses = groupExpenses,
            settlements = groupSettlements,
            currentUserId = uid.ifBlank { expense.paidByMemberId }
        )
        val unsettledForExpense = unsettledList.filter { it.expense.id == expense.id }
        val userUnsettledForExpense = unsettledForExpense.filter { it.isCurrentUserDebtor || it.isCurrentUserCreditor }
        val remainingFromFifo = when {
            userObligations.isNotEmpty() -> userUnsettledForExpense.sumOf { it.unsettledAmount }
            else -> unsettledForExpense.sumOf { it.unsettledAmount }
        }

        val memberBalances = computeGroupMemberBalances(expense.groupId)
        val allGroupZero = memberBalances.isNotEmpty() &&
            memberBalances.all { it.netAmount == 0L } &&
            groupSettlements.any { it.countsTowardBalance }

        if (allGroupZero && remainingFromFifo == 0L) {
            return Triple(true, 0L, false)
        }

        val remainingAfterExplicit = (targetRawOwed - explicitConfirmedForExpense).coerceAtLeast(0L)
        val remainingOwed = if (explicitConfirmedForExpense > 0L) {
            if (remainingFromFifo > 0L) minOf(remainingAfterExplicit, remainingFromFifo) else remainingAfterExplicit
        } else {
            remainingFromFifo
        }

        val isFullySettled = remainingOwed <= 0L
        val isPartiallySettled = !isFullySettled && (explicitConfirmedForExpense > 0L || remainingOwed < targetRawOwed)
        return Triple(isFullySettled, remainingOwed, isPartiallySettled)
    }

    /**
     * Checks if an expense is fully settled.
     */
    fun isExpenseSettled(expense: HisaabExpense): Boolean {
        if (expense.isSoloPersonalExpense) return false
        return computeExpenseSettlementStatus(expense).first
    }

    fun saveExpense(
        existingExpenseId: String?,
        groupId: String,
        title: String,
        amount: Long,
        category: String,
        paidById: String,
        splitType: String,
        dateLabel: String,
        splits: List<ExpenseSplit>,
        payerContributions: Map<String, Long> = emptyMap()
    ): String {
        val uid = _currentUserId.value
        val safeAmount = amount.coerceIn(1L, 1_000_000L)
        val group = _groups.value.find { it.id == groupId }
        val groupMembers = group?.parsedMembers() ?: emptyList()
        val memberIds = groupMembers.map { it.id }.ifEmpty { listOf(uid) }.distinct()

        val activePayers = payerContributions.filterValues { it > 0L }
        val effectivePaidById = when {
            activePayers.size == 1 -> activePayers.keys.first()
            activePayers.size > 1 -> {
                if (paidById in activePayers) paidById
                else activePayers.maxByOrNull { it.value }?.key ?: paidById.ifBlank { uid }
            }
            else -> paidById.ifBlank { uid }
        }

        val payer = groupMembers.find { it.id == effectivePaidById }
        val singlePayerName = payer?.name ?: _profile.value.name.ifBlank { "You" }
        val payerName = if (activePayers.size > 1) {
            val isPaidByAllEqual = groupMembers.size > 1 &&
                activePayers.size == groupMembers.size &&
                (activePayers.values.max() - activePayers.values.min() <= 1L)
            if (isPaidByAllEqual) {
                "Paid by All (${activePayers.size})"
            } else {
                val primaryFirstName = singlePayerName.substringBefore(" ").ifBlank { "Member" }
                "$primaryFirstName + ${activePayers.size - 1} others"
            }
        } else {
            singlePayerName
        }

        val actorName = _profile.value.name.ifBlank { singlePayerName }.substringBefore(" ")
        val existing = existingExpenseId?.let { id -> _expenses.value.find { it.id == id } }

        val expenseId = existing?.id ?: "exp_${UUID.randomUUID().toString().take(8)}"
        val splitsMap = splits.associate { it.memberId to it.amount.toInt() }
        val now = System.currentTimeMillis()
        val auditDate = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(now))
        val cleanTitle = title.trim().ifBlank { "Group Expense" }

        // Item 8: Smart Edit History Diff — only show "₹old → ₹new" when amount actually changed
        val updatedEditHistory = if (existing == null) {
            listOf("$auditDate • Created by $actorName (${DebtSimplifier.formatRupees(safeAmount)})")
        } else {
            val baseHistory = existing.editHistory.ifEmpty {
                val origDate = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(existing.createdAt))
                val origCreator = existing.paidByName.substringBefore(" ").ifBlank { "Member" }
                listOf("$origDate • Created by $origCreator (${DebtSimplifier.formatRupees(existing.amount)})")
            }
            val editEntry = if (existing.amount != safeAmount) {
                buildString {
                    append("$auditDate • Edited by $actorName: ")
                    if (existing.title != cleanTitle) {
                        append("'${existing.title}' → '$cleanTitle', ")
                    }
                    append("${DebtSimplifier.formatRupees(existing.amount)} → ${DebtSimplifier.formatRupees(safeAmount)}")
                }
            } else {
                "$auditDate • Edited by $actorName (Details updated)"
            }
            (baseHistory + editEntry).takeLast(100)
        }

        val encodedSplitsJson = if (activePayers.size > 1) {
            encodeSplitsAndPayersJson(splitsMap, activePayers)
        } else {
            encodeIntMapJson(splitsMap)
        }

        val expense = HisaabExpense(
            id = expenseId,
            ownerId = existing?.ownerId?.ifBlank { uid } ?: uid,
            groupId = groupId,
            groupName = group?.name ?: "Group",
            title = cleanTitle,
            amount = safeAmount,
            category = category,
            paidByMemberId = effectivePaidById,
            paidByName = payerName,
            splitType = toFirestoreSplitType(splitType),
            memberIds = memberIds,
            splitsJson = encodedSplitsJson,
            commentsJson = encodeCommentsJson(existing?.parsedComments() ?: emptyList()),
            notes = dateLabel,
            createdAt = existing?.createdAt ?: now,
            editHistory = updatedEditHistory
        )

        if (existing != null) {
            _expenses.value = _expenses.value.map { if (it.id == expenseId) expense else it }
            showToast("Expense '${expense.title}' updated")
        } else {
            _expenses.value = listOf(expense) + _expenses.value
            showToast("Expense '${expense.title}' (${DebtSimplifier.formatRupees(safeAmount)}) saved!")
        }

        val myShare = splits.find { it.memberId == uid }?.amount ?: 0L
        val myPaid = expense.paidAmountFor(uid)
        val myDelta = myPaid - myShare
        val actTitle = if (existing != null) {
            if (existing.amount != safeAmount) {
                "$actorName edited \"${expense.title}\" (${DebtSimplifier.formatRupees(existing.amount)} → ${DebtSimplifier.formatRupees(safeAmount)})"
            } else {
                "$actorName edited \"${expense.title}\" (Details updated)"
            }
        } else {
            "${if (effectivePaidById == uid && activePayers.size <= 1) "You" else payerName} added \"${expense.title}\""
        }
        val act = HisaabActivity(
            id = "act_${UUID.randomUUID().toString().take(8)}",
            ownerId = uid,
            type = "EXPENSE",
            title = actTitle,
            subtitle = "${group?.name ?: ""} • Paid ${DebtSimplifier.formatRupees(safeAmount)} (${splitType} split)",
            amount = kotlin.math.abs(myDelta),
            isPositive = myDelta >= 0L,
            groupId = groupId,
            expenseId = expenseId,
            memberIds = memberIds,
            createdAt = now
        )
        _activities.value = listOf(act) + _activities.value

        val notifTitle = if (existing != null) {
            "Expense Edited in ${group?.name ?: "Group"}"
        } else {
            "New Expense in ${group?.name ?: "Group"}"
        }
        val notifBody = if (existing != null) {
            if (existing.amount != safeAmount) {
                "$actorName edited '${expense.title}' (${DebtSimplifier.formatRupees(existing.amount)} → ${DebtSimplifier.formatRupees(safeAmount)}) in ${group?.name ?: "Group"}"
            } else {
                "$actorName edited '${expense.title}' (Details updated) in ${group?.name ?: "Group"}"
            }
        } else {
            "$actorName added '${expense.title}' (${DebtSimplifier.formatRupees(safeAmount)}) in ${group?.name ?: "Group"}"
        }

        viewModelScope.launch {
            repository.saveExpense(expense, memberIds)
            repository.logActivity(act, memberIds)
            repository.broadcastGroupNotification(
                memberIds = memberIds,
                type = "EXPENSE",
                title = notifTitle,
                body = notifBody,
                groupId = groupId,
                amount = safeAmount
            )
        }
        return expenseId
    }

    fun deleteExpenseWithUndo(expenseId: String) {
        val target = _expenses.value.find { it.id == expenseId } ?: return
        val uid = _currentUserId.value
        val group = _groups.value.find { it.id == target.groupId }
        val canDelete = target.ownerId == uid || target.paidById == uid || group?.ownerId == uid
        if (!canDelete) {
            showToast("Only the expense creator/payer or Group Admin can delete this expense")
            return
        }
        val actorName = _profile.value.name.ifBlank { "Member" }.substringBefore(" ")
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
                repository.deleteExpense(finalToDelete.id)
                repository.broadcastGroupNotification(
                    memberIds = finalToDelete.memberIds.ifEmpty { listOf(uid) },
                    type = "EXPENSE",
                    title = "Expense Deleted in ${finalToDelete.groupName}",
                    body = "$actorName deleted '${finalToDelete.title}' (${DebtSimplifier.formatRupees(finalToDelete.amount)}) in ${finalToDelete.groupName}",
                    groupId = finalToDelete.groupId,
                    amount = finalToDelete.amount
                )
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
        val uid = _currentUserId.value
        val timeStr = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
        val myFirstName = _profile.value.name.substringBefore(" ").ifBlank { "You" }
        val newComment = ExpenseComment(
            id = "c_${UUID.randomUUID().toString().take(6)}",
            authorId = uid,
            authorName = myFirstName,
            text = clean,
            timeLabel = timeStr,
            timestampLabel = timeStr
        )
        val updatedComments = exp.parsedComments() + newComment
        val updated = exp.copy(
            commentsJson = encodeCommentsJson(updatedComments)
        )
        _expenses.value = _expenses.value.map { if (it.id == expenseId) updated else it }
        viewModelScope.launch {
            repository.saveExpense(updated, updated.memberIds)
        }
    }

    // ------------------------------------------------------------------------
    // Settlement, 2-Step UPI & 2-Step Cash Verification Operations
    // ------------------------------------------------------------------------

    fun hasPendingVerificationBetween(
        groupId: String,
        fromMemberId: String,
        toMemberId: String
    ): Boolean {
        if (groupId.isBlank() || fromMemberId.isBlank() || toMemberId.isBlank()) return false
        return _settlements.value.any { set ->
            set.groupId == groupId &&
                set.fromMemberId == fromMemberId &&
                set.toMemberId == toMemberId &&
                set.isPendingVerification
        }
    }

    fun recordSettlement(
        groupId: String,
        fromMemberId: String,
        toMemberId: String,
        amount: Long,
        method: String,
        note: String,
        upiTransactionRef: String? = null,
        status: String = "AUTO",
        expenseId: String = ""
    ): HisaabSettlement {
        val uid = _currentUserId.value
        val lockedFromMemberId = uid.ifBlank { fromMemberId }
        val group = _groups.value.find { it.id == groupId }
        val groupMembers = group?.parsedMembers() ?: emptyList()
        val memberIds = groupMembers.map { it.id }.ifEmpty { listOf(uid) }.distinct()
        val fromMember = groupMembers.find { it.id == lockedFromMemberId }
        val toMember = groupMembers.find { it.id == toMemberId }
        val isRecipientPlaceholder = toMember?.isPlaceholder == true || toMemberId.startsWith("placeholder_")

        val safeMethod = if (method.equals("UPI", ignoreCase = true)) "UPI" else "CASH"
        val safeStatus = when {
            status.equals("DISPUTED", ignoreCase = true) -> "DISPUTED"
            safeMethod == "UPI" -> "PENDING_VERIFICATION"
            safeMethod == "CASH" && isRecipientPlaceholder -> "UNVERIFIED_PLACEHOLDER"
            safeMethod == "CASH" && !isRecipientPlaceholder -> "PENDING_VERIFICATION"
            status.equals("UNVERIFIED_PLACEHOLDER", ignoreCase = true) -> "UNVERIFIED_PLACEHOLDER"
            status.equals("PENDING_VERIFICATION", ignoreCase = true) -> "PENDING_VERIFICATION"
            else -> "VERIFIED"
        }
        val cleanRef = upiTransactionRef?.takeIf { it.isNotBlank() }
            ?: when {
                safeMethod == "UPI" -> "${(400000000000L..499999999999L).random()}"
                isRecipientPlaceholder -> "PLACEHOLDER_CASH/${(100000..999999).random()}"
                else -> "CASH/${(100000..999999).random()}"
            }
        val encodedRef = when (safeStatus) {
            "PENDING_VERIFICATION" -> "PENDING:$cleanRef"
            "DISPUTED" -> "DISPUTED:$cleanRef"
            "UNVERIFIED_PLACEHOLDER" -> "UNVERIFIED_PLACEHOLDER:$cleanRef"
            else -> "VERIFIED:$cleanRef"
        }
        val now = System.currentTimeMillis()
        val settlement = HisaabSettlement(
            id = "set_${UUID.randomUUID().toString().take(8)}",
            ownerId = uid,
            groupId = groupId,
            groupName = group?.name ?: "Group",
            fromMemberId = lockedFromMemberId,
            fromMemberName = fromMember?.name ?: _profile.value.name.ifBlank { "Member" },
            toMemberId = toMemberId,
            toMemberName = toMember?.name ?: "Member",
            toUpiId = toMember?.upiId ?: "",
            amount = amount,
            method = safeMethod,
            referenceId = encodedRef,
            status = safeStatus,
            expenseId = expenseId,
            memberIds = memberIds,
            settledAt = now
        )

        _settlements.value = listOf(settlement) + _settlements.value
        _lastSettlementReceipt.value = settlement

        val actTitle = when (safeStatus) {
            "PENDING_VERIFICATION" ->
                "${if (lockedFromMemberId == uid) "You" else settlement.fromMemberName} recorded $safeMethod payment to ${if (toMemberId == uid) "You" else settlement.toMemberName} (Pending Verification)"
            "UNVERIFIED_PLACEHOLDER" ->
                "${if (lockedFromMemberId == uid) "You" else settlement.fromMemberName} recorded Cash for ${settlement.toMemberName} (Pending Friend Confirmation)"
            else ->
                "${if (lockedFromMemberId == uid) "You" else settlement.fromMemberName} settled up with ${if (toMemberId == uid) "You" else settlement.toMemberName}"
        }
        val actSubtitle = when (safeStatus) {
            "PENDING_VERIFICATION" -> {
                if (safeMethod == "UPI") {
                    "${group?.name ?: ""} • UPI UTR: $cleanRef • Waiting for ${settlement.toMemberName} to verify"
                } else {
                    "${group?.name ?: ""} • Cash payment • Waiting for ${settlement.toMemberName} to tap Confirm Cash Received"
                }
            }
            "UNVERIFIED_PLACEHOLDER" ->
                "${group?.name ?: ""} • Paid via Cash (Pending Friend Confirmation when ${settlement.toMemberName} joins)"
            else ->
                "${group?.name ?: ""} • Paid via $safeMethod"
        }

        val act = HisaabActivity(
            id = "act_${UUID.randomUUID().toString().take(8)}",
            ownerId = uid,
            type = "SETTLEMENT",
            title = actTitle,
            subtitle = actSubtitle,
            amount = amount,
            isPositive = true,
            groupId = groupId,
            expenseId = settlement.id,
            memberIds = memberIds,
            createdAt = now
        )
        _activities.value = listOf(act) + _activities.value

        val broadcastTitle = when {
            safeStatus == "PENDING_VERIFICATION" && safeMethod == "CASH" ->
                "Confirm Cash Received (${DebtSimplifier.formatRupees(amount)})"
            safeStatus == "PENDING_VERIFICATION" ->
                "Verify UPI Payment (${DebtSimplifier.formatRupees(amount)})"
            safeStatus == "UNVERIFIED_PLACEHOLDER" ->
                "Cash Recorded (Pending Friend Confirmation)"
            else ->
                "Settlement Recorded in ${group?.name ?: "Group"}"
        }
        val broadcastBody = when {
            safeStatus == "PENDING_VERIFICATION" && safeMethod == "CASH" ->
                "${settlement.fromMemberName} recorded a ${DebtSimplifier.formatRupees(amount)} Cash payment to ${settlement.toMemberName} in ${group?.name ?: "group"}. Waiting for ${settlement.toMemberName} to confirm."
            safeStatus == "PENDING_VERIFICATION" ->
                "${settlement.fromMemberName} submitted ${DebtSimplifier.formatRupees(amount)} UPI (UTR: $cleanRef) to ${settlement.toMemberName} in ${group?.name ?: "group"}. Waiting for verification."
            else ->
                "${settlement.fromMemberName} recorded ${DebtSimplifier.formatRupees(amount)} ($safeMethod) for ${settlement.toMemberName} in ${group?.name ?: "group"}."
        }

        viewModelScope.launch {
            repository.recordSettlement(settlement, memberIds)
            repository.logActivity(act, memberIds)
            repository.broadcastGroupNotification(
                memberIds = memberIds,
                type = "SETTLEMENT",
                title = broadcastTitle,
                body = broadcastBody,
                groupId = groupId,
                amount = amount
            )
        }
        if (safeStatus == "PENDING_VERIFICATION") {
            if (safeMethod == "CASH") {
                showToast("Cash payment recorded — pending ${settlement.toMemberName} tapping 'Confirm Cash Received'")
            } else {
                showToast("UPI payment submitted (UTR: $cleanRef) — pending ${settlement.toMemberName}'s verification")
            }
        } else {
            showToast("Recorded ${DebtSimplifier.formatRupees(amount)} for ${settlement.toMemberName} (Pending Friend Confirmation)")
        }
        return settlement
    }

    fun verifyAndApproveSettlement(settlementId: String) {
        val target = _settlements.value.find { it.id == settlementId } ?: return
        val uid = _currentUserId.value
        val cleanUtr = target.cleanUtr
        val updated = target.copy(
            referenceId = "VERIFIED:$cleanUtr",
            status = "VERIFIED"
        )
        _settlements.value = _settlements.value.map { if (it.id == settlementId) updated else it }
        if (_lastSettlementReceipt.value?.id == settlementId) {
            _lastSettlementReceipt.value = updated
        }

        val now = System.currentTimeMillis()
        val methodLabel = if (target.method.equals("CASH", ignoreCase = true)) "Cash" else "UPI"
        val act = HisaabActivity(
            id = "act_${UUID.randomUUID().toString().take(8)}",
            ownerId = uid,
            type = "SETTLEMENT",
            title = "${if (target.toMemberId == uid) "You" else target.toMemberName} confirmed $methodLabel payment from ${target.fromMemberName}",
            subtitle = "${target.groupName} • ${DebtSimplifier.formatRupees(target.amount)} verified ($methodLabel)",
            amount = target.amount,
            isPositive = true,
            groupId = target.groupId,
            expenseId = target.id,
            memberIds = target.memberIds.ifEmpty { listOf(uid) },
            createdAt = now
        )
        _activities.value = listOf(act) + _activities.value

        viewModelScope.launch {
            repository.updateSettlementStatus(target, "VERIFIED")
            val mIds = target.memberIds.ifEmpty { listOf(uid) }
            repository.logActivity(act, mIds)
            repository.broadcastGroupNotification(
                memberIds = mIds,
                type = "SETTLEMENT",
                title = "$methodLabel Payment Confirmed (${DebtSimplifier.formatRupees(target.amount)})",
                body = "${target.toMemberName} confirmed receiving ${DebtSimplifier.formatRupees(target.amount)} ($methodLabel) from ${target.fromMemberName} in ${target.groupName}.",
                groupId = target.groupId,
                amount = target.amount
            )
        }
        showToast("Confirmed ${DebtSimplifier.formatRupees(target.amount)} ($methodLabel) — group balance updated!")
    }

    fun disputeSettlement(settlementId: String) {
        val target = _settlements.value.find { it.id == settlementId } ?: return
        val uid = _currentUserId.value
        val cleanUtr = target.cleanUtr
        val updated = target.copy(
            referenceId = "DISPUTED:$cleanUtr",
            status = "DISPUTED"
        )
        _settlements.value = _settlements.value.map { if (it.id == settlementId) updated else it }
        if (_lastSettlementReceipt.value?.id == settlementId) {
            _lastSettlementReceipt.value = updated
        }

        val now = System.currentTimeMillis()
        val act = HisaabActivity(
            id = "act_${UUID.randomUUID().toString().take(8)}",
            ownerId = uid,
            type = "SETTLEMENT",
            title = "${if (target.toMemberId == uid) "You" else target.toMemberName} disputed payment from ${target.fromMemberName} (Not Received)",
            subtitle = "${target.groupName} • ${DebtSimplifier.formatRupees(target.amount)} marked as disputed",
            amount = target.amount,
            isPositive = false,
            groupId = target.groupId,
            expenseId = target.id,
            memberIds = target.memberIds.ifEmpty { listOf(uid) },
            createdAt = now
        )
        _activities.value = listOf(act) + _activities.value

        viewModelScope.launch {
            repository.updateSettlementStatus(target, "DISPUTED")
            val mIds = target.memberIds.ifEmpty { listOf(uid) }
            repository.logActivity(act, mIds)
            repository.broadcastGroupNotification(
                memberIds = mIds,
                type = "SETTLEMENT",
                title = "Payment Disputed in ${target.groupName}",
                body = "${target.toMemberName} marked ${target.fromMemberName}'s ${DebtSimplifier.formatRupees(target.amount)} payment as Not Received in ${target.groupName}.",
                groupId = target.groupId,
                amount = target.amount
            )
        }
        showToast("Disputed payment of ${DebtSimplifier.formatRupees(target.amount)} — balance remains unsettled.")
    }

    fun dismissDisputedSettlement(settlementId: String) {
        val target = _settlements.value.find { it.id == settlementId } ?: return
        val cleanUtr = target.cleanUtr
        val updated = target.copy(
            referenceId = "DISMISSED:$cleanUtr",
            status = "DISMISSED"
        )
        _settlements.value = _settlements.value.map { if (it.id == settlementId) updated else it }
        viewModelScope.launch {
            repository.updateSettlementStatus(target, "DISMISSED")
        }
        showToast("Disputed payment card dismissed")
    }

    fun selectSettlementReceipt(settlementId: String) {
        _settlements.value.find { it.id == settlementId }?.let {
            _lastSettlementReceipt.value = it
        }
    }

    // ------------------------------------------------------------------------
    // Notifications, Per-User Delete & System Test Notification
    // ------------------------------------------------------------------------

    fun sendPaymentReminder(groupId: String, targetMemberId: String, memberName: String, amount: Long) {
        val uid = _currentUserId.value
        val group = _groups.value.find { it.id == groupId }
        val myName = _profile.value.name.ifBlank { "A group member" }
        val bodyStr = "$myName sent a reminder for ${DebtSimplifier.formatRupees(amount)} in ${group?.name ?: "group"} • 'Hisaab kitaab, bina jhagde ke'"
        val recipientId = if (targetMemberId.isNotBlank() && !targetMemberId.startsWith("placeholder_")) {
            targetMemberId
        } else {
            uid
        }
        val notif = HisaabNotification(
            id = "not_${UUID.randomUUID().toString().take(8)}",
            ownerId = recipientId,
            targetUserId = recipientId,
            senderId = uid,
            type = "REMINDER",
            title = "Reminder for $memberName (${group?.name ?: "Hisaab"})",
            body = bodyStr,
            groupId = groupId,
            amount = amount,
            isRead = false,
            createdAt = System.currentTimeMillis()
        )
        if (recipientId == uid) {
            _notifications.value = listOf(notif) + _notifications.value
        }
        viewModelScope.launch {
            repository.addNotification(notif)
        }
        showToast("Reminder sent to $memberName for ${DebtSimplifier.formatRupees(amount)}")
    }

    /**
     * Deletes/dismisses a notification ONLY for the current user (`ownerId == currentUserId`).
     * Does not affect other group members' notifications or the group ledger history.
     */
    fun deleteNotificationForCurrentUser(notificationId: String) {
        val uid = _currentUserId.value
        val target = _notifications.value.find { it.id == notificationId } ?: return
        if (target.ownerId != uid && target.targetUserId != uid) {
            showToast("You can only delete your own notifications")
            return
        }
        _notifications.value = _notifications.value.filterNot { it.id == notificationId }
        viewModelScope.launch {
            repository.deleteNotification(notificationId)
        }
        showToast("Notification dismissed")
    }

    fun triggerTestNotification() {
        val uid = _currentUserId.value.ifBlank { "local_user" }
        val myName = _profile.value.name.ifBlank { "Hisaab User" }
        val now = System.currentTimeMillis()
        val testNotif = HisaabNotification(
            id = "not_test_${now}",
            ownerId = uid,
            targetUserId = uid,
            senderId = uid,
            type = "EXPENSE",
            title = "Hisaab Live Update",
            body = "Hi $myName! Real-time expense, edit & settlement notifications are active on your device.",
            groupId = _groups.value.firstOrNull()?.id ?: "",
            amount = 0L,
            isRead = false,
            createdAt = now
        )
        seenNotificationIds.add(testNotif.id)
        _notifications.value = listOf(testNotif) + _notifications.value
        _latestIncomingNotification.value = testNotif
        if (auth.currentUser != null) {
            viewModelScope.launch {
                repository.addNotification(testNotif)
            }
        }
        showToast("Test notification sent!")
    }

    fun markAllNotificationsRead() {
        val updated = _notifications.value.map { it.copy(isRead = true) }
        _notifications.value = updated
        viewModelScope.launch {
            repository.markAllNotificationsRead(_notifications.value)
        }
        showToast("All notifications marked as read")
    }

    // ------------------------------------------------------------------------
    // Account Deletion, Sign-Out & Clean Summary / PDF Export
    // ------------------------------------------------------------------------

    fun deleteAccountAndWipeData(onComplete: () -> Unit) {
        viewModelScope.launch {
            firestoreListenersJob?.cancel()
            val result = repository.deleteAccountCompletely()
            val message = result.getOrDefault("Profile deleted. Please sign in again if you want to remove Google auth link.")
            _currentUserId.value = ""
            _isLoggedIn.value = false
            _needsProfileCompletion.value = false
            _profile.value = SampleDataSeeder.emptyProfile("")
            _groups.value = emptyList()
            _expenses.value = emptyList()
            _settlements.value = emptyList()
            _activities.value = emptyList()
            _notifications.value = emptyList()
            _lastSettlementReceipt.value = null
            showToast(message)
            onComplete()
        }
    }

    fun logoutSession() {
        _isLoggedIn.value = false
        _needsProfileCompletion.value = false
    }

    fun buildCleanSummaryText(groupId: String? = null): String {
        return HisaabPdfAndNotificationHelper.buildCleanWhatsAppSummary(
            profile = _profile.value,
            groups = _groups.value,
            expenses = _expenses.value,
            settlements = _settlements.value,
            targetGroupId = groupId
        )
    }

    fun buildExportCsvText(groupId: String? = null): String = buildCleanSummaryText(groupId)

    fun buildLiveContextForBuddy(): String {
        val uid = _currentUserId.value
        val (overallNet, totalMilna, totalDena) = computeOverallHisaab()
        val sb = StringBuilder()
        sb.appendLine("CURRENT LOGGED-IN USER: ${_profile.value.name.ifBlank { "Hisaab User" }} (UID: $uid, Phone: ${_profile.value.phone}, UPI: ${_profile.value.upiId.ifBlank { "Not set" }}, Preferred Language: ${_profile.value.language})")
        sb.appendLine("OVERALL HISAAB SUMMARY:")
        sb.appendLine("- Net Balance: ${DebtSimplifier.formatSignedRupees(overallNet)}")
        sb.appendLine("- Total Aapko milna hai (To receive): +${DebtSimplifier.formatRupees(totalMilna)}")
        sb.appendLine("- Total Aapko dena hai (To pay): −${DebtSimplifier.formatRupees(totalDena)}")
        sb.appendLine()
        if (_groups.value.isEmpty()) {
            sb.appendLine("ACTIVE GROUPS: 0 groups currently. The user has no active groups or pending hisaab yet.")
        } else {
            sb.appendLine("ACTIVE GROUPS & EXACT MEMBER BALANCES (${_groups.value.size} group(s)):")
            _groups.value.forEach { grp ->
                val myNet = computeMyNetInGroup(grp.id)
                val total = computeGroupTotalSpent(grp.id)
                val status = when {
                    myNet > 0 -> "Milna hai +${DebtSimplifier.formatRupees(myNet)}"
                    myNet < 0 -> "Dena hai −${DebtSimplifier.formatRupees(kotlin.math.abs(myNet))}"
                    else -> "Settled ₹0"
                }
                sb.appendLine("Group [${grp.id}] \"${grp.name}\" (${grp.type}): Total group spend = ${DebtSimplifier.formatRupees(total)} | Logged-in user status = $status")
                val membersList = grp.parsedMembers()
                val memberBalances = computeGroupMemberBalances(grp.id)
                memberBalances.forEach { mb ->
                    val mbStatus = when {
                        mb.netAmount > 0 -> "Milna hai +${DebtSimplifier.formatRupees(mb.netAmount)}"
                        mb.netAmount < 0 -> "Dena hai −${DebtSimplifier.formatRupees(kotlin.math.abs(mb.netAmount))}"
                        else -> "Settled ₹0"
                    }
                    sb.appendLine("   * Member: ${mb.member.name} (Phone: ${mb.member.phone}, Placeholder: ${mb.member.isPlaceholder}, UPI: ${mb.member.upiId.ifBlank { "None" }}) -> $mbStatus")
                }
                val suggestions = computeSuggestedSettlements(grp.id)
                if (suggestions.isNotEmpty()) {
                    suggestions.forEach { s ->
                        sb.appendLine("   * Simplified Settlement Due: ${s.fromMember.name} owes ${s.toMember.name} ${DebtSimplifier.formatRupees(s.amount)} (Recipient UPI: ${s.toMember.upiId.ifBlank { "No UPI ID yet" }})")
                    }
                }
                val exps = _expenses.value.filter { it.groupId == grp.id }.take(15)
                if (exps.isEmpty()) {
                    sb.appendLine("   * Expenses: None recorded yet in this group (${membersList.size} members).")
                } else {
                    exps.forEach { e ->
                        sb.appendLine("   * Expense: \"${e.title}\" (${e.category}, ${e.dateLabel}) = ${DebtSimplifier.formatRupees(e.amount)} paid by ${e.paidByName} (${e.splitType})")
                    }
                }
            }
        }
        return sb.toString()
    }

    private fun syncProfileIfCloud(profile: UserProfile) {
        if (auth.currentUser == null) return
        viewModelScope.launch { repository.saveUserProfile(profile) }
    }
}
