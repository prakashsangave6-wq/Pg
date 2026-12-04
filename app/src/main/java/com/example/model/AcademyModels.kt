package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val code: String) {
    SUPER_ADMIN("SUPER_ADMIN"),
    COACH("COACH"),
    PARENT("PARENT");

    companion object {
        fun from(raw: String?): UserRole =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: PARENT
    }
}

enum class CricketRole(val code: String, val labelEn: String, val labelMr: String) {
    BATSMAN("BATSMAN", "Batsman", "फलंदाज"),
    BOWLER("BOWLER", "Bowler", "गोलंदाज"),
    ALL_ROUNDER("ALL_ROUNDER", "All-Rounder", "अष्टपैलू"),
    WICKETKEEPER("WICKETKEEPER", "Wicketkeeper", "यष्टीरक्षक");

    companion object {
        fun from(raw: String?): CricketRole =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: ALL_ROUNDER
    }
}

enum class AdmissionStatus(val code: String, val labelEn: String, val labelMr: String) {
    ACTIVE("ACTIVE", "Active", "सक्रिय"),
    INACTIVE("INACTIVE", "Inactive", "निष्क्रिय"),
    COMPLETED("COMPLETED", "Completed", "पूर्ण");

    companion object {
        fun from(raw: String?): AdmissionStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class AttendanceStatus(val code: String, val labelEn: String, val labelMr: String) {
    PRESENT("PRESENT", "Present", "उपस्थित"),
    ABSENT("ABSENT", "Absent", "अनुपस्थित"),
    LEAVE("LEAVE", "Leave", "रजा"),
    HOLIDAY("HOLIDAY", "Holiday / No Session", "सुट्टी / सत्र नाही"),
    LATE("LATE", "Late Arrival", "उशिरा आगमन");

    companion object {
        fun from(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: PRESENT
    }
}

enum class ExerciseCompletion(val code: String, val labelEn: String, val labelMr: String) {
    COMPLETED("COMPLETED", "Completed", "पूर्ण"),
    PARTIAL("PARTIAL", "Partially Completed", "अंशतः पूर्ण"),
    SKIPPED("SKIPPED", "Skipped", "वगळले");

    companion object {
        fun from(raw: String?): ExerciseCompletion =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: COMPLETED
    }
}

enum class NotificationType(val code: String, val labelEn: String, val labelMr: String) {
    REMINDER("REMINDER", "Training Reminder", "प्रशिक्षण स्मरणपत्र"),
    ATTENDANCE("ATTENDANCE", "Attendance Recorded", "उपस्थिती नोंद"),
    MISSED_SESSION("MISSED_SESSION", "Missed Session", "चुकलेले सत्र"),
    ASSESSMENT("ASSESSMENT", "Upcoming Assessment", "आगामी चाचणी"),
    REPORT("REPORT", "New Report Available", "नवीन अहवाल"),
    COACH_UPDATE("COACH_UPDATE", "Coach Update", "प्रशिक्षक अपडेट"),
    ANNOUNCEMENT("ANNOUNCEMENT", "Academy Announcement", "अ‍ॅकॅडमी घोषणा");

    companion object {
        fun from(raw: String?): NotificationType =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: ANNOUNCEMENT
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRole.PARENT.code,
    val languageCode: String = "en",
    val darkTheme: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val academyOwnerUid: String = "",
    val linkedStudentIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("displayName", displayName.ifBlank { "Academy Member" }.take(120))
        put("email", email.take(160))
        if (phone.isNotBlank()) put("phone", phone.take(30))
        put("role", UserRole.from(role).code)
        put("languageCode", if (languageCode == "mr") "mr" else "en")
        put("darkTheme", darkTheme)
        put("notificationsEnabled", notificationsEnabled)
        put("academyOwnerUid", academyOwnerUid.take(128))
        put("linkedStudentIds", linkedStudentIds.take(20))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class AcademySettings(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val academyName: String = "P&G Academy 360°",
    val companyName: String = "Priya Geet Cricket Coach Pvt. Ltd.",
    val subtitle: String = "Cricket Strength & Conditioning Academy",
    val timezone: String = "Asia/Kolkata",
    val holidays: List<String> = emptyList(),
    val dataRetentionDays: Long = 1095L,
    val consentPolicyVersion: String = "v1.0",
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "ownerUid" to ownerUid,
        "academyName" to academyName.take(120),
        "companyName" to companyName.take(160),
        "subtitle" to subtitle.take(160),
        "timezone" to timezone.take(60),
        "holidays" to holidays.take(60),
        "dataRetentionDays" to dataRetentionDays.coerceIn(30L, 3650L),
        "consentPolicyVersion" to consentPolicyVersion.take(40),
        "authorizedUids" to authorizedUids.distinct().take(100),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Coach(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val coachUid: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val specialization: String = "",
    val qualification: String = "",
    val assignedBatchIds: List<String> = emptyList(),
    val status: String = "ACTIVE",
    val staffUids: List<String> = emptyList(),
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("ownerUid", ownerUid)
        if (coachUid.isNotBlank()) put("coachUid", coachUid.take(128))
        put("fullName", fullName.trim().take(120))
        put("email", email.trim().take(160))
        put("phone", phone.trim().take(30))
        put("specialization", specialization.trim().take(120))
        if (qualification.isNotBlank()) put("qualification", qualification.trim().take(160))
        put("assignedBatchIds", assignedBatchIds.distinct().take(30))
        put("status", if (status == "INACTIVE") "INACTIVE" else "ACTIVE")
        put("staffUids", staffUids.distinct().take(50))
        put("authorizedUids", authorizedUids.distinct().take(100))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class Batch(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val batchName: String = "",
    val ageGroup: String = "",
    val capacity: Long = 20L,
    val coachId: String = "",
    val coachName: String = "",
    val coachUid: String = "",
    val trainingDays: List<String> = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat"),
    val startTime: String = "06:30",
    val endTime: String = "08:15",
    val status: String = "ACTIVE",
    val staffUids: List<String> = emptyList(),
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("ownerUid", ownerUid)
        put("batchName", batchName.trim().take(120))
        put("ageGroup", ageGroup.trim().ifBlank { "Open" }.take(60))
        put("capacity", capacity.coerceIn(1L, 200L))
        put("coachId", coachId.take(128))
        put("coachName", coachName.trim().take(120))
        if (coachUid.isNotBlank()) put("coachUid", coachUid.take(128))
        put("trainingDays", trainingDays.distinct().take(7))
        put("startTime", startTime.trim().take(20))
        put("endTime", endTime.trim().take(20))
        put("status", if (status == "INACTIVE") "INACTIVE" else "ACTIVE")
        put("staffUids", staffUids.distinct().take(50))
        put("authorizedUids", authorizedUids.distinct().take(100))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val studentCode: String = "",
    val fullName: String = "",
    val photoPath: String = "",
    val dob: String = "",
    val age: Long = 12L,
    val gender: String = "",
    val admissionDate: String = "",
    val batchId: String = "",
    val batchName: String = "",
    val trainingSchedule: String = "",
    val studentMobile: String = "",
    val guardianName: String = "",
    val guardianContact: String = "",
    val guardianEmail: String = "",
    val emergencyContact: String = "",
    val address: String = "",
    val schoolName: String = "",
    val cricketRole: String = CricketRole.ALL_ROUNDER.code,
    val battingHand: String = "Right-Handed",
    val bowlingStyle: String = "Right-Arm Medium",
    val trainingGoal: String = "",
    val trainingRestrictions: String = "",
    val guardianConsentSigned: Boolean = false,
    val consentSummary: String = "",
    val admissionStatus: String = AdmissionStatus.ACTIVE.code,
    val guardianUid: String = "",
    val coachUid: String = "",
    val staffUids: List<String> = emptyList(),
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("ownerUid", ownerUid)
        put("studentCode", studentCode.trim().take(40))
        put("fullName", fullName.trim().take(120))
        if (photoPath.isNotBlank()) put("photoPath", photoPath.take(500))
        put("dob", dob.trim().take(20))
        put("age", age.coerceIn(4L, 60L))
        if (gender.isNotBlank()) put("gender", gender.trim().take(30))
        put("admissionDate", admissionDate.trim().take(20))
        put("batchId", batchId.take(128))
        put("batchName", batchName.trim().take(120))
        if (trainingSchedule.isNotBlank()) put("trainingSchedule", trainingSchedule.trim().take(120))
        if (studentMobile.isNotBlank()) put("studentMobile", studentMobile.trim().take(30))
        put("guardianName", guardianName.trim().take(120))
        put("guardianContact", guardianContact.trim().take(30))
        if (guardianEmail.isNotBlank()) put("guardianEmail", guardianEmail.trim().take(160))
        put("emergencyContact", emergencyContact.trim().take(30))
        if (address.isNotBlank()) put("address", address.trim().take(300))
        if (schoolName.isNotBlank()) put("schoolName", schoolName.trim().take(140))
        put("cricketRole", CricketRole.from(cricketRole).code)
        put("battingHand", battingHand.trim().take(40))
        put("bowlingStyle", bowlingStyle.trim().take(80))
        if (trainingGoal.isNotBlank()) put("trainingGoal", trainingGoal.trim().take(300))
        if (trainingRestrictions.isNotBlank()) put("trainingRestrictions", trainingRestrictions.trim().take(400))
        put("guardianConsentSigned", guardianConsentSigned)
        if (consentSummary.isNotBlank()) put("consentSummary", consentSummary.trim().take(300))
        put("admissionStatus", AdmissionStatus.from(admissionStatus).code)
        if (guardianUid.isNotBlank()) put("guardianUid", guardianUid.take(128))
        if (coachUid.isNotBlank()) put("coachUid", coachUid.take(128))
        put("staffUids", staffUids.distinct().take(50))
        put("authorizedUids", authorizedUids.distinct().take(100))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val studentId: String = "",
    val studentCode: String = "",
    val studentName: String = "",
    val batchId: String = "",
    val batchName: String = "",
    val coachId: String = "",
    val coachName: String = "",
    val dateKey: String = "",
    val status: String = AttendanceStatus.PRESENT.code,
    val checkInEpochMs: Long = 0L,
    val checkOutEpochMs: Long = 0L,
    val checkInDisplay: String = "",
    val checkOutDisplay: String = "",
    val durationMinutes: Long = 0L,
    val remarks: String = "",
    val correctionReason: String = "",
    val correctedByUid: String = "",
    val guardianUid: String = "",
    val staffUids: List<String> = emptyList(),
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("ownerUid", ownerUid)
        put("studentId", studentId.take(128))
        put("studentCode", studentCode.take(40))
        put("studentName", studentName.trim().take(120))
        put("batchId", batchId.take(128))
        put("batchName", batchName.trim().take(120))
        if (coachId.isNotBlank()) put("coachId", coachId.take(128))
        put("coachName", coachName.trim().take(120))
        put("dateKey", dateKey.take(10))
        put("status", AttendanceStatus.from(status).code)
        put("checkInEpochMs", checkInEpochMs.coerceAtLeast(0L))
        put("checkOutEpochMs", checkOutEpochMs.coerceAtLeast(0L))
        if (checkInDisplay.isNotBlank()) put("checkInDisplay", checkInDisplay.take(30))
        if (checkOutDisplay.isNotBlank()) put("checkOutDisplay", checkOutDisplay.take(30))
        put("durationMinutes", durationMinutes.coerceIn(0L, 1440L))
        if (remarks.isNotBlank()) put("remarks", remarks.trim().take(400))
        if (correctionReason.isNotBlank()) put("correctionReason", correctionReason.trim().take(400))
        if (correctedByUid.isNotBlank()) put("correctedByUid", correctedByUid.take(128))
        if (guardianUid.isNotBlank()) put("guardianUid", guardianUid.take(128))
        put("staffUids", staffUids.distinct().take(50))
        put("authorizedUids", authorizedUids.distinct().take(100))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class ExerciseEntry(
    val name: String = "",
    val category: String = "Strength Training",
    val sets: Long = 3L,
    val reps: Long = 10L,
    val weightKg: Double = 0.0,
    val durationSec: Long = 0L,
    val distanceM: Double = 0.0,
    val restSec: Long = 60L,
    val rpe: Long = 6L,
    val completionStatus: String = ExerciseCompletion.COMPLETED.code,
    val coachNotes: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(120),
        "category" to category.trim().take(80),
        "sets" to sets.coerceIn(0L, 50L),
        "reps" to reps.coerceIn(0L, 500L),
        "weightKg" to weightKg.coerceIn(0.0, 500.0),
        "durationSec" to durationSec.coerceIn(0L, 7200L),
        "distanceM" to distanceM.coerceIn(0.0, 20000.0),
        "restSec" to restSec.coerceIn(0L, 1200L),
        "rpe" to rpe.coerceIn(1L, 10L),
        "completionStatus" to ExerciseCompletion.from(completionStatus).code,
        "coachNotes" to coachNotes.trim().take(300)
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): ExerciseEntry = ExerciseEntry(
            name = map["name"] as? String ?: "",
            category = map["category"] as? String ?: "Strength Training",
            sets = (map["sets"] as? Number)?.toLong() ?: 0L,
            reps = (map["reps"] as? Number)?.toLong() ?: 0L,
            weightKg = (map["weightKg"] as? Number)?.toDouble() ?: 0.0,
            durationSec = (map["durationSec"] as? Number)?.toLong() ?: 0L,
            distanceM = (map["distanceM"] as? Number)?.toDouble() ?: 0.0,
            restSec = (map["restSec"] as? Number)?.toLong() ?: 60L,
            rpe = (map["rpe"] as? Number)?.toLong() ?: 6L,
            completionStatus = map["completionStatus"] as? String ?: ExerciseCompletion.COMPLETED.code,
            coachNotes = map["coachNotes"] as? String ?: ""
        )
    }
}

@Keep
@IgnoreExtraProperties
data class WorkoutTemplate(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val objective: String = "",
    val ageGroup: String = "",
    val category: String = "",
    val exercises: List<Map<String, Any>> = emptyList(),
    val staffUids: List<String> = emptyList(),
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedExercises(): List<ExerciseEntry> = exercises.map { ExerciseEntry.fromMap(it) }

    fun toCreateMap(): Map<String, Any> = mapOf(
        "ownerUid" to ownerUid,
        "name" to name.trim().take(120),
        "objective" to objective.trim().take(240),
        "ageGroup" to ageGroup.trim().take(60),
        "category" to category.trim().take(80),
        "exercises" to exercises.take(30),
        "staffUids" to staffUids.distinct().take(50),
        "authorizedUids" to authorizedUids.distinct().take(100),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class WorkoutLog(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val studentId: String = "",
    val studentCode: String = "",
    val studentName: String = "",
    val studentAge: Long = 14L,
    val batchId: String = "",
    val batchName: String = "",
    val coachId: String = "",
    val coachName: String = "",
    val dateKey: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val durationMinutes: Long = 60L,
    val sessionObjective: String = "",
    val warmupNotes: String = "",
    val cooldownNotes: String = "",
    val recoveryNotes: String = "",
    val exercises: List<Map<String, Any>> = emptyList(),
    val effortRating: Long = 6L,
    val coachComments: String = "",
    val nextSessionRecommendations: String = "",
    val completedCount: Long = 0L,
    val missedCount: Long = 0L,
    val finalized: Boolean = false,
    val finalizedByUid: String = "",
    val correctionReason: String = "",
    val guardianUid: String = "",
    val staffUids: List<String> = emptyList(),
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedExercises(): List<ExerciseEntry> = exercises.map { ExerciseEntry.fromMap(it) }

    fun toCreateMap(): Map<String, Any> = buildMap {
        put("ownerUid", ownerUid)
        put("studentId", studentId.take(128))
        put("studentCode", studentCode.take(40))
        put("studentName", studentName.trim().take(120))
        put("studentAge", studentAge.coerceIn(4L, 60L))
        put("batchId", batchId.take(128))
        put("batchName", batchName.trim().take(120))
        if (coachId.isNotBlank()) put("coachId", coachId.take(128))
        put("coachName", coachName.trim().take(120))
        put("dateKey", dateKey.take(10))
        put("startTime", startTime.trim().take(30))
        put("endTime", endTime.trim().take(30))
        put("durationMinutes", durationMinutes.coerceIn(0L, 600L))
        put("sessionObjective", sessionObjective.trim().take(300))
        if (warmupNotes.isNotBlank()) put("warmupNotes", warmupNotes.trim().take(500))
        if (cooldownNotes.isNotBlank()) put("cooldownNotes", cooldownNotes.trim().take(500))
        if (recoveryNotes.isNotBlank()) put("recoveryNotes", recoveryNotes.trim().take(500))
        put("exercises", exercises.take(30))
        put("effortRating", effortRating.coerceIn(1L, 10L))
        if (coachComments.isNotBlank()) put("coachComments", coachComments.trim().take(1000))
        if (nextSessionRecommendations.isNotBlank()) put("nextSessionRecommendations", nextSessionRecommendations.trim().take(800))
        put("completedCount", completedCount.coerceIn(0L, 30L))
        put("missedCount", missedCount.coerceIn(0L, 30L))
        put("finalized", finalized)
        if (finalizedByUid.isNotBlank()) put("finalizedByUid", finalizedByUid.take(128))
        if (correctionReason.isNotBlank()) put("correctionReason", correctionReason.trim().take(400))
        if (guardianUid.isNotBlank()) put("guardianUid", guardianUid.take(128))
        put("staffUids", staffUids.distinct().take(50))
        put("authorizedUids", authorizedUids.distinct().take(100))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class FitnessAssessment(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val studentId: String = "",
    val studentCode: String = "",
    val studentName: String = "",
    val batchId: String = "",
    val batchName: String = "",
    val coachId: String = "",
    val coachName: String = "",
    val testDate: String = "",
    val testName: String = "",
    val protocol: String = "",
    val unit: String = "",
    val measurement: Double = 0.0,
    val previousResult: Double = -1.0,
    val improvementPercent: Double = 0.0,
    val higherIsBetter: Boolean = true,
    val coachObservation: String = "",
    val guardianUid: String = "",
    val staffUids: List<String> = emptyList(),
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("ownerUid", ownerUid)
        put("studentId", studentId.take(128))
        put("studentCode", studentCode.take(40))
        put("studentName", studentName.trim().take(120))
        put("batchId", batchId.take(128))
        put("batchName", batchName.trim().take(120))
        if (coachId.isNotBlank()) put("coachId", coachId.take(128))
        put("coachName", coachName.trim().take(120))
        put("testDate", testDate.take(10))
        put("testName", testName.trim().take(120))
        put("protocol", protocol.trim().take(160))
        put("unit", unit.trim().take(30))
        put("measurement", measurement.coerceIn(0.0, 100000.0))
        put("previousResult", previousResult.coerceIn(-1.0, 100000.0))
        put("improvementPercent", improvementPercent.coerceIn(-1000.0, 10000.0))
        put("higherIsBetter", higherIsBetter)
        if (coachObservation.isNotBlank()) put("coachObservation", coachObservation.trim().take(800))
        if (guardianUid.isNotBlank()) put("guardianUid", guardianUid.take(128))
        put("staffUids", staffUids.distinct().take(50))
        put("authorizedUids", authorizedUids.distinct().take(100))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class AcademyNotification(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = NotificationType.ANNOUNCEMENT.code,
    val targetStudentId: String = "",
    val targetBatchId: String = "",
    val recipientUid: String = "",
    val read: Boolean = false,
    val staffUids: List<String> = emptyList(),
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("ownerUid", ownerUid)
        put("title", title.trim().take(140))
        put("body", body.trim().take(600))
        put("type", NotificationType.from(type).code)
        if (targetStudentId.isNotBlank()) put("targetStudentId", targetStudentId.take(128))
        if (targetBatchId.isNotBlank()) put("targetBatchId", targetBatchId.take(128))
        if (recipientUid.isNotBlank()) put("recipientUid", recipientUid.take(128))
        put("read", read)
        put("staffUids", staffUids.distinct().take(50))
        put("authorizedUids", authorizedUids.distinct().take(100))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val action: String = "",
    val entityType: String = "",
    val entityId: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = UserRole.COACH.code,
    val reason: String = "",
    val summary: String = "",
    val staffUids: List<String> = emptyList(),
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "ownerUid" to ownerUid,
        "action" to action.trim().take(80),
        "entityType" to entityType.trim().take(60),
        "entityId" to entityId.trim().take(128),
        "actorUid" to actorUid.take(128),
        "actorName" to actorName.trim().ifBlank { "Staff" }.take(120),
        "actorRole" to UserRole.from(actorRole).code,
        "reason" to reason.trim().ifBlank { "Standard record" }.take(400),
        "summary" to summary.trim().take(500),
        "staffUids" to staffUids.distinct().take(50),
        "authorizedUids" to authorizedUids.distinct().take(100),
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ConsentRecord(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val guardianName: String = "",
    val guardianContact: String = "",
    val consentVersion: String = "v1.0",
    val photoConsent: Boolean = false,
    val dataProcessingConsent: Boolean = true,
    val healthNotesConsent: Boolean = false,
    val consentDate: String = "",
    val guardianUid: String = "",
    val staffUids: List<String> = emptyList(),
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("ownerUid", ownerUid)
        put("studentId", studentId.take(128))
        put("studentName", studentName.trim().take(120))
        put("guardianName", guardianName.trim().take(120))
        put("guardianContact", guardianContact.trim().take(30))
        put("consentVersion", consentVersion.take(40))
        put("photoConsent", photoConsent)
        put("dataProcessingConsent", dataProcessingConsent)
        put("healthNotesConsent", healthNotesConsent)
        put("consentDate", consentDate.take(20))
        if (guardianUid.isNotBlank()) put("guardianUid", guardianUid.take(128))
        put("staffUids", staffUids.distinct().take(50))
        put("authorizedUids", authorizedUids.distinct().take(100))
        put("createdAt", FieldValue.serverTimestamp())
    }
}
