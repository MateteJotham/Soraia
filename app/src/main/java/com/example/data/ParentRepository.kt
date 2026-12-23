package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ParentRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Parent must be signed in with Google before accessing Soraia cloud sync.")

    fun observeChildren(): Flow<List<ChildProfile>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/children"
        emitAll(
            db.collection("users").document(uid).collection("children")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChildProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeLimits(): Flow<List<LimitRule>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/limits"
        emitAll(
            db.collection("users").document(uid).collection("limits")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        LimitRule::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.title.lowercase() }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeChecklists(): Flow<Map<String, Boolean>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/checklists"
        emitAll(
            db.collection("users").document(uid).collection("checklists")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChecklistProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).associate { it.stepKey to it.completed }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAlerts(): Flow<List<LimitAlert>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/alerts"
        emitAll(
            db.collection("users").document(uid).collection("alerts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        LimitAlert::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observePreferences(): Flow<UserPreferences> = flow {
        val uid = requireUserId()
        val path = "users/$uid/preferences/app"
        emitAll(
            db.collection("users").document(uid).collection("preferences").document("app")
                .snapshots()
                .map { snap ->
                    snap.toObject(
                        UserPreferences::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: UserPreferences(userId = uid)
                }
                .catch { error -> logAndRethrow(error, OperationType.GET, path, uid) }
        )
    }

    fun observeDisplayMode(): Flow<DisplayMode> =
        observePreferences().map { it.parsedDisplayMode }

    fun observeReviewedApps(): Flow<List<ReviewedApp>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/reviewedApps"
        emitAll(
            db.collection("users").document(uid).collection("reviewedApps")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ReviewedApp::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.appName.lowercase() }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    private fun logAndRethrow(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    suspend fun savePreferences(prefs: UserPreferences): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/preferences/app"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("preferences").document("app")
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "displayMode" to prefs.parsedDisplayMode.name,
                "guardianAvatarPreset" to prefs.parsedGuardianPreset.name,
                "guardianAvatarPhotoBase64" to prefs.guardianAvatarPhotoBase64.take(45000),
                "dailyTipDismissedDate" to prefs.dailyTipDismissedDate.take(10),
                "helpfulTipIds" to prefs.helpfulTipIds.distinct().take(100),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setDisplayMode(mode: DisplayMode, current: UserPreferences = UserPreferences()): Result<Unit> =
        savePreferences(current.copy(displayMode = mode.name))

    suspend fun addChild(
        name: String,
        ageGroup: AgeGroup,
        deviceType: DeviceType,
        totalDailyLimitMinutes: Int,
        avatarPreset: AvatarPreset = AvatarPreset.SPROUT,
        avatarPhotoBase64: String = ""
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/children"
        return try {
            val uid = requireUserId()
            val trimmed = name.trim().take(40)
            require(trimmed.isNotEmpty()) { "Child name is required." }
            val safeLimit = totalDailyLimitMinutes.coerceIn(15, 720)
            val safePhoto = avatarPhotoBase64.take(45000)
            val docRef = db.collection("users").document(uid).collection("children").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to trimmed,
                "ageGroup" to ageGroup.name,
                "deviceType" to deviceType.name,
                "totalDailyLimitMinutes" to safeLimit.toLong(),
                "avatarPreset" to avatarPreset.name,
                "avatarPhotoBase64" to safePhoto,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateChild(
        childId: String,
        name: String,
        ageGroup: AgeGroup,
        deviceType: DeviceType,
        totalDailyLimitMinutes: Int,
        avatarPreset: AvatarPreset,
        avatarPhotoBase64: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/children/$childId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("children").document(childId)
            docPath = docRef.path
            val payload = mapOf(
                "name" to name.trim().take(40),
                "ageGroup" to ageGroup.name,
                "deviceType" to deviceType.name,
                "totalDailyLimitMinutes" to totalDailyLimitMinutes.coerceIn(15, 720).toLong(),
                "avatarPreset" to avatarPreset.name,
                "avatarPhotoBase64" to avatarPhotoBase64.take(45000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteChild(childId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/children/$childId"
        return try {
            val uid = requireUserId()
            require(childId.isNotBlank()) { "Child ID cannot be blank." }
            val docRef = db.collection("users").document(uid).collection("children").document(childId)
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

    suspend fun addLimitRule(
        childId: String,
        childName: String,
        title: String,
        category: ActivityCategory,
        dailyLimitMinutes: Int,
        warningPercent: Int,
        weekendBonusMinutes: Int,
        notificationsEnabled: Boolean,
        initialUsedMinutes: Int = 0
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/limits"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(50)
            require(cleanTitle.isNotEmpty()) { "Rule title is required." }
            val cleanChildName = childName.trim().ifEmpty { "All Kids" }.take(40)
            val cleanChildId = childId.trim().ifEmpty { "all" }.take(128)
            val docRef = db.collection("users").document(uid).collection("limits").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "childId" to cleanChildId,
                "childName" to cleanChildName,
                "title" to cleanTitle,
                "category" to category.name,
                "dailyLimitMinutes" to dailyLimitMinutes.coerceIn(5, 720).toLong(),
                "usedMinutes" to initialUsedMinutes.coerceIn(0, 1440).toLong(),
                "warningPercent" to warningPercent.coerceIn(50, 95).toLong(),
                "weekendBonusMinutes" to weekendBonusMinutes.coerceIn(0, 240).toLong(),
                "notificationsEnabled" to notificationsEnabled,
                "lastResetDate" to todayIsoDate(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLimitRule(
        limitId: String,
        childId: String,
        childName: String,
        title: String,
        category: ActivityCategory,
        dailyLimitMinutes: Int,
        warningPercent: Int,
        weekendBonusMinutes: Int,
        notificationsEnabled: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/limits/$limitId"
        return try {
            val uid = requireUserId()
            require(limitId.isNotBlank()) { "Limit ID cannot be blank." }
            val docRef = db.collection("users").document(uid).collection("limits").document(limitId)
            docPath = docRef.path
            val payload = mapOf(
                "childId" to childId.trim().ifEmpty { "all" }.take(128),
                "childName" to childName.trim().ifEmpty { "All Kids" }.take(40),
                "title" to title.trim().take(50),
                "category" to category.name,
                "dailyLimitMinutes" to dailyLimitMinutes.coerceIn(5, 720).toLong(),
                "warningPercent" to warningPercent.coerceIn(50, 95).toLong(),
                "weekendBonusMinutes" to weekendBonusMinutes.coerceIn(0, 240).toLong(),
                "notificationsEnabled" to notificationsEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLimitCap(limitId: String, dailyLimitMinutes: Int): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/limits/$limitId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("limits").document(limitId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "dailyLimitMinutes" to dailyLimitMinutes.coerceIn(5, 720).toLong(),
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

    suspend fun updateLimitUsage(
        limitId: String,
        usedMinutes: Int,
        lastResetDate: String,
        warningNotifiedDate: String? = null,
        exceededNotifiedDate: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/limits/$limitId"
        return try {
            val uid = requireUserId()
            require(limitId.isNotBlank()) { "Limit ID cannot be blank." }
            val docRef = db.collection("users").document(uid).collection("limits").document(limitId)
            docPath = docRef.path
            val rawMap = mutableMapOf<String, Any?>(
                "usedMinutes" to usedMinutes.coerceIn(0, 1440).toLong(),
                "lastResetDate" to lastResetDate,
                "warningNotifiedDate" to warningNotifiedDate,
                "exceededNotifiedDate" to exceededNotifiedDate,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanMap = rawMap.filterValues { it != null }
            docRef.update(cleanMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLimitRule(limitId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/limits/$limitId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("limits").document(limitId)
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

    suspend fun setChecklistStep(
        guideId: String,
        rawStepKey: String,
        childId: String,
        completed: Boolean
    ): Result<Unit> {
        val docKey = checklistDocKey(childId, rawStepKey)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/checklists/$docKey"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("checklists").document(docKey)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "guideId" to guideId.take(64),
                "stepKey" to docKey,
                "childId" to childId.ifBlank { "all" }.take(128),
                "completed" to completed,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logAlert(
        limitId: String,
        childName: String,
        ruleTitle: String,
        severity: AlertSeverity,
        usedMinutes: Int,
        limitMinutes: Int,
        message: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/alerts"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("alerts").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "limitId" to limitId.ifBlank { "test" }.take(128),
                "childName" to childName.ifBlank { "All Kids" }.take(40),
                "ruleTitle" to ruleTitle.ifBlank { "Screen Time" }.take(50),
                "severity" to severity.name,
                "usedMinutes" to usedMinutes.coerceIn(0, 1440).toLong(),
                "limitMinutes" to limitMinutes.coerceIn(1, 720).toLong(),
                "message" to message.trim().take(200),
                "acknowledged" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun acknowledgeAlert(alertId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/alerts/$alertId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("alerts").document(alertId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "acknowledged" to true,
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

    suspend fun deleteAlert(alertId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/alerts/$alertId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("alerts").document(alertId)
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

    suspend fun addReviewedApp(
        childId: String,
        childName: String,
        appName: String,
        category: ActivityCategory,
        auditStatus: AppAuditStatus,
        notes: String
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reviewedApps"
        return try {
            val uid = requireUserId()
            val cleanName = appName.trim().take(60)
            require(cleanName.isNotEmpty()) { "App name is required." }
            val docRef = db.collection("users").document(uid).collection("reviewedApps").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "childId" to childId.trim().ifEmpty { "all" }.take(128),
                "childName" to childName.trim().ifEmpty { "All Kids" }.take(40),
                "appName" to cleanName,
                "category" to category.name,
                "auditStatus" to auditStatus.name,
                "notes" to notes.trim().take(240),
                "lastCheckedDate" to todayIsoDate(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateReviewedApp(
        appId: String,
        childId: String,
        childName: String,
        appName: String,
        category: ActivityCategory,
        auditStatus: AppAuditStatus,
        notes: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reviewedApps/$appId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("reviewedApps").document(appId)
            docPath = docRef.path
            val payload = mapOf(
                "childId" to childId.trim().ifEmpty { "all" }.take(128),
                "childName" to childName.trim().ifEmpty { "All Kids" }.take(40),
                "appName" to appName.trim().take(60),
                "category" to category.name,
                "auditStatus" to auditStatus.name,
                "notes" to notes.trim().take(240),
                "lastCheckedDate" to todayIsoDate(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteReviewedApp(appId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reviewedApps/$appId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("reviewedApps").document(appId)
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
}
