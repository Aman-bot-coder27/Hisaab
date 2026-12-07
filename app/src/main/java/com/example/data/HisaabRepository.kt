package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

sealed interface AddMemberResult {
    data class AddedRealUser(val member: GroupMember) : AddMemberResult
    data class AddedPlaceholder(val member: GroupMember) : AddMemberResult
    data class DuplicateMember(val message: String = "Yeh member pehle se group mein hai") : AddMemberResult
    data class InvalidInput(val message: String) : AddMemberResult
    data class Failure(val message: String) : AddMemberResult
}

class HisaabRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        run {
            val appCtx = context.applicationContext
            try {
                if (com.google.firebase.FirebaseApp.getApps(appCtx).isEmpty()) {
                    com.google.firebase.FirebaseApp.initializeApp(appCtx)
                }
            } catch (_: Throwable) {
            }
            val dbId = try {
                appCtx.getString(R.string.firestore_database_id)
            } catch (_: Throwable) {
                ""
            }
            if (dbId.isNotBlank()) {
                FirebaseFirestore.getInstance(dbId)
            } else {
                FirebaseFirestore.getInstance()
            }
        }
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeGroups(userId: String): Flow<List<HisaabGroup>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "groups"
        emitAll(
            db.collection("groups")
                .whereArrayContains("memberIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(HisaabGroup::class.java)
                        .sortedByDescending { it.updatedAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeExpenses(userId: String): Flow<List<ExpenseItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "expenses"
        emitAll(
            db.collection("expenses")
                .whereArrayContains("memberIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExpenseItem::class.java)
                        .sortedByDescending { it.createdAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSettlements(userId: String): Flow<List<SettlementRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "settlements"
        emitAll(
            db.collection("settlements")
                .whereArrayContains("memberIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SettlementRecord::class.java)
                        .sortedByDescending { it.settledAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeActivities(userId: String): Flow<List<ActivityEvent>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "activities"
        emitAll(
            db.collection("activities")
                .whereArrayContains("memberIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ActivityEvent::class.java)
                        .sortedByDescending { it.createdAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "notifications"
        emitAll(
            db.collection("notifications")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java)
                        .sortedByDescending { it.createdAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun getProfileOnce(uid: String): UserProfile? {
        val path = "users/$uid"
        return try {
            val snap = db.collection("users").document(uid).get().await()
            if (snap.exists()) snap.toObject(UserProfile::class.java) else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            null
        }
    }

    suspend fun saveUserProfile(profile: UserProfile): Result<UserProfile> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val normalizedPhone = normalizeIndianPhone(profile.phone) ?: profile.phone.trim().take(24)
            val normalizedUpiId = profile.upiId.trim().lowercase().take(80)

            // 1. Enforce phone number uniqueness across different accounts
            if (normalizedPhone.isNotBlank()) {
                val existingPhoneSnap = db.collection("users")
                    .whereEqualTo("phone", normalizedPhone)
                    .get()
                    .await()
                if (existingPhoneSnap.documents.any { it.id != uid }) {
                    return Result.failure(
                        IllegalArgumentException("Yeh mobile number pehle se kisi aur account se registered hai.")
                    )
                }
            }

            // 2. Enforce UPI ID uniqueness (trimmed lowercase) across different accounts
            if (normalizedUpiId.isNotEmpty()) {
                val existingUpiSnap = db.collection("users")
                    .whereEqualTo("upiId", normalizedUpiId)
                    .get()
                    .await()
                val rawTrimmedUpi = profile.upiId.trim().take(80)
                val hasRawMatch = if (rawTrimmedUpi != normalizedUpiId) {
                    db.collection("users")
                        .whereEqualTo("upiId", rawTrimmedUpi)
                        .get()
                        .await()
                        .documents
                        .any { it.id != uid }
                } else {
                    false
                }
                if (existingUpiSnap.documents.any { it.id != uid } || hasRawMatch) {
                    return Result.failure(
                        IllegalArgumentException("Yeh UPI ID pehle se kisi aur account mein use ho rahi hai.")
                    )
                }
            }

            val safeLanguage = when {
                profile.language.contains("Hindi", ignoreCase = true) -> "Hindi"
                profile.language.equals("English", ignoreCase = true) -> "English"
                else -> "Hinglish"
            }
            val safeName = profile.name.trim().take(80).ifEmpty {
                auth.currentUser?.displayName?.take(80)?.ifBlank { null } ?: "Hisaab User"
            }
            val now = System.currentTimeMillis()
            val savedProfile = UserProfile(
                id = uid,
                name = safeName,
                phone = normalizedPhone,
                upiId = normalizedUpiId,
                language = safeLanguage,
                darkMode = profile.darkMode,
                updatedAt = now,
                pushNotifications = profile.pushNotifications,
                whatsappReminders = profile.whatsappReminders
            )

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "id" to uid,
                    "name" to savedProfile.name,
                    "phone" to savedProfile.phone,
                    "upiId" to savedProfile.upiId,
                    "language" to savedProfile.language,
                    "darkMode" to savedProfile.darkMode,
                    "updatedAt" to now
                )
            ).await()

            Result.success(savedProfile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Auto-Link on Registration:
     * Finds all groups, expenses, settlements, and activities containing "placeholder_+91XXXXXXXXXX"
     * and atomically replaces the placeholder token with the user's real UID, real name, and real UPI ID,
     * preserving all historical rupee balances seamlessly.
     */
    suspend fun migratePlaceholderToRealUser(
        realUid: String,
        realName: String,
        realUpiId: String,
        rawPhone: String
    ): Result<Int> {
        val normalizedPhone = normalizeIndianPhone(rawPhone) ?: return Result.success(0)
        val placeholderId = "placeholder_$normalizedPhone"
        var path = "groups"
        return try {
            val uid = requireUserId()
            check(uid == realUid) { "User mismatch during placeholder migration" }

            val matchingGroupsSnap = db.collection("groups")
                .whereArrayContains("memberIds", placeholderId)
                .get()
                .await()

            if (matchingGroupsSnap.isEmpty) {
                return Result.success(0)
            }

            val batch = db.batch()
            var migratedGroupCount = 0

            for (groupDoc in matchingGroupsSnap.documents) {
                path = groupDoc.reference.path
                val group = groupDoc.toObject(HisaabGroup::class.java) ?: continue
                val updatedMembers = group.parsedMembers().map { member ->
                    val memberNormPhone = normalizeIndianPhone(member.phone)
                    if (member.id == placeholderId || memberNormPhone == normalizedPhone) {
                        GroupMember(
                            id = realUid,
                            name = realName.ifBlank { member.name },
                            phone = normalizedPhone,
                            upiId = realUpiId,
                            avatarInitials = DebtSimplifier.initialsFor(realName.ifBlank { member.name }),
                            role = if (member.role == "Admin") "Admin" else "Member",
                            avatarColorKey = member.avatarColorKey,
                            isPlaceholder = false
                        )
                    } else {
                        member
                    }
                }.distinctBy { it.id }

                val updatedMemberIds = updatedMembers.map { it.id }
                batch.update(
                    groupDoc.reference,
                    mapOf(
                        "memberIds" to updatedMemberIds,
                        "membersJson" to encodeMembersJson(updatedMembers),
                        "updatedAt" to System.currentTimeMillis()
                    )
                )
                migratedGroupCount++
            }

            // Migrate expenses containing placeholderId
            path = "expenses"
            val matchingExpensesSnap = db.collection("expenses")
                .whereArrayContains("memberIds", placeholderId)
                .get()
                .await()

            for (expDoc in matchingExpensesSnap.documents) {
                val exp = expDoc.toObject(ExpenseItem::class.java) ?: continue
                val updatedMemberIds = exp.memberIds.map { if (it == placeholderId) realUid else it }.distinct()
                val updatedPaidById = if (exp.paidByMemberId == placeholderId) realUid else exp.paidByMemberId
                val updatedPaidByName = if (exp.paidByMemberId == placeholderId && realName.isNotBlank()) realName else exp.paidByName
                val oldSplits = exp.parsedSplits()
                val newSplits = mutableMapOf<String, Int>()
                for ((mId, share) in oldSplits) {
                    val targetId = if (mId == placeholderId) realUid else mId
                    newSplits[targetId] = (newSplits[targetId] ?: 0) + share
                }
                val oldPayers = exp.parsedPayers()
                val newPayers = mutableMapOf<String, Long>()
                for ((pId, paidAmt) in oldPayers) {
                    val targetId = if (pId == placeholderId) realUid else pId
                    newPayers[targetId] = (newPayers[targetId] ?: 0L) + paidAmt
                }
                batch.update(
                    expDoc.reference,
                    mapOf(
                        "memberIds" to updatedMemberIds,
                        "paidByMemberId" to updatedPaidById,
                        "paidByName" to updatedPaidByName,
                        "splitsJson" to encodeSplitsAndPayersJson(newSplits, newPayers)
                    )
                )
            }

            // Migrate settlements containing placeholderId
            path = "settlements"
            val matchingSettlementsSnap = db.collection("settlements")
                .whereArrayContains("memberIds", placeholderId)
                .get()
                .await()

            for (setDoc in matchingSettlementsSnap.documents) {
                val set = setDoc.toObject(SettlementRecord::class.java) ?: continue
                val updatedMemberIds = set.memberIds.map { if (it == placeholderId) realUid else it }.distinct()
                val updatedFromId = if (set.fromMemberId == placeholderId) realUid else set.fromMemberId
                val updatedFromName = if (set.fromMemberId == placeholderId && realName.isNotBlank()) realName else set.fromMemberName
                val updatedToId = if (set.toMemberId == placeholderId) realUid else set.toMemberId
                val updatedToName = if (set.toMemberId == placeholderId && realName.isNotBlank()) realName else set.toMemberName
                val updatedToUpi = if (set.toMemberId == placeholderId && realUpiId.isNotBlank()) realUpiId else set.toUpiId

                // Retroactive Verification When Placeholder Friend Signs Up:
                // Convert any UNVERIFIED_PLACEHOLDER (or CASH recorded while placeholder) into PENDING_VERIFICATION
                // so the newly registered friend gets "✓ Confirm Cash Received" / "✕ Dispute (Not Received)" cards!
                val isPlaceholderRecipientClaiming = set.toMemberId == placeholderId &&
                    (set.effectiveStatus == "UNVERIFIED_PLACEHOLDER" ||
                        (set.method.equals("CASH", ignoreCase = true) && set.effectiveStatus == "VERIFIED"))
                val cleanRef = set.cleanUtr.ifEmpty { "CASH/${set.settledAt}" }
                val updatedStatus = if (isPlaceholderRecipientClaiming) "PENDING_VERIFICATION" else set.effectiveStatus
                val updatedRefId = if (isPlaceholderRecipientClaiming) {
                    "PENDING:$cleanRef".take(80)
                } else {
                    set.referenceId
                }

                batch.update(
                    setDoc.reference,
                    mapOf(
                        "memberIds" to updatedMemberIds,
                        "fromMemberId" to updatedFromId,
                        "fromMemberName" to updatedFromName,
                        "toMemberId" to updatedToId,
                        "toMemberName" to updatedToName,
                        "toUpiId" to updatedToUpi,
                        "status" to updatedStatus,
                        "referenceId" to updatedRefId
                    )
                )
            }

            // Migrate activities containing placeholderId
            path = "activities"
            val matchingActivitiesSnap = db.collection("activities")
                .whereArrayContains("memberIds", placeholderId)
                .get()
                .await()

            for (actDoc in matchingActivitiesSnap.documents) {
                val act = actDoc.toObject(ActivityEvent::class.java) ?: continue
                val updatedMemberIds = act.memberIds.map { if (it == placeholderId) realUid else it }.distinct()
                batch.update(
                    actDoc.reference,
                    mapOf("memberIds" to updatedMemberIds)
                )
            }

            batch.commit().await()
            Result.success(migratedGroupCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Auto-Lookup & Automatic Placeholder Detection:
     * Queries Firestore `users` where `phone == normalizedPhone`.
     * - If found: adds the real registered user (`uid`, real name, real UPI ID, `isPlaceholder = false`).
     * - If NOT found: automatically creates a deterministic placeholder member (`memberId = "placeholder_" + normalizedPhone`, `isPlaceholder = true`, `upiId = ""`).
     * - Prevents adding duplicate normalized `+91` phone numbers in the same group.
     */
    suspend fun addMemberWithAutoDetect(
        group: HisaabGroup,
        friendName: String,
        rawPhone: String
    ): AddMemberResult {
        val cleanName = friendName.trim()
        if (cleanName.isBlank()) {
            return AddMemberResult.InvalidInput("Friend ka naam daalein")
        }
        val normalizedPhone = normalizeIndianPhone(rawPhone)
            ?: return AddMemberResult.InvalidInput("Valid 10-digit +91 mobile number daalein (6, 7, 8, ya 9 se shuru). Sahi WhatsApp number daalein taaki dost join karte hi auto-link ho sake")

        val existingMembers = group.parsedMembers()
        val placeholderId = "placeholder_$normalizedPhone"

        val isDuplicate = existingMembers.any { existing ->
            normalizeIndianPhone(existing.phone) == normalizedPhone ||
                existing.id == placeholderId
        }
        if (isDuplicate) {
            return AddMemberResult.DuplicateMember("Yeh member pehle se group mein hai")
        }

        var path = "users"
        return try {
            requireUserId()
            val userQuerySnap = db.collection("users")
                .whereEqualTo("phone", normalizedPhone)
                .limit(1)
                .get()
                .await()

            val matchedUser = userQuerySnap.documents.firstOrNull()?.toObject(UserProfile::class.java)

            if (matchedUser != null && existingMembers.any { it.id == matchedUser.id }) {
                return AddMemberResult.DuplicateMember("Yeh member pehle se group mein hai")
            }

            val newMember = if (matchedUser != null && matchedUser.id.isNotBlank()) {
                val resolvedName = matchedUser.name.ifBlank { cleanName }
                GroupMember(
                    id = matchedUser.id,
                    name = resolvedName,
                    phone = normalizedPhone,
                    upiId = matchedUser.upiId,
                    avatarInitials = DebtSimplifier.initialsFor(resolvedName),
                    role = "Member",
                    avatarColorKey = "secondary",
                    isPlaceholder = false
                )
            } else {
                GroupMember(
                    id = placeholderId,
                    name = cleanName,
                    phone = normalizedPhone,
                    upiId = "",
                    avatarInitials = DebtSimplifier.initialsFor(cleanName),
                    role = "Placeholder",
                    avatarColorKey = "warning",
                    isPlaceholder = true
                )
            }

            val updatedMembers = existingMembers + newMember
            val updatedMemberIds = updatedMembers.map { it.id }.distinct()
            val groupRef = db.collection("groups").document(group.id)
            path = groupRef.path

            val batch = db.batch()
            batch.update(
                groupRef,
                mapOf(
                    "memberIds" to updatedMemberIds,
                    "membersJson" to encodeMembersJson(updatedMembers),
                    "updatedAt" to System.currentTimeMillis()
                )
            )

            // Also update memberIds on existing group expenses/settlements so newly added real user can view group history
            val groupExpenses = db.collection("expenses")
                .whereEqualTo("groupId", group.id)
                .whereArrayContains("memberIds", requireUserId())
                .get()
                .await()
            for (expDoc in groupExpenses.documents) {
                batch.update(expDoc.reference, mapOf("memberIds" to updatedMemberIds))
            }

            val groupSettlements = db.collection("settlements")
                .whereEqualTo("groupId", group.id)
                .whereArrayContains("memberIds", requireUserId())
                .get()
                .await()
            for (setDoc in groupSettlements.documents) {
                batch.update(setDoc.reference, mapOf("memberIds" to updatedMemberIds))
            }

            batch.commit().await()

            if (newMember.isPlaceholder) {
                AddMemberResult.AddedPlaceholder(newMember)
            } else {
                AddMemberResult.AddedRealUser(newMember)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            AddMemberResult.Failure(e.localizedMessage ?: "Could not add member")
        }
    }

    suspend fun createOrUpdateGroup(group: HisaabGroup): Result<String> {
        var docPath = "groups"
        return try {
            val uid = requireUserId()
            val docId = group.id.ifBlank { "grp_${System.currentTimeMillis()}" }
            val docRef = db.collection("groups").document(docId)
            docPath = docRef.path
            val parsedMembers = group.parsedMembers()
            val memberIds = parsedMembers.map { it.id }.ifEmpty { listOf(uid) }.distinct()
            val now = System.currentTimeMillis()
            val code6 = group.sixCharInviteCode

            docRef.set(
                mapOf(
                    "id" to docId,
                    "ownerId" to group.ownerId.ifBlank { uid },
                    "name" to group.name.trim().take(80).ifEmpty { "New Group" },
                    "category" to group.category.take(40).ifEmpty { "Trip" },
                    "emoji" to group.emoji.take(16).ifEmpty { "flight_takeoff" },
                    "inviteCode" to code6,
                    "simplifyDebts" to group.simplifyDebts,
                    "defaultSplitType" to toFirestoreSplitType(group.defaultSplitType),
                    "memberIds" to memberIds,
                    "membersJson" to encodeMembersJson(parsedMembers),
                    "createdAt" to (if (group.createdAt > 0) group.createdAt else now),
                    "updatedAt" to now
                )
            ).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Looks up a group by its 6-character uppercase alphanumeric `inviteCode` (e.g. `KOT482`)
     * or `hisaab://join?code=KOT482` deep link, adds the signed-in user (or claims their
     * existing `+91` placeholder entry), and returns the joined group.
     */
    suspend fun joinGroupByInviteCode(
        rawCode: String,
        userProfile: UserProfile
    ): JoinGroupResult {
        val code = normalizeInviteCode(rawCode)
        if (code.length < 4) {
            return JoinGroupResult.InvalidCode("Please enter a valid 6-digit invite code (e.g. KOT482)")
        }
        var path = "groups"
        return try {
            val uid = requireUserId()
            var snap = db.collection("groups")
                .whereEqualTo("inviteCode", code)
                .limit(1)
                .get()
                .await()

            if (snap.isEmpty) {
                snap = db.collection("groups")
                    .whereEqualTo("inviteCode", "HISAAB-$code")
                    .limit(1)
                    .get()
                    .await()
            }

            val groupDoc = snap.documents.firstOrNull()
                ?: return JoinGroupResult.NotFound("No group found with invite code '$code'")

            path = groupDoc.reference.path
            val group = groupDoc.toObject(HisaabGroup::class.java)
                ?: return JoinGroupResult.NotFound("Could not load group for code '$code'")

            val existingMembers = group.parsedMembers()
            if (uid in group.memberIds && existingMembers.any { it.id == uid }) {
                return JoinGroupResult.AlreadyMember(group)
            }

            val normalizedUserPhone = normalizeIndianPhone(userProfile.phone)
            val placeholderId = normalizedUserPhone?.let { "placeholder_$it" }
            val displayName = userProfile.name.trim().ifBlank {
                auth.currentUser?.displayName?.ifBlank { null } ?: "Hisaab Member"
            }

            val hadPlaceholder = placeholderId != null &&
                (placeholderId in group.memberIds || existingMembers.any {
                    it.id == placeholderId || (normalizedUserPhone != null && normalizeIndianPhone(it.phone) == normalizedUserPhone)
                })

            val updatedMembers = if (hadPlaceholder) {
                existingMembers.map { m ->
                    val mNormPhone = normalizeIndianPhone(m.phone)
                    if (m.id == placeholderId || (normalizedUserPhone != null && mNormPhone == normalizedUserPhone)) {
                        GroupMember(
                            id = uid,
                            name = displayName.ifBlank { m.name },
                            phone = normalizedUserPhone ?: m.phone,
                            upiId = userProfile.upiId,
                            avatarInitials = DebtSimplifier.initialsFor(displayName.ifBlank { m.name }),
                            role = if (m.role == "Admin") "Admin" else "Member",
                            avatarColorKey = "secondary",
                            isPlaceholder = false
                        )
                    } else {
                        m
                    }
                }.distinctBy { it.id }
            } else {
                val newMember = GroupMember(
                    id = uid,
                    name = displayName,
                    phone = normalizedUserPhone ?: userProfile.phone,
                    upiId = userProfile.upiId,
                    avatarInitials = DebtSimplifier.initialsFor(displayName),
                    role = "Member",
                    avatarColorKey = "secondary",
                    isPlaceholder = false
                )
                (existingMembers.filterNot { it.id == uid } + newMember)
            }

            val updatedMemberIds = (group.memberIds.filterNot { it == placeholderId } + uid).distinct()
            val now = System.currentTimeMillis()
            val normalizedInviteCode = group.sixCharInviteCode
            val updatedGroup = group.copy(
                inviteCode = normalizedInviteCode,
                memberIds = updatedMemberIds,
                membersJson = encodeMembersJson(updatedMembers),
                updatedAt = now
            )

            groupDoc.reference.update(
                mapOf(
                    "inviteCode" to normalizedInviteCode,
                    "memberIds" to updatedMemberIds,
                    "membersJson" to updatedGroup.membersJson,
                    "updatedAt" to now
                )
            ).await()

            if (hadPlaceholder && normalizedUserPhone != null) {
                migratePlaceholderToRealUser(
                    realUid = uid,
                    realName = displayName,
                    realUpiId = userProfile.upiId,
                    rawPhone = normalizedUserPhone
                )
            }

            JoinGroupResult.Joined(updatedGroup)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            JoinGroupResult.Failure(e.localizedMessage ?: "Could not join group")
        }
    }

    suspend fun deleteGroup(groupId: String): Result<Unit> {
        var docPath = "groups/$groupId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("groups").document(groupId)
            docPath = docRef.path
            val snap = docRef.get().await()
            val group = snap.toObject(HisaabGroup::class.java)
            if (group != null && group.ownerId.isNotBlank() && group.ownerId != uid) {
                return Result.failure(IllegalAccessException("Only Group Admin can delete the group."))
            }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearGroupHistoryAdminOnly(groupId: String): Result<Unit> {
        var docPath = "groups/$groupId"
        return try {
            val uid = requireUserId()
            val groupRef = db.collection("groups").document(groupId)
            docPath = groupRef.path
            val groupSnap = groupRef.get().await()
            val group = groupSnap.toObject(HisaabGroup::class.java)
            if (group != null && group.ownerId.isNotBlank() && group.ownerId != uid) {
                return Result.failure(IllegalAccessException("Only Group Admin can clear group history."))
            }

            val batch = db.batch()
            val expSnap = db.collection("expenses")
                .whereEqualTo("groupId", groupId)
                .whereArrayContains("memberIds", uid)
                .get()
                .await()
            for (doc in expSnap.documents) {
                batch.delete(doc.reference)
            }

            val setSnap = db.collection("settlements")
                .whereEqualTo("groupId", groupId)
                .whereArrayContains("memberIds", uid)
                .get()
                .await()
            for (doc in setSnap.documents) {
                batch.delete(doc.reference)
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveExpense(expense: ExpenseItem, memberIds: List<String>): Result<String> {
        var docPath = "expenses"
        return try {
            val uid = requireUserId()
            val docId = expense.id.ifBlank { "exp_${System.currentTimeMillis()}" }
            val docRef = db.collection("expenses").document(docId)
            docPath = docRef.path
            val safeMemberIds = (memberIds + uid).distinct()
            val safeEditHistory = expense.editHistory.map { it.take(240) }.take(100)

            docRef.set(
                mapOf(
                    "id" to docId,
                    "ownerId" to expense.ownerId.ifBlank { uid },
                    "groupId" to expense.groupId,
                    "groupName" to expense.groupName.take(80).ifEmpty { "Group" },
                    "title" to expense.title.trim().take(120).ifEmpty { "Expense" },
                    "amount" to expense.amount.coerceIn(1L, 100000000L),
                    "category" to expense.category.take(40).ifEmpty { "Food" },
                    "paidByMemberId" to expense.paidByMemberId.ifBlank { uid },
                    "paidByName" to expense.paidByName.take(80).ifEmpty { "Member" },
                    "splitType" to toFirestoreSplitType(expense.splitType),
                    "memberIds" to safeMemberIds,
                    "splitsJson" to expense.splitsJson.ifBlank { "{}" },
                    "commentsJson" to expense.commentsJson.ifBlank { "[]" },
                    "notes" to expense.notes.take(1000),
                    "createdAt" to (if (expense.createdAt > 0) expense.createdAt else System.currentTimeMillis()),
                    "editHistory" to safeEditHistory
                )
            ).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> {
        var docPath = "expenses/$expenseId"
        return try {
            requireUserId()
            val docRef = db.collection("expenses").document(expenseId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordSettlement(settlement: SettlementRecord, memberIds: List<String>): Result<String> {
        var docPath = "settlements"
        return try {
            val uid = requireUserId()
            val docId = settlement.id.ifBlank { "set_${System.currentTimeMillis()}" }
            val docRef = db.collection("settlements").document(docId)
            docPath = docRef.path
            val safeMemberIds = (memberIds + uid).distinct()
            val safeMethod = if (settlement.method.equals("UPI", ignoreCase = true)) "UPI" else "CASH"
            val safeStatus = when {
                settlement.effectiveStatus == "PENDING_VERIFICATION" -> "PENDING_VERIFICATION"
                settlement.effectiveStatus == "DISPUTED" -> "DISPUTED"
                settlement.effectiveStatus == "UNVERIFIED_PLACEHOLDER" -> "UNVERIFIED_PLACEHOLDER"
                settlement.effectiveStatus == "DISMISSED" -> "DISMISSED"
                else -> "VERIFIED"
            }
            val cleanRef = settlement.cleanUtr.ifEmpty { "$safeMethod/${System.currentTimeMillis()}" }
            val encodedRef = when (safeStatus) {
                "PENDING_VERIFICATION" -> "PENDING:$cleanRef"
                "DISPUTED" -> "DISPUTED:$cleanRef"
                "UNVERIFIED_PLACEHOLDER" -> "UNVERIFIED_PLACEHOLDER:$cleanRef"
                "DISMISSED" -> "DISMISSED:$cleanRef"
                else -> "VERIFIED:$cleanRef"
            }.take(80)

            docRef.set(
                mapOf(
                    "id" to docId,
                    "ownerId" to settlement.ownerId.ifBlank { uid },
                    "groupId" to settlement.groupId,
                    "groupName" to settlement.groupName.take(80).ifEmpty { "Group" },
                    "fromMemberId" to settlement.fromMemberId,
                    "fromMemberName" to settlement.fromMemberName.take(80).ifEmpty { "Member" },
                    "toMemberId" to settlement.toMemberId,
                    "toMemberName" to settlement.toMemberName.take(80).ifEmpty { "Member" },
                    "toUpiId" to settlement.toUpiId.take(80),
                    "amount" to settlement.amount.coerceIn(1L, 100000000L),
                    "method" to safeMethod,
                    "referenceId" to encodedRef,
                    "status" to safeStatus,
                    "expenseId" to settlement.expenseId.take(128),
                    "memberIds" to safeMemberIds,
                    "settledAt" to (if (settlement.settledAt > 0) settlement.settledAt else System.currentTimeMillis())
                )
            ).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSettlementStatus(
        settlement: SettlementRecord,
        newStatus: String
    ): Result<SettlementRecord> {
        var docPath = "settlements/${settlement.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("settlements").document(settlement.id)
            docPath = docRef.path
            val safeMethod = if (settlement.method.equals("UPI", ignoreCase = true)) "UPI" else "CASH"
            val safeStatus = when {
                newStatus.equals("PENDING_VERIFICATION", ignoreCase = true) -> "PENDING_VERIFICATION"
                newStatus.equals("DISPUTED", ignoreCase = true) -> "DISPUTED"
                newStatus.equals("UNVERIFIED_PLACEHOLDER", ignoreCase = true) -> "UNVERIFIED_PLACEHOLDER"
                newStatus.equals("DISMISSED", ignoreCase = true) -> "DISMISSED"
                else -> "VERIFIED"
            }
            val cleanRef = settlement.cleanUtr.ifEmpty { "$safeMethod/${settlement.settledAt}" }
            val encodedRef = when (safeStatus) {
                "PENDING_VERIFICATION" -> "PENDING:$cleanRef"
                "DISPUTED" -> "DISPUTED:$cleanRef"
                "UNVERIFIED_PLACEHOLDER" -> "UNVERIFIED_PLACEHOLDER:$cleanRef"
                "DISMISSED" -> "DISMISSED:$cleanRef"
                else -> "VERIFIED:$cleanRef"
            }.take(80)
            val safeMemberIds = (settlement.memberIds + uid).distinct()

            docRef.set(
                mapOf(
                    "id" to settlement.id,
                    "ownerId" to settlement.ownerId.ifBlank { uid },
                    "groupId" to settlement.groupId,
                    "groupName" to settlement.groupName.take(80).ifEmpty { "Group" },
                    "fromMemberId" to settlement.fromMemberId,
                    "fromMemberName" to settlement.fromMemberName.take(80).ifEmpty { "Member" },
                    "toMemberId" to settlement.toMemberId,
                    "toMemberName" to settlement.toMemberName.take(80).ifEmpty { "Member" },
                    "toUpiId" to settlement.toUpiId.take(80),
                    "amount" to settlement.amount.coerceIn(1L, 100000000L),
                    "method" to safeMethod,
                    "referenceId" to encodedRef,
                    "status" to safeStatus,
                    "expenseId" to settlement.expenseId.take(128),
                    "memberIds" to safeMemberIds,
                    "settledAt" to (if (settlement.settledAt > 0) settlement.settledAt else System.currentTimeMillis())
                )
            ).await()

            Result.success(
                settlement.copy(
                    referenceId = encodedRef,
                    status = safeStatus
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logActivity(activity: ActivityEvent, memberIds: List<String>): Result<Unit> {
        var docPath = "activities"
        return try {
            val uid = requireUserId()
            val docId = activity.id.ifBlank { "act_${System.currentTimeMillis()}" }
            val docRef = db.collection("activities").document(docId)
            docPath = docRef.path
            val safeMemberIds = (memberIds + uid).distinct()
            val safeType = when {
                activity.type.contains("SETTLE", ignoreCase = true) -> "SETTLEMENT"
                activity.type.contains("COMMENT", ignoreCase = true) -> "COMMENT"
                activity.type.contains("GROUP", ignoreCase = true) -> "GROUP"
                else -> "EXPENSE"
            }

            docRef.set(
                mapOf(
                    "id" to docId,
                    "ownerId" to uid,
                    "type" to safeType,
                    "title" to activity.title.take(160).ifEmpty { "Hisaab update" },
                    "subtitle" to activity.subtitle.take(240),
                    "amount" to activity.amount.coerceIn(0L, 100000000L),
                    "isPositive" to activity.isPositive,
                    "groupId" to activity.groupId.take(128),
                    "expenseId" to activity.expenseId.take(128),
                    "memberIds" to safeMemberIds,
                    "createdAt" to (if (activity.createdAt > 0) activity.createdAt else System.currentTimeMillis())
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addNotification(notif: AppNotification): Result<Unit> {
        var docPath = "notifications"
        return try {
            val uid = requireUserId()
            val docId = notif.id.ifBlank { "notif_${System.currentTimeMillis()}" }
            val docRef = db.collection("notifications").document(docId)
            docPath = docRef.path
            val safeType = if (notif.type in listOf("REMINDER", "EXPENSE", "SETTLEMENT", "INVITE", "GROUP")) notif.type else "REMINDER"
            val resolvedOwner = notif.ownerId.ifBlank { notif.targetUserId.ifBlank { uid } }

            docRef.set(
                mapOf(
                    "id" to docId,
                    "ownerId" to resolvedOwner,
                    "targetUserId" to resolvedOwner,
                    "senderId" to uid,
                    "type" to safeType,
                    "title" to notif.title.take(140).ifEmpty { "Hisaab Notification" },
                    "body" to notif.body.take(300).ifEmpty { "Group hisaab update" },
                    "groupId" to notif.groupId.take(128),
                    "amount" to notif.amount.coerceIn(0L, 100000000L),
                    "isRead" to notif.isRead,
                    "createdAt" to (if (notif.createdAt > 0) notif.createdAt else System.currentTimeMillis())
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Broadcasts an individual notification document in Firestore `notifications` for each registered
     * group member (`ownerId = memberId`, `targetUserId = memberId`), so each member receives the update
     * and can independently dismiss/delete their own notification without affecting other members.
     */
    suspend fun broadcastGroupNotification(
        memberIds: List<String>,
        type: String,
        title: String,
        body: String,
        groupId: String,
        amount: Long = 0L
    ): Result<Unit> {
        var docPath = "notifications"
        return try {
            val uid = requireUserId()
            val now = System.currentTimeMillis()
            val safeType = if (type in listOf("REMINDER", "EXPENSE", "SETTLEMENT", "INVITE", "GROUP")) type else "EXPENSE"
            val recipients = (memberIds + uid)
                .distinct()
                .filter { it.isNotBlank() && !it.startsWith("placeholder_") }

            val batch = db.batch()
            for ((idx, targetId) in recipients.withIndex()) {
                val docId = "notif_${now}_${idx}_${targetId.takeLast(6)}"
                val ref = db.collection("notifications").document(docId)
                docPath = ref.path
                batch.set(
                    ref,
                    mapOf(
                        "id" to docId,
                        "ownerId" to targetId,
                        "targetUserId" to targetId,
                        "senderId" to uid,
                        "type" to safeType,
                        "title" to title.take(140).ifEmpty { "Hisaab Update" },
                        "body" to body.take(300).ifEmpty { "Group ledger updated" },
                        "groupId" to groupId.take(128),
                        "amount" to amount.coerceIn(0L, 100000000L),
                        "isRead" to false,
                        "createdAt" to now
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Deletes a notification document owned by the current user (`ownerId == uid` / `targetUserId == uid`).
     */
    suspend fun deleteNotification(notificationId: String): Result<Unit> {
        var docPath = "notifications/$notificationId"
        return try {
            requireUserId()
            val docRef = db.collection("notifications").document(notificationId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(notifications: List<AppNotification>): Result<Unit> {
        var docPath = "notifications"
        return try {
            val uid = requireUserId()
            for (n in notifications.filter { !it.isRead && (it.ownerId == uid || it.targetUserId == uid) }) {
                val ref = db.collection("notifications").document(n.id)
                docPath = ref.path
                ref.update(
                    mapOf(
                        "id" to n.id,
                        "ownerId" to n.ownerId.ifBlank { uid },
                        "targetUserId" to n.targetUserId.ifBlank { n.ownerId.ifBlank { uid } },
                        "senderId" to n.senderId,
                        "type" to n.type,
                        "title" to n.title,
                        "body" to n.body,
                        "groupId" to n.groupId,
                        "amount" to n.amount,
                        "isRead" to true,
                        "createdAt" to n.createdAt
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Permanently wipes all Firestore user data owned by this user and deletes their Firebase Auth account.
     * Handles FirebaseAuthRecentLoginRequiredException by signing out and returning the appropriate toast message.
     */
    suspend fun deleteAccountCompletely(): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val currentUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
            val uid = currentUser?.uid ?: auth.currentUser?.uid
            if (uid != null) {
                // 1. Delete user's Firestore /users/{uid} document first, along with owned groups & notifications
                runCatching {
                    val userRef = db.collection("users").document(uid)
                    path = userRef.path
                    userRef.delete().await()
                }

                runCatching {
                    val groupDocs = db.collection("groups").whereArrayContains("memberIds", uid).get().await()
                    for (doc in groupDocs.documents) {
                        path = doc.reference.path
                        val group = doc.toObject(HisaabGroup::class.java)
                        if (group != null && (group.memberIds.size <= 1 || group.ownerId == uid)) {
                            doc.reference.delete().await()
                        }
                    }
                }

                runCatching {
                    val notifDocs = db.collection("notifications").whereEqualTo("ownerId", uid).get().await()
                    for (doc in notifDocs.documents) {
                        path = doc.reference.path
                        doc.reference.delete().await()
                    }
                }
            }

            // 2. Call FirebaseAuth.getInstance().currentUser?.delete()
            var toastMsg = "Your Hisaab account and data have been permanently deleted."
            try {
                com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.delete()?.await()
                com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
            } catch (e: com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException) {
                com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
                toastMsg = "Profile deleted. Please sign in again if you want to remove Google auth link."
            } catch (_: Exception) {
                com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
                toastMsg = "Profile deleted. Please sign in again if you want to remove Google auth link."
            }

            Result.success(toastMsg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { com.google.firebase.auth.FirebaseAuth.getInstance().signOut() }
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.success("Profile deleted. Please sign in again if you want to remove Google auth link.")
        }
    }
}
