package com.example.ui.students

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.example.localization.LocalAppStrings
import com.example.model.AdmissionStatus
import com.example.model.AttendanceRecord
import com.example.model.Batch
import com.example.model.CricketRole
import com.example.model.FitnessAssessment
import com.example.model.Student
import com.example.model.UserRole
import com.example.model.WorkoutLog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PerformanceLineChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.SportsOrange
import com.example.ui.theme.SuccessGreen
import com.example.util.TimeUtils
import java.util.Locale

@Composable
fun StudentsScreen(
    students: List<Student>,
    batches: List<Batch>,
    attendance: List<AttendanceRecord>,
    workouts: List<WorkoutLog>,
    assessments: List<FitnessAssessment>,
    role: UserRole,
    isMarathi: Boolean,
    initialSelectedStudentId: String?,
    openAdmissionFormTrigger: Boolean,
    onClearInitialTriggers: () -> Unit,
    onPickPhotoCopy: (android.net.Uri) -> String?,
    onSaveStudent: (Student, Boolean, Boolean, Boolean, () -> Unit) -> Unit,
    onDeleteStudent: (Student) -> Unit,
    onExportStudentPdf: (Student, ExportFilter) -> Unit
) {
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var batchFilter by remember { mutableStateOf("ALL") }
    var sortBy by remember { mutableStateOf("NAME") } // NAME, CODE, AGE

    var selectedStudentId by remember(initialSelectedStudentId) { mutableStateOf(initialSelectedStudentId) }
    var editingStudent by remember { mutableStateOf<Student?>(null) }
    var showForm by remember(openAdmissionFormTrigger) { mutableStateOf(openAdmissionFormTrigger) }

    if (showForm) {
        StudentAdmissionFormScreen(
            existing = editingStudent,
            batches = batches,
            existingCount = students.size,
            isMarathi = isMarathi,
            onPickPhotoCopy = onPickPhotoCopy,
            onDismiss = {
                showForm = false
                editingStudent = null
                onClearInitialTriggers()
            },
            onSave = { stu, isUpdate, photoConsent, healthConsent ->
                onSaveStudent(stu, isUpdate, photoConsent, healthConsent) {
                    showForm = false
                    editingStudent = null
                    onClearInitialTriggers()
                }
            }
        )
        return
    }

    val activeDetail = students.firstOrNull { it.id == selectedStudentId }
    if (activeDetail != null) {
        StudentDetailDashboardScreen(
            student = activeDetail,
            attendance = attendance.filter { it.studentId == activeDetail.id },
            workouts = workouts.filter { it.studentId == activeDetail.id },
            assessments = assessments.filter { it.studentId == activeDetail.id },
            role = role,
            isMarathi = isMarathi,
            onBack = {
                selectedStudentId = null
                onClearInitialTriggers()
            },
            onEdit = {
                editingStudent = activeDetail
                showForm = true
            },
            onDelete = {
                onDeleteStudent(activeDetail)
                selectedStudentId = null
            },
            onExportPdf = { periodFilter ->
                onExportStudentPdf(activeDetail, periodFilter)
            }
        )
        return
    }

    val filtered = remember(students, searchQuery, statusFilter, batchFilter, sortBy) {
        students.filter { s ->
            val q = searchQuery.trim()
            val matchesQuery = q.isBlank() ||
                s.fullName.contains(q, ignoreCase = true) ||
                s.studentCode.contains(q, ignoreCase = true) ||
                s.batchName.contains(q, ignoreCase = true)
            val matchesStatus = statusFilter == "ALL" || s.admissionStatus == statusFilter
            val matchesBatch = batchFilter == "ALL" || s.batchId == batchFilter
            matchesQuery && matchesStatus && matchesBatch
        }.let { list ->
            when (sortBy) {
                "CODE" -> list.sortedBy { it.studentCode }
                "AGE" -> list.sortedBy { it.age }
                else -> list.sortedBy { it.fullName.lowercase(Locale.US) }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth().testTag("students_search_input"),
                    placeholder = { Text(strings.searchHint) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL", "ACTIVE", "INACTIVE", "COMPLETED").forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text(st) }
                        )
                    }
                    FilterChip(
                        selected = sortBy == "NAME",
                        onClick = { sortBy = if (sortBy == "NAME") "CODE" else if (sortBy == "CODE") "AGE" else "NAME" },
                        label = { Text("Sort: $sortBy") }
                    )
                }
            }

            if (batches.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = batchFilter == "ALL",
                            onClick = { batchFilter = "ALL" },
                            label = { Text("All Batches") }
                        )
                        batches.forEach { batch ->
                            FilterChip(
                                selected = batchFilter == batch.id,
                                onClick = { batchFilter = batch.id },
                                label = { Text(batch.batchName) }
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Groups,
                        title = strings.noRecordsYet,
                        subtitle = if (role == UserRole.SUPER_ADMIN) {
                            "Tap + to admit your first cricket student with guardian consent."
                        } else {
                            "No student profiles match your access scope or search."
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { student ->
                    val stats = TimeUtils.calculateAttendanceStats(attendance.filter { it.studentId == student.id })
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_card_${student.studentCode}")
                            .clickable { selectedStudentId = student.id },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudentAvatar(student.fullName, student.photoPath, size = 54.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = student.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    StatusPill(
                                        text = student.admissionStatus,
                                        containerColor = when (student.admissionStatus) {
                                            "ACTIVE" -> SuccessGreen.copy(alpha = 0.14f)
                                            "COMPLETED" -> NavyBlue.copy(alpha = 0.14f)
                                            else -> ErrorRed.copy(alpha = 0.14f)
                                        },
                                        contentColor = when (student.admissionStatus) {
                                            "ACTIVE" -> SuccessGreen
                                            "COMPLETED" -> NavyBlue
                                            else -> ErrorRed
                                        }
                                    )
                                }
                                Text(
                                    text = "${student.studentCode} • Age ${student.age} • ${CricketRole.from(student.cricketRole).labelEn}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = student.batchName.ifBlank { "Unassigned Batch" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SportsOrange,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Att: ${String.format(Locale.US, "%.0f%%", stats.attendancePercentage)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SuccessGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (role == UserRole.SUPER_ADMIN) {
            FloatingActionButton(
                onClick = {
                    editingStudent = null
                    showForm = true
                },
                containerColor = SportsOrange,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .testTag("add_student_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.addStudent)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentAdmissionFormScreen(
    existing: Student?,
    batches: List<Batch>,
    existingCount: Int,
    isMarathi: Boolean,
    onPickPhotoCopy: (android.net.Uri) -> String?,
    onDismiss: () -> Unit,
    onSave: (Student, Boolean, Boolean, Boolean) -> Unit
) {
    BackHandler(onBack = onDismiss)
    val strings = LocalAppStrings.current

    val generatedCode = remember(existing, existingCount) {
        existing?.studentCode?.takeIf { it.isNotBlank() } ?: TimeUtils.generateStudentCode(existingCount)
    }
    var fullName by remember { mutableStateOf(existing?.fullName ?: "") }
    var photoPath by remember { mutableStateOf(existing?.photoPath ?: "") }
    var dob by remember { mutableStateOf(existing?.dob ?: "2012-05-14") }
    var gender by remember { mutableStateOf(existing?.gender ?: "Male") }
    var admissionDate by remember { mutableStateOf(existing?.admissionDate ?: TimeUtils.todayDateKeyIST()) }
    var selectedBatchId by remember { mutableStateOf(existing?.batchId ?: batches.firstOrNull()?.id ?: "") }
    var trainingSchedule by remember { mutableStateOf(existing?.trainingSchedule ?: batches.firstOrNull()?.let { "${it.startTime}-${it.endTime}" } ?: "06:30 - 08:15") }
    var studentMobile by remember { mutableStateOf(existing?.studentMobile ?: "") }
    var guardianName by remember { mutableStateOf(existing?.guardianName ?: "") }
    var guardianContact by remember { mutableStateOf(existing?.guardianContact ?: "") }
    var guardianEmail by remember { mutableStateOf(existing?.guardianEmail ?: "") }
    var guardianUid by remember { mutableStateOf(existing?.guardianUid ?: "") }
    var emergencyContact by remember { mutableStateOf(existing?.emergencyContact ?: "") }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var schoolName by remember { mutableStateOf(existing?.schoolName ?: "") }
    var cricketRole by remember { mutableStateOf(existing?.cricketRole ?: CricketRole.ALL_ROUNDER.code) }
    var battingHand by remember { mutableStateOf(existing?.battingHand ?: "Right-Handed") }
    var bowlingStyle by remember { mutableStateOf(existing?.bowlingStyle ?: "Right-Arm Medium") }
    var trainingGoal by remember { mutableStateOf(existing?.trainingGoal ?: "") }
    var trainingRestrictions by remember { mutableStateOf(existing?.trainingRestrictions ?: "") }
    var admissionStatus by remember { mutableStateOf(existing?.admissionStatus ?: AdmissionStatus.ACTIVE.code) }
    var guardianConsentSigned by remember { mutableStateOf(existing?.guardianConsentSigned ?: false) }
    var photoConsent by remember { mutableStateOf(existing?.photoPath?.isNotBlank() ?: false) }
    var healthNotesConsent by remember { mutableStateOf(existing?.trainingRestrictions?.isNotBlank() ?: false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val computedAge = TimeUtils.calculateAgeFromDob(dob)

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = onPickPhotoCopy(uri)
            if (savedPath != null) photoPath = savedPath
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) strings.addStudent else "${strings.edit}: ${existing.studentCode}") },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Photo + Auto ID Banner
            Card(shape = RoundedCornerShape(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StudentAvatar(fullName.ifBlank { "PG" }, photoPath, size = 56.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Student ID: $generatedCode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Auto-Calculated Age: $computedAge yrs", style = MaterialTheme.typography.bodySmall, color = SportsOrange)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            photoConsent = true
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("pick_student_photo_button")
                    ) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = "Upload photo", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Photo")
                    }
                }
            }

            SectionHeader("Student Identity")
            OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name *") }, modifier = Modifier.fillMaxWidth().testTag("student_name_input"), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("DOB (YYYY-MM-DD) *") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = admissionDate, onValueChange = { admissionDate = it }, label = { Text("Admission Date *") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = gender, onValueChange = { gender = it }, label = { Text("Gender (Optional)") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = schoolName, onValueChange = { schoolName = it }, label = { Text("School (Optional)") }, modifier = Modifier.weight(1f), singleLine = true)
            }

            SectionHeader("Batch & Cricket Profile")
            if (batches.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    batches.forEach { batch ->
                        FilterChip(
                            selected = selectedBatchId == batch.id,
                            onClick = {
                                selectedBatchId = batch.id
                                trainingSchedule = "${batch.trainingDays.joinToString("/")} ${batch.startTime}-${batch.endTime}"
                            },
                            label = { Text(batch.batchName) }
                        )
                    }
                }
            }
            OutlinedTextField(value = trainingSchedule, onValueChange = { trainingSchedule = it }, label = { Text("Training Schedule") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CricketRole.entries.forEach { r ->
                    FilterChip(
                        selected = cricketRole == r.code,
                        onClick = { cricketRole = r.code },
                        label = { Text(if (isMarathi) r.labelMr else r.labelEn) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = battingHand, onValueChange = { battingHand = it }, label = { Text("Batting Hand") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = bowlingStyle, onValueChange = { bowlingStyle = it }, label = { Text("Bowling Style") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            OutlinedTextField(value = trainingGoal, onValueChange = { trainingGoal = it }, label = { Text("Training Goal") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                value = trainingRestrictions,
                onValueChange = { trainingRestrictions = it },
                label = { Text("Voluntary Training Restrictions (Staff-Only)") },
                modifier = Modifier.fillMaxWidth()
            )

            SectionHeader("Parent / Guardian & Emergency Details")
            OutlinedTextField(value = guardianName, onValueChange = { guardianName = it }, label = { Text("Parent / Guardian Name *") }, modifier = Modifier.fillMaxWidth().testTag("guardian_name_input"), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = guardianContact, onValueChange = { guardianContact = it }, label = { Text("Guardian Mobile *") }, modifier = Modifier.weight(1f).testTag("guardian_phone_input"), singleLine = true)
                OutlinedTextField(value = emergencyContact, onValueChange = { emergencyContact = it }, label = { Text("Emergency Contact *") }, modifier = Modifier.weight(1f).testTag("emergency_phone_input"), singleLine = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = studentMobile, onValueChange = { studentMobile = it }, label = { Text("Student Mobile (Opt)") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = guardianEmail, onValueChange = { guardianEmail = it }, label = { Text("Guardian Email (Opt)") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            OutlinedTextField(value = guardianUid, onValueChange = { guardianUid = it }, label = { Text("Verified Guardian Account UID (for Parent Portal Link)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Residential Address") }, modifier = Modifier.fillMaxWidth())

            SectionHeader("Admission Status & Minor Data Consent")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdmissionStatus.entries.forEach { st ->
                    FilterChip(
                        selected = admissionStatus == st.code,
                        onClick = { admissionStatus = st.code },
                        label = { Text(if (isMarathi) st.labelMr else st.labelEn) }
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = guardianConsentSigned,
                            onCheckedChange = { guardianConsentSigned = it },
                            modifier = Modifier.testTag("guardian_consent_checkbox")
                        )
                        Text(
                            text = "Guardian Consent Signed * (Data storage, training records & child privacy policy v1.0)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = photoConsent, onCheckedChange = { photoConsent = it })
                        Text("Guardian Photo Consent (Private profile & PDF report photo)", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = healthNotesConsent, onCheckedChange = { healthNotesConsent = it })
                        Text("Voluntary Training Restriction Note Consent (Staff-only visibility)", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (validationError != null) {
                Text(validationError!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    when {
                        fullName.trim().length < 2 -> validationError = "Enter student full name (min 2 chars)."
                        guardianName.trim().length < 2 -> validationError = "Enter parent/guardian name."
                        guardianContact.trim().length < 7 -> validationError = "Enter valid guardian contact number."
                        emergencyContact.trim().length < 7 -> validationError = "Enter valid emergency contact number."
                        !guardianConsentSigned -> validationError = strings.guardianConsentRequired
                        else -> {
                            validationError = null
                            val selectedBatch = batches.firstOrNull { it.id == selectedBatchId }
                            val stu = (existing ?: Student()).copy(
                                studentCode = generatedCode,
                                fullName = fullName.trim(),
                                photoPath = if (photoConsent) photoPath else "",
                                dob = dob.trim(),
                                age = computedAge,
                                gender = gender.trim(),
                                admissionDate = admissionDate.trim(),
                                batchId = selectedBatch?.id ?: selectedBatchId,
                                batchName = selectedBatch?.batchName ?: (existing?.batchName ?: "General S&C Batch"),
                                trainingSchedule = trainingSchedule.trim(),
                                studentMobile = studentMobile.trim(),
                                guardianName = guardianName.trim(),
                                guardianContact = guardianContact.trim(),
                                guardianEmail = guardianEmail.trim(),
                                guardianUid = guardianUid.trim(),
                                emergencyContact = emergencyContact.trim(),
                                address = address.trim(),
                                schoolName = schoolName.trim(),
                                cricketRole = cricketRole,
                                battingHand = battingHand.trim(),
                                bowlingStyle = bowlingStyle.trim(),
                                trainingGoal = trainingGoal.trim(),
                                trainingRestrictions = if (healthNotesConsent) trainingRestrictions.trim() else "",
                                guardianConsentSigned = guardianConsentSigned,
                                consentSummary = "Signed v1.0 (Photo=$photoConsent, HealthNotes=$healthNotesConsent)",
                                admissionStatus = admissionStatus,
                                coachUid = selectedBatch?.coachUid ?: existing?.coachUid ?: ""
                            )
                            onSave(stu, existing != null, photoConsent, healthNotesConsent)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_student_button"),
                colors = ButtonDefaults.buttonColors(containerColor = SportsOrange, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(strings.save, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDetailDashboardScreen(
    student: Student,
    attendance: List<AttendanceRecord>,
    workouts: List<WorkoutLog>,
    assessments: List<FitnessAssessment>,
    role: UserRole,
    isMarathi: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onExportPdf: (ExportFilter) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    var periodFilter by remember { mutableStateOf("ALL") } // WEEK, MONTH, ALL
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val monthPrefix = TimeUtils.currentMonthPrefixIST()
    val filteredAtt = remember(attendance, periodFilter) {
        when (periodFilter) {
            "MONTH" -> attendance.filter { it.dateKey.startsWith(monthPrefix) }
            "WEEK" -> attendance.sortedByDescending { it.dateKey }.take(7)
            else -> attendance
        }
    }
    val filteredWorkouts = remember(workouts, periodFilter) {
        when (periodFilter) {
            "MONTH" -> workouts.filter { it.dateKey.startsWith(monthPrefix) }
            "WEEK" -> workouts.sortedByDescending { it.dateKey }.take(7)
            else -> workouts
        }
    }

    val stats = TimeUtils.calculateAttendanceStats(filteredAtt)
    val protocolGroups = remember(assessments) {
        assessments.groupBy { "${it.testName} (${it.unit}) • ${it.protocol}" }
    }
    var selectedProtocolKey by remember(protocolGroups) {
        mutableStateOf(protocolGroups.keys.firstOrNull() ?: "")
    }
    val selectedSeries = protocolGroups[selectedProtocolKey]
        .orEmpty()
        .sortedBy { it.testDate }
        .map { it.testDate to it.measurement }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(student.fullName) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            onExportPdf(
                                ExportFilter(
                                    studentId = student.id,
                                    monthPrefix = if (periodFilter == "MONTH") monthPrefix else ""
                                )
                            )
                        },
                        modifier = Modifier.testTag("export_student_pdf_action")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = strings.exportStudentPdf, tint = SportsOrange)
                    }
                    if (role == UserRole.SUPER_ADMIN) {
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_student_action")) {
                            Icon(Icons.Default.Edit, contentDescription = strings.edit)
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = ErrorRed)
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = NavyBlue)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudentAvatar(student.fullName, student.photoPath, size = 68.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(student.fullName, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                            Text("${student.studentCode} • Age ${student.age} • ${student.batchName}", style = MaterialTheme.typography.bodySmall, color = SportsOrange)
                            Text("Admitted: ${student.admissionDate} • ${student.cricketRole} (${student.battingHand})", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                            Text("Guardian: ${student.guardianName} (${student.guardianContact})", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                        }
                    }
                }
            }

            // Period filter chips
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("WEEK" to "Last 7 Days", "MONTH" to "This Month", "ALL" to "All Time").forEach { (key, label) ->
                        FilterChip(
                            selected = periodFilter == key,
                            onClick = { periodFilter = key },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // Progress KPI Strip
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SummaryBox("Attendance", String.format(Locale.US, "%.1f%%", stats.attendancePercentage), SuccessGreen, Modifier.weight(1f))
                    SummaryBox("Hours", String.format(Locale.US, "%.1fh", stats.totalTrainingHours), SportsOrange, Modifier.weight(1f))
                    SummaryBox("Sessions", "${filteredWorkouts.count { it.finalized }}", NavyBlue, Modifier.weight(1f))
                    SummaryBox("Days", "${stats.presentDays + stats.lateArrivals}/${stats.eligibleSessions}", Color(0xFF0EA5E9), Modifier.weight(1f))
                }
            }

            if (role != UserRole.PARENT && student.trainingRestrictions.isNotBlank()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = ErrorRed.copy(alpha = 0.1f))) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Staff-Only Training Restriction Note", style = MaterialTheme.typography.labelMedium, color = ErrorRed, fontWeight = FontWeight.Bold)
                            Text(student.trainingRestrictions, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Performance Graph by Protocol
            item {
                SectionHeader("Fitness Performance Graph")
                if (protocolGroups.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        protocolGroups.keys.forEach { key ->
                            FilterChip(
                                selected = selectedProtocolKey == key,
                                onClick = { selectedProtocolKey = key },
                                label = { Text(key.substringBefore(" •")) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val sample = protocolGroups[selectedProtocolKey]?.firstOrNull()
                    PerformanceLineChart(
                        title = selectedProtocolKey.ifBlank { "Assessment" },
                        unit = sample?.unit ?: "",
                        points = selectedSeries
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    Text("No fitness assessments recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Coach Feedback & Recent Workouts
            item { SectionHeader("Workout History & Coach Feedback (${filteredWorkouts.size})") }
            items(filteredWorkouts.sortedByDescending { it.dateKey }.take(10), key = { it.id }) { wk ->
                Card(shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${TimeUtils.formatDateDisplayIST(wk.dateKey)} • ${wk.sessionObjective}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            StatusPill(if (wk.finalized) "Finalized" else "Draft", if (wk.finalized) SuccessGreen.copy(alpha = 0.14f) else SportsOrange.copy(alpha = 0.14f), if (wk.finalized) SuccessGreen else SportsOrange)
                        }
                        Text("Duration: ${wk.durationMinutes} min • Completed: ${wk.completedCount} • RPE: ${wk.effortRating}/10", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (wk.coachComments.isNotBlank()) {
                            Text("Coach: ${wk.coachComments}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Attendance History
            item { SectionHeader("Attendance History (${filteredAtt.size})") }
            items(filteredAtt.sortedByDescending { it.dateKey }.take(15), key = { it.id }) { rec ->
                Card(shape = RoundedCornerShape(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(TimeUtils.formatDateDisplayIST(rec.dateKey), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("In: ${rec.checkInDisplay.ifBlank { "--" }} • Out: ${rec.checkOutDisplay.ifBlank { "--" }} • ${TimeUtils.formatDurationHoursMinutes(rec.durationMinutes, isMarathi)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(rec.status, NavyBlue.copy(alpha = 0.12f), NavyBlue)
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Student Record?") },
            text = { Text("Remove ${student.fullName} (${student.studentCode})? This authorized deletion will be logged in the academy audit trail.") },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirm = false; onDelete() }) {
                    Text(strings.delete, color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun SummaryBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(14.dp)) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
