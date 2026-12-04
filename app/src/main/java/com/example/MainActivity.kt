package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AcademyRepository
import com.example.data.AuthManager
import com.example.data.PreferencesRepository
import com.example.data.UserPrefs
import com.example.localization.EnglishStrings
import com.example.localization.LocalAppStrings
import com.example.localization.MarathiStrings
import com.example.ui.attendance.AttendanceScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.dashboard.SecondaryDestination
import com.example.ui.management.AssessmentsScreen
import com.example.ui.management.AuditLogsScreen
import com.example.ui.management.BatchesScreen
import com.example.ui.management.CoachesScreen
import com.example.ui.management.NotificationsScreen
import com.example.ui.management.PrivacyAndConsentScreen
import com.example.ui.management.SettingsScreen
import com.example.ui.reports.ReportsScreen
import com.example.ui.students.StudentsScreen
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.PGAcademyTheme
import com.example.ui.theme.SportsOrange
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.workouts.WorkoutsScreen
import com.example.viewmodel.AcademyViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private enum class MainTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("dashboard", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    STUDENTS("students", Icons.Filled.Groups, Icons.Outlined.Groups),
    ATTENDANCE("attendance", Icons.Filled.EventAvailable, Icons.Outlined.EventAvailable),
    WORKOUTS("workouts", Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter),
    REPORTS("reports", Icons.Filled.Description, Icons.Outlined.Description)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefsRepo = PreferencesRepository(applicationContext)

        setContent {
            val prefs by prefsRepo.prefsFlow.collectAsStateWithLifecycle(initialValue = UserPrefs())
            val isMarathi = prefs.languageCode == "mr"
            val currentUser by remember { AuthManager.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
            val rootScope = rememberCoroutineScope()

            PGAcademyTheme(darkTheme = prefs.darkTheme, isMarathi = isMarathi) {
                CompositionLocalProvider(
                    LocalAppStrings provides if (isMarathi) MarathiStrings else EnglishStrings
                ) {
                    if (currentUser == null) {
                        AuthScreen(
                            isMarathi = isMarathi,
                            onboardingCompleted = prefs.onboardingCompleted,
                            onCompleteOnboarding = {
                                rootScope.launch { prefsRepo.setOnboardingCompleted(true) }
                            },
                            onToggleLanguage = {
                                rootScope.launch {
                                    prefsRepo.setLanguage(if (isMarathi) "en" else "mr")
                                }
                            },
                            onAuthSuccess = { /* authStateFlow switches to MainAppShell automatically */ }
                        )
                    } else {
                        val user = currentUser!!
                        key(user.uid) {
                            AuthenticatedAcademyApp(
                                user = user,
                                prefsRepo = prefsRepo,
                                prefs = prefs,
                                isMarathi = isMarathi
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAcademyApp(
    user: FirebaseUser,
    prefsRepo: PreferencesRepository,
    prefs: UserPrefs,
    isMarathi: Boolean
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: AcademyViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                AcademyViewModel(
                    repository = AcademyRepository(appContext),
                    prefsRepo = prefsRepo,
                    currentUserId = user.uid,
                    currentUserEmail = user.email.orEmpty(),
                    currentUserName = user.displayName?.takeIf { it.isNotBlank() }
                        ?: user.email?.substringBefore("@")
                        ?: "Academy Member"
                )
            }
        }
    )

    val strings = LocalAppStrings.current
    val role by viewModel.currentRole.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val isPendingSync by viewModel.isPendingSync.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()
    val generatedReports by viewModel.generatedReports.collectAsStateWithLifecycle()

    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val coachesState by viewModel.coachesState.collectAsStateWithLifecycle()
    val batchesState by viewModel.batchesState.collectAsStateWithLifecycle()
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
    val templatesState by viewModel.templatesState.collectAsStateWithLifecycle()
    val workoutsState by viewModel.workoutsState.collectAsStateWithLifecycle()
    val assessmentsState by viewModel.assessmentsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.auditLogsState.collectAsStateWithLifecycle()
    val consentRecordsState by viewModel.consentRecordsState.collectAsStateWithLifecycle()

    val settings = (settingsState as? UiState.Success)?.data?.firstOrNull()
    val coaches = (coachesState as? UiState.Success)?.data.orEmpty()
    val batches = (batchesState as? UiState.Success)?.data.orEmpty()
    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val attendance = (attendanceState as? UiState.Success)?.data.orEmpty()
    val templates = (templatesState as? UiState.Success)?.data.orEmpty()
    val workouts = (workoutsState as? UiState.Success)?.data.orEmpty()
    val assessments = (assessmentsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val auditLogs = (auditLogsState as? UiState.Success)?.data.orEmpty()
    val consentRecords = (consentRecordsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = remember(notifications) { notifications.count { !it.read } }

    var selectedTab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
    var activeSecondary by remember { mutableStateOf<SecondaryDestination?>(null) }
    var selectedStudentForDetail by remember { mutableStateOf<String?>(null) }
    var triggerStudentAdmission by remember { mutableStateOf(false) }
    var triggerWorkoutEditor by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    if (activeSecondary != null) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (activeSecondary!!) {
                SecondaryDestination.COACHES -> CoachesScreen(
                    coaches = coaches,
                    role = role,
                    onBack = { activeSecondary = null },
                    onSaveCoach = { coach, isUpdate, onDone ->
                        viewModel.saveCoach(coach, isUpdate, onDone)
                    }
                )
                SecondaryDestination.BATCHES -> BatchesScreen(
                    batches = batches,
                    coaches = coaches,
                    role = role,
                    onBack = { activeSecondary = null },
                    onSaveBatch = { batch, isUpdate, onDone ->
                        viewModel.saveBatch(batch, isUpdate, onDone)
                    }
                )
                SecondaryDestination.ASSESSMENTS -> AssessmentsScreen(
                    students = students,
                    assessments = assessments,
                    role = role,
                    onBack = { activeSecondary = null },
                    onSaveAssessment = { student, date, name, protocol, unit, value, higherBetter, obs, onDone ->
                        viewModel.saveFitnessAssessment(
                            student = student,
                            testDate = date,
                            testName = name,
                            protocol = protocol,
                            unit = unit,
                            measurement = value,
                            higherIsBetter = higherBetter,
                            observation = obs,
                            onComplete = onDone
                        )
                    }
                )
                SecondaryDestination.NOTIFICATIONS -> NotificationsScreen(
                    notifications = notifications,
                    role = role,
                    onBack = { activeSecondary = null },
                    onMarkRead = { viewModel.markNotificationRead(it) },
                    onSendAnnouncement = { title, body, type ->
                        viewModel.sendAnnouncement(title, body, type)
                    }
                )
                SecondaryDestination.SETTINGS -> SettingsScreen(
                    prefs = prefs,
                    settings = settings,
                    role = role,
                    userEmail = viewModel.currentUserEmail,
                    userId = viewModel.currentUserId,
                    onBack = { activeSecondary = null },
                    onToggleLanguage = { viewModel.toggleLanguage() },
                    onToggleDarkMode = { viewModel.setDarkTheme(it) },
                    onUpdateNotificationPrefs = { rem, att, rep, ann ->
                        viewModel.updateNotificationPrefs(rem, att, rep, ann)
                    },
                    onSaveAcademySettings = { name, company, sub, holidays, retention ->
                        viewModel.saveAcademySettings(name, company, sub, holidays, retention)
                    },
                    onSignOut = {
                        AuthManager.signOut(credentialManager, scope)
                    }
                )
                SecondaryDestination.AUDIT_LOGS -> AuditLogsScreen(
                    logs = auditLogs,
                    onBack = { activeSecondary = null }
                )
                SecondaryDestination.PRIVACY -> PrivacyAndConsentScreen(
                    consents = consentRecords,
                    onBack = { activeSecondary = null }
                )
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
            )
        }
        return
    }

    fun tabLabel(tab: MainTab): String = when (tab) {
        MainTab.DASHBOARD -> strings.navDashboard
        MainTab.STUDENTS -> strings.navStudents
        MainTab.ATTENDANCE -> strings.navAttendance
        MainTab.WORKOUTS -> strings.navWorkouts
        MainTab.REPORTS -> strings.navReports
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Spacer(Modifier.size(12.dp))
                    Image(
                        painter = painterResource(id = R.drawable.img_pg_icon_fg_1796381052294),
                        contentDescription = strings.appName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                    )
                    Spacer(Modifier.size(16.dp))
                    MainTab.entries.forEach { tab ->
                        val isSelected = selectedTab == tab
                        NavigationRailItem(
                            selected = isSelected,
                            onClick = { selectedTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tabLabel(tab)
                                )
                            },
                            label = {
                                Text(
                                    text = tabLabel(tab),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag("nav_rail_${tab.route}")
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = NavyBlue,
                            titleContentColor = Color.White,
                            actionIconContentColor = Color.White
                        ),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_pg_icon_fg_1796381052294),
                                    contentDescription = strings.appName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = strings.appName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tabLabel(selectedTab),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f),
                                        maxLines = 1
                                    )
                                }
                            }
                        },
                        actions = {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isPendingSync) WarningAmber.copy(alpha = 0.22f) else SuccessGreen.copy(alpha = 0.22f),
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .testTag("topbar_sync_status")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPendingSync) Icons.Default.CloudSync else Icons.Default.CloudDone,
                                        contentDescription = if (isPendingSync) strings.pendingSync else strings.syncedOnline,
                                        tint = if (isPendingSync) WarningAmber else SuccessGreen,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            TextButton(
                                onClick = { viewModel.toggleLanguage() },
                                modifier = Modifier.testTag("topbar_language_toggle")
                            ) {
                                Text(
                                    text = if (isMarathi) "EN" else "मराठी",
                                    color = SportsOrange,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = { activeSecondary = SecondaryDestination.NOTIFICATIONS },
                                modifier = Modifier.testTag("topbar_notifications_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadCount > 0) {
                                            Badge(containerColor = SportsOrange) {
                                                Text(unreadCount.coerceAtMost(99).toString(), color = Color.White)
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Notifications, contentDescription = strings.notificationsTitle)
                                }
                            }
                            IconButton(
                                onClick = { activeSecondary = SecondaryDestination.SETTINGS },
                                modifier = Modifier.testTag("topbar_settings_button")
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = strings.settingsTitle)
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            MainTab.entries.forEach { tab ->
                                val isSelected = selectedTab == tab
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tabLabel(tab)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tabLabel(tab),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = SportsOrange,
                                        selectedTextColor = SportsOrange,
                                        indicatorColor = SportsOrange.copy(alpha = 0.14f)
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (selectedTab) {
                        MainTab.DASHBOARD -> DashboardScreen(
                            metrics = metrics,
                            role = role,
                            userName = viewModel.currentUserName,
                            isPendingSync = isPendingSync,
                            unreadNotifications = unreadCount,
                            recentLogs = auditLogs,
                            onQuickAdmitStudent = {
                                triggerStudentAdmission = true
                                selectedTab = MainTab.STUDENTS
                            },
                            onQuickAttendance = {
                                selectedTab = MainTab.ATTENDANCE
                            },
                            onQuickWorkout = {
                                triggerWorkoutEditor = true
                                selectedTab = MainTab.WORKOUTS
                            },
                            onOpenSecondary = { dest ->
                                activeSecondary = dest
                            },
                            onOpenStudentDetail = { studentId ->
                                selectedStudentForDetail = studentId
                                selectedTab = MainTab.STUDENTS
                            }
                        )

                        MainTab.STUDENTS -> StudentsScreen(
                            students = students,
                            batches = batches,
                            attendance = attendance,
                            workouts = workouts,
                            assessments = assessments,
                            role = role,
                            isMarathi = isMarathi,
                            initialSelectedStudentId = selectedStudentForDetail,
                            openAdmissionFormTrigger = triggerStudentAdmission,
                            onClearInitialTriggers = {
                                selectedStudentForDetail = null
                                triggerStudentAdmission = false
                            },
                            onPickPhotoCopy = { uri ->
                                viewModel.copyPickedPhotoToPrivateStorage(context, uri)
                            },
                            onSaveStudent = { student, isUpdate, photoConsent, healthConsent, onDone ->
                                viewModel.saveStudent(
                                    student = student,
                                    isUpdate = isUpdate,
                                    photoConsent = photoConsent,
                                    healthNotesConsent = healthConsent,
                                    onComplete = onDone
                                )
                            },
                            onDeleteStudent = { student ->
                                viewModel.deleteStudent(student)
                            },
                            onExportStudentPdf = { student, filter ->
                                viewModel.exportStudentPdf(context, student, filter)
                            }
                        )

                        MainTab.ATTENDANCE -> AttendanceScreen(
                            students = students,
                            batches = batches,
                            attendance = attendance,
                            role = role,
                            isMarathi = isMarathi,
                            onCheckIn = { student, dateKey, isLate, remarks ->
                                viewModel.checkInStudent(student, dateKey, isLate, remarks)
                            },
                            onCheckOut = { record, remarks ->
                                viewModel.checkOutStudent(record, remarks)
                            },
                            onMarkStatus = { student, dateKey, status, remarks ->
                                viewModel.markAttendanceStatus(student, dateKey, status, remarks)
                            },
                            onCorrectAttendance = { record, status, checkInMs, checkOutMs, remarks, reason ->
                                viewModel.correctAttendance(record, status, checkInMs, checkOutMs, remarks, reason)
                            }
                        )

                        MainTab.WORKOUTS -> WorkoutsScreen(
                            students = students,
                            workouts = workouts,
                            templates = templates,
                            attendance = attendance,
                            role = role,
                            openEditorTrigger = triggerWorkoutEditor,
                            onClearTrigger = { triggerWorkoutEditor = false },
                            onSaveWorkout = { existingId, student, dateKey, startTime, endTime, durationMin,
                                              objective, warmup, cooldown, recovery, exercises, effort,
                                              comments, nextRecs, finalize, reason, wasFinalized, onDone ->
                                viewModel.saveWorkoutSession(
                                    existingId = existingId,
                                    student = student,
                                    dateKey = dateKey,
                                    startTime = startTime,
                                    endTime = endTime,
                                    durationMinutes = durationMin,
                                    objective = objective,
                                    warmupNotes = warmup,
                                    cooldownNotes = cooldown,
                                    recoveryNotes = recovery,
                                    exercises = exercises,
                                    effortRating = effort,
                                    coachComments = comments,
                                    nextRecommendations = nextRecs,
                                    finalize = finalize,
                                    correctionReason = reason,
                                    wasAlreadyFinalized = wasFinalized,
                                    onComplete = onDone
                                )
                            },
                            onSaveTemplate = { name, objective, ageGroup, category, exercises, onDone ->
                                viewModel.saveWorkoutTemplate(name, objective, ageGroup, category, exercises, onDone)
                            }
                        )

                        MainTab.REPORTS -> ReportsScreen(
                            students = students,
                            batches = batches,
                            coaches = coaches,
                            role = role,
                            isExporting = isExporting,
                            generatedReports = generatedReports,
                            onExportStudentPdf = { student, filter ->
                                viewModel.exportStudentPdf(context, student, filter)
                            },
                            onExportMonthlyPdf = { filter ->
                                viewModel.exportMonthlyAttendancePdf(context, filter)
                            },
                            onExportAcademyExcel = { filter ->
                                viewModel.exportAcademyExcel(context, filter)
                            },
                            onExportCsv = { filter ->
                                viewModel.exportCsv(context, filter)
                            }
                        )
                    }
                }
            }
        }
    }
}
