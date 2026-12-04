package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AcademyNotification
import com.example.model.AcademySettings
import com.example.model.AttendanceRecord
import com.example.model.AuditLog
import com.example.model.Batch
import com.example.model.Coach
import com.example.model.ConsentRecord
import com.example.model.FitnessAssessment
import com.example.model.Student
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.model.WorkoutLog
import com.example.model.WorkoutTemplate
import com.example.util.OperationType
import com.example.util.TimeUtils
import com.example.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AcademyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ).apply {
            try {
                firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
            } catch (_: IllegalStateException) {
                // Already configured before first use
            }
        }
    )

    private val _pendingWriteSources = MutableStateFlow<Set<String>>(emptySet())
    private val _isPendingSync = MutableStateFlow(false)
    val isPendingSync: StateFlow<Boolean> = _isPendingSync.asStateFlow()

    private fun updatePending(source: String, pending: Boolean) {
        val current = _pendingWriteSources.value.toMutableSet()
        if (pending) current.add(source) else current.remove(source)
        _pendingWriteSources.value = current
        _isPendingSync.value = current.isNotEmpty()
    }

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private inline fun <reified T> observeAuthorizedCollection(
        collectionName: String,
        userId: String,
        arrayField: String = "authorizedUids"
    ): Flow<List<T>> = flow {
        require(userId.isNotBlank()) { "Authenticated userId is required" }
        emitAll(
            db.collection(collectionName)
                .whereArrayContains(arrayField, userId)
                .snapshots()
                .map { snapshot ->
                    updatePending(collectionName, snapshot.metadata.hasPendingWrites())
                    snapshot.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, collectionName)
                    }
                    throw error
                }
        )
    }

    fun observeUserAccount(userId: String): Flow<UserAccount?> = flow {
        require(userId.isNotBlank()) { "Authenticated userId is required" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    updatePending("users", snap.metadata.hasPendingWrites())
                    if (snap.exists()) {
                        snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeSettings(userId: String): Flow<List<AcademySettings>> =
        observeAuthorizedCollection("academySettings", userId)

    fun observeCoaches(userId: String): Flow<List<Coach>> =
        observeAuthorizedCollection("coaches", userId)

    fun observeBatches(userId: String): Flow<List<Batch>> =
        observeAuthorizedCollection("batches", userId)

    fun observeStudents(userId: String): Flow<List<Student>> =
        observeAuthorizedCollection("students", userId)

    fun observeAttendance(userId: String): Flow<List<AttendanceRecord>> =
        observeAuthorizedCollection("attendance", userId)

    fun observeWorkoutTemplates(userId: String): Flow<List<WorkoutTemplate>> =
        observeAuthorizedCollection("workoutTemplates", userId)

    fun observeWorkoutLogs(userId: String): Flow<List<WorkoutLog>> =
        observeAuthorizedCollection("workoutLogs", userId)

    fun observeFitnessAssessments(userId: String): Flow<List<FitnessAssessment>> =
        observeAuthorizedCollection("fitnessAssessments", userId)

    fun observeNotifications(userId: String): Flow<List<AcademyNotification>> =
        observeAuthorizedCollection("notifications", userId)

    fun observeAuditLogs(userId: String): Flow<List<AuditLog>> =
        observeAuthorizedCollection("auditLogs", userId, arrayField = "staffUids")

    fun observeConsentRecords(userId: String): Flow<List<ConsentRecord>> =
        observeAuthorizedCollection("consentRecords", userId)

    // -------------------------------------------------------------------------
    // User Bootstrap & Preferences
    // -------------------------------------------------------------------------
    suspend fun ensureUserProfile(
        displayName: String,
        email: String
    ): Result<UserAccount> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) return Result.success(existing)
            }
            val isBootstrappedAdmin = email.equals("policemaza100@gmail.com", ignoreCase = true)
            val initialRole = if (isBootstrappedAdmin) UserRole.SUPER_ADMIN.code else UserRole.PARENT.code
            val account = UserAccount(
                userId = uid,
                displayName = displayName.ifBlank { email.substringBefore("@").ifBlank { "Academy User" } },
                email = email,
                role = initialRole,
                languageCode = "en",
                darkTheme = false,
                notificationsEnabled = true,
                academyOwnerUid = uid,
                linkedStudentIds = emptyList()
            )
            docRef.set(account.toCreateMap()).await()
            if (isBootstrappedAdmin) {
                ensureAcademySettings(uid)
            }
            Result.success(account.copy(id = uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun ensureAcademySettings(ownerUid: String): Result<Unit> {
        val path = "academySettings/$ownerUid"
        return try {
            val uid = requireUserId()
            val ref = db.collection("academySettings").document(ownerUid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val settings = AcademySettings(
                    ownerUid = ownerUid,
                    authorizedUids = listOf(ownerUid, uid).distinct()
                )
                ref.set(settings.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        languageCode: String,
        darkTheme: Boolean,
        notificationsEnabled: Boolean
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "languageCode" to if (languageCode == "mr") "mr" else "en",
                    "darkTheme" to darkTheme,
                    "notificationsEnabled" to notificationsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAcademySettings(
        ownerUid: String,
        academyName: String,
        companyName: String,
        subtitle: String,
        holidays: List<String>,
        dataRetentionDays: Long
    ): Result<Unit> {
        val path = "academySettings/$ownerUid"
        return try {
            requireUserId()
            val ref = db.collection("academySettings").document(ownerUid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val created = AcademySettings(
                    ownerUid = ownerUid,
                    academyName = academyName,
                    companyName = companyName,
                    subtitle = subtitle,
                    holidays = holidays.take(60),
                    dataRetentionDays = dataRetentionDays.coerceIn(30L, 3650L),
                    authorizedUids = listOf(ownerUid)
                )
                ref.set(created.toCreateMap()).await()
            } else {
                ref.update(
                    mapOf(
                        "academyName" to academyName.trim().take(120),
                        "companyName" to companyName.trim().take(160),
                        "subtitle" to subtitle.trim().take(160),
                        "holidays" to holidays.distinct().take(60),
                        "dataRetentionDays" to dataRetentionDays.coerceIn(30L, 3650L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Coaches & Batches
    // -------------------------------------------------------------------------
    suspend fun saveCoach(coach: Coach, isUpdate: Boolean): Result<String> {
        var path = "coaches"
        return try {
            val uid = requireUserId()
            val staff = (coach.staffUids + listOf(uid, coach.ownerUid, coach.coachUid))
                .filter { it.isNotBlank() }.distinct()
            val normalized = coach.copy(
                ownerUid = coach.ownerUid.ifBlank { uid },
                staffUids = staff,
                authorizedUids = (coach.authorizedUids + staff).distinct()
            )
            if (isUpdate && coach.id.isNotBlank()) {
                path = "coaches/${coach.id}"
                val updates = buildMap<String, Any> {
                    if (normalized.coachUid.isNotBlank()) put("coachUid", normalized.coachUid)
                    put("fullName", normalized.fullName.trim().take(120))
                    put("email", normalized.email.trim().take(160))
                    put("phone", normalized.phone.trim().take(30))
                    put("specialization", normalized.specialization.trim().take(120))
                    if (normalized.qualification.isNotBlank()) put("qualification", normalized.qualification.trim().take(160))
                    put("assignedBatchIds", normalized.assignedBatchIds.distinct().take(30))
                    put("status", normalized.status)
                    put("staffUids", normalized.staffUids.take(50))
                    put("authorizedUids", normalized.authorizedUids.take(100))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                db.collection("coaches").document(coach.id).update(updates).await()
                Result.success(coach.id)
            } else {
                val ref = db.collection("coaches").document()
                path = ref.path
                ref.set(normalized.toCreateMap()).await()
                Result.success(ref.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isUpdate) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBatch(batch: Batch, isUpdate: Boolean): Result<String> {
        var path = "batches"
        return try {
            val uid = requireUserId()
            val staff = (batch.staffUids + listOf(uid, batch.ownerUid, batch.coachUid))
                .filter { it.isNotBlank() }.distinct()
            val normalized = batch.copy(
                ownerUid = batch.ownerUid.ifBlank { uid },
                staffUids = staff,
                authorizedUids = (batch.authorizedUids + staff).distinct()
            )
            if (isUpdate && batch.id.isNotBlank()) {
                path = "batches/${batch.id}"
                val updates = buildMap<String, Any> {
                    put("batchName", normalized.batchName.trim().take(120))
                    put("ageGroup", normalized.ageGroup.trim().take(60))
                    put("capacity", normalized.capacity.coerceIn(1L, 200L))
                    put("coachId", normalized.coachId)
                    put("coachName", normalized.coachName.trim().take(120))
                    if (normalized.coachUid.isNotBlank()) put("coachUid", normalized.coachUid)
                    put("trainingDays", normalized.trainingDays.distinct().take(7))
                    put("startTime", normalized.startTime.trim().take(20))
                    put("endTime", normalized.endTime.trim().take(20))
                    put("status", normalized.status)
                    put("staffUids", normalized.staffUids.take(50))
                    put("authorizedUids", normalized.authorizedUids.take(100))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                db.collection("batches").document(batch.id).update(updates).await()
                Result.success(batch.id)
            } else {
                val ref = db.collection("batches").document()
                path = ref.path
                ref.set(normalized.toCreateMap()).await()
                Result.success(ref.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isUpdate) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Students & Minor Consent Records
    // -------------------------------------------------------------------------
    suspend fun saveStudent(
        student: Student,
        isUpdate: Boolean,
        photoConsent: Boolean = false,
        healthNotesConsent: Boolean = false
    ): Result<String> {
        var path = "students"
        return try {
            val uid = requireUserId()
            val staff = (student.staffUids + listOf(uid, student.ownerUid, student.coachUid))
                .filter { it.isNotBlank() }.distinct()
            val authorized = (student.authorizedUids + staff + listOf(student.guardianUid))
                .filter { it.isNotBlank() }.distinct()
            val normalized = student.copy(
                ownerUid = student.ownerUid.ifBlank { uid },
                staffUids = staff,
                authorizedUids = authorized
            )
            if (isUpdate && student.id.isNotBlank()) {
                path = "students/${student.id}"
                val updates = buildMap<String, Any> {
                    put("fullName", normalized.fullName.trim().take(120))
                    if (normalized.photoPath.isNotBlank()) put("photoPath", normalized.photoPath.take(500))
                    put("dob", normalized.dob.trim().take(20))
                    put("age", normalized.age.coerceIn(4L, 60L))
                    if (normalized.gender.isNotBlank()) put("gender", normalized.gender.trim().take(30))
                    put("admissionDate", normalized.admissionDate.trim().take(20))
                    put("batchId", normalized.batchId)
                    put("batchName", normalized.batchName.trim().take(120))
                    if (normalized.trainingSchedule.isNotBlank()) put("trainingSchedule", normalized.trainingSchedule.trim().take(120))
                    if (normalized.studentMobile.isNotBlank()) put("studentMobile", normalized.studentMobile.trim().take(30))
                    put("guardianName", normalized.guardianName.trim().take(120))
                    put("guardianContact", normalized.guardianContact.trim().take(30))
                    if (normalized.guardianEmail.isNotBlank()) put("guardianEmail", normalized.guardianEmail.trim().take(160))
                    put("emergencyContact", normalized.emergencyContact.trim().take(30))
                    if (normalized.address.isNotBlank()) put("address", normalized.address.trim().take(300))
                    if (normalized.schoolName.isNotBlank()) put("schoolName", normalized.schoolName.trim().take(140))
                    put("cricketRole", normalized.cricketRole)
                    put("battingHand", normalized.battingHand.trim().take(40))
                    put("bowlingStyle", normalized.bowlingStyle.trim().take(80))
                    if (normalized.trainingGoal.isNotBlank()) put("trainingGoal", normalized.trainingGoal.trim().take(300))
                    if (normalized.trainingRestrictions.isNotBlank()) put("trainingRestrictions", normalized.trainingRestrictions.trim().take(400))
                    put("guardianConsentSigned", normalized.guardianConsentSigned)
                    if (normalized.consentSummary.isNotBlank()) put("consentSummary", normalized.consentSummary.trim().take(300))
                    put("admissionStatus", normalized.admissionStatus)
                    if (normalized.guardianUid.isNotBlank()) put("guardianUid", normalized.guardianUid)
                    if (normalized.coachUid.isNotBlank()) put("coachUid", normalized.coachUid)
                    put("staffUids", normalized.staffUids.take(50))
                    put("authorizedUids", normalized.authorizedUids.take(100))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                db.collection("students").document(student.id).update(updates).await()
                Result.success(student.id)
            } else {
                val ref = db.collection("students").document()
                path = ref.path
                ref.set(normalized.toCreateMap()).await()
                if (normalized.guardianConsentSigned) {
                    val consent = ConsentRecord(
                        ownerUid = normalized.ownerUid,
                        studentId = ref.id,
                        studentName = normalized.fullName,
                        guardianName = normalized.guardianName,
                        guardianContact = normalized.guardianContact,
                        consentVersion = "v1.0",
                        photoConsent = photoConsent,
                        dataProcessingConsent = true,
                        healthNotesConsent = healthNotesConsent,
                        consentDate = TimeUtils.todayDateKeyIST(),
                        guardianUid = normalized.guardianUid,
                        staffUids = normalized.staffUids,
                        authorizedUids = normalized.authorizedUids
                    )
                    db.collection("consentRecords").document().set(consent.toCreateMap()).await()
                }
                Result.success(ref.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isUpdate) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(studentId: String): Result<Unit> {
        val path = "students/$studentId"
        return try {
            requireUserId()
            require(studentId.isNotBlank())
            db.collection("students").document(studentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Attendance (Deterministic doc ID prevents offline sync duplication)
    // -------------------------------------------------------------------------
    suspend fun createAttendanceRecord(record: AttendanceRecord): Result<String> {
        val docId = TimeUtils.attendanceDocId(record.studentId, record.dateKey)
        val path = "attendance/$docId"
        return try {
            val uid = requireUserId()
            val staff = (record.staffUids + listOf(uid, record.ownerUid)).filter { it.isNotBlank() }.distinct()
            val authorized = (record.authorizedUids + staff + listOf(record.guardianUid)).filter { it.isNotBlank() }.distinct()
            val normalized = record.copy(
                ownerUid = record.ownerUid.ifBlank { uid },
                staffUids = staff,
                authorizedUids = authorized
            )
            db.collection("attendance").document(docId).set(normalized.toCreateMap()).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordCheckOut(
        attendanceId: String,
        checkInEpochMs: Long,
        checkOutEpochMs: Long,
        remarks: String
    ): Result<Long> {
        val path = "attendance/$attendanceId"
        return try {
            requireUserId()
            require(checkInEpochMs > 0L) { "Cannot check out without a valid check-in." }
            require(checkOutEpochMs >= checkInEpochMs) { "Check-out time cannot be before check-in time." }
            val durationMinutes = TimeUtils.calculateDurationMinutes(checkInEpochMs, checkOutEpochMs)
            val updates = buildMap<String, Any> {
                put("checkOutEpochMs", checkOutEpochMs)
                put("checkOutDisplay", TimeUtils.formatTimeIST(checkOutEpochMs))
                put("durationMinutes", durationMinutes)
                if (remarks.isNotBlank()) put("remarks", remarks.trim().take(400))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("attendance").document(attendanceId).update(updates).await()
            Result.success(durationMinutes)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun correctAttendance(
        attendanceId: String,
        status: String,
        checkInEpochMs: Long,
        checkOutEpochMs: Long,
        remarks: String,
        correctionReason: String
    ): Result<Unit> {
        val path = "attendance/$attendanceId"
        return try {
            val uid = requireUserId()
            require(correctionReason.trim().length >= 3) { "Mandatory correction reason (min 3 characters) required." }
            if (checkOutEpochMs > 0L) {
                require(checkInEpochMs > 0L && checkOutEpochMs >= checkInEpochMs) {
                    "Check-out cannot precede check-in."
                }
            }
            val durationMinutes = if (checkInEpochMs > 0L && checkOutEpochMs >= checkInEpochMs) {
                TimeUtils.calculateDurationMinutes(checkInEpochMs, checkOutEpochMs)
            } else 0L

            val updates = buildMap<String, Any> {
                put("status", status)
                put("checkInEpochMs", checkInEpochMs)
                put("checkOutEpochMs", checkOutEpochMs)
                if (checkInEpochMs > 0L) put("checkInDisplay", TimeUtils.formatTimeIST(checkInEpochMs))
                if (checkOutEpochMs > 0L) put("checkOutDisplay", TimeUtils.formatTimeIST(checkOutEpochMs))
                put("durationMinutes", durationMinutes)
                if (remarks.isNotBlank()) put("remarks", remarks.trim().take(400))
                put("correctionReason", correctionReason.trim().take(400))
                put("correctedByUid", uid)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("attendance").document(attendanceId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Workouts & Templates
    // -------------------------------------------------------------------------
    suspend fun saveWorkoutTemplate(template: WorkoutTemplate): Result<String> {
        var path = "workoutTemplates"
        return try {
            val uid = requireUserId()
            val staff = (template.staffUids + listOf(uid, template.ownerUid)).filter { it.isNotBlank() }.distinct()
            val normalized = template.copy(
                ownerUid = template.ownerUid.ifBlank { uid },
                staffUids = staff,
                authorizedUids = (template.authorizedUids + staff).distinct()
            )
            val ref = if (template.id.isNotBlank()) {
                db.collection("workoutTemplates").document(template.id)
            } else {
                db.collection("workoutTemplates").document()
            }
            path = ref.path
            if (template.id.isNotBlank()) {
                ref.update(
                    mapOf(
                        "name" to normalized.name.trim().take(120),
                        "objective" to normalized.objective.trim().take(240),
                        "ageGroup" to normalized.ageGroup.trim().take(60),
                        "category" to normalized.category.trim().take(80),
                        "exercises" to normalized.exercises.take(30),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(normalized.toCreateMap()).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveWorkoutLog(log: WorkoutLog, isUpdate: Boolean): Result<String> {
        var path = "workoutLogs"
        return try {
            val uid = requireUserId()
            val staff = (log.staffUids + listOf(uid, log.ownerUid)).filter { it.isNotBlank() }.distinct()
            val authorized = (log.authorizedUids + staff + listOf(log.guardianUid)).filter { it.isNotBlank() }.distinct()
            val normalized = log.copy(
                ownerUid = log.ownerUid.ifBlank { uid },
                finalizedByUid = if (log.finalized) uid else log.finalizedByUid,
                staffUids = staff,
                authorizedUids = authorized
            )
            if (isUpdate && log.id.isNotBlank()) {
                path = "workoutLogs/${log.id}"
                val updates = buildMap<String, Any> {
                    put("startTime", normalized.startTime.trim().take(30))
                    put("endTime", normalized.endTime.trim().take(30))
                    put("durationMinutes", normalized.durationMinutes.coerceIn(0L, 600L))
                    put("sessionObjective", normalized.sessionObjective.trim().take(300))
                    if (normalized.warmupNotes.isNotBlank()) put("warmupNotes", normalized.warmupNotes.trim().take(500))
                    if (normalized.cooldownNotes.isNotBlank()) put("cooldownNotes", normalized.cooldownNotes.trim().take(500))
                    if (normalized.recoveryNotes.isNotBlank()) put("recoveryNotes", normalized.recoveryNotes.trim().take(500))
                    put("exercises", normalized.exercises.take(30))
                    put("effortRating", normalized.effortRating.coerceIn(1L, 10L))
                    if (normalized.coachComments.isNotBlank()) put("coachComments", normalized.coachComments.trim().take(1000))
                    if (normalized.nextSessionRecommendations.isNotBlank()) put("nextSessionRecommendations", normalized.nextSessionRecommendations.trim().take(800))
                    put("completedCount", normalized.completedCount.coerceIn(0L, 30L))
                    put("missedCount", normalized.missedCount.coerceIn(0L, 30L))
                    put("finalized", normalized.finalized)
                    if (normalized.finalizedByUid.isNotBlank()) put("finalizedByUid", normalized.finalizedByUid)
                    if (normalized.correctionReason.isNotBlank()) put("correctionReason", normalized.correctionReason.trim().take(400))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                db.collection("workoutLogs").document(log.id).update(updates).await()
                Result.success(log.id)
            } else {
                val ref = db.collection("workoutLogs").document()
                path = ref.path
                ref.set(normalized.toCreateMap()).await()
                Result.success(ref.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isUpdate) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Fitness Assessments
    // -------------------------------------------------------------------------
    suspend fun saveFitnessAssessment(assessment: FitnessAssessment): Result<String> {
        var path = "fitnessAssessments"
        return try {
            val uid = requireUserId()
            val staff = (assessment.staffUids + listOf(uid, assessment.ownerUid)).filter { it.isNotBlank() }.distinct()
            val authorized = (assessment.authorizedUids + staff + listOf(assessment.guardianUid)).filter { it.isNotBlank() }.distinct()
            val normalized = assessment.copy(
                ownerUid = assessment.ownerUid.ifBlank { uid },
                staffUids = staff,
                authorizedUids = authorized
            )
            val ref = db.collection("fitnessAssessments").document()
            path = ref.path
            ref.set(normalized.toCreateMap()).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Notifications & Immutable Audit Logs
    // -------------------------------------------------------------------------
    suspend fun sendNotification(notification: AcademyNotification): Result<String> {
        var path = "notifications"
        return try {
            val uid = requireUserId()
            val staff = (notification.staffUids + listOf(uid, notification.ownerUid)).filter { it.isNotBlank() }.distinct()
            val authorized = (notification.authorizedUids + staff + listOf(notification.recipientUid)).filter { it.isNotBlank() }.distinct()
            val normalized = notification.copy(
                ownerUid = notification.ownerUid.ifBlank { uid },
                staffUids = staff,
                authorizedUids = authorized
            )
            val ref = db.collection("notifications").document()
            path = ref.path
            ref.set(normalized.toCreateMap()).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId).update(
                mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordAuditLog(log: AuditLog): Result<String> {
        var path = "auditLogs"
        return try {
            val uid = requireUserId()
            val staff = (log.staffUids + listOf(uid, log.ownerUid)).filter { it.isNotBlank() }.distinct()
            val normalized = log.copy(
                ownerUid = log.ownerUid.ifBlank { uid },
                actorUid = uid,
                staffUids = staff,
                authorizedUids = staff
            )
            val ref = db.collection("auditLogs").document()
            path = ref.path
            ref.set(normalized.toCreateMap()).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
