package com.example

import com.example.localization.EnglishStrings
import com.example.localization.MarathiStrings
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.Batch
import com.example.model.CricketDrills
import com.example.util.TimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun ageCalculationFromDob_accountsForBirthdayPassing() {
        assertEquals(14L, TimeUtils.calculateAgeFromDob("2012-03-15", referenceDateKey = "2026-12-04"))
        assertEquals(13L, TimeUtils.calculateAgeFromDob("2012-12-20", referenceDateKey = "2026-12-04"))
    }

    @Test
    fun attendanceDuration_calculatesCorrectlyAndRejectsReverseTimes() {
        val checkIn = 1_764_810_000_000L
        val checkOutValid = checkIn + (105L * 60_000L) // 1 hr 45 mins
        val checkOutInvalid = checkIn - (10L * 60_000L)

        assertEquals(105L, TimeUtils.calculateDurationMinutes(checkIn, checkOutValid))
        assertEquals("1 Hour 45 Min", TimeUtils.formatDurationHoursMinutes(105L, isMarathi = false))
        assertEquals("1 तास 45 मिनिटे", TimeUtils.formatDurationHoursMinutes(105L, isMarathi = true))
        assertEquals(-1L, TimeUtils.calculateDurationMinutes(checkIn, checkOutInvalid))
    }

    @Test
    fun attendancePercentage_excludesHolidaysFromEligibleSessions() {
        val records = listOf(
            AttendanceRecord(id = "1", status = AttendanceStatus.PRESENT.code, durationMinutes = 90),
            AttendanceRecord(id = "2", status = AttendanceStatus.LATE.code, durationMinutes = 75),
            AttendanceRecord(id = "3", status = AttendanceStatus.ABSENT.code, durationMinutes = 0),
            AttendanceRecord(id = "4", status = AttendanceStatus.LEAVE.code, durationMinutes = 0),
            AttendanceRecord(id = "5", status = AttendanceStatus.HOLIDAY.code, durationMinutes = 0),
            AttendanceRecord(id = "6", status = AttendanceStatus.HOLIDAY.code, durationMinutes = 0)
        )
        val stats = TimeUtils.calculateAttendanceStats(records)
        assertEquals(4, stats.eligibleSessions)
        assertEquals(2, stats.holidaysExcluded)
        assertEquals(1, stats.presentDays)
        assertEquals(1, stats.lateArrivals)
        assertEquals(1, stats.absentDays)
        assertEquals(1, stats.approvedLeave)
        assertEquals(50.0, stats.attendancePercentage, 0.01)
        assertEquals(165L, stats.totalTrainingMinutes)
    }

    @Test
    fun attendanceDocId_isDeterministicToPreventDuplicateCheckIns() {
        val id1 = TimeUtils.attendanceDocId("stu-001", "2026-12-04")
        val id2 = TimeUtils.attendanceDocId("stu-001", "2026-12-04")
        assertEquals("stu-001_2026-12-04", id1)
        assertEquals(id1, id2)
    }

    @Test
    fun fitnessImprovement_respectsDirectionHigherOrLowerIsBetter() {
        // Vertical jump: 40cm -> 46cm (+15%)
        assertEquals(15.0, TimeUtils.calculateImprovementPercent(40.0, 46.0, higherIsBetter = true), 0.01)
        // 20m Sprint: 3.50s -> 3.15s (+10% faster)
        assertEquals(10.0, TimeUtils.calculateImprovementPercent(3.50, 3.15, higherIsBetter = false), 0.01)
        // 20m Sprint slower: 3.00s -> 3.30s (-10%)
        assertEquals(-10.0, TimeUtils.calculateImprovementPercent(3.00, 3.30, higherIsBetter = false), 0.01)
    }

    @Test
    fun coachScheduleConflict_detectsOverlappingBatchAndAllowsNonOverlapping() {
        val existing = listOf(
            Batch(
                id = "b1",
                batchName = "Morning U-16",
                coachId = "coach_1",
                trainingDays = listOf("Mon", "Wed", "Fri"),
                startTime = "06:30",
                endTime = "08:30",
                status = "ACTIVE"
            )
        )
        val conflict = TimeUtils.hasCoachScheduleConflict(
            existingBatches = existing,
            coachId = "coach_1",
            trainingDays = listOf("Wed", "Sat"),
            startTime = "08:00",
            endTime = "09:30"
        )
        assertNotNull(conflict)
        assertEquals("b1", conflict?.id)

        val nonConflict = TimeUtils.hasCoachScheduleConflict(
            existingBatches = existing,
            coachId = "coach_1",
            trainingDays = listOf("Tue", "Thu"),
            startTime = "06:30",
            endTime = "08:30"
        )
        assertNull(nonConflict)
    }

    @Test
    fun cricketDrillsAndBilingualStrings_areComplete() {
        assertEquals(18, CricketDrills.sampleDrills.size)
        assertEquals(12, CricketDrills.fitnessTestSpecs.size)
        assertEquals("P&G Academy 360°", EnglishStrings.appName)
        assertTrue(MarathiStrings.appName.contains("360°"))
        assertTrue(MarathiStrings.navDashboard.isNotBlank())
    }
}
