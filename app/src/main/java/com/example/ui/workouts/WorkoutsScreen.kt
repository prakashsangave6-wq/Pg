package com.example.ui.workouts

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.model.AttendanceRecord
import com.example.model.CricketDrills
import com.example.model.ExerciseCompletion
import com.example.model.ExerciseEntry
import com.example.model.Student
import com.example.model.UserRole
import com.example.model.WorkoutLog
import com.example.model.WorkoutTemplate
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.SportsOrange
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.util.TimeUtils

@Composable
fun WorkoutsScreen(
    students: List<Student>,
    workouts: List<WorkoutLog>,
    templates: List<WorkoutTemplate>,
    attendance: List<AttendanceRecord>,
    role: UserRole,
    openEditorTrigger: Boolean,
    onClearTrigger: () -> Unit,
    onSaveWorkout: (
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
        correctionReason: String,
        wasAlreadyFinalized: Boolean,
        onComplete: () -> Unit
    ) -> Unit,
    onSaveTemplate: (String, String, String, String, List<ExerciseEntry>, () -> Unit) -> Unit
) {
    val strings = LocalAppStrings.current
    var showEditor by remember(openEditorTrigger) { mutableStateOf(openEditorTrigger) }
    var editingLog by remember { mutableStateOf<WorkoutLog?>(null) }
    var viewingReport by remember { mutableStateOf<WorkoutLog?>(null) }
    var studentFilterId by remember { mutableStateOf("ALL") }

    if (showEditor) {
        WorkoutEditorScreen(
            existing = editingLog,
            students = students,
            allWorkouts = workouts,
            templates = templates,
            onBack = {
                showEditor = false
                editingLog = null
                onClearTrigger()
            },
            onSaveTemplate = onSaveTemplate,
            onSave = { existingId, stu, dateKey, start, end, dur, obj, warm, cool, recov, exList, effort, comments, nextRec, finalize, corrReason, wasFinalized ->
                onSaveWorkout(
                    existingId, stu, dateKey, start, end, dur, obj, warm, cool, recov, exList, effort, comments, nextRec, finalize, corrReason, wasFinalized
                ) {
                    showEditor = false
                    editingLog = null
                    onClearTrigger()
                }
            }
        )
        return
    }

    val activeReport = viewingReport
    if (activeReport != null) {
        val matchingAtt = attendance.firstOrNull {
            it.studentId == activeReport.studentId && it.dateKey == activeReport.dateKey
        }
        DailyTrainingReportScreen(
            log = activeReport,
            attendanceRecord = matchingAtt,
            role = role,
            onBack = { viewingReport = null },
            onEdit = {
                editingLog = activeReport
                viewingReport = null
                showEditor = true
            }
        )
        return
    }

    val filtered = remember(workouts, studentFilterId) {
        workouts.filter { studentFilterId == "ALL" || it.studentId == studentFilterId }
            .sortedByDescending { it.dateKey }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (students.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(selected = studentFilterId == "ALL", onClick = { studentFilterId = "ALL" }, label = { Text("All Students") })
                        students.forEach { stu ->
                            FilterChip(selected = studentFilterId == stu.id, onClick = { studentFilterId = stu.id }, label = { Text(stu.fullName) })
                        }
                    }
                }
            }

            if (templates.isNotEmpty() && role != UserRole.PARENT) {
                item {
                    SectionHeader("${strings.templates} (${templates.size})")
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        templates.forEach { tpl ->
                            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = NavyBlue)) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(tpl.name, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("${tpl.ageGroup} • ${tpl.exercises.size} drills", style = MaterialTheme.typography.labelSmall, color = SportsOrange)
                                }
                            }
                        }
                    }
                }
            }

            item { SectionHeader("Strength & Conditioning Sessions (${filtered.size})") }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.FitnessCenter,
                        title = strings.noRecordsYet,
                        subtitle = if (role != UserRole.PARENT) "Tap + to log a student's cricket S&C workout and generate a Daily Training Report."
                        else "Assigned workouts and finalized daily training reports will appear here."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { log ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("workout_card_${log.id}")
                            .clickable { viewingReport = log },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${log.studentName} (${log.studentCode})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${TimeUtils.formatDateDisplayIST(log.dateKey)} • ${log.startTime} - ${log.endTime} (${log.durationMinutes} min)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(
                                    text = if (log.finalized) "Finalized" else "Draft",
                                    containerColor = if (log.finalized) SuccessGreen.copy(alpha = 0.14f) else WarningAmber.copy(alpha = 0.16f),
                                    contentColor = if (log.finalized) SuccessGreen else WarningAmber
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(log.sessionObjective, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = SportsOrange)
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Drills: ${log.exercises.size}", style = MaterialTheme.typography.labelSmall)
                                Text("Completed: ${log.completedCount}", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                                Text("Missed: ${log.missedCount}", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                                Text("RPE: ${log.effortRating}/10", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        if (role != UserRole.PARENT) {
            FloatingActionButton(
                onClick = {
                    editingLog = null
                    showEditor = true
                },
                containerColor = SportsOrange,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .testTag("add_workout_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.logWorkout)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutEditorScreen(
    existing: WorkoutLog?,
    students: List<Student>,
    allWorkouts: List<WorkoutLog>,
    templates: List<WorkoutTemplate>,
    onBack: () -> Unit,
    onSaveTemplate: (String, String, String, String, List<ExerciseEntry>, () -> Unit) -> Unit,
    onSave: (String, Student, String, String, String, Long, String, String, String, String, List<ExerciseEntry>, Long, String, String, Boolean, String, Boolean) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current

    var selectedStudentId by remember { mutableStateOf(existing?.studentId ?: students.firstOrNull()?.id ?: "") }
    val selectedStudent = students.firstOrNull { it.id == selectedStudentId }
    var dateKey by remember { mutableStateOf(existing?.dateKey ?: TimeUtils.todayDateKeyIST()) }
    var startTime by remember { mutableStateOf(existing?.startTime ?: "06:30 AM") }
    var endTime by remember { mutableStateOf(existing?.endTime ?: "08:00 AM") }
    var durationMinText by remember { mutableStateOf((existing?.durationMinutes ?: 90L).toString()) }
    var objective by remember { mutableStateOf(existing?.sessionObjective ?: "Cricket Speed, Core & Functional Strength") }
    var warmupNotes by remember { mutableStateOf(existing?.warmupNotes ?: "10 min dynamic mobility & running mechanics") }
    var cooldownNotes by remember { mutableStateOf(existing?.cooldownNotes ?: "10 min static stretching & breathing") }
    var recoveryNotes by remember { mutableStateOf(existing?.recoveryNotes ?: "Hydration + light foam rolling") }
    var effortRating by remember { mutableFloatStateOf((existing?.effortRating ?: 6L).toFloat()) }
    var coachComments by remember { mutableStateOf(existing?.coachComments ?: "") }
    var nextRecommendations by remember { mutableStateOf(existing?.nextSessionRecommendations ?: "") }
    var correctionReason by remember { mutableStateOf("") }
    var showDrillPicker by remember { mutableStateOf(false) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val exercises = remember {
        mutableStateListOf<ExerciseEntry>().apply {
            if (existing != null) addAll(existing.parsedExercises())
            else addAll(CricketDrills.sampleDrills.take(4))
        }
    }

    // Look up Previous Session Performance for this student!
    val previousSession = remember(selectedStudentId, allWorkouts, existing) {
        allWorkouts
            .filter { it.studentId == selectedStudentId && it.id != existing?.id }
            .maxByOrNull { it.dateKey }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) strings.logWorkout else "Edit Workout") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showSaveTemplateDialog = true }) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = "Save as template", tint = SportsOrange)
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
            // Youth Load Safety Reminder (Mandatory per Section 6)
            Surface(
                color = WarningAmber.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = WarningAmber)
                    Spacer(Modifier.width(10.dp))
                    Text(strings.youthLoadSafetyNotice, style = MaterialTheme.typography.bodySmall)
                }
            }

            // Select Student
            SectionHeader("Select Student")
            if (students.isEmpty()) {
                Text("Admit at least one student first.", color = ErrorRed)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    students.forEach { stu ->
                        FilterChip(
                            selected = selectedStudentId == stu.id,
                            onClick = { selectedStudentId = stu.id },
                            label = { Text("${stu.fullName} (${stu.age}y)") }
                        )
                    }
                }
            }

            // Previous Session Performance Card
            if (previousSession != null) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyBlue)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.History, contentDescription = null, tint = SportsOrange, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("${strings.previousSession} (${TimeUtils.formatDateDisplayIST(previousSession.dateKey)})", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${previousSession.sessionObjective} • Completed ${previousSession.completedCount}/${previousSession.exercises.size} • RPE ${previousSession.effortRating}/10",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        previousSession.parsedExercises().take(3).forEach { prevEx ->
                            Text(
                                text = "• ${prevEx.name}: ${prevEx.sets}x${prevEx.reps}${if (prevEx.weightKg > 0) " @ ${prevEx.weightKg}kg" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SportsOrange
                            )
                        }
                        if (previousSession.nextSessionRecommendations.isNotBlank()) {
                            Text("Prev Rec: ${previousSession.nextSessionRecommendations}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        }
                    }
                }
            }

            // Load Reusable Template
            if (templates.isNotEmpty()) {
                SectionHeader("Apply Workout Template")
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    templates.forEach { tpl ->
                        OutlinedButton(onClick = {
                            objective = tpl.objective.ifBlank { tpl.name }
                            exercises.clear()
                            exercises.addAll(tpl.parsedExercises())
                        }) {
                            Text(tpl.name)
                        }
                    }
                }
            }

            // Session Timing & Objective
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = dateKey, onValueChange = { dateKey = it }, label = { Text("Date (YYYY-MM-DD)") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = durationMinText, onValueChange = { durationMinText = it.filter { c -> c.isDigit() } }, label = { Text("Duration (Min)") }, modifier = Modifier.weight(0.8f), singleLine = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start Time") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("End Time") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            OutlinedTextField(value = objective, onValueChange = { objective = it }, label = { Text("Session Objective *") }, modifier = Modifier.fillMaxWidth().testTag("workout_objective_input"))
            OutlinedTextField(value = warmupNotes, onValueChange = { warmupNotes = it }, label = { Text("Warm-up Protocol") }, modifier = Modifier.fillMaxWidth())

            // Editable Exercises List
            SectionHeader(
                title = "Exercises (${exercises.size})",
                actionLabel = "+ Add Drill",
                onActionClick = { showDrillPicker = true }
            )

            exercises.forEachIndexed { idx, ex ->
                ExerciseEditorCard(
                    entry = ex,
                    onUpdate = { updated -> exercises[idx] = updated },
                    onRemove = { exercises.removeAt(idx) }
                )
            }

            OutlinedTextField(value = recoveryNotes, onValueChange = { recoveryNotes = it }, label = { Text("Recovery Notes") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = cooldownNotes, onValueChange = { cooldownNotes = it }, label = { Text("Cool-down Protocol") }, modifier = Modifier.fillMaxWidth())

            Text("Session Effort Rating (RPE): ${effortRating.toInt()}/10", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Slider(value = effortRating, onValueChange = { effortRating = it }, valueRange = 1f..10f, steps = 8)

            OutlinedTextField(value = coachComments, onValueChange = { coachComments = it }, label = { Text("Coach Comments & Observations") }, modifier = Modifier.fillMaxWidth().testTag("workout_comments_input"))
            OutlinedTextField(value = nextRecommendations, onValueChange = { nextRecommendations = it }, label = { Text("Next Session Recommendations") }, modifier = Modifier.fillMaxWidth())

            if (existing?.finalized == true) {
                OutlinedTextField(
                    value = correctionReason,
                    onValueChange = { correctionReason = it },
                    label = { Text("Mandatory Correction Reason (Finalized Session) *") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (validationError != null) {
                Text(validationError!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val stu = selectedStudent
                        if (stu == null) {
                            validationError = "Please select a student."
                        } else if (objective.isBlank()) {
                            validationError = "Please enter a session objective."
                        } else {
                            onSave(
                                existing?.id ?: "", stu, dateKey, startTime, endTime,
                                durationMinText.toLongOrNull() ?: 60L, objective, warmupNotes, cooldownNotes, recoveryNotes,
                                exercises.toList(), effortRating.toLong(), coachComments, nextRecommendations,
                                false, correctionReason, existing?.finalized == true
                            )
                        }
                    },
                    modifier = Modifier.weight(1f).height(50.dp).testTag("save_workout_draft_button")
                ) {
                    Text(strings.saveDraft)
                }

                Button(
                    onClick = {
                        val stu = selectedStudent
                        if (stu == null) {
                            validationError = "Please select a student."
                        } else if (objective.isBlank()) {
                            validationError = "Please enter a session objective."
                        } else if (existing?.finalized == true && correctionReason.trim().length < 3) {
                            validationError = "Provide a correction reason to update a finalized session."
                        } else {
                            onSave(
                                existing?.id ?: "", stu, dateKey, startTime, endTime,
                                durationMinText.toLongOrNull() ?: 60L, objective, warmupNotes, cooldownNotes, recoveryNotes,
                                exercises.toList(), effortRating.toLong(), coachComments, nextRecommendations,
                                true, correctionReason, existing?.finalized == true
                            )
                        }
                    },
                    modifier = Modifier.weight(1.3f).height(50.dp).testTag("finalize_workout_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SportsOrange, contentColor = Color.White)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.finalizeSession)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDrillPicker) {
        var customName by remember { mutableStateOf("") }
        var customCat by remember { mutableStateOf(CricketDrills.workoutCategories.first()) }
        AlertDialog(
            onDismissRequest = { showDrillPicker = false },
            title = { Text("Add Cricket S&C Drill (18 Samples or Custom)") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = customName, onValueChange = { customName = it }, label = { Text("Custom Drill Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (customName.isNotBlank()) {
                        Button(onClick = {
                            exercises.add(ExerciseEntry(name = customName.trim(), category = customCat))
                            showDrillPicker = false
                        }) { Text("Add '$customName'") }
                    }
                    CricketDrills.sampleDrills.forEach { drill ->
                        OutlinedButton(
                            onClick = {
                                exercises.add(drill)
                                showDrillPicker = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${drill.name} (${drill.category})")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDrillPicker = false }) { Text("Close") }
            }
        )
    }

    if (showSaveTemplateDialog) {
        var tplName by remember { mutableStateOf("") }
        var tplAge by remember { mutableStateOf("U-16") }
        AlertDialog(
            onDismissRequest = { showSaveTemplateDialog = false },
            title = { Text("Save Reusable Workout Template") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = tplName, onValueChange = { tplName = it }, label = { Text("Template Name *") }, singleLine = true)
                    OutlinedTextField(value = tplAge, onValueChange = { tplAge = it }, label = { Text("Target Age Group") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (tplName.trim().length >= 2) {
                        onSaveTemplate(tplName.trim(), objective, tplAge.trim(), "Cricket S&C", exercises.toList()) {
                            showSaveTemplateDialog = false
                        }
                    }
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveTemplateDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun ExerciseEditorCard(
    entry: ExerciseEntry,
    onUpdate: (ExerciseEntry) -> Unit,
    onRemove: () -> Unit
) {
    Card(shape = RoundedCornerShape(14.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(entry.category, style = MaterialTheme.typography.labelSmall, color = SportsOrange)
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove exercise", tint = ErrorRed, modifier = Modifier.size(18.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = entry.sets.toString(),
                    onValueChange = { onUpdate(entry.copy(sets = it.toLongOrNull() ?: 0L)) },
                    label = { Text("Sets") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = entry.reps.toString(),
                    onValueChange = { onUpdate(entry.copy(reps = it.toLongOrNull() ?: 0L)) },
                    label = { Text("Reps") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = if (entry.weightKg == 0.0) "" else entry.weightKg.toString(),
                    onValueChange = { onUpdate(entry.copy(weightKg = it.toDoubleOrNull() ?: 0.0)) },
                    label = { Text("Kg") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = if (entry.durationSec == 0L) "" else entry.durationSec.toString(),
                    onValueChange = { onUpdate(entry.copy(durationSec = it.toLongOrNull() ?: 0L)) },
                    label = { Text("Sec") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = if (entry.distanceM == 0.0) "" else entry.distanceM.toString(),
                    onValueChange = { onUpdate(entry.copy(distanceM = it.toDoubleOrNull() ?: 0.0)) },
                    label = { Text("Dist (m)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = entry.rpe.toString(),
                    onValueChange = { onUpdate(entry.copy(rpe = (it.toLongOrNull() ?: 5L).coerceIn(1L, 10L))) },
                    label = { Text("RPE") },
                    modifier = Modifier.weight(0.8f),
                    singleLine = true
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ExerciseCompletion.entries.forEach { st ->
                    FilterChip(
                        selected = entry.completionStatus == st.code,
                        onClick = { onUpdate(entry.copy(completionStatus = st.code)) },
                        label = { Text(st.labelEn, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            OutlinedTextField(
                value = entry.coachNotes,
                onValueChange = { onUpdate(entry.copy(coachNotes = it)) },
                label = { Text("Coach Drill Note") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyTrainingReportScreen(
    log: WorkoutLog,
    attendanceRecord: AttendanceRecord?,
    role: UserRole,
    onBack: () -> Unit,
    onEdit: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.dailyReportTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (role != UserRole.PARENT) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Default.Edit, contentDescription = strings.edit)
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = NavyBlue)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${log.studentName} (${log.studentCode})", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                            if (log.finalized) {
                                Icon(Icons.Default.Lock, contentDescription = "Finalized", tint = SuccessGreen)
                            }
                        }
                        Text("Age: ${log.studentAge} • Batch: ${log.batchName} • Coach: ${log.coachName}", style = MaterialTheme.typography.bodySmall, color = SportsOrange)
                        Spacer(Modifier.height(6.dp))
                        Text("Date: ${TimeUtils.formatDateDisplayIST(log.dateKey)} • Session: ${log.startTime} - ${log.endTime} (${log.durationMinutes} min)", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                        if (attendanceRecord != null) {
                            Text("Attendance Check-in: ${attendanceRecord.checkInDisplay} | Check-out: ${attendanceRecord.checkOutDisplay.ifBlank { "--" }}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ReportBadge("Completed", log.completedCount.toString(), SuccessGreen, Modifier.weight(1f))
                    ReportBadge("Missed", log.missedCount.toString(), ErrorRed, Modifier.weight(1f))
                    ReportBadge("Effort RPE", "${log.effortRating}/10", SportsOrange, Modifier.weight(1f))
                }
            }

            item { SectionHeader("Exercises Performed (${log.exercises.size})") }
            items(log.parsedExercises()) { ex ->
                Card(shape = RoundedCornerShape(12.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(ex.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            StatusPill(ex.completionStatus, NavyBlue.copy(alpha = 0.12f), NavyBlue)
                        }
                        Text(
                            "${ex.category} • ${ex.sets} sets x ${ex.reps} reps" +
                                (if (ex.weightKg > 0) " • ${ex.weightKg} kg" else "") +
                                (if (ex.durationSec > 0) " • ${ex.durationSec}s" else "") +
                                (if (ex.distanceM > 0) " • ${ex.distanceM}m" else "") +
                                " • RPE ${ex.rpe}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (ex.coachNotes.isNotBlank()) {
                            Text("Note: ${ex.coachNotes}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Coach Comments", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(log.coachComments.ifBlank { "No comments added." }, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(4.dp))
                        Text("Next Session Recommendations", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SportsOrange)
                        Text(log.nextSessionRecommendations.ifBlank { "Continue progressive overload as tolerated." }, style = MaterialTheme.typography.bodyMedium)
                        if (log.correctionReason.isNotBlank()) {
                            Text("Audit Correction Note: ${log.correctionReason}", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportBadge(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(14.dp)) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
