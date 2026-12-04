package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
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

class HisaabRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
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
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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
        val path = "users/$uid/groups"
        emitAll(
            db.collection("users").document(uid).collection("groups")
                .snapshots()
                .map { snap ->
                    snap.toObjects(HisaabGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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
        val path = "users/$uid/expenses"
        emitAll(
            db.collection("users").document(uid).collection("expenses")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExpenseItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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
        val path = "users/$uid/settlements"
        emitAll(
            db.collection("users").document(uid).collection("settlements")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SettlementRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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
        val path = "users/$uid/activities"
        emitAll(
            db.collection("users").document(uid).collection("activities")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ActivityEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun seedInitialDataIfEmpty(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val snap = userRef.get().await()
            if (!snap.exists()) {
                resetToSampleDataInternal(uid)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun resetToSampleData(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            clearAllUserDataInternal(uid)
            resetToSampleDataInternal(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllGroupsAndData(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            clearAllUserDataInternal(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun clearAllUserDataInternal(uid: String) {
        val userRef = db.collection("users").document(uid)
        for (sub in listOf("groups", "expenses", "settlements", "activities", "notifications")) {
            val docs = userRef.collection(sub).get().await()
            for (d in docs.documents) {
                d.reference.delete().await()
            }
        }
    }

    private suspend fun resetToSampleDataInternal(uid: String) {
        val userRef = db.collection("users").document(uid)
        val profile = SampleDataSeeder.defaultProfile(uid)
        userRef.set(
            mapOf(
                "userId" to uid,
                "name" to profile.name,
                "phone" to profile.phone,
                "upiId" to profile.upiId,
                "language" to profile.language,
                "themeMode" to profile.themeMode,
                "notifyNewExpense" to profile.notifyNewExpense,
                "notifyReminders" to profile.notifyReminders,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        for (g in SampleDataSeeder.defaultGroups(uid)) {
            userRef.collection("groups").document(g.id).set(
                mapOf(
                    "userId" to uid,
                    "name" to g.name,
                    "type" to g.type,
                    "iconName" to g.iconName,
                    "currency" to g.currency,
                    "simplifyDebts" to g.simplifyDebts,
                    "archived" to g.archived,
                    "lastActivityLabel" to g.lastActivityLabel,
                    "membersJson" to g.membersJson,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        for (exp in SampleDataSeeder.defaultExpenses(uid)) {
            userRef.collection("expenses").document(exp.id).set(
                mapOf(
                    "userId" to uid,
                    "groupId" to exp.groupId,
                    "title" to exp.title,
                    "amount" to exp.amount,
                    "category" to exp.category,
                    "paidByMemberId" to exp.paidByMemberId,
                    "splitType" to exp.splitType,
                    "splitsJson" to exp.splitsJson,
                    "splitRawJson" to exp.splitRawJson,
                    "commentsJson" to exp.commentsJson,
                    "dateGroupLabel" to exp.dateGroupLabel,
                    "timeLabel" to exp.timeLabel,
                    "addedByName" to exp.addedByName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        for (set in SampleDataSeeder.defaultSettlements(uid)) {
            userRef.collection("settlements").document(set.id).set(
                mapOf(
                    "userId" to uid,
                    "groupId" to set.groupId,
                    "groupName" to set.groupName,
                    "fromMemberId" to set.fromMemberId,
                    "fromMemberName" to set.fromMemberName,
                    "toMemberId" to set.toMemberId,
                    "toMemberName" to set.toMemberName,
                    "amount" to set.amount,
                    "method" to set.method,
                    "note" to set.note,
                    "upiTxnId" to set.upiTxnId,
                    "dateTimeLabel" to set.dateTimeLabel,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        for (act in SampleDataSeeder.defaultActivities(uid)) {
            userRef.collection("activities").document(act.id).set(
                mapOf(
                    "userId" to uid,
                    "groupId" to act.groupId,
                    "groupName" to act.groupName,
                    "eventType" to act.eventType,
                    "actorName" to act.actorName,
                    "title" to act.title,
                    "amount" to act.amount,
                    "targetId" to act.targetId,
                    "timeLabel" to act.timeLabel,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        for (notif in SampleDataSeeder.defaultNotifications(uid)) {
            userRef.collection("notifications").document(notif.id).set(
                mapOf(
                    "userId" to uid,
                    "notifType" to notif.notifType,
                    "actorName" to notif.actorName,
                    "message" to notif.message,
                    "amount" to notif.amount,
                    "groupId" to notif.groupId,
                    "groupName" to notif.groupName,
                    "targetId" to notif.targetId,
                    "timeLabel" to notif.timeLabel,
                    "unread" to notif.unread,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun updateProfile(
        name: String,
        phone: String,
        upiId: String,
        themeMode: String,
        notifyNewExpense: Boolean,
        notifyReminders: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeName = name.trim().take(80).ifEmpty { "Aarav Mehta" }
            val safePhone = phone.trim().take(30).ifEmpty { "+91 98765 43210" }
            val safeUpi = upiId.trim().take(80).ifEmpty { "aarav@okicici" }
            val safeTheme = if (themeMode in listOf("LIGHT", "DARK", "SYSTEM")) themeMode else "LIGHT"
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to safeName,
                    "phone" to safePhone,
                    "upiId" to safeUpi,
                    "themeMode" to safeTheme,
                    "notifyNewExpense" to notifyNewExpense,
                    "notifyReminders" to notifyReminders,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createGroup(group: HisaabGroup): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/groups"
        return try {
            val uid = requireUserId()
            val docId = group.id.ifBlank { "grp_${System.currentTimeMillis()}" }
            val docRef = db.collection("users").document(uid).collection("groups").document(docId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to group.name.trim().take(40).ifEmpty { "New Group" },
                    "type" to group.type,
                    "iconName" to group.iconName,
                    "currency" to "INR",
                    "simplifyDebts" to group.simplifyDebts,
                    "archived" to group.archived,
                    "lastActivityLabel" to "Just now",
                    "membersJson" to group.membersJson,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun updateGroup(
        groupId: String,
        name: String,
        type: String,
        iconName: String,
        simplifyDebts: Boolean,
        archived: Boolean,
        membersJson: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/groups/$groupId"
        return try {
            val uid = requireUserId()
            require(groupId.isNotBlank()) { "Group ID required" }
            val docRef = db.collection("users").document(uid).collection("groups").document(groupId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to name.trim().take(40).ifEmpty { "Group" },
                    "type" to type,
                    "iconName" to iconName,
                    "simplifyDebts" to simplifyDebts,
                    "archived" to archived,
                    "lastActivityLabel" to "Just now",
                    "membersJson" to membersJson,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteGroup(groupId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/groups/$groupId"
        return try {
            val uid = requireUserId()
            require(groupId.isNotBlank()) { "Group ID required" }
            val docRef = db.collection("users").document(uid).collection("groups").document(groupId)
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

    suspend fun saveExpense(expense: ExpenseItem, isEdit: Boolean): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses"
        return try {
            val uid = requireUserId()
            val docId = expense.id.ifBlank { "exp_${System.currentTimeMillis()}" }
            val docRef = db.collection("users").document(uid).collection("expenses").document(docId)
            docPath = docRef.path
            if (isEdit) {
                docRef.update(
                    mapOf(
                        "title" to expense.title.trim().take(120).ifEmpty { "Expense" },
                        "amount" to expense.amount.coerceIn(1L, 10000000L),
                        "category" to expense.category,
                        "paidByMemberId" to expense.paidByMemberId,
                        "splitType" to expense.splitType,
                        "splitsJson" to expense.splitsJson,
                        "splitRawJson" to expense.splitRawJson,
                        "commentsJson" to expense.commentsJson,
                        "dateGroupLabel" to expense.dateGroupLabel,
                        "timeLabel" to expense.timeLabel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "groupId" to expense.groupId,
                        "title" to expense.title.trim().take(120).ifEmpty { "Expense" },
                        "amount" to expense.amount.coerceIn(1L, 10000000L),
                        "category" to expense.category,
                        "paidByMemberId" to expense.paidByMemberId,
                        "splitType" to expense.splitType,
                        "splitsJson" to expense.splitsJson,
                        "splitRawJson" to expense.splitRawJson,
                        "commentsJson" to expense.commentsJson,
                        "dateGroupLabel" to expense.dateGroupLabel,
                        "timeLabel" to expense.timeLabel,
                        "addedByName" to expense.addedByName,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses/$expenseId"
        return try {
            val uid = requireUserId()
            require(expenseId.isNotBlank()) { "Expense ID required" }
            val docRef = db.collection("users").document(uid).collection("expenses").document(expenseId)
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

    suspend fun recordSettlement(settlement: SettlementRecord): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settlements"
        return try {
            val uid = requireUserId()
            val docId = settlement.id.ifBlank { "set_${System.currentTimeMillis()}" }
            val docRef = db.collection("users").document(uid).collection("settlements").document(docId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "groupId" to settlement.groupId,
                    "groupName" to settlement.groupName.take(80),
                    "fromMemberId" to settlement.fromMemberId,
                    "fromMemberName" to settlement.fromMemberName.take(80),
                    "toMemberId" to settlement.toMemberId,
                    "toMemberName" to settlement.toMemberName.take(80),
                    "amount" to settlement.amount.coerceIn(1L, 10000000L),
                    "method" to settlement.method,
                    "note" to settlement.note.take(200),
                    "upiTxnId" to settlement.upiTxnId.take(60),
                    "dateTimeLabel" to settlement.dateTimeLabel.take(60),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun logActivity(activity: ActivityEvent): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/activities"
        return try {
            val uid = requireUserId()
            val docId = activity.id.ifBlank { "act_${System.currentTimeMillis()}" }
            val docRef = db.collection("users").document(uid).collection("activities").document(docId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "groupId" to activity.groupId,
                    "groupName" to activity.groupName.take(80),
                    "eventType" to activity.eventType,
                    "actorName" to activity.actorName.take(80),
                    "title" to activity.title.take(200),
                    "amount" to activity.amount.coerceIn(0L, 10000000L),
                    "targetId" to activity.targetId.take(128),
                    "timeLabel" to activity.timeLabel.take(60),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notifications"
        return try {
            val uid = requireUserId()
            val docId = notif.id.ifBlank { "notif_${System.currentTimeMillis()}" }
            val docRef = db.collection("users").document(uid).collection("notifications").document(docId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "notifType" to notif.notifType,
                    "actorName" to notif.actorName.take(80),
                    "message" to notif.message.take(300),
                    "amount" to notif.amount.coerceIn(0L, 10000000L),
                    "groupId" to notif.groupId.take(128),
                    "groupName" to notif.groupName.take(80),
                    "targetId" to notif.targetId.take(128),
                    "timeLabel" to notif.timeLabel.take(60),
                    "unread" to notif.unread,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun markAllNotificationsRead(notifications: List<AppNotification>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notifications"
        return try {
            val uid = requireUserId()
            for (n in notifications.filter { it.unread || it.isUnread }) {
                val ref = db.collection("users").document(uid).collection("notifications").document(n.id)
                docPath = ref.path
                ref.update(
                    mapOf(
                        "unread" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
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

    // Convenience overloads used by HisaabViewModel
    suspend fun seedDemoDataIfNeeded(uid: String, displayName: String?, email: String?) {
        seedInitialDataIfEmpty()
    }

    suspend fun saveProfile(uid: String, profile: UserProfile) {
        updateProfile(
            name = profile.name,
            phone = profile.phone,
            upiId = profile.upiId,
            themeMode = profile.themeMode.uppercase(),
            notifyNewExpense = profile.pushNotifications,
            notifyReminders = profile.whatsappReminders
        )
    }

    suspend fun saveGroup(uid: String, group: HisaabGroup) {
        val encoded = if (group.members.isNotEmpty()) encodeMembersJson(group.members) else group.membersJson
        createGroup(group.copy(userId = uid, membersJson = encoded))
    }

    suspend fun deleteGroup(uid: String, groupId: String) {
        deleteGroup(groupId)
    }

    suspend fun saveExpense(uid: String, expense: ExpenseItem) {
        val splitsMap = if (expense.splits.isNotEmpty()) {
            expense.splits.associate { it.memberId to it.amount.toInt() }
        } else {
            expense.parsedSplits()
        }
        val encodedSplits = encodeIntMapJson(splitsMap)
        val encodedComments = encodeCommentsJson(expense.parsedComments())
        saveExpense(
            expense = expense.copy(
                userId = uid,
                paidByMemberId = expense.paidById.ifBlank { expense.paidByMemberId },
                addedByName = expense.paidByName.ifBlank { expense.addedByName },
                dateGroupLabel = expense.dateLabel.ifBlank { expense.dateGroupLabel },
                splitsJson = encodedSplits,
                splitRawJson = encodedSplits,
                commentsJson = encodedComments
            ),
            isEdit = false
        )
    }

    suspend fun deleteExpense(uid: String, expenseId: String) {
        deleteExpense(expenseId)
    }

    suspend fun saveSettlement(uid: String, settlement: SettlementRecord) {
        recordSettlement(
            settlement.copy(
                userId = uid,
                upiTxnId = settlement.upiTxId.ifBlank { settlement.upiTxnId },
                dateTimeLabel = settlement.timestampLabel.ifBlank { settlement.dateTimeLabel }
            )
        )
    }

    suspend fun saveActivity(uid: String, activity: ActivityEvent) {
        logActivity(
            activity.copy(
                userId = uid,
                eventType = activity.type.ifBlank { activity.eventType },
                targetId = activity.referenceId.ifBlank { activity.targetId },
                timeLabel = activity.timestampLabel.ifBlank { activity.timeLabel }
            )
        )
    }

    suspend fun saveNotification(uid: String, notification: AppNotification) {
        addNotification(
            notification.copy(
                userId = uid,
                notifType = notification.type.ifBlank { notification.notifType },
                message = notification.body.ifBlank { notification.message },
                timeLabel = notification.timestampLabel.ifBlank { notification.timeLabel },
                unread = notification.isUnread
            )
        )
    }

    suspend fun markAllNotificationsRead(uid: String, notifications: List<AppNotification>) {
        markAllNotificationsRead(notifications)
    }

    suspend fun resetToDemoData(uid: String) {
        resetToSampleData()
    }

    suspend fun clearAllData(uid: String) {
        clearAllGroupsAndData()
    }
}

