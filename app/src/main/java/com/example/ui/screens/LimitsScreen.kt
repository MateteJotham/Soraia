package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ActivityCategory
import com.example.data.AgeGroup
import com.example.data.AlertSeverity
import com.example.data.AppAuditStatus
import com.example.data.AvatarPreset
import com.example.data.ChildProfile
import com.example.data.DeviceType
import com.example.data.LimitAlert
import com.example.data.LimitRule
import com.example.data.ReviewedApp
import com.example.data.SchedulePreset
import com.example.data.UiState
import com.example.data.formatClock
import com.example.data.formatMinutes
import com.example.data.formatTimestamp
import com.example.data.todayIsoDate
import com.example.ui.ActiveTimerSession
import com.example.ui.components.AddEditChildDialog
import com.example.ui.components.ChildAvatar
import com.example.ui.components.ReviewedAppsSection
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.components.statusColorForRatio
import com.example.ui.theme.StatusExceeded
import com.example.ui.theme.StatusWarning

private enum class LogFilter(val label: String) {
    ALL("All"),
    OVERRIDES("Overrides"),
    WARNINGS("Warnings"),
    EXCEEDED("Passed")
}

@Composable
fun LimitsScreen(
    childrenState: UiState<List<ChildProfile>>,
    limitsState: UiState<List<LimitRule>>,
    alertsState: UiState<List<LimitAlert>>,
    reviewedAppsState: UiState<List<ReviewedApp>>,
    selectedChildId: String,
    activeTimer: ActiveTimerSession?,
    onSelectChild: (String) -> Unit,
    onAddChild: (String, AgeGroup, DeviceType, Int, AvatarPreset, String) -> Unit,
    onUpdateChild: (String, String, AgeGroup, DeviceType, Int, AvatarPreset, String) -> Unit,
    onDeleteChild: (String) -> Unit,
    onAddRule: (String, String, String, ActivityCategory, Int, Int, Int, Boolean) -> Unit,
    onUpdateRule: (String, String, String, String, ActivityCategory, Int, Int, Int, Boolean) -> Unit,
    onAdjustRuleCap: (LimitRule, Int) -> Unit,
    onApplyPreset: (SchedulePreset, List<LimitRule>) -> Unit,
    onDeleteRule: (String) -> Unit,
    onLogMinutes: (LimitRule, Int) -> Unit,
    onResetRule: (LimitRule) -> Unit,
    onStartTimer: (LimitRule) -> Unit,
    onTogglePauseTimer: () -> Unit,
    onResetActiveTimer: () -> Unit,
    onExtendActiveTimer: (Int) -> Unit,
    onStopActiveTimer: () -> Unit,
    onAddReviewedApp: (String, String, String, ActivityCategory, AppAuditStatus, String) -> Unit,
    onUpdateReviewedApp: (String, String, String, String, ActivityCategory, AppAuditStatus, String) -> Unit,
    onDeleteReviewedApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = todayIsoDate()
    val children = (childrenState as? UiState.Success)?.data.orEmpty()
    val allLimits = (limitsState as? UiState.Success)?.data.orEmpty()
    val alerts = (alertsState as? UiState.Success)?.data.orEmpty()
    val reviewedApps = (reviewedAppsState as? UiState.Success)?.data.orEmpty()

    val visibleLimits = if (selectedChildId == "all") allLimits
    else allLimits.filter { it.childId == selectedChildId || it.childId == "all" }

    var logFilter by remember { mutableStateOf(LogFilter.ALL) }
    var editingChild by remember { mutableStateOf<ChildProfile?>(null) }
    var showChildDialog by remember { mutableStateOf(false) }
    var showRuleDialog by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<LimitRule?>(null) }

    val filteredLogs = remember(alerts, logFilter) {
        when (logFilter) {
            LogFilter.ALL -> alerts
            LogFilter.OVERRIDES -> alerts.filter { it.parsedSeverity == AlertSeverity.OVERRIDE }
            LogFilter.WARNINGS -> alerts.filter { it.parsedSeverity == AlertSeverity.WARNING }
            LogFilter.EXCEEDED -> alerts.filter { it.parsedSeverity == AlertSeverity.EXCEEDED }
        }.take(10)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Limits Control Center", style = MaterialTheme.typography.headlineLarge)
                        Text(
                            "Quick day presets, sliders, live session timer, and override log.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            editingRule = null
                            showRuleDialog = true
                        },
                        modifier = Modifier.testTag("add_limit_rule_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Rule")
                    }
                }
            }

            // Kid profiles selector + edit/add
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Kid Profiles", style = MaterialTheme.typography.titleMedium)
                            TextButton(
                                onClick = {
                                    editingChild = null
                                    showChildDialog = true
                                },
                                modifier = Modifier.testTag("add_child_profile_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Kid")
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedChildId == "all",
                                onClick = { onSelectChild("all") },
                                label = { Text("All Kids") }
                            )
                            children.forEach { child ->
                                Surface(
                                    onClick = { onSelectChild(child.id) },
                                    shape = RoundedCornerShape(50),
                                    color = if (selectedChildId == child.id) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 6.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ChildAvatar(
                                            photoBase64 = child.avatarPhotoBase64,
                                            preset = child.parsedAvatarPreset,
                                            size = 28.dp,
                                            selected = selectedChildId == child.id
                                        )
                                        Text(child.name, style = MaterialTheme.typography.labelMedium)
                                        IconButton(onClick = {
                                            editingChild = child
                                            showChildDialog = true
                                        }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit ${child.name}", modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(onClick = { onDeleteChild(child.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Remove ${child.name}", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Presets (School Day, Weekend, Wind-Down)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quick Day Presets", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SchedulePreset.entries.forEach { preset ->
                            Surface(
                                onClick = { onApplyPreset(preset, visibleLimits) },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.testTag("preset_${preset.name.lowercase()}")
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                    Text(
                                        preset.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        preset.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live session timer card with Pause / Reset / Extend / Stop
            if (activeTimer != null) {
                item {
                    val accent = when {
                        activeTimer.exceededFired -> StatusExceeded
                        activeTimer.warningFired -> StatusWarning
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = accent.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.Timer, contentDescription = null, tint = accent)
                                    Column {
                                        Text("${activeTimer.ruleTitle} · ${activeTimer.childName}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            if (activeTimer.exceededFired) "Session reached daily limit"
                                            else "${formatClock(activeTimer.remainingSeconds)} left",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = accent,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Text(
                                    "${activeTimer.totalUsedMinutes}/${activeTimer.dailyLimitMinutes}m",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent
                                )
                            }
                            LinearProgressIndicator(
                                progress = { activeTimer.progressRatio.coerceIn(0f, 1f) },
                                color = accent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onTogglePauseTimer,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        if (activeTimer.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (activeTimer.isRunning) "Pause" else "Resume")
                                }
                                OutlinedButton(
                                    onClick = { onExtendActiveTimer(10) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("+10m")
                                }
                                IconButton(onClick = onResetActiveTimer) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Reset live timer")
                                }
                                IconButton(onClick = onStopActiveTimer) {
                                    Icon(Icons.Default.Stop, contentDescription = "Stop session timer")
                                }
                            }
                        }
                    }
                }
            }

            // Interactive per-kid category limit sliders & steppers
            if (visibleLimits.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("No limits yet for this profile", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Create rules for Browsing, Video, Games, Social, or Learning to control daily caps and timers.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = {
                                editingRule = null
                                showRuleDialog = true
                            }) {
                                Text("Add First Rule")
                            }
                        }
                    }
                }
            } else {
                items(visibleLimits, key = { it.id }) { rule ->
                    InteractiveLimitCard(
                        rule = rule,
                        today = today,
                        onAdjustCap = { onAdjustRuleCap(rule, it) },
                        onLogMinutes = { onLogMinutes(rule, it) },
                        onStartTimer = { onStartTimer(rule) },
                        onReset = { onResetRule(rule) },
                        onEdit = {
                            editingRule = rule
                            showRuleDialog = true
                        },
                        onDelete = { onDeleteRule(rule.id) }
                    )
                }
            }

            // Per-kid Reviewed / Installed Apps manual inventory
            item {
                ReviewedAppsSection(
                    children = children,
                    apps = reviewedApps,
                    selectedChildId = selectedChildId,
                    onAddApp = onAddReviewedApp,
                    onUpdateApp = onUpdateReviewedApp,
                    onDeleteApp = onDeleteReviewedApp
                )
            }

            // Filterable Limit-Override & Alert Log
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Override & Alert Log", style = MaterialTheme.typography.titleLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LogFilter.entries.forEach { f ->
                            FilterChip(
                                selected = logFilter == f,
                                onClick = { logFilter = f },
                                label = { Text(f.label) },
                                modifier = Modifier.testTag("log_filter_${f.name.lowercase()}")
                            )
                        }
                    }
                    if (filteredLogs.isEmpty()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No ${logFilter.label.lowercase()} events yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        filteredLogs.forEach { alert ->
                            val color = when (alert.parsedSeverity) {
                                AlertSeverity.EXCEEDED -> StatusExceeded
                                AlertSeverity.WARNING -> StatusWarning
                                AlertSeverity.OVERRIDE -> MaterialTheme.colorScheme.primary
                                AlertSeverity.TEST -> MaterialTheme.colorScheme.tertiary
                            }
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .padding(top = 4.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${alert.ruleTitle} · ${alert.parsedSeverity.label}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = color
                                        )
                                        Text(
                                            alert.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            "${alert.childName} · ${formatTimestamp(alert.createdAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showChildDialog) {
        AddEditChildDialog(
            existingChild = editingChild,
            onDismiss = {
                showChildDialog = false
                editingChild = null
            },
            onSave = { name, age, device, dailyLimit, preset, photo ->
                val cur = editingChild
                if (cur == null) onAddChild(name, age, device, dailyLimit, preset, photo)
                else onUpdateChild(cur.id, name, age, device, dailyLimit, preset, photo)
                showChildDialog = false
                editingChild = null
            }
        )
    }

    if (showRuleDialog) {
        LimitRuleEditDialog(
            existingRule = editingRule,
            children = children,
            onDismiss = {
                showRuleDialog = false
                editingRule = null
            },
            onSave = { childId, childName, title, cat, limitMin, warnPct, weekendBonus, notify ->
                val current = editingRule
                if (current == null) onAddRule(childId, childName, title, cat, limitMin, warnPct, weekendBonus, notify)
                else onUpdateRule(current.id, childId, childName, title, cat, limitMin, warnPct, weekendBonus, notify)
                showRuleDialog = false
                editingRule = null
            }
        )
    }
}

@Composable
private fun InteractiveLimitCard(
    rule: LimitRule,
    today: String,
    onAdjustCap: (Int) -> Unit,
    onLogMinutes: (Int) -> Unit,
    onStartTimer: () -> Unit,
    onReset: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val used = rule.effectiveUsedMinutes(today)
    val ratio = rule.usageRatio(today)
    val statusColor = statusColorForRatio(ratio)
    val catColor = categoryColor(rule.parsedCategory)
    var sliderCap by remember(rule.id, rule.dailyLimitMinutes) {
        mutableIntStateOf(rule.dailyLimitMinutes.toInt())
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("limit_rule_card_${rule.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(catColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(categoryIcon(rule.parsedCategory), contentDescription = null, tint = catColor)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(rule.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${rule.childName} · ${rule.parsedCategory.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "${formatMinutes(used)} / ${formatMinutes(sliderCap)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = statusColor,
                    fontWeight = FontWeight.Bold
                )
            }

            // Interactive usage progress bar
            LinearProgressIndicator(
                progress = { ratio.coerceIn(0f, 1f) },
                color = statusColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )

            // Inline cap slider + stepper buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = {
                    val next = (sliderCap - 5).coerceAtLeast(5)
                    sliderCap = next
                    onAdjustCap(next)
                }) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease daily limit by 5 minutes")
                }
                Slider(
                    value = sliderCap.toFloat(),
                    onValueChange = { sliderCap = ((it.toInt() / 5) * 5).coerceIn(5, 240) },
                    onValueChangeFinished = { onAdjustCap(sliderCap) },
                    valueRange = 5f..240f,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    val next = (sliderCap + 5).coerceAtMost(240)
                    sliderCap = next
                    onAdjustCap(next)
                }) {
                    Icon(Icons.Default.Add, contentDescription = "Increase daily limit by 5 minutes")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { onLogMinutes(5) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) { Text("+5m") }
                    OutlinedButton(
                        onClick = { onLogMinutes(15) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) { Text("+15m") }
                    Button(
                        onClick = onStartTimer,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("Timer")
                    }
                }
                Row {
                    IconButton(onClick = onReset) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset today", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit rule", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete rule", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LimitRuleEditDialog(
    existingRule: LimitRule?,
    children: List<ChildProfile>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, ActivityCategory, Int, Int, Int, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(existingRule?.title ?: "") }
    var category by remember { mutableStateOf(existingRule?.parsedCategory ?: ActivityCategory.BROWSING) }
    var selectedChildId by remember { mutableStateOf(existingRule?.childId ?: "all") }
    var selectedChildName by remember { mutableStateOf(existingRule?.childName ?: "All Kids") }
    var dailyLimit by remember { mutableIntStateOf(existingRule?.dailyLimitMinutes?.toInt() ?: 45) }
    var warningPercent by remember { mutableIntStateOf(existingRule?.warningPercent?.toInt() ?: 80) }
    var weekendBonus by remember { mutableIntStateOf(existingRule?.weekendBonusMinutes?.toInt() ?: 15) }
    var notifyEnabled by remember { mutableStateOf(existingRule?.notificationsEnabled ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingRule == null) "New Activity Limit" else "Edit Activity Limit") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 50) title = it },
                    label = { Text("Rule title") },
                    placeholder = { Text("e.g., Web Browsing") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActivityCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.shortLabel) }
                        )
                    }
                }
                if (children.isNotEmpty()) {
                    Text("Applies to", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = selectedChildId == "all",
                            onClick = {
                                selectedChildId = "all"
                                selectedChildName = "All Kids"
                            },
                            label = { Text("All Kids") }
                        )
                        children.forEach { child ->
                            FilterChip(
                                selected = selectedChildId == child.id,
                                onClick = {
                                    selectedChildId = child.id
                                    selectedChildName = child.name
                                },
                                label = { Text(child.name) }
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Daily limit", style = MaterialTheme.typography.labelLarge)
                    Text(formatMinutes(dailyLimit), color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = dailyLimit.toFloat(),
                    onValueChange = { dailyLimit = ((it.toInt() / 5) * 5).coerceIn(5, 360) },
                    valueRange = 5f..360f
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Warning alert at", style = MaterialTheme.typography.labelLarge)
                    Text("$warningPercent%", color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = warningPercent.toFloat(),
                    onValueChange = { warningPercent = ((it.toInt() / 5) * 5).coerceIn(50, 95) },
                    valueRange = 50f..95f
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Weekend bonus", style = MaterialTheme.typography.labelLarge)
                    Text("+${weekendBonus}m", color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = weekendBonus.toFloat(),
                    onValueChange = { weekendBonus = ((it.toInt() / 5) * 5).coerceIn(0, 120) },
                    valueRange = 0f..120f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Gentle limit alerts", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = notifyEnabled, onCheckedChange = { notifyEnabled = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(selectedChildId, selectedChildName, title.trim(), category, dailyLimit, warningPercent, weekendBonus, notifyEnabled)
                },
                enabled = title.trim().isNotEmpty()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
