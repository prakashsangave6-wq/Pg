package com.example.ui.dashboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.localization.LocalAppStrings
import com.example.model.AuditLog
import com.example.model.UserRole
import com.example.ui.components.AttendanceBreakdownChart
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.SportsOrange
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.util.TimeUtils
import com.example.viewmodel.DashboardMetrics
import java.util.Locale

enum class SecondaryDestination {
    COACHES,
    BATCHES,
    ASSESSMENTS,
    NOTIFICATIONS,
    SETTINGS,
    AUDIT_LOGS,
    PRIVACY
}

@Composable
fun DashboardScreen(
    metrics: DashboardMetrics,
    role: UserRole,
    userName: String,
    isPendingSync: Boolean,
    unreadNotifications: Int,
    recentLogs: List<AuditLog>,
    onQuickAdmitStudent: () -> Unit,
    onQuickAttendance: () -> Unit,
    onQuickWorkout: () -> Unit,
    onOpenSecondary: (SecondaryDestination) -> Unit,
    onOpenStudentDetail: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val roleLabel = when (role) {
        UserRole.SUPER_ADMIN -> strings.roleSuperAdmin
        UserRole.COACH -> strings.roleCoach
        UserRole.PARENT -> strings.roleParent
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(186.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_academy_hero_1796381053001),
                        contentDescription = "P&G Cricket Academy Hero",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        NavyBlue.copy(alpha = 0.94f),
                                        NavyBlue.copy(alpha = 0.72f),
                                        NavyBlue.copy(alpha = 0.35f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = roleLabel,
                                containerColor = SportsOrange,
                                contentColor = Color.White
                            )
                            StatusPill(
                                text = if (isPendingSync) strings.pendingSync else strings.syncedOnline,
                                containerColor = if (isPendingSync) WarningAmber else SuccessGreen,
                                contentColor = Color.White
                            )
                        }

                        Column {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.companyName,
                                style = MaterialTheme.typography.labelMedium,
                                color = SportsOrange
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isPendingSync) Icons.Default.CloudSync else Icons.Default.CloudDone,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "$userName • ${TimeUtils.formatDateDisplayIST(TimeUtils.todayDateKeyIST())} (IST)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Actions (Role-aware)
        if (role != UserRole.PARENT) {
            item {
                SectionHeader(title = strings.quickActions)
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (role == UserRole.SUPER_ADMIN) {
                        item {
                            QuickActionChip(
                                label = strings.addStudent,
                                icon = Icons.Default.PersonAdd,
                                container = SportsOrange,
                                tag = "quick_admit_student",
                                onClick = onQuickAdmitStudent
                            )
                        }
                    }
                    item {
                        QuickActionChip(
                            label = strings.recordAttendance,
                            icon = Icons.Default.CheckCircle,
                            container = NavyBlue,
                            tag = "quick_attendance",
                            onClick = onQuickAttendance
                        )
                    }
                    item {
                        QuickActionChip(
                            label = strings.logWorkout,
                            icon = Icons.Default.FitnessCenter,
                            container = SuccessGreen,
                            tag = "quick_workout",
                            onClick = onQuickWorkout
                        )
                    }
                    item {
                        QuickActionChip(
                            label = strings.addAssessment,
                            icon = Icons.Default.Assessment,
                            container = Color(0xFF2563EB),
                            tag = "quick_assessment",
                            onClick = { onOpenSecondary(SecondaryDestination.ASSESSMENTS) }
                        )
                    }
                }
            }
        }

        // KPI Grid Rows
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiMetricCard(
                        title = strings.totalStudents,
                        value = metrics.totalStudents.toString(),
                        subtitle = "${metrics.activeStudents} active",
                        icon = Icons.Default.Groups,
                        accentColor = NavyBlue,
                        modifier = Modifier.weight(1f),
                        testTagName = "kpi_total_students"
                    )
                    KpiMetricCard(
                        title = strings.presentToday,
                        value = metrics.todayPresent.toString(),
                        subtitle = "/ ${metrics.todayScheduled}",
                        icon = Icons.Default.CheckCircle,
                        accentColor = SuccessGreen,
                        modifier = Modifier.weight(1f),
                        testTagName = "kpi_present_today"
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiMetricCard(
                        title = strings.absentToday,
                        value = metrics.todayAbsent.toString(),
                        subtitle = "${metrics.todayLeave} leave",
                        icon = Icons.Default.EventBusy,
                        accentColor = ErrorRed,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = strings.activeCheckIns,
                        value = metrics.activeCheckIns.toString(),
                        subtitle = "${metrics.todaySessions} workouts",
                        icon = Icons.Default.Timer,
                        accentColor = SportsOrange,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiMetricCard(
                        title = strings.totalTrainingHours,
                        value = String.format(Locale.US, "%.1fh", metrics.totalTrainingHours),
                        subtitle = "${String.format(Locale.US, "%.0f%%", metrics.attendanceStats.attendancePercentage)} att",
                        icon = Icons.Default.AccessTime,
                        accentColor = Color(0xFF0EA5E9),
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = strings.upcomingTests,
                        value = metrics.totalAssessments.toString(),
                        subtitle = "${metrics.totalCoaches} coaches",
                        icon = Icons.Default.SportsCricket,
                        accentColor = Color(0xFF7C3AED),
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenSecondary(SecondaryDestination.ASSESSMENTS) }
                    )
                }
            }
        }

        // Academy Modules Grid
        item {
            SectionHeader(title = "Academy Operations")
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ModuleTile(
                        title = strings.coachesTitle,
                        icon = Icons.Default.VerifiedUser,
                        accent = NavyBlue,
                        tag = "nav_coaches",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenSecondary(SecondaryDestination.COACHES) }
                    )
                    ModuleTile(
                        title = strings.batchesTitle,
                        icon = Icons.Default.Schedule,
                        accent = SportsOrange,
                        tag = "nav_batches",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenSecondary(SecondaryDestination.BATCHES) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ModuleTile(
                        title = strings.assessmentsTitle,
                        icon = Icons.Default.Assessment,
                        accent = SuccessGreen,
                        tag = "nav_assessments",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenSecondary(SecondaryDestination.ASSESSMENTS) }
                    )
                    ModuleTile(
                        title = "${strings.notificationsTitle}${if (unreadNotifications > 0) " ($unreadNotifications)" else ""}",
                        icon = Icons.Default.Notifications,
                        accent = WarningAmber,
                        tag = "nav_notifications",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenSecondary(SecondaryDestination.NOTIFICATIONS) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ModuleTile(
                        title = strings.privacyConsentTitle,
                        icon = Icons.Default.PrivacyTip,
                        accent = Color(0xFF0D9488),
                        tag = "nav_privacy",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenSecondary(SecondaryDestination.PRIVACY) }
                    )
                    ModuleTile(
                        title = strings.settingsTitle,
                        icon = Icons.Default.Settings,
                        accent = Color(0xFF475569),
                        tag = "nav_settings",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenSecondary(SecondaryDestination.SETTINGS) }
                    )
                }
                if (role != UserRole.PARENT) {
                    ModuleTile(
                        title = strings.auditLogsTitle,
                        icon = Icons.Default.History,
                        accent = NavyBlue,
                        tag = "nav_audit_logs",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenSecondary(SecondaryDestination.AUDIT_LOGS) }
                    )
                }
            }
        }

        // Visual Attendance Chart
        item {
            SectionHeader(title = "Attendance Distribution")
            Spacer(Modifier.height(10.dp))
            AttendanceBreakdownChart(
                present = metrics.attendanceStats.presentDays,
                late = metrics.attendanceStats.lateArrivals,
                absent = metrics.attendanceStats.absentDays,
                leave = metrics.attendanceStats.approvedLeave
            )
        }

        // Pending Attendance & Incomplete Sessions
        if (role != UserRole.PARENT && metrics.pendingAttendanceStudents.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "${strings.pendingAttendance} (${metrics.pendingAttendanceStudents.size})",
                    actionLabel = strings.recordAttendance,
                    onActionClick = onQuickAttendance
                )
                Spacer(Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        metrics.pendingAttendanceStudents.take(5).forEach { student ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenStudentDetail(student.id) }
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(student.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("${student.studentCode} • ${student.batchName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill("Pending", WarningAmber.copy(alpha = 0.16f), WarningAmber)
                            }
                        }
                    }
                }
            }
        }

        if (role != UserRole.PARENT && metrics.incompleteSessions.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "${strings.incompleteSessions} (${metrics.incompleteSessions.size})",
                    actionLabel = strings.logWorkout,
                    onActionClick = onQuickWorkout
                )
                Spacer(Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        metrics.incompleteSessions.take(4).forEach { wk ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${wk.studentName} • ${wk.sessionObjective}", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${TimeUtils.formatDateDisplayIST(wk.dateKey)} • ${wk.coachName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill("Draft", SportsOrange.copy(alpha = 0.15f), SportsOrange)
                            }
                        }
                    }
                }
            }
        }

        // Recent Audit Activity
        if (role != UserRole.PARENT && recentLogs.isNotEmpty()) {
            item {
                SectionHeader(
                    title = strings.recentActivity,
                    actionLabel = "All Logs",
                    onActionClick = { onOpenSecondary(SecondaryDestination.AUDIT_LOGS) }
                )
                Spacer(Modifier.height(8.dp))
            }
            items(recentLogs.take(5), key = { it.id }) { log ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(NavyBlue.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.action.replace("_", " "), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = SportsOrange)
                            Text(log.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("By ${log.actorName} • ${log.reason}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    container: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = container,
        contentColor = Color.White,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .testTag(tag)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ModuleTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .testTag(tag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
