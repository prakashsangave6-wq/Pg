package com.example.util

import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.Batch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

data class AttendanceSummaryStats(
    val eligibleSessions: Int,
    val presentDays: Int,
    val absentDays: Int,
    val approvedLeave: Int,
    val lateArrivals: Int,
    val holidaysExcluded: Int,
    val attendancePercentage: Double,
    val totalTrainingMinutes: Long
) {
    val totalTrainingHours: Double
        get() = (totalTrainingMinutes / 60.0)
}

object TimeUtils {
    val IST_TIMEZONE: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

    fun todayDateKeyIST(nowMs: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = IST_TIMEZONE
        }
        return sdf.format(Date(nowMs))
    }

    fun formatDateDisplayIST(dateKey: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = IST_TIMEZONE }
            val formatter = SimpleDateFormat("dd-MM-yyyy", Locale.US).apply { timeZone = IST_TIMEZONE }
            val parsed = parser.parse(dateKey)
            if (parsed != null) formatter.format(parsed) else dateKey
        } catch (_: Exception) {
            dateKey
        }
    }

    fun formatTimeIST(epochMs: Long): String {
        if (epochMs <= 0L) return "--"
        val sdf = SimpleDateFormat("hh:mm a", Locale.US).apply {
            timeZone = IST_TIMEZONE
        }
        return sdf.format(Date(epochMs))
    }

    fun currentMonthPrefixIST(nowMs: Long = System.currentTimeMillis()): String =
        todayDateKeyIST(nowMs).take(7) // YYYY-MM

    fun calculateAgeFromDob(dob: String, referenceDateKey: String = todayDateKeyIST()): Long {
        return try {
            val parts = dob.trim().split("-")
            val refParts = referenceDateKey.trim().split("-")
            if (parts.size != 3 || refParts.size != 3) return 12L
            val birthYear = parts[0].toInt()
            val birthMonth = parts[1].toInt()
            val birthDay = parts[2].toInt()
            val refYear = refParts[0].toInt()
            val refMonth = refParts[1].toInt()
            val refDay = refParts[2].toInt()
            var age = refYear - birthYear
            if (refMonth < birthMonth || (refMonth == birthMonth && refDay < birthDay)) {
                age -= 1
            }
            age.toLong().coerceIn(4L, 60L)
        } catch (_: Exception) {
            12L
        }
    }

    fun calculateDurationMinutes(checkInEpochMs: Long, checkOutEpochMs: Long): Long {
        if (checkInEpochMs <= 0L || checkOutEpochMs <= 0L) return 0L
        if (checkOutEpochMs < checkInEpochMs) return -1L
        val diffMs = checkOutEpochMs - checkInEpochMs
        return (diffMs / 60_000L).coerceAtMost(1440L)
    }

    fun formatDurationHoursMinutes(totalMinutes: Long, isMarathi: Boolean = false): String {
        val safe = totalMinutes.coerceAtLeast(0L)
        val hours = safe / 60L
        val mins = safe % 60L
        return if (isMarathi) {
            when {
                hours > 0 && mins > 0 -> "$hours तास $mins मिनिटे"
                hours > 0 -> "$hours तास"
                else -> "$mins मिनिटे"
            }
        } else {
            when {
                hours > 0 && mins > 0 -> "$hours Hour${if (hours == 1L) "" else "s"} $mins Min"
                hours > 0 -> "$hours Hour${if (hours == 1L) "" else "s"}"
                else -> "$mins Min"
            }
        }
    }

    fun attendanceDocId(studentId: String, dateKey: String): String {
        val safeStudent = studentId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val safeDate = dateKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return "${safeStudent}_${safeDate}"
    }

    fun generateStudentCode(existingCount: Int, nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance(IST_TIMEZONE).apply { timeInMillis = nowMs }
        val year = cal.get(Calendar.YEAR)
        val seq = (existingCount + 1).toString().padStart(3, '0')
        return "PG-$year-$seq"
    }

    fun calculateAttendanceStats(records: List<AttendanceRecord>): AttendanceSummaryStats {
        var present = 0
        var late = 0
        var absent = 0
        var leave = 0
        var holidays = 0
        var totalMins = 0L

        records.forEach { rec ->
            when (AttendanceStatus.from(rec.status)) {
                AttendanceStatus.PRESENT -> {
                    present++
                    totalMins += rec.durationMinutes.coerceAtLeast(0L)
                }
                AttendanceStatus.LATE -> {
                    late++
                    totalMins += rec.durationMinutes.coerceAtLeast(0L)
                }
                AttendanceStatus.ABSENT -> absent++
                AttendanceStatus.LEAVE -> leave++
                AttendanceStatus.HOLIDAY -> holidays++
            }
        }

        // Eligible scheduled sessions exclude holidays/no-session entries
        val eligible = present + late + absent + leave
        val attended = present + late
        val pct = if (eligible > 0) {
            ((attended.toDouble() / eligible.toDouble()) * 1000.0).roundToInt() / 10.0
        } else {
            0.0
        }

        return AttendanceSummaryStats(
            eligibleSessions = eligible,
            presentDays = present,
            absentDays = absent,
            approvedLeave = leave,
            lateArrivals = late,
            holidaysExcluded = holidays,
            attendancePercentage = pct,
            totalTrainingMinutes = totalMins
        )
    }

    fun calculateImprovementPercent(
        previousResult: Double,
        currentResult: Double,
        higherIsBetter: Boolean
    ): Double {
        if (previousResult <= 0.0 || currentResult < 0.0) return 0.0
        val raw = if (higherIsBetter) {
            ((currentResult - previousResult) / abs(previousResult)) * 100.0
        } else {
            ((previousResult - currentResult) / abs(previousResult)) * 100.0
        }
        return (raw * 100.0).roundToInt() / 100.0
    }

    fun parseTimeToMinutes(hhmm: String): Int {
        val clean = hhmm.trim().uppercase(Locale.US)
        return try {
            val isPm = clean.endsWith("PM")
            val isAm = clean.endsWith("AM")
            val core = clean.replace("AM", "").replace("PM", "").trim()
            val parts = core.split(":")
            var h = parts[0].toInt()
            val m = if (parts.size > 1) parts[1].toInt() else 0
            if (isPm && h < 12) h += 12
            if (isAm && h == 12) h = 0
            (h * 60) + m
        } catch (_: Exception) {
            -1
        }
    }

    fun hasCoachScheduleConflict(
        existingBatches: List<Batch>,
        coachId: String,
        trainingDays: List<String>,
        startTime: String,
        endTime: String,
        excludeBatchId: String? = null
    ): Batch? {
        if (coachId.isBlank()) return null
        val newStart = parseTimeToMinutes(startTime)
        val newEnd = parseTimeToMinutes(endTime)
        if (newStart < 0 || newEnd <= newStart) return null
        val newDaysSet = trainingDays.map { it.lowercase(Locale.US) }.toSet()

        return existingBatches.firstOrNull { batch ->
            batch.id != excludeBatchId &&
                batch.status == "ACTIVE" &&
                batch.coachId == coachId &&
                batch.trainingDays.any { it.lowercase(Locale.US) in newDaysSet } &&
                run {
                    val bStart = parseTimeToMinutes(batch.startTime)
                    val bEnd = parseTimeToMinutes(batch.endTime)
                    bStart >= 0 && bEnd > bStart && (newStart < bEnd && newEnd > bStart)
                }
        }
    }
}
