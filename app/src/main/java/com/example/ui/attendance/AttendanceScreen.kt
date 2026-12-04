package com.example.ui.attendance

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.LocalAppStrings
import com.example.model.AdmissionStatus
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.Batch
import com.example.model.Student
import com.example.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.SportsOrange
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.util.TimeUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun AttendanceScreen(
    students: List<Student>,
    batches: List<Batch>,
    attendance: List<AttendanceRecord>,
    role: UserRole,
    isMarathi: Boolean,
    onCheckIn: (Student, String, Boolean, String) -> Unit,
    onCheckOut: (AttendanceRecord, String) -> Unit,
    onMarkStatus: (Student, String, AttendanceStatus, String) -> Unit,
    onCorrectAttendance: (AttendanceRecord, AttendanceStatus, Long, Long, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedDateKey by remember { mutableStateOf(TimeUtils.todayDateKeyIST()) }
    var viewMode by remember { mutableStateOf("DAILY") } // DAILY, WEEKLY, MONTHLY
    var selectedBatchId by remember { mutableStateOf("ALL") }
    var correctingRecord by remember { mutableStateOf<AttendanceRecord?>(null) }

    fun shiftDate(days: Int) {
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeUtils.IST_TIMEZONE }
            val cal = Calendar.getInstance(TimeUtils.IST_TIMEZONE)
            cal.time = sdf.parse(selectedDateKey) ?: return
            cal.add(Calendar.DAY_OF_MONTH, days)
            selectedDateKey = sdf.format(cal.time)
        } catch (_: Exception) {}
    }

    val activeStudents = remember(students, selectedBatchId) {
        students.filter {
            it.admissionStatus == AdmissionStatus.ACTIVE.code &&
                (selectedBatchId == "ALL" || it.batchId == selectedBatchId)
        }
    }

    val periodAttendance = remember(attendance, selectedDateKey, viewMode, selectedBatchId) {
        val batchScoped = attendance.filter { selectedBatchId == "ALL" || it.batchId == selectedBatchId }
        when (viewMode) {
            "MONTHLY" -> batchScoped.filter { it.dateKey.startsWith(selectedDateKey.take(7)) }
            "WEEKLY" -> {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeUtils.IST_TIMEZONE }
                val cal = Calendar.getInstance(TimeUtils.IST_TIMEZONE)
                runCatching { cal.time = sdf.parse(selectedDateKey)!! }
                val weekKeys = (0..6).map { offset ->
                    val c = cal.clone() as Calendar
                    c.add(Calendar.DAY_OF_MONTH, -offset)
                    sdf.format(c.time)
                }.toSet()
                batchScoped.filter { it.dateKey in weekKeys }
            }
            else -> batchScoped.filter { it.dateKey == selectedDateKey }
        }
    }

    val stats = TimeUtils.calculateAttendanceStats(periodAttendance)
    val todayRecordMap = remember(attendance, selectedDateKey) {
        attendance.filter { it.dateKey == selectedDateKey }.associateBy { it.studentId }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Date & View Mode Switcher (Asia/Kolkata IST)
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = NavyBlue)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { shiftDate(-1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day", tint = Color.White)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = TimeUtils.formatDateDisplayIST(selectedDateKey),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Asia/Kolkata (IST) • ${TimeUtils.formatTimeIST(System.currentTimeMillis())}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SportsOrange
                            )
                        }
                        IconButton(onClick = { shiftDate(1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day", tint = Color.White)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("DAILY" to "Daily", "WEEKLY" to "Weekly", "MONTHLY" to "Monthly").forEach { (mode, label) ->
                            FilterChip(
                                selected = viewMode == mode,
                                onClick = { viewMode = mode },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Attendance Summary Strip
        item {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatChip("Eligible", stats.eligibleSessions.toString(), NavyBlue)
                        StatChip("Present", stats.presentDays.toString(), SuccessGreen)
                        StatChip("Late", stats.lateArrivals.toString(), WarningAmber)
                        StatChip("Absent", stats.absentDays.toString(), ErrorRed)
                        StatChip("Leave", stats.approvedLeave.toString(), Color(0xFF2563EB))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Attendance %: ${String.format(Locale.US, "%.1f%%", stats.attendancePercentage)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = SuccessGreen,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Total: ${TimeUtils.formatDurationHoursMinutes(stats.totalTrainingMinutes, isMarathi)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = SportsOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Batch Filters
        if (batches.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = selectedBatchId == "ALL", onClick = { selectedBatchId = "ALL" }, label = { Text("All Batches") })
                    batches.forEach { batch ->
                        FilterChip(selected = selectedBatchId == batch.id, onClick = { selectedBatchId = batch.id }, label = { Text(batch.batchName) })
                    }
                }
            }
        }

        if (viewMode == "DAILY") {
            item { SectionHeader("Daily Roll Call (${activeStudents.size})") }

            if (activeStudents.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.CalendarMonth,
                        title = strings.noRecordsYet,
                        subtitle = "Admit active students first to record daily check-in and check-out."
                    )
                }
            } else {
                items(activeStudents, key = { it.id }) { student ->
                    val rec = todayRecordMap[student.id]
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StudentAvatar(student.fullName, student.photoPath, size = 44.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(student.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${student.studentCode} • ${student.batchName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (rec != null) {
                                    val statusColor = when (AttendanceStatus.from(rec.status)) {
                                        AttendanceStatus.PRESENT -> SuccessGreen
                                        AttendanceStatus.LATE -> WarningAmber
                                        AttendanceStatus.ABSENT -> ErrorRed
                                        AttendanceStatus.LEAVE -> Color(0xFF2563EB)
                                        AttendanceStatus.HOLIDAY -> Color(0xFF64748B)
                                    }
                                    StatusPill(rec.status, statusColor.copy(alpha = 0.14f), statusColor)
                                } else {
                                    StatusPill("Not Marked", WarningAmber.copy(alpha = 0.14f), WarningAmber)
                                }
                            }

                            if (rec != null) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Check In: ${rec.checkInDisplay.ifBlank { "--" }}  |  Check Out: ${rec.checkOutDisplay.ifBlank { "--" }}  |  Duration: ${TimeUtils.formatDurationHoursMinutes(rec.durationMinutes, isMarathi)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (rec.correctionReason.isNotBlank()) {
                                    Text(
                                        text = "Corrected: ${rec.correctionReason}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SportsOrange
                                    )
                                }
                            }

                            if (role != UserRole.PARENT) {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (rec == null) {
                                        Button(
                                            onClick = { onCheckIn(student, selectedDateKey, false, "") },
                                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White),
                                            modifier = Modifier.testTag("check_in_${student.studentCode}")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.checkIn)
                                        }
                                        OutlinedButton(onClick = { onCheckIn(student, selectedDateKey, true, "Late arrival") }) {
                                            Text("Late In")
                                        }
                                        OutlinedButton(onClick = { onMarkStatus(student, selectedDateKey, AttendanceStatus.LEAVE, "Approved leave") }) {
                                            Text(strings.markLeave)
                                        }
                                        OutlinedButton(onClick = { onMarkStatus(student, selectedDateKey, AttendanceStatus.ABSENT, "Missed scheduled session") }) {
                                            Text(strings.markAbsent)
                                        }
                                        OutlinedButton(onClick = { onMarkStatus(student, selectedDateKey, AttendanceStatus.HOLIDAY, "Academy holiday / no session") }) {
                                            Text(strings.markHoliday)
                                        }
                                    } else {
                                        if (rec.checkInEpochMs > 0L && rec.checkOutEpochMs == 0L) {
                                            Button(
                                                onClick = { onCheckOut(rec, rec.remarks) },
                                                colors = ButtonDefaults.buttonColors(containerColor = SportsOrange, contentColor = Color.White),
                                                modifier = Modifier.testTag("check_out_${student.studentCode}")
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings.checkOut)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { correctingRecord = rec },
                                            modifier = Modifier.testTag("correct_attendance_${student.studentCode}")
                                        ) {
                                            Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.correctAttendance)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Weekly / Monthly Calendar Log View
            item { SectionHeader("$viewMode Attendance Calendar (${periodAttendance.size} entries)") }
            if (periodAttendance.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.CheckCircle,
                        title = strings.noRecordsYet,
                        subtitle = "No attendance records logged in this $viewMode window."
                    )
                }
            } else {
                items(periodAttendance.sortedByDescending { it.dateKey }, key = { it.id }) { rec ->
                    Card(shape = RoundedCornerShape(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${rec.studentName} (${rec.studentCode})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${TimeUtils.formatDateDisplayIST(rec.dateKey)} • ${rec.batchName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("In: ${rec.checkInDisplay.ifBlank { "--" }} • Out: ${rec.checkOutDisplay.ifBlank { "--" }} • ${TimeUtils.formatDurationHoursMinutes(rec.durationMinutes, isMarathi)}", style = MaterialTheme.typography.labelSmall)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                StatusPill(rec.status, NavyBlue.copy(alpha = 0.12f), NavyBlue)
                                if (role != UserRole.PARENT) {
                                    TextButton(onClick = { correctingRecord = rec }) {
                                        Text(strings.edit, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Authorized Manual Correction Dialog (Mandatory Reason + Audit Log)
    val toCorrect = correctingRecord
    if (toCorrect != null) {
        var newStatus by remember(toCorrect.id) { mutableStateOf(AttendanceStatus.from(toCorrect.status)) }
        var remarks by remember(toCorrect.id) { mutableStateOf(toCorrect.remarks) }
        var reason by remember(toCorrect.id) { mutableStateOf("") }
        var durationOverrideMin by remember(toCorrect.id) { mutableStateOf(toCorrect.durationMinutes.toString()) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { correctingRecord = null },
            title = { Text("${strings.correctAttendance}: ${toCorrect.studentName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AttendanceStatus.entries.forEach { st ->
                            FilterChip(
                                selected = newStatus == st,
                                onClick = { newStatus = st },
                                label = { Text(st.code) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = durationOverrideMin,
                        onValueChange = { durationOverrideMin = it.filter { c -> c.isDigit() } },
                        label = { Text("Duration (Minutes)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = remarks,
                        onValueChange = { remarks = it },
                        label = { Text("Attendance Remarks") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("${strings.correctionReasonLabel} *") },
                        modifier = Modifier.fillMaxWidth().testTag("attendance_correction_reason")
                    )
                    if (err != null) Text(err!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (reason.trim().length < 3) {
                            err = "Enter a correction reason (min 3 chars)."
                        } else {
                            val mins = durationOverrideMin.toLongOrNull()?.coerceIn(0L, 1440L) ?: 0L
                            val inMs = if (newStatus == AttendanceStatus.PRESENT || newStatus == AttendanceStatus.LATE) {
                                toCorrect.checkInEpochMs.takeIf { it > 0L } ?: (System.currentTimeMillis() - mins * 60_000L)
                            } else 0L
                            val outMs = if (inMs > 0L && mins > 0L) inMs + (mins * 60_000L) else 0L
                            onCorrectAttendance(toCorrect, newStatus, inMs, outMs, remarks, reason.trim())
                            correctingRecord = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SportsOrange, contentColor = Color.White)
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { correctingRecord = null }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun StatChip(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
