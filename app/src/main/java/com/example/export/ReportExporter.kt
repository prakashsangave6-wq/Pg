package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.AttendanceRecord
import com.example.model.Batch
import com.example.model.Coach
import com.example.model.FitnessAssessment
import com.example.model.Student
import com.example.model.WorkoutLog
import com.example.util.TimeUtils
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExportFilter(
    val dateKey: String = "",
    val monthPrefix: String = "", // YYYY-MM
    val year: String = "",
    val studentId: String = "",
    val batchId: String = "",
    val coachName: String = "",
    val attendanceStatus: String = ""
)

data class GeneratedReportFile(
    val file: File,
    val title: String,
    val mimeType: String,
    val createdAtDisplay: String
)

object ReportExporter {

    private const val PAGE_WIDTH = 595 // A4 @ 72dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    private fun reportsDir(context: Context): File {
        val dir = File(context.cacheDir, "reports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun loadUnicodeTypeface(context: Context): Typeface {
        return try {
            ResourcesCompat.getFont(context, R.font.noto_sans_devanagari) ?: Typeface.SANS_SERIF
        } catch (_: Exception) {
            Typeface.SANS_SERIF
        }
    }

    private fun loadLogoBitmap(context: Context): Bitmap? {
        return try {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_pg_icon_fg_1796381052294)
        } catch (_: Exception) {
            null
        }
    }

    fun shareFile(context: Context, reportFile: GeneratedReportFile): Result<Unit> {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                reportFile.file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = reportFile.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, reportFile.title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, reportFile.title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // A. Individual Student PDF Report
    // -------------------------------------------------------------------------
    fun exportIndividualStudentPdf(
        context: Context,
        student: Student,
        attendance: List<AttendanceRecord>,
        workouts: List<WorkoutLog>,
        assessments: List<FitnessAssessment>,
        periodLabel: String,
        isMarathi: Boolean
    ): Result<GeneratedReportFile> {
        return try {
            val pdf = PdfDocument()
            val unicodeTypeface = loadUnicodeTypeface(context)
            val boldTypeface = Typeface.create(unicodeTypeface, Typeface.BOLD)
            val logoBitmap = loadLogoBitmap(context)

            val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#081D3A") }
            val orangePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF7900") }
            val lightBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F4F7FB") }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D6E0EC")
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 16f
                typeface = boldTypeface
            }
            val subTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FFE6CE")
                textSize = 9.5f
                typeface = unicodeTypeface
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#081D3A")
                textSize = 12f
                typeface = boldTypeface
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = 9.5f
                typeface = unicodeTypeface
            }
            val smallMutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 8.5f
                typeface = unicodeTypeface
            }

            var pageNumber = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas
            var y = 0f

            fun drawHeader(c: Canvas) {
                c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 76f, navyPaint)
                c.drawRect(0f, 76f, PAGE_WIDTH.toFloat(), 81f, orangePaint)
                logoBitmap?.let { bmp ->
                    val dest = Rect(32, 14, 80, 62)
                    c.drawBitmap(bmp, null, dest, null)
                }
                val textX = if (logoBitmap != null) 92f else MARGIN
                c.drawText(
                    if (isMarathi) "P&G अ‍ॅकॅडमी 360° — विद्यार्थी अहवाल" else "P&G ACADEMY 360° — STUDENT REPORT",
                    textX,
                    34f,
                    titlePaint
                )
                c.drawText(
                    if (isMarathi) "प्रिया गीत क्रिकेट कोच प्रा. लि. | क्रिकेट स्ट्रेंथ अँड कंडिशनिंग" else "PRIYA GEET CRICKET COACH PVT. LTD. | Cricket Strength & Conditioning",
                    textX,
                    50f,
                    subTitlePaint
                )
                c.drawText(
                    "${if (isMarathi) "कालावधी" else "Period"}: $periodLabel  |  ${if (isMarathi) "तयार दिनांक" else "Generated"}: ${TimeUtils.formatDateDisplayIST(TimeUtils.todayDateKeyIST())}",
                    textX,
                    65f,
                    subTitlePaint
                )
            }

            fun drawFooter(c: Canvas, num: Int) {
                c.drawLine(MARGIN, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 36f, borderPaint)
                c.drawText(
                    "P&G Academy 360° • Priya Geet Cricket Coach Pvt. Ltd. • Confidential Minor Record",
                    MARGIN,
                    PAGE_HEIGHT - 20f,
                    smallMutedPaint
                )
                c.drawText("Page $num", PAGE_WIDTH - MARGIN - 40f, PAGE_HEIGHT - 20f, smallMutedPaint)
            }

            fun ensureSpace(needed: Float) {
                if (y + needed > PAGE_HEIGHT - 56f) {
                    drawFooter(canvas, pageNumber)
                    pdf.finishPage(page)
                    pageNumber++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    drawHeader(canvas)
                    y = 98f
                }
            }

            drawHeader(canvas)
            y = 98f

            // Student Details Card
            val cardRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 96f)
            canvas.drawRoundRect(cardRect, 8f, 8f, lightBgPaint)
            canvas.drawRoundRect(cardRect, 8f, 8f, borderPaint)

            var detailX = MARGIN + 12f
            if (student.photoPath.isNotBlank() && File(student.photoPath).exists()) {
                val stuBmp = BitmapFactory.decodeFile(student.photoPath)
                if (stuBmp != null) {
                    canvas.drawBitmap(stuBmp, null, Rect((MARGIN + 10).toInt(), (y + 12).toInt(), (MARGIN + 74).toInt(), (y + 84).toInt()), null)
                    detailX = MARGIN + 86f
                }
            }

            canvas.drawText("${student.fullName}  (${student.studentCode})", detailX, y + 22f, sectionPaint)
            canvas.drawText(
                "${if (isMarathi) "वय" else "Age"}: ${student.age}  |  DOB: ${student.dob}  |  ${if (isMarathi) "प्रवेश" else "Admission"}: ${student.admissionDate}",
                detailX, y + 40f, bodyPaint
            )
            canvas.drawText(
                "${if (isMarathi) "बॅच" else "Batch"}: ${student.batchName}  |  ${if (isMarathi) "भूमिका" else "Role"}: ${student.cricketRole} (${student.battingHand})",
                detailX, y + 56f, bodyPaint
            )
            canvas.drawText(
                "${if (isMarathi) "पालक" else "Guardian"}: ${student.guardianName} (${student.guardianContact})  |  ${if (isMarathi) "स्थिती" else "Status"}: ${student.admissionStatus}",
                detailX, y + 72f, bodyPaint
            )
            canvas.drawText(
                "${if (isMarathi) "ध्येय" else "Goal"}: ${student.trainingGoal.ifBlank { "All-round Cricket S&C" }.take(65)}",
                detailX, y + 88f, smallMutedPaint
            )
            y += 114f

            // Attendance Summary
            val stats = TimeUtils.calculateAttendanceStats(attendance)
            canvas.drawText(if (isMarathi) "१. उपस्थिती सारांश" else "1. Attendance Summary", MARGIN, y, sectionPaint)
            y += 14f
            val statRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 44f)
            canvas.drawRoundRect(statRect, 6f, 6f, lightBgPaint)
            canvas.drawRoundRect(statRect, 6f, 6f, borderPaint)
            canvas.drawText(
                "Eligible: ${stats.eligibleSessions}  |  Present: ${stats.presentDays}  |  Late: ${stats.lateArrivals}  |  Absent: ${stats.absentDays}  |  Leave: ${stats.approvedLeave}",
                MARGIN + 10f, y + 18f, bodyPaint
            )
            canvas.drawText(
                "Attendance %: ${String.format(Locale.US, "%.1f%%", stats.attendancePercentage)}  |  Total Training: ${TimeUtils.formatDurationHoursMinutes(stats.totalTrainingMinutes, isMarathi)}  |  Holidays Excl: ${stats.holidaysExcluded}",
                MARGIN + 10f, y + 35f, bodyPaint
            )
            y += 60f

            // Recent Attendance Records Table
            canvas.drawText(if (isMarathi) "२. चेक-इन आणि चेक-आउट नोंदी" else "2. Check-In & Check-Out Records", MARGIN, y, sectionPaint)
            y += 14f
            if (attendance.isEmpty()) {
                canvas.drawText(if (isMarathi) "निवडलेल्या कालावधीत उपस्थिती नोंदी नाहीत." else "No attendance records for selected period.", MARGIN, y + 10f, smallMutedPaint)
                y += 24f
            } else {
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 18f, navyPaint)
                val headerPaint = Paint(bodyPaint).apply { color = Color.WHITE; typeface = boldTypeface; textSize = 8.5f }
                canvas.drawText("Date", MARGIN + 6f, y + 12f, headerPaint)
                canvas.drawText("Status", MARGIN + 85f, y + 12f, headerPaint)
                canvas.drawText("Check In", MARGIN + 160f, y + 12f, headerPaint)
                canvas.drawText("Check Out", MARGIN + 235f, y + 12f, headerPaint)
                canvas.drawText("Duration", MARGIN + 315f, y + 12f, headerPaint)
                canvas.drawText("Remarks", MARGIN + 400f, y + 12f, headerPaint)
                y += 22f

                attendance.sortedByDescending { it.dateKey }.take(20).forEach { rec ->
                    ensureSpace(18f)
                    canvas.drawText(TimeUtils.formatDateDisplayIST(rec.dateKey), MARGIN + 6f, y + 10f, bodyPaint)
                    canvas.drawText(rec.status, MARGIN + 85f, y + 10f, bodyPaint)
                    canvas.drawText(rec.checkInDisplay.ifBlank { "--" }, MARGIN + 160f, y + 10f, bodyPaint)
                    canvas.drawText(rec.checkOutDisplay.ifBlank { "--" }, MARGIN + 235f, y + 10f, bodyPaint)
                    canvas.drawText(TimeUtils.formatDurationHoursMinutes(rec.durationMinutes), MARGIN + 315f, y + 10f, bodyPaint)
                    canvas.drawText(rec.remarks.take(22), MARGIN + 400f, y + 10f, smallMutedPaint)
                    y += 16f
                    canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, borderPaint)
                    y += 2f
                }
            }
            y += 16f

            // Workout History & Exercises
            ensureSpace(50f)
            canvas.drawText(if (isMarathi) "३. दैनिक वर्कआउट व व्यायाम कामगिरी" else "3. Workout History & Exercise Performance", MARGIN, y, sectionPaint)
            y += 16f
            if (workouts.isEmpty()) {
                canvas.drawText(if (isMarathi) "अद्याप वर्कआउट नोंदी नाहीत." else "No workout sessions recorded in this period.", MARGIN, y + 8f, smallMutedPaint)
                y += 24f
            } else {
                workouts.sortedByDescending { it.dateKey }.take(10).forEach { wk ->
                    ensureSpace(56f)
                    canvas.drawText(
                        "${TimeUtils.formatDateDisplayIST(wk.dateKey)} • ${wk.sessionObjective} (${wk.startTime} - ${wk.endTime}, ${wk.durationMinutes} min) | RPE ${wk.effortRating}/10",
                        MARGIN, y + 10f, Paint(bodyPaint).apply { typeface = boldTypeface }
                    )
                    y += 16f
                    val exercises = wk.parsedExercises()
                    exercises.take(8).forEach { ex ->
                        ensureSpace(16f)
                        val metric = buildString {
                            append("${ex.sets}x${ex.reps}")
                            if (ex.weightKg > 0) append(" @ ${ex.weightKg}kg")
                            if (ex.durationSec > 0) append(" | ${ex.durationSec}s")
                            if (ex.distanceM > 0) append(" | ${ex.distanceM}m")
                        }
                        canvas.drawText(
                            "• ${ex.name} [${ex.category}]: $metric — ${ex.completionStatus} (RPE ${ex.rpe})",
                            MARGIN + 10f, y + 10f, bodyPaint
                        )
                        y += 14f
                    }
                    if (wk.coachComments.isNotBlank()) {
                        ensureSpace(16f)
                        canvas.drawText("Coach Notes: ${wk.coachComments.take(88)}", MARGIN + 10f, y + 10f, smallMutedPaint)
                        y += 14f
                    }
                    if (wk.nextSessionRecommendations.isNotBlank()) {
                        ensureSpace(16f)
                        canvas.drawText("Next Session: ${wk.nextSessionRecommendations.take(88)}", MARGIN + 10f, y + 10f, smallMutedPaint)
                        y += 14f
                    }
                    y += 8f
                }
            }

            // Fitness Assessments & Progress Chart
            ensureSpace(140f)
            canvas.drawText(if (isMarathi) "४. फिटनेस चाचणी निकाल व प्रगती आलेख" else "4. Fitness Assessments & Progress Chart", MARGIN, y, sectionPaint)
            y += 16f
            if (assessments.isEmpty()) {
                canvas.drawText(if (isMarathi) "अद्याप फिटनेस चाचणी नोंदी नाहीत." else "No fitness assessments recorded in this period.", MARGIN, y + 8f, smallMutedPaint)
                y += 24f
            } else {
                assessments.sortedByDescending { it.testDate }.take(12).forEach { fa ->
                    ensureSpace(18f)
                    val prevStr = if (fa.previousResult >= 0) "${fa.previousResult} ${fa.unit}" else "Baseline"
                    val impStr = if (fa.previousResult > 0) String.format(Locale.US, "%+.1f%%", fa.improvementPercent) else "--"
                    canvas.drawText(
                        "${TimeUtils.formatDateDisplayIST(fa.testDate)} | ${fa.testName}: ${fa.measurement} ${fa.unit} (Prev: $prevStr | Change: $impStr) — ${fa.protocol.take(26)}",
                        MARGIN, y + 10f, bodyPaint
                    )
                    y += 16f
                }

                // Draw genuine line progress chart for most frequent test protocol with >= 2 points
                val grouped = assessments.groupBy { "${it.testName}|${it.protocol}|${it.unit}" }
                val chartSeries = grouped.values.maxByOrNull { it.size }?.sortedBy { it.testDate } ?: emptyList()
                if (chartSeries.size >= 2) {
                    ensureSpace(115f)
                    y += 6f
                    val chartLeft = MARGIN + 12f
                    val chartRight = PAGE_WIDTH - MARGIN - 12f
                    val chartTop = y + 14f
                    val chartBottom = y + 92f
                    canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 106f), 6f, 6f, lightBgPaint)
                    canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 106f), 6f, 6f, borderPaint)
                    val first = chartSeries.first()
                    canvas.drawText("Progress Trend: ${first.testName} (${first.unit})", chartLeft, y + 12f, smallMutedPaint)

                    val minVal = chartSeries.minOf { it.measurement }
                    val maxVal = chartSeries.maxOf { it.measurement }
                    val span = (maxVal - minVal).takeIf { it > 0.0001 } ?: 1.0
                    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#FF7900")
                        strokeWidth = 2.5f
                        style = Paint.Style.STROKE
                    }
                    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#081D3A") }
                    val stepX = (chartRight - chartLeft - 24f) / (chartSeries.size - 1).coerceAtLeast(1)

                    var prevX = 0f
                    var prevY = 0f
                    chartSeries.forEachIndexed { idx, pt ->
                        val px = chartLeft + 12f + idx * stepX
                        val norm = ((pt.measurement - minVal) / span).toFloat()
                        val py = chartBottom - 8f - (norm * (chartBottom - chartTop - 22f))
                        if (idx > 0) {
                            canvas.drawLine(prevX, prevY, px, py, linePaint)
                        }
                        canvas.drawCircle(px, py, 3.5f, dotPaint)
                        canvas.drawText("${pt.measurement}", px - 8f, py - 6f, smallMutedPaint)
                        prevX = px
                        prevY = py
                    }
                    y += 116f
                }
            }

            // Coach Signature Box
            ensureSpace(70f)
            y += 12f
            val latestComment = workouts.sortedByDescending { it.dateKey }.firstOrNull()?.coachComments
                ?: assessments.sortedByDescending { it.testDate }.firstOrNull()?.coachObservation
                ?: "Consistent effort and adherence to academy strength & conditioning protocol."
            canvas.drawText("${if (isMarathi) "प्रशिक्षक अभिप्राय" else "Coach Summary"}: ${latestComment.take(90)}", MARGIN, y, bodyPaint)
            y += 38f
            canvas.drawLine(MARGIN, y, MARGIN + 180f, y, navyPaint)
            canvas.drawLine(PAGE_WIDTH - MARGIN - 180f, y, PAGE_WIDTH - MARGIN, y, navyPaint)
            y += 14f
            canvas.drawText(if (isMarathi) "प्रशिक्षक स्वाक्षरी" else "Strength & Conditioning Coach Signature", MARGIN, y, smallMutedPaint)
            canvas.drawText(if (isMarathi) "अ‍ॅकॅडमी संचालक स्वाक्षरी" else "Academy Director / Guardian Acknowledgement", PAGE_WIDTH - MARGIN - 180f, y, smallMutedPaint)

            drawFooter(canvas, pageNumber)
            pdf.finishPage(page)

            val fileName = "PG_Student_Report_${student.studentCode.replace(" ", "_")}_${TimeUtils.todayDateKeyIST()}.pdf"
            val outFile = File(reportsDir(context), fileName)
            FileOutputStream(outFile).use { pdf.writeTo(it) }
            pdf.close()

            Result.success(
                GeneratedReportFile(
                    file = outFile,
                    title = "Student Report - ${student.fullName}",
                    mimeType = "application/pdf",
                    createdAtDisplay = TimeUtils.formatDateDisplayIST(TimeUtils.todayDateKeyIST())
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // B. Monthly Attendance PDF Report
    // -------------------------------------------------------------------------
    fun exportMonthlyAttendancePdf(
        context: Context,
        students: List<Student>,
        attendance: List<AttendanceRecord>,
        monthLabel: String,
        isMarathi: Boolean
    ): Result<GeneratedReportFile> {
        return try {
            val pdf = PdfDocument()
            val unicodeTypeface = loadUnicodeTypeface(context)
            val boldTypeface = Typeface.create(unicodeTypeface, Typeface.BOLD)
            val logoBitmap = loadLogoBitmap(context)

            val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#081D3A") }
            val orangePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF7900") }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 1f }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 15f; typeface = boldTypeface }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFE6CE"); textSize = 9.5f; typeface = unicodeTypeface }
            val headerText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 8.5f; typeface = boldTypeface }
            val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A"); textSize = 8.5f; typeface = unicodeTypeface }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#64748B"); textSize = 8f; typeface = unicodeTypeface }

            var pageNumber = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas

            fun drawHeader(c: Canvas) {
                c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 72f, navyPaint)
                c.drawRect(0f, 72f, PAGE_WIDTH.toFloat(), 77f, orangePaint)
                logoBitmap?.let { c.drawBitmap(it, null, Rect(32, 12, 76, 56), null) }
                val x = if (logoBitmap != null) 88f else MARGIN
                c.drawText(
                    if (isMarathi) "P&G अ‍ॅकॅडमी 360° — मासिक उपस्थिती अहवाल ($monthLabel)" else "P&G ACADEMY 360° — MONTHLY ATTENDANCE ($monthLabel)",
                    x, 32f, titlePaint
                )
                c.drawText(
                    "Priya Geet Cricket Coach Pvt. Ltd. | Generated: ${TimeUtils.formatDateDisplayIST(TimeUtils.todayDateKeyIST())}",
                    x, 50f, subPaint
                )
                // Table header
                c.drawRect(MARGIN, 92f, PAGE_WIDTH - MARGIN, 112f, navyPaint)
                c.drawText("ID", MARGIN + 4f, 105f, headerText)
                c.drawText("Student", MARGIN + 68f, 105f, headerText)
                c.drawText("Batch", MARGIN + 185f, 105f, headerText)
                c.drawText("Elig", MARGIN + 275f, 105f, headerText)
                c.drawText("Pres", MARGIN + 305f, 105f, headerText)
                c.drawText("Late", MARGIN + 335f, 105f, headerText)
                c.drawText("Abs", MARGIN + 365f, 105f, headerText)
                c.drawText("Lve", MARGIN + 395f, 105f, headerText)
                c.drawText("Hours", MARGIN + 425f, 105f, headerText)
                c.drawText("Att %", MARGIN + 480f, 105f, headerText)
            }

            fun drawFooter(c: Canvas, num: Int) {
                c.drawLine(MARGIN, PAGE_HEIGHT - 34f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 34f, borderPaint)
                c.drawText("Holidays & cancelled sessions excluded from attendance denominator.", MARGIN, PAGE_HEIGHT - 18f, mutedPaint)
                c.drawText("Page $num", PAGE_WIDTH - MARGIN - 40f, PAGE_HEIGHT - 18f, mutedPaint)
            }

            drawHeader(canvas)
            var y = 124f

            val byStudent = attendance.groupBy { it.studentId }
            students.sortedBy { it.studentCode }.forEach { stu ->
                if (y > PAGE_HEIGHT - 54f) {
                    drawFooter(canvas, pageNumber)
                    pdf.finishPage(page)
                    pageNumber++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    drawHeader(canvas)
                    y = 124f
                }
                val sStats = TimeUtils.calculateAttendanceStats(byStudent[stu.id].orEmpty())
                canvas.drawText(stu.studentCode.take(12), MARGIN + 4f, y, rowPaint)
                canvas.drawText(stu.fullName.take(20), MARGIN + 68f, y, rowPaint)
                canvas.drawText(stu.batchName.take(15), MARGIN + 185f, y, rowPaint)
                canvas.drawText("${sStats.eligibleSessions}", MARGIN + 278f, y, rowPaint)
                canvas.drawText("${sStats.presentDays}", MARGIN + 308f, y, rowPaint)
                canvas.drawText("${sStats.lateArrivals}", MARGIN + 338f, y, rowPaint)
                canvas.drawText("${sStats.absentDays}", MARGIN + 368f, y, rowPaint)
                canvas.drawText("${sStats.approvedLeave}", MARGIN + 398f, y, rowPaint)
                canvas.drawText(String.format(Locale.US, "%.1fh", sStats.totalTrainingHours), MARGIN + 425f, y, rowPaint)
                canvas.drawText(String.format(Locale.US, "%.1f%%", sStats.attendancePercentage), MARGIN + 478f, y, rowPaint)
                y += 14f
                canvas.drawLine(MARGIN, y - 4f, PAGE_WIDTH - MARGIN, y - 4f, borderPaint)
                y += 4f
            }

            drawFooter(canvas, pageNumber)
            pdf.finishPage(page)

            val fileName = "PG_Monthly_Attendance_${monthLabel.replace(" ", "_")}.pdf"
            val outFile = File(reportsDir(context), fileName)
            FileOutputStream(outFile).use { pdf.writeTo(it) }
            pdf.close()

            Result.success(
                GeneratedReportFile(
                    file = outFile,
                    title = "Monthly Attendance PDF - $monthLabel",
                    mimeType = "application/pdf",
                    createdAtDisplay = TimeUtils.formatDateDisplayIST(TimeUtils.todayDateKeyIST())
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // C. Complete Academy 10-Sheet Excel (.xlsx) Workbook (UTF-8 OOXML)
    // -------------------------------------------------------------------------
    fun exportCompleteAcademyXlsx(
        context: Context,
        students: List<Student>,
        coaches: List<Coach>,
        batches: List<Batch>,
        attendance: List<AttendanceRecord>,
        workouts: List<WorkoutLog>,
        assessments: List<FitnessAssessment>,
        periodLabel: String
    ): Result<GeneratedReportFile> {
        return try {
            // Build all 10 required worksheets cleanly with real data only
            val sheet1Students = buildList {
                add(listOf("Student ID", "Full Name", "DOB", "Age", "Gender", "Batch", "Cricket Role", "Batting Hand", "Bowling Style", "Guardian", "Guardian Contact", "Emergency Contact", "Status"))
                students.forEach { s ->
                    add(listOf(s.studentCode, s.fullName, s.dob, s.age.toString(), s.gender, s.batchName, s.cricketRole, s.battingHand, s.bowlingStyle, s.guardianName, s.guardianContact, s.emergencyContact, s.admissionStatus))
                }
            }

            val sheet2Admissions = buildList {
                add(listOf("Student ID", "Full Name", "Admission Date", "Batch", "Schedule", "School", "Training Goal", "Guardian Consent", "Admission Status"))
                students.forEach { s ->
                    add(listOf(s.studentCode, s.fullName, s.admissionDate, s.batchName, s.trainingSchedule, s.schoolName, s.trainingGoal, if (s.guardianConsentSigned) "Signed" else "Pending", s.admissionStatus))
                }
            }

            val sheet3Attendance = buildList {
                add(listOf("Date (IST)", "Student ID", "Student Name", "Batch", "Coach", "Status", "Check-In", "Check-Out", "Duration (Min)", "Remarks", "Correction Reason"))
                attendance.sortedByDescending { it.dateKey }.forEach { a ->
                    add(listOf(TimeUtils.formatDateDisplayIST(a.dateKey), a.studentCode, a.studentName, a.batchName, a.coachName, a.status, a.checkInDisplay, a.checkOutDisplay, a.durationMinutes.toString(), a.remarks, a.correctionReason))
                }
            }

            val sheet4Workouts = buildList {
                add(listOf("Date", "Student ID", "Student Name", "Age", "Batch", "Coach", "Start", "End", "Duration (Min)", "Objective", "Completed", "Missed", "Effort (RPE)", "Finalized", "Coach Comments", "Next Recommendations"))
                workouts.sortedByDescending { it.dateKey }.forEach { w ->
                    add(listOf(TimeUtils.formatDateDisplayIST(w.dateKey), w.studentCode, w.studentName, w.studentAge.toString(), w.batchName, w.coachName, w.startTime, w.endTime, w.durationMinutes.toString(), w.sessionObjective, w.completedCount.toString(), w.missedCount.toString(), w.effortRating.toString(), if (w.finalized) "Yes" else "Draft", w.coachComments, w.nextSessionRecommendations))
                }
            }

            val sheet5Exercises = buildList {
                add(listOf("Date", "Student ID", "Student Name", "Exercise Name", "Category", "Sets", "Reps", "Weight (kg)", "Duration (s)", "Distance (m)", "Rest (s)", "RPE", "Status", "Coach Notes"))
                workouts.sortedByDescending { it.dateKey }.forEach { w ->
                    w.parsedExercises().forEach { ex ->
                        add(listOf(TimeUtils.formatDateDisplayIST(w.dateKey), w.studentCode, w.studentName, ex.name, ex.category, ex.sets.toString(), ex.reps.toString(), ex.weightKg.toString(), ex.durationSec.toString(), ex.distanceM.toString(), ex.restSec.toString(), ex.rpe.toString(), ex.completionStatus, ex.coachNotes))
                    }
                }
            }

            val sheet6FitnessTests = buildList {
                add(listOf("Test Date", "Student ID", "Student Name", "Batch", "Coach", "Test Name", "Protocol", "Measurement", "Unit", "Previous", "Improvement %", "Observation"))
                assessments.sortedByDescending { it.testDate }.forEach { f ->
                    add(listOf(TimeUtils.formatDateDisplayIST(f.testDate), f.studentCode, f.studentName, f.batchName, f.coachName, f.testName, f.protocol, f.measurement.toString(), f.unit, if (f.previousResult >= 0) f.previousResult.toString() else "", f.improvementPercent.toString(), f.coachObservation))
                }
            }

            val sheet7Progress = buildList {
                add(listOf("Student ID", "Student Name", "Batch", "Eligible Sessions", "Present", "Late", "Absent", "Leave", "Attendance %", "Training Hours", "Completed Workouts", "Assessments Count"))
                val attByStu = attendance.groupBy { it.studentId }
                val wkByStu = workouts.groupBy { it.studentId }
                val faByStu = assessments.groupBy { it.studentId }
                students.forEach { s ->
                    val st = TimeUtils.calculateAttendanceStats(attByStu[s.id].orEmpty())
                    val wkCount = wkByStu[s.id].orEmpty().count { it.finalized }
                    val faCount = faByStu[s.id].orEmpty().size
                    add(listOf(s.studentCode, s.fullName, s.batchName, st.eligibleSessions.toString(), st.presentDays.toString(), st.lateArrivals.toString(), st.absentDays.toString(), st.approvedLeave.toString(), String.format(Locale.US, "%.1f", st.attendancePercentage), String.format(Locale.US, "%.2f", st.totalTrainingHours), wkCount.toString(), faCount.toString()))
                }
            }

            val sheet8Coaches = buildList {
                add(listOf("Coach Name", "Email", "Phone", "Specialization", "Qualification", "Assigned Batches", "Status"))
                coaches.forEach { c ->
                    add(listOf(c.fullName, c.email, c.phone, c.specialization, c.qualification, c.assignedBatchIds.size.toString(), c.status))
                }
            }

            val sheet9Batches = buildList {
                add(listOf("Batch Name", "Age Group", "Capacity", "Assigned Coach", "Training Days", "Start Time", "End Time", "Status"))
                batches.forEach { b ->
                    add(listOf(b.batchName, b.ageGroup, b.capacity.toString(), b.coachName, b.trainingDays.joinToString(", "), b.startTime, b.endTime, b.status))
                }
            }

            val overallStats = TimeUtils.calculateAttendanceStats(attendance)
            val sheet10MonthlySummary = listOf(
                listOf("Metric", "Value"),
                listOf("Academy", "P&G Academy 360° — Priya Geet Cricket Coach Pvt. Ltd."),
                listOf("Report Period", periodLabel),
                listOf("Generated Date (IST)", TimeUtils.formatDateDisplayIST(TimeUtils.todayDateKeyIST())),
                listOf("Total Students", students.size.toString()),
                listOf("Active Students", students.count { it.admissionStatus == "ACTIVE" }.toString()),
                listOf("Total Coaches", coaches.size.toString()),
                listOf("Active Batches", batches.count { it.status == "ACTIVE" }.toString()),
                listOf("Eligible Attendance Sessions", overallStats.eligibleSessions.toString()),
                listOf("Present Count", overallStats.presentDays.toString()),
                listOf("Late Arrivals", overallStats.lateArrivals.toString()),
                listOf("Absent Count", overallStats.absentDays.toString()),
                listOf("Approved Leave", overallStats.approvedLeave.toString()),
                listOf("Holidays Excluded", overallStats.holidaysExcluded.toString()),
                listOf("Overall Attendance %", String.format(Locale.US, "%.1f%%", overallStats.attendancePercentage)),
                listOf("Total Training Hours", String.format(Locale.US, "%.2f", overallStats.totalTrainingHours)),
                listOf("Recorded Workouts", workouts.size.toString()),
                listOf("Finalized Workouts", workouts.count { it.finalized }.toString()),
                listOf("Fitness Assessments", assessments.size.toString())
            )

            val sheets: List<Pair<String, List<List<String>>>> = listOf(
                "Students" to sheet1Students,
                "Admissions" to sheet2Admissions,
                "Attendance" to sheet3Attendance,
                "Daily Workouts" to sheet4Workouts,
                "Exercise Details" to sheet5Exercises,
                "Fitness Tests" to sheet6FitnessTests,
                "Performance Progress" to sheet7Progress,
                "Coaches" to sheet8Coaches,
                "Batches" to sheet9Batches,
                "Monthly Summary" to sheet10MonthlySummary
            )

            val fileName = "PG_Academy_Complete_Report_${TimeUtils.todayDateKeyIST()}.xlsx"
            val outFile = File(reportsDir(context), fileName)
            writeXlsxWorkbook(outFile, sheets)

            Result.success(
                GeneratedReportFile(
                    file = outFile,
                    title = "P&G Academy 360° Excel Report ($periodLabel)",
                    mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    createdAtDisplay = TimeUtils.formatDateDisplayIST(TimeUtils.todayDateKeyIST())
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // D. CSV Export (UTF-8 with BOM for clean Marathi Excel compatibility)
    // -------------------------------------------------------------------------
    fun exportAttendanceCsv(
        context: Context,
        attendance: List<AttendanceRecord>,
        label: String
    ): Result<GeneratedReportFile> {
        return try {
            val sb = StringBuilder()
            sb.append('\uFEFF') // UTF-8 BOM for Devanagari Marathi Excel support
            sb.appendLine("Date,Student ID,Student Name,Batch,Coach,Status,Check-In,Check-Out,Duration Minutes,Remarks,Correction Reason")
            attendance.sortedByDescending { it.dateKey }.forEach { a ->
                sb.appendLine(
                    listOf(
                        TimeUtils.formatDateDisplayIST(a.dateKey),
                        a.studentCode,
                        a.studentName,
                        a.batchName,
                        a.coachName,
                        a.status,
                        a.checkInDisplay,
                        a.checkOutDisplay,
                        a.durationMinutes.toString(),
                        a.remarks,
                        a.correctionReason
                    ).joinToString(",") { csvEscape(it) }
                )
            }
            val fileName = "PG_Attendance_${label.replace(" ", "_")}_${TimeUtils.todayDateKeyIST()}.csv"
            val outFile = File(reportsDir(context), fileName)
            outFile.writeText(sb.toString(), Charsets.UTF_8)
            Result.success(
                GeneratedReportFile(
                    file = outFile,
                    title = "Attendance CSV - $label",
                    mimeType = "text/csv",
                    createdAtDisplay = TimeUtils.formatDateDisplayIST(TimeUtils.todayDateKeyIST())
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun xmlEscape(text: String): String = buildString(text.length) {
        for (c in text) {
            when (c) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (c.code >= 0x20 || c == '\n' || c == '\r' || c == '\t') append(c)
            }
        }
    }

    private fun excelColName(zeroBasedIndex: Int): String {
        var idx = zeroBasedIndex + 1
        val sb = StringBuilder()
        while (idx > 0) {
            val rem = (idx - 1) % 26
            sb.insert(0, ('A'.code + rem).toChar())
            idx = (idx - 1) / 26
        }
        return sb.toString()
    }

    internal fun writeXlsxWorkbook(file: File, sheets: List<Pair<String, List<List<String>>>>) {
        ZipOutputStream(FileOutputStream(file)).use { zip ->
            fun putXml(path: String, xml: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(xml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            // 1. [Content_Types].xml
            val sheetOverrides = sheets.indices.joinToString("\n") { i ->
                """  <Override PartName="/xl/worksheets/sheet${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
            }
            putXml(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
$sheetOverrides
</Types>"""
            )

            // 2. _rels/.rels
            putXml(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )

            // 3. xl/workbook.xml
            val sheetTags = sheets.mapIndexed { i, (name, _) ->
                """    <sheet name="${xmlEscape(name.take(31))}" sheetId="${i + 1}" r:id="rId${i + 1}"/>"""
            }.joinToString("\n")
            putXml(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
$sheetTags
  </sheets>
</workbook>"""
            )

            // 4. xl/_rels/workbook.xml.rels
            val relTags = sheets.indices.joinToString("\n") { i ->
                """  <Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${i + 1}.xml"/>"""
            }
            putXml(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
$relTags
  <Relationship Id="rId${sheets.size + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
            )

            // 5. xl/styles.xml (Header style = Navy fill #081D3A + white bold text)
            putXml(
                "xl/styles.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF081D3A"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="1">
    <border><left/><right/><top/><bottom/><diagonal/></border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
  </cellXfs>
</styleSheet>"""
            )

            // 6. Worksheets
            sheets.forEachIndexed { i, (_, rows) ->
                val sb = StringBuilder()
                sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
                rows.forEachIndexed { rIdx, row ->
                    val rowNum = rIdx + 1
                    sb.append("""<row r="$rowNum">""")
                    row.forEachIndexed { cIdx, cellVal ->
                        val ref = "${excelColName(cIdx)}$rowNum"
                        val styleAttr = if (rIdx == 0) """ s="1"""" else ""
                        val num = if (rIdx > 0 && cellVal.matches(Regex("^-?\\d+(\\.\\d+)?$"))) cellVal else null
                        if (num != null) {
                            sb.append("""<c r="$ref"$styleAttr><v>$num</v></c>""")
                        } else {
                            sb.append("""<c r="$ref"$styleAttr t="inlineStr"><is><t xml:space="preserve">${xmlEscape(cellVal)}</t></is></c>""")
                        }
                    }
                    sb.append("</row>")
                }
                sb.append("</sheetData></worksheet>")
                putXml("xl/worksheets/sheet${i + 1}.xml", sb.toString())
            }
        }
    }
}
