package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AcademyRepository
import com.example.data.PreferencesRepository
import com.example.data.UserPrefs
import com.example.export.ExportFilter
import com.example.export.GeneratedReportFile
import com.example.export.ReportExporter
import com.example.model.AcademyNotification
import com.example.model.AcademySettings
import com.example.model.AdmissionStatus
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.AuditLog
import com.example.model.Batch
import com.example.model.Coach
import com.example.model.ConsentRecord
import com.example.model.ExerciseCompletion
import com.example.model.ExerciseEntry
import com.example.model.FitnessAssessment
import com.example.model.NotificationType
import com.example.model.Student
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.model.WorkoutLog
import com.example.model.WorkoutTemplate
import com.example.util.AttendanceSummaryStats
import com.example.util.TimeUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DashboardMetrics(
    val totalStudents: Int = 0,
    val activeStudents: Int = 0,
    val totalCoaches: Int = 0,
    val todayScheduled: Int = 0,
    val todayPresent: Int = 0,
    val todayAbsent: Int = 0,
    val todayLeave: Int = 0,
    val todayLate: Int = 0,
    val todaySessions: Int = 0,
    val activeCheckIns: Int = 0,
    val totalTrainingHours: Double = 0.0,
    val totalAssessments: Int = 0,
    val pendingAttendanceStudents: List<Student> = emptyList(),
    val incompleteSessions: List<WorkoutLog> = emptyList(),
    val attendanceStats: AttendanceSummaryStats = AttendanceSummaryStats(0, 0, 0, 0, 0, 0, 0.0, 0L)
)

class AcademyViewModel(
    private val repository: AcademyRepository,
    private val prefsRepo: PreferencesRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserName: String
) : ViewModel() {

    private companion object {
        const val TAG = "AcademyVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _generatedReports = MutableStateFlow<List<GeneratedReportFile>>(emptyList())
    val generatedReports: StateFlow<List<GeneratedReportFile>> = _generatedReports.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    val isPendingSync: StateFlow<Boolean> = repository.isPendingSync

    val userPrefs: StateFlow<UserPrefs> = prefsRepo.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UserPrefs())

    private fun <T> Flow<T>.toSafeUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Stream error ($label)", root)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val userAccountState: StateFlow<UiState<UserAccount?>> =
        repository.observeUserAccount(currentUserId).toSafeUiState("profile")

    val settingsState: StateFlow<UiState<List<AcademySettings>>> =
        repository.observeSettings(currentUserId).toSafeUiState("settings")

    val coachesState: StateFlow<UiState<List<Coach>>> =
        repository.observeCoaches(currentUserId).toSafeUiState("coaches")

    val batchesState: StateFlow<UiState<List<Batch>>> =
        repository.observeBatches(currentUserId).toSafeUiState("batches")

    val studentsState: StateFlow<UiState<List<Student>>> =
        repository.observeStudents(currentUserId).toSafeUiState("students")

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        repository.observeAttendance(currentUserId).toSafeUiState("attendance")

    val templatesState: StateFlow<UiState<List<WorkoutTemplate>>> =
        repository.observeWorkoutTemplates(currentUserId).toSafeUiState("templates")

    val workoutsState: StateFlow<UiState<List<WorkoutLog>>> =
        repository.observeWorkoutLogs(currentUserId).toSafeUiState("workouts")

    val assessmentsState: StateFlow<UiState<List<FitnessAssessment>>> =
        repository.observeFitnessAssessments(currentUserId).toSafeUiState("assessments")

    val notificationsState: StateFlow<UiState<List<AcademyNotification>>> =
        repository.observeNotifications(currentUserId).toSafeUiState("notifications")

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
        repository.observeAuditLogs(currentUserId).toSafeUiState("auditLogs")

    val consentRecordsState: StateFlow<UiState<List<ConsentRecord>>> =
        repository.observeConsentRecords(currentUserId).toSafeUiState("consentRecords")

    val currentRole: StateFlow<UserRole> = userAccountState.map { state ->
        when (state) {
            is UiState.Success -> {
                val acc = state.data
                if (acc != null) UserRole.from(acc.role)
                else if (currentUserEmail.equals("policemaza100@gmail.com", ignoreCase = true)) UserRole.SUPER_ADMIN
                else UserRole.PARENT
            }
            else -> if (currentUserEmail.equals("policemaza100@gmail.com", ignoreCase = true)) UserRole.SUPER_ADMIN else UserRole.PARENT
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UserRole.PARENT)

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        studentsState,
        coachesState,
        attendanceState,
        workoutsState,
        assessmentsState
    ) { stuS, coachS, attS, wkS, faS ->
        val students = (stuS as? UiState.Success)?.data.orEmpty()
        val coaches = (coachS as? UiState.Success)?.data.orEmpty()
        val attendance = (attS as? UiState.Success)?.data.orEmpty()
        val workouts = (wkS as? UiState.Success)?.data.orEmpty()
        val assessments = (faS as? UiState.Success)?.data.orEmpty()

        val today = TimeUtils.todayDateKeyIST()
        val activeStudents = students.filter { it.admissionStatus == AdmissionStatus.ACTIVE.code }
        val todayAttendance = attendance.filter { it.dateKey == today }
        val recordedTodayIds = todayAttendance.map { it.studentId }.toSet()
        val overallStats = TimeUtils.calculateAttendanceStats(attendance)

        DashboardMetrics(
            totalStudents = students.size,
            activeStudents = activeStudents.size,
            totalCoaches = coaches.size,
            todayScheduled = activeStudents.size,
            todayPresent = todayAttendance.count {
                it.status == AttendanceStatus.PRESENT.code || it.status == AttendanceStatus.LATE.code
            },
            todayAbsent = todayAttendance.count { it.status == AttendanceStatus.ABSENT.code },
            todayLeave = todayAttendance.count { it.status == AttendanceStatus.LEAVE.code },
            todayLate = todayAttendance.count { it.status == AttendanceStatus.LATE.code },
            todaySessions = workouts.count { it.dateKey == today },
            activeCheckIns = todayAttendance.count { it.checkInEpochMs > 0L && it.checkOutEpochMs == 0L },
            totalTrainingHours = overallStats.totalTrainingHours,
            totalAssessments = assessments.size,
            pendingAttendanceStudents = activeStudents.filter { it.id !in recordedTodayIds },
            incompleteSessions = workouts.filter { !it.finalized },
            attendanceStats = overallStats
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DashboardMetrics())

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserName, currentUserEmail)
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun postMessage(msg: String) {
        _statusMessage.value = msg
    }

    private fun activeAcademyOwnerUid(): String {
        val acc = (userAccountState.value as? UiState.Success)?.data
        return acc?.academyOwnerUid?.takeIf { it.isNotBlank() } ?: currentUserId
    }

    // -------------------------------------------------------------------------
    // Preferences & Settings
    // -------------------------------------------------------------------------
    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (userPrefs.value.languageCode == "mr") "en" else "mr"
            prefsRepo.setLanguage(next)
            repository.updateUserPreferences(next, userPrefs.value.darkTheme, userPrefs.value.notifyReminders)
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDarkTheme(enabled)
            repository.updateUserPreferences(userPrefs.value.languageCode, enabled, userPrefs.value.notifyReminders)
        }
    }

    fun updateNotificationPrefs(reminders: Boolean, attendance: Boolean, reports: Boolean, announcements: Boolean) {
        viewModelScope.launch {
            prefsRepo.setNotificationPrefs(reminders, attendance, reports, announcements)
            repository.updateUserPreferences(userPrefs.value.languageCode, userPrefs.value.darkTheme, reminders)
            postMessage("Notification preferences saved")
        }
    }

    fun saveAcademySettings(
        academyName: String,
        companyName: String,
        subtitle: String,
        holidays: List<String>,
        retentionDays: Long
    ) {
        viewModelScope.launch {
            val ownerUid = activeAcademyOwnerUid()
            val res = repository.updateAcademySettings(ownerUid, academyName, companyName, subtitle, holidays, retentionDays)
            if (res.isSuccess) postMessage("Academy settings updated")
            else postMessage("Error: ${res.exceptionOrNull()?.localizedMessage}")
        }
    }

    // -------------------------------------------------------------------------
    // Student Admission & Local Private Photo Copy (Photo Picker - Zero Permission)
    // -------------------------------------------------------------------------
    fun copyPickedPhotoToPrivateStorage(context: Context, uri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "student_photos")
            if (!dir.exists()) dir.mkdirs()
            val dest = File(dir, "stu_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            }
            dest.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed to copy picked photo", e)
            null
        }
    }

    fun saveStudent(
        student: Student,
        isUpdate: Boolean,
        photoConsent: Boolean,
        healthNotesConsent: Boolean,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            if (!student.guardianConsentSigned) {
                postMessage("Guardian consent is mandatory for student admission.")
                return@launch
            }
            val currentStudents = (studentsState.value as? UiState.Success)?.data.orEmpty()
            val code = student.studentCode.ifBlank { TimeUtils.generateStudentCode(currentStudents.size) }
            val computedAge = TimeUtils.calculateAgeFromDob(student.dob)
            val ownerUid = activeAcademyOwnerUid()
            val staff = listOf(ownerUid, currentUserId, student.coachUid).filter { it.isNotBlank() }.distinct()
            val auth = (staff + listOf(student.guardianUid)).filter { it.isNotBlank() }.distinct()

            val payload = student.copy(
                ownerUid = ownerUid,
                studentCode = code,
                age = computedAge,
                staffUids = staff,
                authorizedUids = auth
            )
            val res = repository.saveStudent(payload, isUpdate, photoConsent, healthNotesConsent)
            if (res.isSuccess) {
                val id = res.getOrDefault(student.id)
                repository.recordAuditLog(
                    AuditLog(
                        ownerUid = ownerUid,
                        action = if (isUpdate) "STUDENT_UPDATED" else "STUDENT_ADMITTED",
                        entityType = "students",
                        entityId = id.ifBlank { code },
                        actorUid = currentUserId,
                        actorName = currentUserName,
                        actorRole = currentRole.value.code,
                        reason = if (isUpdate) "Student profile updated" else "New student admission with guardian consent",
                        summary = "${payload.fullName} (${payload.studentCode}) - ${payload.batchName}",
                        staffUids = staff,
                        authorizedUids = staff
                    )
                )
                postMessage(if (isUpdate) "Student updated" else "Student ${payload.studentCode} admitted")
                onComplete()
            } else {
                postMessage("Save failed: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun deleteStudent(student: Student) {
        viewModelScope.launch {
            val res = repository.deleteStudent(student.id)
            if (res.isSuccess) {
                val ownerUid = activeAcademyOwnerUid()
                repository.recordAuditLog(
                    AuditLog(
                        ownerUid = ownerUid,
                        action = "STUDENT_DELETED",
                        entityType = "students",
                        entityId = student.id,
                        actorUid = currentUserId,
                        actorName = currentUserName,
                        actorRole = currentRole.value.code,
                        reason = "Authorized student record deletion",
                        summary = "Removed ${student.fullName} (${student.studentCode})",
                        staffUids = listOf(ownerUid, currentUserId).distinct(),
                        authorizedUids = listOf(ownerUid, currentUserId).distinct()
                    )
                )
                postMessage("Student record removed")
            } else {
                postMessage("Delete failed: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    // -------------------------------------------------------------------------
    // Coaches & Batches (with Double-Booking Prevention)
    // -------------------------------------------------------------------------
    fun saveCoach(coach: Coach, isUpdate: Boolean, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val ownerUid = activeAcademyOwnerUid()
            val payload = coach.copy(
                ownerUid = ownerUid,
                staffUids = listOf(ownerUid, currentUserId, coach.coachUid).filter { it.isNotBlank() }.distinct(),
                authorizedUids = listOf(ownerUid, currentUserId, coach.coachUid).filter { it.isNotBlank() }.distinct()
            )
            val res = repository.saveCoach(payload, isUpdate)
            if (res.isSuccess) {
                postMessage(if (isUpdate) "Coach updated" else "Coach added")
                onComplete()
            } else {
                postMessage("Coach save failed: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun saveBatch(batch: Batch, isUpdate: Boolean, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val existingBatches = (batchesState.value as? UiState.Success)?.data.orEmpty()
            val conflict = TimeUtils.hasCoachScheduleConflict(
                existingBatches = existingBatches,
                coachId = batch.coachId,
                trainingDays = batch.trainingDays,
                startTime = batch.startTime,
                endTime = batch.endTime,
                excludeBatchId = if (isUpdate) batch.id else null
            )
            if (conflict != null) {
                postMessage("Schedule conflict: ${batch.coachName} is already assigned to '${conflict.batchName}' (${conflict.startTime}-${conflict.endTime}).")
                return@launch
            }
            val ownerUid = activeAcademyOwnerUid()
            val staff = listOf(ownerUid, currentUserId, batch.coachUid).filter { it.isNotBlank() }.distinct()
            val payload = batch.copy(
                ownerUid = ownerUid,
                staffUids = staff,
                authorizedUids = staff
            )
            val res = repository.saveBatch(payload, isUpdate)
            if (res.isSuccess) {
                postMessage(if (isUpdate) "Batch updated" else "Batch created")
                onComplete()
            } else {
                postMessage("Batch save failed: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    // -------------------------------------------------------------------------
    // Daily Attendance (Asia/Kolkata, Duplicate Guard, Check-Out Guard, Audit Log)
    // -------------------------------------------------------------------------
    fun checkInStudent(student: Student, dateKey: String, isLate: Boolean = false, remarks: String = "") {
        viewModelScope.launch {
            val allAttendance = (attendanceState.value as? UiState.Success)?.data.orEmpty()
            val existing = allAttendance.firstOrNull { it.studentId == student.id && it.dateKey == dateKey }
            if (existing != null && existing.checkInEpochMs > 0L) {
                postMessage("Duplicate check-in blocked: ${student.fullName} already checked in at ${existing.checkInDisplay}.")
                return@launch
            }
            val nowMs = System.currentTimeMillis()
            val ownerUid = activeAcademyOwnerUid()
            val staff = (student.staffUids + listOf(ownerUid, currentUserId)).filter { it.isNotBlank() }.distinct()
            val auth = (student.authorizedUids + staff).filter { it.isNotBlank() }.distinct()

            val rec = AttendanceRecord(
                ownerUid = ownerUid,
                studentId = student.id,
                studentCode = student.studentCode,
                studentName = student.fullName,
                batchId = student.batchId,
                batchName = student.batchName,
                coachId = currentUserId,
                coachName = currentUserName,
                dateKey = dateKey,
                status = if (isLate) AttendanceStatus.LATE.code else AttendanceStatus.PRESENT.code,
                checkInEpochMs = nowMs,
                checkOutEpochMs = 0L,
                checkInDisplay = TimeUtils.formatTimeIST(nowMs),
                durationMinutes = 0L,
                remarks = remarks,
                guardianUid = student.guardianUid,
                staffUids = staff,
                authorizedUids = auth
            )
            val res = repository.createAttendanceRecord(rec)
            if (res.isSuccess) {
                repository.sendNotification(
                    AcademyNotification(
                        ownerUid = ownerUid,
                        title = "Attendance Recorded",
                        body = "${student.fullName} checked in at ${rec.checkInDisplay} (${rec.status}).",
                        type = NotificationType.ATTENDANCE.code,
                        targetStudentId = student.id,
                        targetBatchId = student.batchId,
                        recipientUid = student.guardianUid,
                        read = false,
                        staffUids = staff,
                        authorizedUids = auth
                    )
                )
                postMessage("${student.fullName} checked in at ${rec.checkInDisplay}")
            } else {
                postMessage("Check-in failed: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun checkOutStudent(record: AttendanceRecord, remarks: String = "") {
        viewModelScope.launch {
            if (record.checkInEpochMs <= 0L) {
                postMessage("Cannot check out before check-in.")
                return@launch
            }
            if (record.checkOutEpochMs > 0L) {
                postMessage("Already checked out at ${record.checkOutDisplay}.")
                return@launch
            }
            val nowMs = System.currentTimeMillis().coerceAtLeast(record.checkInEpochMs)
            val res = repository.recordCheckOut(record.id, record.checkInEpochMs, nowMs, remarks)
            if (res.isSuccess) {
                val mins = res.getOrDefault(0L)
                postMessage("Checked out ${record.studentName} • Duration: ${TimeUtils.formatDurationHoursMinutes(mins)}")
            } else {
                postMessage("Check-out failed: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun markAttendanceStatus(
        student: Student,
        dateKey: String,
        status: AttendanceStatus,
        remarks: String = ""
    ) {
        viewModelScope.launch {
            val ownerUid = activeAcademyOwnerUid()
            val staff = (student.staffUids + listOf(ownerUid, currentUserId)).filter { it.isNotBlank() }.distinct()
            val auth = (student.authorizedUids + staff).filter { it.isNotBlank() }.distinct()
            val rec = AttendanceRecord(
                ownerUid = ownerUid,
                studentId = student.id,
                studentCode = student.studentCode,
                studentName = student.fullName,
                batchId = student.batchId,
                batchName = student.batchName,
                coachId = currentUserId,
                coachName = currentUserName,
                dateKey = dateKey,
                status = status.code,
                checkInEpochMs = 0L,
                checkOutEpochMs = 0L,
                durationMinutes = 0L,
                remarks = remarks,
                guardianUid = student.guardianUid,
                staffUids = staff,
                authorizedUids = auth
            )
            val res = repository.createAttendanceRecord(rec)
            if (res.isSuccess) {
                if (status == AttendanceStatus.ABSENT) {
                    repository.sendNotification(
                        AcademyNotification(
                            ownerUid = ownerUid,
                            title = "Missed Training Session",
                            body = "${student.fullName} was marked Absent on ${TimeUtils.formatDateDisplayIST(dateKey)}.",
                            type = NotificationType.MISSED_SESSION.code,
                            targetStudentId = student.id,
                            targetBatchId = student.batchId,
                            recipientUid = student.guardianUid,
                            read = false,
                            staffUids = staff,
                            authorizedUids = auth
                        )
                    )
                }
                postMessage("${student.fullName} marked ${status.labelEn}")
            } else {
                postMessage("Status update failed: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun correctAttendance(
        record: AttendanceRecord,
        newStatus: AttendanceStatus,
        newCheckInMs: Long,
        newCheckOutMs: Long,
        remarks: String,
        reason: String
    ) {
        viewModelScope.launch {
            if (reason.trim().length < 3) {
                postMessage("Mandatory correction reason (min 3 characters) is required.")
                return@launch
            }
            if (newCheckOutMs > 0L && (newCheckInMs <= 0L || newCheckOutMs < newCheckInMs)) {
                postMessage("Invalid times: check-out cannot be before check-in.")
                return@launch
            }
            val res = repository.correctAttendance(
                attendanceId = record.id,
                status = newStatus.code,
                checkInEpochMs = newCheckInMs,
                checkOutEpochMs = newCheckOutMs,
                remarks = remarks,
                correctionReason = reason
            )
            if (res.isSuccess) {
                val ownerUid = activeAcademyOwnerUid()
                repository.recordAuditLog(
                    AuditLog(
                        ownerUid = ownerUid,
                        action = "ATTENDANCE_CORRECTION",
                        entityType = "attendance",
                        entityId = record.id,
                        actorUid = currentUserId,
                        actorName = currentUserName,
                        actorRole = currentRole.value.code,
                        reason = reason.trim(),
                        summary = "${record.studentName} (${record.dateKey}): ${record.status} -> ${newStatus.code}",
                        staffUids = record.staffUids,
                        authorizedUids = record.staffUids
                    )
                )
                postMessage("Attendance corrected & audit logged")
            } else {
                postMessage("Correction failed: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    // -------------------------------------------------------------------------
    // Daily Strength & Conditioning Workouts & Templates
    // -------------------------------------------------------------------------
    fun saveWorkoutTemplate(
        name: String,
        objective: String,
        ageGroup: String,
        category: String,
        exercises: List<ExerciseEntry>,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val ownerUid = activeAcademyOwnerUid()
            val staff = listOf(ownerUid, currentUserId).distinct()
            val tpl = WorkoutTemplate(
                ownerUid = ownerUid,
                name = name,
                objective = objective,
                ageGroup = ageGroup,
                category = category,
                exercises = exercises.map { it.toMap() },
                staffUids = staff,
                authorizedUids = staff
            )
            val res = repository.saveWorkoutTemplate(tpl)
            if (res.isSuccess) {
                postMessage("Workout template '$name' saved")
                onComplete()
            } else {
                postMessage("Template save failed: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun saveWorkoutSession(
        existingId: String,
        student: Student,
        dateKey: String,
        startTime: String,
        endTime: String,
        durationMinutes: Long,
        objective: String,
        warmupNotes: String,
        cooldownNotes: String,
        recoveryNotes: String,
        exercises: List<ExerciseEntry>,
        effortRating: Long,
        coachComments: String,
        nextRecommendations: String,
        finalize: Boolean,
        correctionReason: String = "",
        wasAlreadyFinalized: Boolean = false,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            if (wasAlreadyFinalized && correctionReason.trim().length < 3) {
                postMessage("Modifying a finalized session requires a correction reason.")
                return@launch
            }
            val ownerUid = activeAcademyOwnerUid()
            val staff = (student.staffUids + listOf(ownerUid, currentUserId)).filter { it.isNotBlank() }.distinct()
            val auth = (student.authorizedUids + staff).filter { it.isNotBlank() }.distinct()
            val completed = exercises.count { it.completionStatus == ExerciseCompletion.COMPLETED.code }.toLong()
            val missed = exercises.count { it.completionStatus == ExerciseCompletion.SKIPPED.code }.toLong()

            val log = WorkoutLog(
                id = existingId,
                ownerUid = ownerUid,
                studentId = student.id,
                studentCode = student.studentCode,
                studentName = student.fullName,
                studentAge = student.age,
                batchId = student.batchId,
                batchName = student.batchName,
                coachId = currentUserId,
                coachName = currentUserName,
                dateKey = dateKey,
                startTime = startTime,
                endTime = endTime,
                durationMinutes = durationMinutes,
                sessionObjective = objective,
                warmupNotes = warmupNotes,
                cooldownNotes = cooldownNotes,
                recoveryNotes = recoveryNotes,
                exercises = exercises.map { it.toMap() },
                effortRating = effortRating,
                coachComments = coachComments,
                nextSessionRecommendations = nextRecommendations,
                completedCount = completed,
                missedCount = missed,
                finalized = finalize,
                finalizedByUid = if (finalize) currentUserId else "",
                correctionReason = correctionReason,
                guardianUid = student.guardianUid,
                staffUids = staff,
                authorizedUids = auth
            )
            val res = repository.saveWorkoutLog(log, isUpdate = existingId.isNotBlank())
            if (res.isSuccess) {
                val savedId = res.getOrDefault(existingId)
                if (wasAlreadyFinalized) {
                    repository.recordAuditLog(
                        AuditLog(
                            ownerUid = ownerUid,
                            action = "FINALIZED_WORKOUT_MODIFIED",
                            entityType = "workoutLogs",
                            entityId = savedId,
                            actorUid = currentUserId,
                            actorName = currentUserName,
                            actorRole = currentRole.value.code,
                            reason = correctionReason.trim(),
                            summary = "Updated finalized workout for ${student.fullName} ($dateKey)",
                            staffUids = staff,
                            authorizedUids = staff
                        )
                    )
                }
                if (finalize) {
                    repository.sendNotification(
                        AcademyNotification(
                            ownerUid = ownerUid,
                            title = "Daily Training Report Ready",
                            body = "${student.fullName}'s S&C session ($dateKey) is finalized ($completed completed drills).",
                            type = NotificationType.REPORT.code,
                            targetStudentId = student.id,
                            targetBatchId = student.batchId,
                            recipientUid = student.guardianUid,
                            read = false,
                            staffUids = staff,
                            authorizedUids = auth
                        )
                    )
                }
                postMessage(if (finalize) "Session finalized & Daily Training Report saved" else "Workout draft saved")
                onComplete()
            } else {
                postMessage("Workout save failed: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    // -------------------------------------------------------------------------
    // Fitness Assessments (Protocol & Unit Matched Improvement)
    // -------------------------------------------------------------------------
    fun saveFitnessAssessment(
        student: Student,
        testDate: String,
        testName: String,
        protocol: String,
        unit: String,
        measurement: Double,
        higherIsBetter: Boolean,
        observation: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val allAssessments = (assessmentsState.value as? UiState.Success)?.data.orEmpty()
            // Compare ONLY when testName, protocol, and unit match strictly!
            val prev = allAssessments
                .filter {
                    it.studentId == student.id &&
                        it.testName.equals(testName.trim(), ignoreCase = true) &&
                        it.protocol.equals(protocol.trim(), ignoreCase = true) &&
                        it.unit.equals(unit.trim(), ignoreCase = true)
                }
                .maxByOrNull { it.testDate }

            val prevVal = prev?.measurement ?: -1.0
            val improvement = if (prevVal > 0.0) {
                TimeUtils.calculateImprovementPercent(prevVal, measurement, higherIsBetter)
            } else 0.0

            val ownerUid = activeAcademyOwnerUid()
            val staff = (student.staffUids + listOf(ownerUid, currentUserId)).filter { it.isNotBlank() }.distinct()
            val auth = (student.authorizedUids + staff).filter { it.isNotBlank() }.distinct()

            val record = FitnessAssessment(
                ownerUid = ownerUid,
                studentId = student.id,
                studentCode = student.studentCode,
                studentName = student.fullName,
                batchId = student.batchId,
                batchName = student.batchName,
                coachId = currentUserId,
                coachName = currentUserName,
                testDate = testDate,
                testName = testName,
                protocol = protocol,
                unit = unit,
                measurement = measurement,
                previousResult = prevVal,
                improvementPercent = improvement,
                higherIsBetter = higherIsBetter,
                coachObservation = observation,
                guardianUid = student.guardianUid,
                staffUids = staff,
                authorizedUids = auth
            )
            val res = repository.saveFitnessAssessment(record)
            if (res.isSuccess) {
                postMessage("Assessment saved${if (prevVal > 0) " (${if (improvement >= 0) "+" else ""}$improvement%)" else " (Baseline)"}")
                onComplete()
            } else {
                postMessage("Assessment save failed: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    // -------------------------------------------------------------------------
    // Notifications
    // -------------------------------------------------------------------------
    fun sendAnnouncement(title: String, body: String, type: NotificationType, targetStudent: Student? = null) {
        viewModelScope.launch {
            val ownerUid = activeAcademyOwnerUid()
            val students = (studentsState.value as? UiState.Success)?.data.orEmpty()
            val staff = listOf(ownerUid, currentUserId).distinct()
            val authorized = if (targetStudent != null) {
                (targetStudent.authorizedUids + staff).distinct()
            } else {
                (staff + students.mapNotNull { it.guardianUid.takeIf { uid -> uid.isNotBlank() } }).distinct().take(100)
            }
            val res = repository.sendNotification(
                AcademyNotification(
                    ownerUid = ownerUid,
                    title = title,
                    body = body,
                    type = type.code,
                    targetStudentId = targetStudent?.id ?: "",
                    targetBatchId = targetStudent?.batchId ?: "",
                    recipientUid = targetStudent?.guardianUid ?: "",
                    read = false,
                    staffUids = staff,
                    authorizedUids = authorized
                )
            )
            if (res.isSuccess) postMessage("Notification sent")
            else postMessage("Failed to send notification")
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    // -------------------------------------------------------------------------
    // Real Working Exports: PDF, 10-Sheet Excel XLSX, CSV + Share Sheet
    // -------------------------------------------------------------------------
    private fun applyFilters(
        students: List<Student>,
        attendance: List<AttendanceRecord>,
        workouts: List<WorkoutLog>,
        assessments: List<FitnessAssessment>,
        filter: ExportFilter
    ): Quad<List<Student>, List<AttendanceRecord>, List<WorkoutLog>, List<FitnessAssessment>> {
        val fStudents = students.filter { s ->
            (filter.studentId.isBlank() || s.id == filter.studentId) &&
                (filter.batchId.isBlank() || s.batchId == filter.batchId)
        }
        val studentIds = fStudents.map { it.id }.toSet()

        val fAttendance = attendance.filter { a ->
            (filter.studentId.isBlank() || a.studentId == filter.studentId) &&
                (filter.batchId.isBlank() || a.batchId == filter.batchId) &&
                (filter.coachName.isBlank() || a.coachName.contains(filter.coachName, ignoreCase = true)) &&
                (filter.attendanceStatus.isBlank() || a.status == filter.attendanceStatus) &&
                (filter.dateKey.isBlank() || a.dateKey == filter.dateKey) &&
                (filter.monthPrefix.isBlank() || a.dateKey.startsWith(filter.monthPrefix)) &&
                (filter.year.isBlank() || a.dateKey.startsWith(filter.year)) &&
                (filter.batchId.isBlank() || a.studentId in studentIds || a.batchId == filter.batchId)
        }

        val fWorkouts = workouts.filter { w ->
            (filter.studentId.isBlank() || w.studentId == filter.studentId) &&
                (filter.batchId.isBlank() || w.batchId == filter.batchId) &&
                (filter.coachName.isBlank() || w.coachName.contains(filter.coachName, ignoreCase = true)) &&
                (filter.dateKey.isBlank() || w.dateKey == filter.dateKey) &&
                (filter.monthPrefix.isBlank() || w.dateKey.startsWith(filter.monthPrefix)) &&
                (filter.year.isBlank() || w.dateKey.startsWith(filter.year))
        }

        val fAssessments = assessments.filter { f ->
            (filter.studentId.isBlank() || f.studentId == filter.studentId) &&
                (filter.batchId.isBlank() || f.batchId == filter.batchId) &&
                (filter.coachName.isBlank() || f.coachName.contains(filter.coachName, ignoreCase = true)) &&
                (filter.dateKey.isBlank() || f.testDate == filter.dateKey) &&
                (filter.monthPrefix.isBlank() || f.testDate.startsWith(filter.monthPrefix)) &&
                (filter.year.isBlank() || f.testDate.startsWith(filter.year))
        }
        return Quad(fStudents, fAttendance, fWorkouts, fAssessments)
    }

    fun exportStudentPdf(context: Context, student: Student, filter: ExportFilter) {
        viewModelScope.launch {
            _isExporting.value = true
            val isMr = userPrefs.value.languageCode == "mr"
            val allAtt = (attendanceState.value as? UiState.Success)?.data.orEmpty()
            val allWk = (workoutsState.value as? UiState.Success)?.data.orEmpty()
            val allFa = (assessmentsState.value as? UiState.Success)?.data.orEmpty()
            val (_, fAtt, fWk, fFa) = applyFilters(listOf(student), allAtt, allWk, allFa, filter.copy(studentId = student.id))
            val period = filter.dateKey.ifBlank { filter.monthPrefix.ifBlank { filter.year.ifBlank { "All Time" } } }

            val result = withContext(Dispatchers.IO) {
                ReportExporter.exportIndividualStudentPdf(context, student, fAtt, fWk, fFa, period, isMr)
            }
            _isExporting.value = false
            result.onSuccess { report ->
                _generatedReports.value = listOf(report) + _generatedReports.value
                postMessage("PDF generated: ${report.file.name}")
                ReportExporter.shareFile(context, report)
            }.onFailure {
                postMessage("PDF export failed: ${it.localizedMessage}")
            }
        }
    }

    fun exportMonthlyAttendancePdf(context: Context, filter: ExportFilter) {
        viewModelScope.launch {
            _isExporting.value = true
            val isMr = userPrefs.value.languageCode == "mr"
            val students = (studentsState.value as? UiState.Success)?.data.orEmpty()
            val attendance = (attendanceState.value as? UiState.Success)?.data.orEmpty()
            val (fStu, fAtt, _, _) = applyFilters(students, attendance, emptyList(), emptyList(), filter)
            val label = filter.monthPrefix.ifBlank { TimeUtils.currentMonthPrefixIST() }

            val result = withContext(Dispatchers.IO) {
                ReportExporter.exportMonthlyAttendancePdf(context, fStu, fAtt, label, isMr)
            }
            _isExporting.value = false
            result.onSuccess { report ->
                _generatedReports.value = listOf(report) + _generatedReports.value
                postMessage("Monthly PDF generated: ${report.file.name}")
                ReportExporter.shareFile(context, report)
            }.onFailure {
                postMessage("Monthly PDF failed: ${it.localizedMessage}")
            }
        }
    }

    fun exportAcademyExcel(context: Context, filter: ExportFilter) {
        viewModelScope.launch {
            _isExporting.value = true
            val students = (studentsState.value as? UiState.Success)?.data.orEmpty()
            val coaches = (coachesState.value as? UiState.Success)?.data.orEmpty()
            val batches = (batchesState.value as? UiState.Success)?.data.orEmpty()
            val attendance = (attendanceState.value as? UiState.Success)?.data.orEmpty()
            val workouts = (workoutsState.value as? UiState.Success)?.data.orEmpty()
            val assessments = (assessmentsState.value as? UiState.Success)?.data.orEmpty()
            val (fStu, fAtt, fWk, fFa) = applyFilters(students, attendance, workouts, assessments, filter)
            val label = filter.monthPrefix.ifBlank { filter.year.ifBlank { "Complete" } }

            val result = withContext(Dispatchers.IO) {
                ReportExporter.exportCompleteAcademyXlsx(context, fStu, coaches, batches, fAtt, fWk, fFa, label)
            }
            _isExporting.value = false
            result.onSuccess { report ->
                _generatedReports.value = listOf(report) + _generatedReports.value
                postMessage("10-Sheet Excel workbook generated: ${report.file.name}")
                ReportExporter.shareFile(context, report)
            }.onFailure {
                postMessage("Excel export failed: ${it.localizedMessage}")
            }
        }
    }

    fun exportCsv(context: Context, filter: ExportFilter) {
        viewModelScope.launch {
            _isExporting.value = true
            val students = (studentsState.value as? UiState.Success)?.data.orEmpty()
            val attendance = (attendanceState.value as? UiState.Success)?.data.orEmpty()
            val (_, fAtt, _, _) = applyFilters(students, attendance, emptyList(), emptyList(), filter)
            val label = filter.monthPrefix.ifBlank { TimeUtils.todayDateKeyIST() }

            val result = withContext(Dispatchers.IO) {
                ReportExporter.exportAttendanceCsv(context, fAtt, label)
            }
            _isExporting.value = false
            result.onSuccess { report ->
                _generatedReports.value = listOf(report) + _generatedReports.value
                postMessage("CSV exported: ${report.file.name}")
                ReportExporter.shareFile(context, report)
            }.onFailure {
                postMessage("CSV export failed: ${it.localizedMessage}")
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
