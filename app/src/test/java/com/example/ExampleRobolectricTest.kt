package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.export.ReportExporter
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.Batch
import com.example.model.Coach
import com.example.model.ExerciseEntry
import com.example.model.FitnessAssessment
import com.example.model.Student
import com.example.model.WorkoutLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.zip.ZipFile

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private fun sampleStudent(): Student = Student(
        id = "stu_1",
        studentCode = "PG-2026-001",
        fullName = "राहुल पाटील (Rahul Patil)",
        dob = "2012-05-14",
        age = 14,
        batchId = "batch_1",
        batchName = "Morning U-16 S&C",
        trainingSchedule = "Mon/Wed/Fri 06:30 - 08:15",
        guardianName = "सुनील पाटील",
        guardianContact = "9822001122",
        cricketRole = "ALL_ROUNDER",
        battingHand = "Right-Hand",
        bowlingStyle = "Right-Arm Medium",
        trainingGoal = "Sprint speed & bowling core stability",
        admissionStatus = "ACTIVE",
        guardianConsentSigned = true
    )

    private fun sampleAttendance(): List<AttendanceRecord> = listOf(
        AttendanceRecord(
            id = "stu_1_2026-12-04",
            studentId = "stu_1",
            studentCode = "PG-2026-001",
            studentName = "राहुल पाटील (Rahul Patil)",
            batchId = "batch_1",
            batchName = "Morning U-16 S&C",
            coachName = "Coach Geet",
            dateKey = "2026-12-04",
            status = AttendanceStatus.PRESENT.code,
            checkInEpochMs = 1_764_810_000_000L,
            checkOutEpochMs = 1_764_816_300_000L,
            durationMinutes = 105L,
            remarks = "Full effort in agility drills"
        )
    )

    private fun sampleWorkouts(): List<WorkoutLog> = listOf(
        WorkoutLog(
            id = "wk_1",
            studentId = "stu_1",
            studentCode = "PG-2026-001",
            studentName = "राहुल पाटील (Rahul Patil)",
            studentAge = 14,
            batchId = "batch_1",
            batchName = "Morning U-16 S&C",
            coachName = "Coach Geet",
            dateKey = "2026-12-04",
            startTime = "06:30",
            endTime = "08:00",
            durationMinutes = 90,
            sessionObjective = "Speed & Core Power",
            exercises = listOf(
                ExerciseEntry(
                    name = "Agility Ladder Footwork",
                    category = "Agility Training",
                    sets = 4,
                    reps = 2,
                    weightKg = 0.0,
                    durationSec = 30,
                    restSec = 45,
                    completionStatus = "COMPLETED",
                    rpe = 8
                ).toMap()
            ),
            effortRating = 9,
            completedCount = 1,
            missedCount = 0,
            finalized = true
        )
    )

    private fun sampleAssessments(): List<FitnessAssessment> = listOf(
        FitnessAssessment(
            id = "fa_1",
            studentId = "stu_1",
            studentCode = "PG-2026-001",
            studentName = "राहुल पाटील (Rahul Patil)",
            batchId = "batch_1",
            batchName = "Morning U-16 S&C",
            coachName = "Coach Geet",
            testDate = "2026-12-04",
            testName = "20m Sprint",
            protocol = "Electronic Gate 20m",
            unit = "sec",
            measurement = 3.15,
            previousResult = 3.50,
            improvementPercent = 10.0,
            higherIsBetter = false,
            coachObservation = "Faster first-step acceleration"
        )
    )

    @Test
    fun readAppNameStringResource() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("P&G Academy 360°", appName)
    }

    @Test
    fun bundledUnicodeFont_drawables_andFirebaseDatabaseId_resolveCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbId = context.getString(R.string.firestore_database_id)
        assertTrue("Expected provisioned Firestore database ID", dbId.startsWith("ai-studio-android-"))

        val fontRes = context.resources.getResourceName(R.font.noto_sans_devanagari)
        assertTrue("Expected bundled Devanagari font resource", fontRes.endsWith("noto_sans_devanagari"))

        val logoRes = context.resources.getResourceName(R.drawable.img_pg_icon_fg_1796381052294)
        assertTrue("Expected P&G crest drawable", logoRes.contains("img_pg_icon_fg"))

        val heroRes = context.resources.getResourceName(R.drawable.img_academy_hero_1796381053001)
        assertTrue("Expected academy hero banner drawable", heroRes.contains("img_academy_hero"))
    }

    @Test
    fun exportCompleteAcademyXlsx_generatesAllTenSheetsWithMarathiUnicode() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val res = ReportExporter.exportCompleteAcademyXlsx(
            context = context,
            students = listOf(sampleStudent()),
            coaches = listOf(Coach(id = "c1", fullName = "Coach Geet", specialization = "Cricket S&C")),
            batches = listOf(Batch(id = "batch_1", batchName = "Morning U-16 S&C", coachName = "Coach Geet")),
            attendance = sampleAttendance(),
            workouts = sampleWorkouts(),
            assessments = sampleAssessments(),
            periodLabel = "2026-12"
        )
        assertTrue("XLSX export should succeed", res.isSuccess)
        val file = res.getOrThrow().file
        assertTrue("XLSX file should exist", file.exists())

        ZipFile(file).use { zip ->
            for (sheetNum in 1..10) {
                val entry = zip.getEntry("xl/worksheets/sheet$sheetNum.xml")
                assertTrue("Expected worksheet sheet$sheetNum.xml inside XLSX", entry != null)
            }
            val studentMasterXml = zip.getInputStream(zip.getEntry("xl/worksheets/sheet2.xml"))
                .bufferedReader(Charsets.UTF_8)
                .readText()
            assertTrue("Expected Marathi Devanagari student name in sheet2.xml", studentMasterXml.contains("राहुल पाटील"))
        }
    }

    @Test
    fun exportAttendanceCsv_containsUtf8BomAndMarathiText() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val res = ReportExporter.exportAttendanceCsv(
            context = context,
            attendance = sampleAttendance(),
            label = "2026-12"
        )
        assertTrue("CSV export should succeed", res.isSuccess)
        val bytes = res.getOrThrow().file.readBytes()
        // UTF-8 BOM: EF BB BF
        assertEquals(0xEF.toByte(), bytes[0])
        assertEquals(0xBB.toByte(), bytes[1])
        assertEquals(0xBF.toByte(), bytes[2])
        val text = String(bytes, Charsets.UTF_8)
        assertTrue("Expected Marathi text in CSV", text.contains("राहुल पाटील"))
    }
}
