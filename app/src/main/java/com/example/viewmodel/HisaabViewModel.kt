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
        val updated = group.copy(
            name = newName.trim().ifBlank { group.name },
            emoji = newIcon,
            simplifyDebts = simplifyDebts,
            updatedAt = System.currentTimeMillis()
        )
        _groups.value = _groups.value.map { if (it.id == groupId) updated else it }
        viewModelScope.launch {
            repository.createOrUpdateGroup(updated)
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
            recordSettlement(
                groupId = groupId,
                fromMemberId = s.fromMember.id,
                toMemberId = s.toMember.id,
                amount = s.amount,
                method = "CASH",
                note = "Settled on group archive"
            )
        }
        showToast("${group.name} settled!")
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
            if (remainingMembers.isEmpty()) {
                repository.deleteGroup(groupId)
            } else {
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
        val groupMembers = group?.parsedMembers() ?: emptyList()
        val memberIds = groupMembers.map { it.id }.ifEmpty { listOf(uid) }.distinct()
        val effectivePaidById = paidById.ifBlank { uid }
        val payer = groupMembers.find { it.id == effectivePaidById }
        val payerName = payer?.name ?: _profile.value.name.ifBlank { "You" }
        val existing = existingExpenseId?.let { id -> _expenses.value.find { it.id == id } }

        val expenseId = existing?.id ?: "exp_${UUID.randomUUID().toString().take(8)}"
        val splitsMap = splits.associate { it.memberId to it.amount.toInt() }
        val now = System.currentTimeMillis()
        val expense = HisaabExpense(
            id = expenseId,
            ownerId = existing?.ownerId?.ifBlank { uid } ?: uid,
            groupId = groupId,
            groupName = group?.name ?: "Group",
            title = title.trim().ifBlank { "Group Expense" },
            amount = amount,
            category = category,
            paidByMemberId = effectivePaidById,
            paidByName = payerName,
            splitType = toFirestoreSplitType(splitType),
            memberIds = memberIds,
            splitsJson = encodeIntMapJson(splitsMap),
            commentsJson = encodeCommentsJson(existing?.parsedComments() ?: emptyList()),
            notes = dateLabel,
            createdAt = existing?.createdAt ?: now
        )

        if (existing != null) {
            _expenses.value = _expenses.value.map { if (it.id == expenseId) expense else it }
            showToast("Expense '${expense.title}' updated")
        } else {
            _expenses.value = listOf(expense) + _expenses.value
            showToast("Expense '${expense.title}' (${DebtSimplifier.formatRupees(amount)}) saved!")
        }

        val myShare = splits.find { it.memberId == uid }?.amount ?: 0L
        val myDelta = if (effectivePaidById == uid) (amount - myShare) else -myShare
        val act = HisaabActivity(
            id = "act_${UUID.randomUUID().toString().take(8)}",
            ownerId = uid,
            type = "EXPENSE",
            title = "${if (effectivePaidById == uid) "You" else payerName} ${if (existing != null) "updated" else "added"} \"${expense.title}\"",
            subtitle = "${group?.name ?: ""} • Paid ${DebtSimplifier.formatRupees(amount)} (${splitType} split)",
            amount = kotlin.math.abs(myDelta),
            isPositive = myDelta >= 0L,
            groupId = groupId,
            expenseId = expenseId,
            memberIds = memberIds,
            createdAt = now
        )
        _activities.value = listOf(act) + _activities.value

        viewModelScope.launch {
            repository.saveExpense(expense, memberIds)
            repository.logActivity(act, memberIds)
        }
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
                repository.deleteExpense(finalToDelete.id)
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
    // Settlement & UPI Operations
    // ------------------------------------------------------------------------

    fun recordSettlement(
        groupId: String,
        fromMemberId: String,
        toMemberId: String,
        amount: Long,
        method: String,
        note: String,
        upiTransactionRef: String? = null,
        status: String = if (method.equals("UPI", ignoreCase = true)) "PENDING_VERIFICATION" else "VERIFIED"
    ): HisaabSettlement {
        val uid = _currentUserId.value
        val group = _groups.value.find { it.id == groupId }
        val groupMembers = group?.parsedMembers() ?: emptyList()
        val memberIds = groupMembers.map { it.id }.ifEmpty { listOf(uid) }.distinct()
        val fromMember = groupMembers.find { it.id == fromMemberId }
        val toMember = groupMembers.find { it.id == toMemberId }

        val safeMethod = if (method.equals("UPI", ignoreCase = true)) "UPI" else "CASH"
        val safeStatus = when {
            status.equals("PENDING_VERIFICATION", ignoreCase = true) -> "PENDING_VERIFICATION"
            status.equals("DISPUTED", ignoreCase = true) -> "DISPUTED"
            else -> "VERIFIED"
        }
        val cleanRef = upiTransactionRef?.takeIf { it.isNotBlank() }
            ?: if (safeMethod == "UPI") "${(400000000000L..499999999999L).random()}"
            else "CASH/${(100000..999999).random()}"
        val encodedRef = when (safeStatus) {
            "PENDING_VERIFICATION" -> "PENDING:$cleanRef"
            "DISPUTED" -> "DISPUTED:$cleanRef"
            else -> "VERIFIED:$cleanRef"
        }
        val now = System.currentTimeMillis()
        val settlement = HisaabSettlement(
            id = "set_${UUID.randomUUID().toString().take(8)}",
            ownerId = uid,
            groupId = groupId,
            groupName = group?.name ?: "Group",
            fromMemberId = fromMemberId,
            fromMemberName = fromMember?.name ?: "Member",
            toMemberId = toMemberId,
            toMemberName = toMember?.name ?: "Member",
            toUpiId = toMember?.upiId ?: "",
            amount = amount,
            method = safeMethod,
            referenceId = encodedRef,
            status = safeStatus,
            memberIds = memberIds,
            settledAt = now
        )

        _settlements.value = listOf(settlement) + _settlements.value
        _lastSettlementReceipt.value = settlement

        val actTitle = if (safeStatus == "PENDING_VERIFICATION") {
            "${if (fromMemberId == uid) "You" else settlement.fromMemberName} submitted UPI payment to ${if (toMemberId == uid) "You" else settlement.toMemberName} (Pending Verification)"
        } else {
            "${if (fromMemberId == uid) "You" else settlement.fromMemberName} settled up with ${if (toMemberId == uid) "You" else settlement.toMemberName}"
        }
        val actSubtitle = if (safeStatus == "PENDING_VERIFICATION") {
            "${group?.name ?: ""} • $safeMethod UTR: $cleanRef • Waiting for ${settlement.toMemberName} to verify"
        } else {
            "${group?.name ?: ""} • Paid via $safeMethod (Ref: $cleanRef)"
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

        viewModelScope.launch {
            repository.recordSettlement(settlement, memberIds)
            repository.logActivity(act, memberIds)
            if (safeStatus == "PENDING_VERIFICATION" && !toMemberId.startsWith("placeholder_") && toMemberId.isNotBlank() && toMemberId != uid) {
                val notif = HisaabNotification(
                    id = "not_${UUID.randomUUID().toString().take(8)}",
                    ownerId = toMemberId,
                    senderId = uid,
                    type = "SETTLEMENT",
                    title = "Verify UPI Payment (${DebtSimplifier.formatRupees(amount)})",
                    body = "${settlement.fromMemberName} submitted UTR $cleanRef in ${group?.name ?: "group"}. Tap Verify & Approve once received in your bank.",
                    groupId = groupId,
                    amount = amount,
                    isRead = false,
                    createdAt = now
                )
                repository.addNotification(notif)
            }
        }
        if (safeStatus == "PENDING_VERIFICATION") {
            showToast("UPI payment submitted (UTR: $cleanRef) — pending ${settlement.toMemberName}'s verification")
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
        val act = HisaabActivity(
            id = "act_${UUID.randomUUID().toString().take(8)}",
            ownerId = uid,
            type = "SETTLEMENT",
            title = "${if (target.toMemberId == uid) "You" else target.toMemberName} verified & approved ${target.fromMemberName}'s payment",
            subtitle = "${target.groupName} • ${DebtSimplifier.formatRupees(target.amount)} verified (UTR: $cleanUtr)",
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
            repository.logActivity(act, target.memberIds.ifEmpty { listOf(uid) })
        }
        showToast("Verified ${DebtSimplifier.formatRupees(target.amount)} (UTR: $cleanUtr) — group balance updated!")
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
            subtitle = "${target.groupName} • ${DebtSimplifier.formatRupees(target.amount)} (UTR: $cleanUtr) marked as disputed",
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
            repository.logActivity(act, target.memberIds.ifEmpty { listOf(uid) })
        }
        showToast("Disputed payment of ${DebtSimplifier.formatRupees(target.amount)} — balance remains unsettled.")
    }

    fun selectSettlementReceipt(settlementId: String) {
        _settlements.value.find { it.id == settlementId }?.let {
            _lastSettlementReceipt.value = it
        }
    }

    // ------------------------------------------------------------------------
    // Notifications & Reminders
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

    fun markAllNotificationsRead() {
        val updated = _notifications.value.map { it.copy(isRead = true) }
        _notifications.value = updated
        viewModelScope.launch {
            repository.markAllNotificationsRead(_notifications.value)
        }
        showToast("All notifications marked as read")
    }

    // ------------------------------------------------------------------------
    // Account Deletion, Sign-Out & Export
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
