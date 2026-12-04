package com.example.ui.management

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.UserPrefs
import com.example.localization.LocalAppStrings
import com.example.model.AcademyNotification
import com.example.model.AcademySettings
import com.example.model.AuditLog
import com.example.model.Batch
import com.example.model.Coach
import com.example.model.ConsentRecord
import com.example.model.CricketDrills
import com.example.model.FitnessAssessment
import com.example.model.NotificationType
import com.example.model.Student
import com.example.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PerformanceLineChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.SportsOrange
import com.example.ui.theme.SuccessGreen
import com.example.util.TimeUtils
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachesScreen(
    coaches: List<Coach>,
    role: UserRole,
    onBack: () -> Unit,
    onSaveCoach: (Coach, Boolean, () -> Unit) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Coach?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.coachesTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        },
        floatingActionButton = {
            if (role == UserRole.SUPER_ADMIN) {
                FloatingActionButton(
                    onClick = { editing = null; showDialog = true },
                    containerColor = SportsOrange,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_coach_fab")
                ) { Icon(Icons.Default.Add, contentDescription = "Add Coach") }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (coaches.isEmpty()) {
                item { EmptyStateCard(Icons.Default.VerifiedUser, strings.noRecordsYet, "Add Strength & Conditioning coaches and assign them to academy batches.") }
            } else {
                items(coaches, key = { it.id }) { c ->
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(c.specialization, style = MaterialTheme.typography.bodySmall, color = SportsOrange)
                                Text("${c.email} • ${c.phone}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                StatusPill(c.status, if (c.status == "ACTIVE") SuccessGreen.copy(alpha = 0.14f) else ErrorRed.copy(alpha = 0.14f), if (c.status == "ACTIVE") SuccessGreen else ErrorRed)
                                if (role == UserRole.SUPER_ADMIN) {
                                    TextButton(onClick = { editing = c; showDialog = true }) { Text(strings.edit) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf(editing?.fullName ?: "") }
        var email by remember { mutableStateOf(editing?.email ?: "") }
        var phone by remember { mutableStateOf(editing?.phone ?: "") }
        var spec by remember { mutableStateOf(editing?.specialization ?: "Cricket Strength & Conditioning") }
        var qual by remember { mutableStateOf(editing?.qualification ?: "") }
        var coachUid by remember { mutableStateOf(editing?.coachUid ?: "") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editing == null) "Add S&C Coach" else "Edit Coach") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email *") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone *") }, singleLine = true)
                    OutlinedTextField(value = spec, onValueChange = { spec = it }, label = { Text("Specialization") }, singleLine = true)
                    OutlinedTextField(value = qual, onValueChange = { qual = it }, label = { Text("Certification / Qualification") }, singleLine = true)
                    OutlinedTextField(value = coachUid, onValueChange = { coachUid = it }, label = { Text("Coach Account UID (Optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.trim().length >= 2) {
                        val c = (editing ?: Coach()).copy(
                            fullName = name.trim(),
                            email = email.trim(),
                            phone = phone.trim(),
                            specialization = spec.trim(),
                            qualification = qual.trim(),
                            coachUid = coachUid.trim()
                        )
                        onSaveCoach(c, editing != null) { showDialog = false }
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text(strings.cancel) } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchesScreen(
    batches: List<Batch>,
    coaches: List<Coach>,
    role: UserRole,
    onBack: () -> Unit,
    onSaveBatch: (Batch, Boolean, () -> Unit) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Batch?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.batchesTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        },
        floatingActionButton = {
            if (role == UserRole.SUPER_ADMIN) {
                FloatingActionButton(
                    onClick = { editing = null; showDialog = true },
                    containerColor = SportsOrange,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_batch_fab")
                ) { Icon(Icons.Default.Add, contentDescription = "Create Batch") }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (batches.isEmpty()) {
                item { EmptyStateCard(Icons.Default.Schedule, strings.noRecordsYet, "Create training batches with weekly schedules, capacities, and coach assignments.") }
            } else {
                items(batches, key = { it.id }) { b ->
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(b.batchName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                StatusPill("${b.ageGroup} • Cap ${b.capacity}", SportsOrange.copy(alpha = 0.14f), SportsOrange)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Coach: ${b.coachName.ifBlank { "Unassigned" }}", style = MaterialTheme.typography.bodySmall)
                            Text("Days: ${b.trainingDays.joinToString(", ")} • ${b.startTime} - ${b.endTime}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (role == UserRole.SUPER_ADMIN) {
                                TextButton(onClick = { editing = b; showDialog = true }) { Text(strings.edit) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var batchName by remember { mutableStateOf(editing?.batchName ?: "") }
        var ageGroup by remember { mutableStateOf(editing?.ageGroup ?: "U-16") }
        var capacity by remember { mutableStateOf((editing?.capacity ?: 20L).toString()) }
        var selectedCoachId by remember { mutableStateOf(editing?.coachId ?: coaches.firstOrNull()?.id ?: "") }
        var startTime by remember { mutableStateOf(editing?.startTime ?: "06:30") }
        var endTime by remember { mutableStateOf(editing?.endTime ?: "08:15") }
        var selectedDays by remember { mutableStateOf(editing?.trainingDays?.toSet() ?: setOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat")) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editing == null) "Create Academy Batch" else "Edit Batch") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = batchName, onValueChange = { batchName = it }, label = { Text("Batch Name *") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = ageGroup, onValueChange = { ageGroup = it }, label = { Text("Age Group") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = capacity, onValueChange = { capacity = it.filter { c -> c.isDigit() } }, label = { Text("Capacity") }, modifier = Modifier.weight(0.8f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start (HH:mm)") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("End (HH:mm)") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { d ->
                            FilterChip(
                                selected = d in selectedDays,
                                onClick = { selectedDays = if (d in selectedDays) selectedDays - d else selectedDays + d },
                                label = { Text(d) }
                            )
                        }
                    }
                    if (coaches.isNotEmpty()) {
                        Text("Assign Coach (Double-booking checked):", style = MaterialTheme.typography.labelSmall)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            coaches.forEach { c ->
                                FilterChip(selected = selectedCoachId == c.id, onClick = { selectedCoachId = c.id }, label = { Text(c.fullName) })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (batchName.trim().length >= 2) {
                        val coach = coaches.firstOrNull { it.id == selectedCoachId }
                        val b = (editing ?: Batch()).copy(
                            batchName = batchName.trim(),
                            ageGroup = ageGroup.trim().ifBlank { "Open" },
                            capacity = capacity.toLongOrNull()?.coerceIn(1L, 200L) ?: 20L,
                            coachId = coach?.id ?: "",
                            coachName = coach?.fullName ?: "Head S&C Coach",
                            coachUid = coach?.coachUid ?: "",
                            trainingDays = selectedDays.toList(),
                            startTime = startTime.trim(),
                            endTime = endTime.trim()
                        )
                        onSaveBatch(b, editing != null) { showDialog = false }
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text(strings.cancel) } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssessmentsScreen(
    students: List<Student>,
    assessments: List<FitnessAssessment>,
    role: UserRole,
    onBack: () -> Unit,
    onSaveAssessment: (Student, String, String, String, String, Double, Boolean, String, () -> Unit) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    var showAdd by remember { mutableStateOf(false) }
    var filterStudentId by remember { mutableStateOf("ALL") }

    val filtered = remember(assessments, filterStudentId) {
        assessments.filter { filterStudentId == "ALL" || it.studentId == filterStudentId }
            .sortedByDescending { it.testDate }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.assessmentsTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        },
        floatingActionButton = {
            if (role != UserRole.PARENT && students.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showAdd = true },
                    containerColor = SportsOrange,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_assessment_fab")
                ) { Icon(Icons.Default.Add, contentDescription = strings.addAssessment) }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (students.isNotEmpty()) {
                item {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = filterStudentId == "ALL", onClick = { filterStudentId = "ALL" }, label = { Text("All Students") })
                        students.forEach { s ->
                            FilterChip(selected = filterStudentId == s.id, onClick = { filterStudentId = s.id }, label = { Text(s.fullName) })
                        }
                    }
                }
            }

            // Show graph when a single student is selected and has protocol-matched points
            if (filterStudentId != "ALL") {
                val topSeries = filtered.groupBy { "${it.testName}|${it.protocol}|${it.unit}" }.values.maxByOrNull { it.size }
                if (!topSeries.isNullOrEmpty()) {
                    val sample = topSeries.first()
                    item {
                        PerformanceLineChart(
                            title = "${sample.testName} — ${sample.protocol}",
                            unit = sample.unit,
                            points = topSeries.sortedBy { it.testDate }.map { it.testDate to it.measurement }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item { EmptyStateCard(Icons.Default.Assessment, strings.noRecordsYet, "Record 10m/20m Sprint, Agility, Vertical Jump, Plank Hold, or functional strength tests.") }
            } else {
                items(filtered, key = { it.id }) { fa ->
                    Card(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${fa.studentName} • ${fa.testName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (fa.previousResult > 0) {
                                    val positive = fa.improvementPercent >= 0
                                    StatusPill(
                                        String.format(Locale.US, "%+.1f%%", fa.improvementPercent),
                                        if (positive) SuccessGreen.copy(alpha = 0.14f) else ErrorRed.copy(alpha = 0.14f),
                                        if (positive) SuccessGreen else ErrorRed
                                    )
                                } else {
                                    StatusPill("Baseline", NavyBlue.copy(alpha = 0.12f), NavyBlue)
                                }
                            }
                            Text("${fa.measurement} ${fa.unit} (Prev: ${if (fa.previousResult >= 0) "${fa.previousResult} ${fa.unit}" else "None"})", style = MaterialTheme.typography.titleMedium, color = SportsOrange, fontWeight = FontWeight.Bold)
                            Text("${TimeUtils.formatDateDisplayIST(fa.testDate)} • Protocol: ${fa.protocol}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (fa.coachObservation.isNotBlank()) {
                                Text("Coach: ${fa.coachObservation}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var studentId by remember { mutableStateOf(students.firstOrNull()?.id ?: "") }
        var selectedSpecIdx by remember { mutableStateOf(2) } // 10m Sprint default
        val spec = CricketDrills.fitnessTestSpecs[selectedSpecIdx]
        var protocol by remember(selectedSpecIdx) { mutableStateOf(spec.defaultProtocol) }
        var unit by remember(selectedSpecIdx) { mutableStateOf(spec.defaultUnit) }
        var measurement by remember { mutableStateOf("") }
        var testDate by remember { mutableStateOf(TimeUtils.todayDateKeyIST()) }
        var observation by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Record Fitness Assessment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        students.forEach { s ->
                            FilterChip(selected = studentId == s.id, onClick = { studentId = s.id }, label = { Text(s.fullName) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CricketDrills.fitnessTestSpecs.forEachIndexed { i, sp ->
                            FilterChip(selected = selectedSpecIdx == i, onClick = { selectedSpecIdx = i }, label = { Text(sp.testName) })
                        }
                    }
                    OutlinedTextField(value = measurement, onValueChange = { measurement = it }, label = { Text("Measurement ($unit) *") }, singleLine = true)
                    OutlinedTextField(value = protocol, onValueChange = { protocol = it }, label = { Text("Test Protocol *") }, singleLine = true)
                    OutlinedTextField(value = testDate, onValueChange = { testDate = it }, label = { Text("Test Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = observation, onValueChange = { observation = it }, label = { Text("Coach Observation") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val stu = students.firstOrNull { it.id == studentId }
                    val num = measurement.toDoubleOrNull()
                    if (stu != null && num != null && num >= 0.0) {
                        onSaveAssessment(stu, testDate, spec.testName, protocol, unit, num, spec.higherIsBetter, observation) {
                            showAdd = false
                        }
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(strings.cancel) } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notifications: List<AcademyNotification>,
    role: UserRole,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
    onSendAnnouncement: (String, String, NotificationType) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    var showCompose by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.notificationsTitle) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } }
            )
        },
        floatingActionButton = {
            if (role != UserRole.PARENT) {
                FloatingActionButton(
                    onClick = { showCompose = true },
                    containerColor = SportsOrange,
                    contentColor = Color.White
                ) { Icon(Icons.Default.Add, contentDescription = "Send Notice") }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (notifications.isEmpty()) {
                item { EmptyStateCard(Icons.Default.Notifications, strings.noRecordsYet, "Attendance alerts, assessment reminders, and academy announcements appear here.") }
            } else {
                items(notifications, key = { it.id }) { n ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (n.read) MaterialTheme.colorScheme.surface else SportsOrange.copy(alpha = 0.09f)
                        )
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                StatusPill(n.type, NavyBlue.copy(alpha = 0.12f), NavyBlue)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(n.body, style = MaterialTheme.typography.bodySmall)
                            if (!n.read) {
                                TextButton(onClick = { onMarkRead(n.id) }) { Text("Mark as Read") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCompose) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(NotificationType.ANNOUNCEMENT) }
        AlertDialog(
            onDismissRequest = { showCompose = false },
            title = { Text("Send Academy Notification") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NotificationType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.labelEn) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message *") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.trim().length >= 2 && body.trim().length >= 2) {
                        onSendAnnouncement(title.trim(), body.trim(), type)
                        showCompose = false
                    }
                }) { Text("Send") }
            },
            dismissButton = { TextButton(onClick = { showCompose = false }) { Text(strings.cancel) } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    prefs: UserPrefs,
    settings: AcademySettings?,
    role: UserRole,
    userEmail: String,
    userId: String,
    onBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onUpdateNotificationPrefs: (Boolean, Boolean, Boolean, Boolean) -> Unit,
    onSaveAcademySettings: (String, String, String, List<String>, Long) -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    var holidayInput by remember { mutableStateOf("") }
    var holidays by remember(settings) { mutableStateOf(settings?.holidays ?: emptyList()) }
    var retentionDays by remember(settings) { mutableStateOf((settings?.dataRetentionDays ?: 1095L).toString()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.settingsTitle) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = NavyBlue)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(strings.appName, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(strings.companyName, style = MaterialTheme.typography.bodySmall, color = SportsOrange)
                        Spacer(Modifier.height(6.dp))
                        Text("Account: $userEmail", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                        Text("Role: ${role.code} • UID: ${userId.take(12)}...", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                    }
                }
            }

            item {
                SectionHeader("Appearance & Language")
                Spacer(Modifier.height(8.dp))
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(strings.languageLabel, style = MaterialTheme.typography.bodyMedium)
                            OutlinedButton(onClick = onToggleLanguage, modifier = Modifier.testTag("settings_language_toggle")) {
                                Text(if (prefs.languageCode == "mr") "मराठी → English" else "English → मराठी")
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(strings.darkModeLabel, style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = prefs.darkTheme, onCheckedChange = onToggleDarkMode, modifier = Modifier.testTag("settings_dark_switch"))
                        }
                    }
                }
            }

            item {
                SectionHeader("Notification Preferences")
                Spacer(Modifier.height(8.dp))
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrefSwitch("Training Reminders", prefs.notifyReminders) {
                            onUpdateNotificationPrefs(it, prefs.notifyAttendance, prefs.notifyReports, prefs.notifyAnnouncements)
                        }
                        PrefSwitch("Attendance Alerts", prefs.notifyAttendance) {
                            onUpdateNotificationPrefs(prefs.notifyReminders, it, prefs.notifyReports, prefs.notifyAnnouncements)
                        }
                        PrefSwitch("New Report Alerts", prefs.notifyReports) {
                            onUpdateNotificationPrefs(prefs.notifyReminders, prefs.notifyAttendance, it, prefs.notifyAnnouncements)
                        }
                        PrefSwitch("Academy Announcements", prefs.notifyAnnouncements) {
                            onUpdateNotificationPrefs(prefs.notifyReminders, prefs.notifyAttendance, prefs.notifyReports, it)
                        }
                    }
                }
            }

            if (role == UserRole.SUPER_ADMIN) {
                item {
                    SectionHeader("Academy Holidays & Data Retention")
                    Spacer(Modifier.height(8.dp))
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = holidayInput,
                                    onValueChange = { holidayInput = it },
                                    label = { Text("Holiday Date (YYYY-MM-DD)") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                Button(onClick = {
                                    if (holidayInput.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) {
                                        holidays = (holidays + holidayInput).distinct()
                                        holidayInput = ""
                                    }
                                }) { Text("Add") }
                            }
                            if (holidays.isNotEmpty()) {
                                Text("Holidays: ${holidays.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedTextField(
                                value = retentionDays,
                                onValueChange = { retentionDays = it.filter { c -> c.isDigit() } },
                                label = { Text("Minor Data Retention Policy (Days, 30-3650)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onSaveAcademySettings(
                                        settings?.academyName ?: "P&G Academy 360°",
                                        settings?.companyName ?: "Priya Geet Cricket Coach Pvt. Ltd.",
                                        settings?.subtitle ?: "Cricket Strength & Conditioning Academy",
                                        holidays,
                                        retentionDays.toLongOrNull() ?: 1095L
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SportsOrange, contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Save Academy Settings") }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.signOut, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PrefSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditLogsScreen(logs: List<AuditLog>, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.auditLogsTitle) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (logs.isEmpty()) {
                item { EmptyStateCard(Icons.Default.History, strings.noRecordsYet, "Attendance corrections, finalized workout edits, and admissions are immutably logged here.") }
            } else {
                items(logs, key = { it.id }) { log ->
                    Card(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(log.action, style = MaterialTheme.typography.labelLarge, color = SportsOrange, fontWeight = FontWeight.Bold)
                                StatusPill(log.actorRole, NavyBlue.copy(alpha = 0.12f), NavyBlue)
                            }
                            Text(log.summary, style = MaterialTheme.typography.bodyMedium)
                            Text("Reason: ${log.reason} • Actor: ${log.actorName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyAndConsentScreen(consents: List<ConsentRecord>, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.privacyConsentTitle) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = NavyBlue)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Child Data Privacy Policy (v1.0)", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(
                            "• Mandatory guardian consent before storing minor student profiles or photos.\n" +
                                "• Zero public student exposure — all Firestore queries enforce UID-scoped role access.\n" +
                                "• Voluntary training restriction notes are restricted to authorized academy staff.\n" +
                                "• Immutable audit logs record every attendance correction and finalized session edit.\n" +
                                "• Configurable data retention & authorized export/deletion workflows.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.86f)
                        )
                    }
                }
            }
            item { SectionHeader("Recorded Guardian Consents (${consents.size})") }
            if (consents.isEmpty()) {
                item { EmptyStateCard(Icons.Default.PrivacyTip, strings.noRecordsYet, "Signed guardian consent records created during student admission appear here.") }
            } else {
                items(consents, key = { it.id }) { c ->
                    Card(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Text("${c.studentName} • Guardian: ${c.guardianName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Contact: ${c.guardianContact} • Date: ${c.consentDate} • Policy ${c.consentVersion}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill("Data: ${if (c.dataProcessingConsent) "Yes" else "No"}", SuccessGreen.copy(alpha = 0.14f), SuccessGreen)
                                StatusPill("Photo: ${if (c.photoConsent) "Yes" else "No"}", NavyBlue.copy(alpha = 0.12f), NavyBlue)
                                StatusPill("Restrictions: ${if (c.healthNotesConsent) "Yes" else "No"}", SportsOrange.copy(alpha = 0.14f), SportsOrange)
                            }
                        }
                    }
                }
            }
        }
    }
}
