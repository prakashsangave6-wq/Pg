package com.example.ui.reports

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
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.export.ExportFilter
import com.example.export.GeneratedReportFile
import com.example.export.ReportExporter
import com.example.localization.LocalAppStrings
import com.example.model.AttendanceStatus
import com.example.model.Batch
import com.example.model.Coach
import com.example.model.Student
import com.example.model.UserRole
import com.example.ui.components.SectionHeader
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.SportsOrange
import com.example.ui.theme.SuccessGreen
import com.example.util.TimeUtils

@Composable
fun ReportsScreen(
    students: List<Student>,
    batches: List<Batch>,
    coaches: List<Coach>,
    role: UserRole,
    isExporting: Boolean,
    generatedReports: List<GeneratedReportFile>,
    onExportStudentPdf: (Student, ExportFilter) -> Unit,
    onExportMonthlyPdf: (ExportFilter) -> Unit,
    onExportAcademyExcel: (ExportFilter) -> Unit,
    onExportCsv: (ExportFilter) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current

    var selectedStudentId by remember(students) { mutableStateOf(students.firstOrNull()?.id ?: "") }
    var selectedBatchId by remember { mutableStateOf("") }
    var selectedCoachName by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf("") }
    var monthPrefix by remember { mutableStateOf(TimeUtils.currentMonthPrefixIST()) }
    var yearFilter by remember { mutableStateOf(TimeUtils.todayDateKeyIST().take(4)) }
    var dateFilter by remember { mutableStateOf("") }

    val currentFilter = ExportFilter(
        dateKey = dateFilter.trim(),
        monthPrefix = monthPrefix.trim(),
        year = yearFilter.trim(),
        studentId = selectedStudentId,
        batchId = selectedBatchId,
        coachName = selectedCoachName,
        attendanceStatus = selectedStatus
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = NavyBlue)) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(
                        text = "P&G Academy 360° Report Studio",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Real PDF, 10-Sheet Excel (.xlsx), and UTF-8 CSV reports with Marathi Unicode & Android Share support.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Report Filters
        item {
            SectionHeader("Report Filters")
            Spacer(Modifier.height(8.dp))
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = monthPrefix,
                            onValueChange = { monthPrefix = it },
                            label = { Text("Month (YYYY-MM)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = yearFilter,
                            onValueChange = { yearFilter = it },
                            label = { Text("Year") },
                            modifier = Modifier.weight(0.7f),
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = dateFilter,
                        onValueChange = { dateFilter = it },
                        label = { Text("Specific Date (YYYY-MM-DD, optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    if (students.isNotEmpty()) {
                        Text("Student (for Individual PDF):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            students.forEach { stu ->
                                FilterChip(
                                    selected = selectedStudentId == stu.id,
                                    onClick = { selectedStudentId = stu.id },
                                    label = { Text("${stu.fullName} (${stu.studentCode})") }
                                )
                            }
                        }
                    }

                    if (batches.isNotEmpty() && role != UserRole.PARENT) {
                        Text("Batch Filter:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(selected = selectedBatchId.isBlank(), onClick = { selectedBatchId = "" }, label = { Text("All Batches") })
                            batches.forEach { b ->
                                FilterChip(selected = selectedBatchId == b.id, onClick = { selectedBatchId = b.id }, label = { Text(b.batchName) })
                            }
                        }
                    }

                    if (coaches.isNotEmpty() && role != UserRole.PARENT) {
                        Text("Coach Filter:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(selected = selectedCoachName.isBlank(), onClick = { selectedCoachName = "" }, label = { Text("All Coaches") })
                            coaches.forEach { c ->
                                FilterChip(selected = selectedCoachName == c.fullName, onClick = { selectedCoachName = c.fullName }, label = { Text(c.fullName) })
                            }
                        }
                    }

                    Text("Attendance Status Filter:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(selected = selectedStatus.isBlank(), onClick = { selectedStatus = "" }, label = { Text("All") })
                        AttendanceStatus.entries.forEach { st ->
                            FilterChip(selected = selectedStatus == st.code, onClick = { selectedStatus = st.code }, label = { Text(st.code) })
                        }
                    }
                }
            }
        }

        // Export Actions
        item {
            SectionHeader("Generate & Share Reports")
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val chosenStudent = students.firstOrNull { it.id == selectedStudentId }
                Button(
                    onClick = { if (chosenStudent != null) onExportStudentPdf(chosenStudent, currentFilter) },
                    enabled = !isExporting && chosenStudent != null,
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("export_student_pdf_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SportsOrange, contentColor = Color.White)
                ) {
                    if (isExporting) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    else {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.exportStudentPdf, fontWeight = FontWeight.Bold)
                    }
                }

                if (role != UserRole.PARENT) {
                    Button(
                        onClick = { onExportMonthlyPdf(currentFilter.copy(studentId = "")) },
                        enabled = !isExporting,
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("export_monthly_pdf_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = Color.White)
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.exportMonthlyPdf, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { onExportAcademyExcel(currentFilter.copy(studentId = "")) },
                        enabled = !isExporting,
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("export_excel_xlsx_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White)
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("${strings.exportAcademyExcel} (10 Sheets)", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { onExportCsv(currentFilter.copy(studentId = "")) },
                        enabled = !isExporting,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("export_csv_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.TableView, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.exportCsv, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Generated Reports History
        if (generatedReports.isNotEmpty()) {
            item { SectionHeader("Generated Files (${generatedReports.size})") }
            items(generatedReports) { rep ->
                Card(shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rep.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${rep.file.name} • ${rep.file.length() / 1024} KB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = { ReportExporter.shareFile(context, rep) },
                            modifier = Modifier.testTag("share_report_${rep.file.name}")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = strings.shareReport, tint = SportsOrange)
                        }
                    }
                }
            }
        }
    }
}
