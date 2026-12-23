package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActivityCategory
import com.example.data.AgeGroup
import com.example.data.AvatarPreset
import com.example.data.ChildProfile
import com.example.data.DeviceType
import com.example.data.DisplayMode
import com.example.data.GuideCatalog
import com.example.data.GuardianAvatarPreset
import com.example.data.KindredContent
import com.example.data.LimitAlert
import com.example.data.LimitRule
import com.example.data.ParentGuide
import com.example.data.UiState
import com.example.data.formatClock
import com.example.data.formatMinutes
import com.example.data.todayIsoDate
import com.example.ui.ActiveTimerSession
import com.example.ui.components.AddEditChildDialog
import com.example.ui.components.CategoryBreakdownCard
import com.example.ui.components.CategoryBreakdownItem
import com.example.ui.components.ChildAvatar
import com.example.ui.components.DailyTipCard
import com.example.ui.components.DailyUsageRing
import com.example.ui.components.ExceededAlertBanner
import com.example.ui.components.GuardianAvatar
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.StatusExceeded
import com.example.ui.theme.StatusWarning

@Composable
fun DashboardScreen(
    parentName: String,
    guardianAvatarPreset: GuardianAvatarPreset,
    guardianAvatarPhotoBase64: String,
    displayMode: DisplayMode,
    dailyTipDismissedDate: String,
    helpfulTipIds: Set<String>,
    childrenState: UiState<List<ChildProfile>>,
    limitsState: UiState<List<LimitRule>>,
    checklistsState: UiState<Map<String, Boolean>>,
    alertsState: UiState<List<LimitAlert>>,
    selectedChildId: String,
    activeTimer: ActiveTimerSession?,
    offlineSuggestion: String?,
    onSelectChild: (String) -> Unit,
    onCycleDisplayMode: () -> Unit,
    onOpenGuardianProfile: () -> Unit,
    onDismissDailyTip: (String) -> Unit,
    onToggleHelpfulTip: (String) -> Unit,
    onAddChild: (String, AgeGroup, DeviceType, Int, AvatarPreset, String) -> Unit,
    onOpenWizard: () -> Unit,
    onOpenGuides: (ParentGuide?) -> Unit,
    onOpenLimits: () -> Unit,
    onOpenAlerts: () -> Unit,
    onAddBonusMinutes: (LimitRule, Int) -> Unit,
    onStartTimer: (LimitRule) -> Unit,
    onTogglePauseTimer: () -> Unit,
    onStopTimer: () -> Unit,
    onDismissOfflineSuggestion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val today = todayIsoDate()
    val children = (childrenState as? UiState.Success)?.data.orEmpty()
    val allLimits = (limitsState as? UiState.Success)?.data.orEmpty()
    val checklists = (checklistsState as? UiState.Success)?.data.orEmpty()
    val alerts = (alertsState as? UiState.Success)?.data.orEmpty()

    var showAddKidDialog by remember { mutableStateOf(false) }

    val selectedChild = children.firstOrNull { it.id == selectedChildId }
    val filteredLimits = if (selectedChildId == "all") {
        allLimits
    } else {
        allLimits.filter { it.childId == selectedChildId || it.childId == "all" }
    }
    val filteredAlerts = if (selectedChild == null) {
        alerts
    } else {
        alerts.filter { it.childName.equals(selectedChild.name, ignoreCase = true) || it.childName == "All Kids" || it.childName == "Household" }
    }

    val totalUsedMinutes = filteredLimits.sumOf { it.effectiveUsedMinutes(today) }
    val combinedLimitMinutes = when {
        selectedChild != null && filteredLimits.isNotEmpty() ->
            maxOf(selectedChild.totalDailyLimitMinutes.toInt(), filteredLimits.sumOf { it.dailyLimitMinutes.toInt() })
        selectedChild != null -> selectedChild.totalDailyLimitMinutes.toInt()
        filteredLimits.isNotEmpty() -> filteredLimits.sumOf { it.dailyLimitMinutes.toInt() }
        children.isNotEmpty() -> children.sumOf { it.totalDailyLimitMinutes.toInt() }
        else -> 120
    }.coerceAtLeast(15)

    val exceededRules = filteredLimits.filter { it.isLimitExceeded(today) }
    val warningRules = filteredLimits.filter { it.isWarningReached(today) }
    val unreadAlerts = filteredAlerts.count { !it.acknowledged }

    val categoryBreakdown = ActivityCategory.entries.mapNotNull { cat ->
        val matching = filteredLimits.filter { it.parsedCategory == cat }
        if (matching.isEmpty()) null
        else CategoryBreakdownItem(
            category = cat,
            usedMinutes = matching.sumOf { it.effectiveUsedMinutes(today) },
            limitMinutes = matching.sumOf { it.dailyLimitMinutes.toInt() }
        )
    }

    val (completedSteps, totalSteps) = GuideCatalog.totalCompletion(checklists, selectedChildId)
    val setupProgress = if (totalSteps > 0) completedSteps.toFloat() / totalSteps.toFloat() else 0f
    val familyLinkGuide = GuideCatalog.guides.first { it.id == "guide_family_link" }
    val (flDone, flTotal) = GuideCatalog.guideCompletion(familyLinkGuide, checklists, selectedChildId)
    val nextGuide = GuideCatalog.nextUnfinishedGuide(checklists, selectedChildId)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Soraia Header + Display Mode quick toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Soraia",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Hi ${parentName.substringBefore(' ').ifBlank { "there" }} · ${selectedChild?.name ?: "All Kids"} · $today",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = onCycleDisplayMode,
                            modifier = Modifier.testTag("home_display_mode_button")
                        ) {
                            Icon(
                                imageVector = when (displayMode) {
                                    DisplayMode.SYSTEM -> Icons.Default.BrightnessAuto
                                    DisplayMode.LIGHT -> Icons.Default.LightMode
                                    DisplayMode.DARK -> Icons.Default.DarkMode
                                },
                                contentDescription = "Switch display mode (${displayMode.label})",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Surface(
                            color = if (unreadAlerts > 0) MaterialTheme.colorScheme.errorContainer
                            else MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50),
                            onClick = onOpenAlerts,
                            modifier = Modifier.testTag("dashboard_alerts_badge")
                        ) {
                            Text(
                                text = if (unreadAlerts > 0) "$unreadAlerts alerts" else "Calm",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (unreadAlerts > 0) StatusExceeded else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        GuardianAvatar(
                            photoBase64 = guardianAvatarPhotoBase64,
                            preset = guardianAvatarPreset,
                            size = 40.dp,
                            contentDescription = "Open guardian avatar settings",
                            modifier = Modifier
                                .clickable(onClick = onOpenGuardianProfile)
                                .testTag("home_guardian_avatar_button")
                        )
                    }
                }
            }

            // Multi-Kid Horizontal Profile Switcher with Photo Avatars + "+ Add Kid"
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // All Kids toggle
                    ProfileAvatarPill(
                        label = "All Kids",
                        subtitle = if (children.isEmpty()) "Family" else "${children.size} kids",
                        selected = selectedChildId == "all",
                        onClick = { onSelectChild("all") },
                        avatar = {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selectedChildId == "all") MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Groups,
                                    contentDescription = "All Kids",
                                    tint = if (selectedChildId == "all") MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )

                    children.forEach { child ->
                        ProfileAvatarPill(
                            label = child.name,
                            subtitle = child.parsedAgeGroup.shortLabel,
                            selected = selectedChildId == child.id,
                            onClick = { onSelectChild(child.id) },
                            avatar = {
                                ChildAvatar(
                                    photoBase64 = child.avatarPhotoBase64,
                                    preset = child.parsedAvatarPreset,
                                    size = 48.dp,
                                    selected = selectedChildId == child.id,
                                    contentDescription = "${child.name}'s avatar"
                                )
                            }
                        )
                    }

                    // + Add Kid button
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showAddKidDialog = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("home_add_kid_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add Kid",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Add Kid", style = MaterialTheme.typography.labelSmall)
                        Text(
                            "New",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Gentle offline activity suggestion when a session finishes
            item {
                AnimatedVisibility(visible = offlineSuggestion != null) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Spa,
                                contentDescription = "Offline break idea",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Screen-break idea",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    offlineSuggestion ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(onClick = onDismissOfflineSuggestion) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss idea")
                            }
                        }
                    }
                }
            }

            // Dismissible Daily Tip card (no startup pop-up)
            if (dailyTipDismissedDate != today) {
                item(key = "home_daily_tip") {
                    val dailyTip = remember(today) { KindredContent.dailyTipForToday() }
                    DailyTipCard(
                        tip = dailyTip,
                        isSaved = helpfulTipIds.contains(dailyTip.id),
                        onToggleSave = { onToggleHelpfulTip(dailyTip.id) },
                        onDismiss = { onDismissDailyTip(today) }
                    )
                }
            }

            // Real-time exceeded / warning banner
            item {
                AnimatedVisibility(visible = exceededRules.isNotEmpty() || warningRules.isNotEmpty()) {
                    ExceededAlertBanner(
                        exceededCount = exceededRules.size,
                        warningCount = warningRules.size,
                        latestTitle = exceededRules.firstOrNull()?.title
                            ?: warningRules.firstOrNull()?.title
                            ?: "Activity",
                        onViewAlerts = onOpenAlerts,
                        modifier = Modifier.testTag("dashboard_exceeded_banner")
                    )
                }
            }

            // Active live session timer card
            if (activeTimer != null) {
                item {
                    HomeActiveTimerCard(
                        session = activeTimer,
                        onTogglePause = onTogglePauseTimer,
                        onStop = onStopTimer
                    )
                }
            }

            // Hero screen-time usage ring + dynamic quick actions
            item {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        if (limitsState is UiState.Loading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                DailyUsageRing(
                                    usedMinutes = totalUsedMinutes,
                                    limitMinutes = combinedLimitMinutes
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    HomeStatTile("${filteredLimits.size}", "Active Rules")
                                    HomeStatTile(
                                        "${exceededRules.size}",
                                        "Passed",
                                        if (exceededRules.isNotEmpty()) StatusExceeded else MaterialTheme.colorScheme.onSurface
                                    )
                                    HomeStatTile("$flDone/$flTotal", "Family Link")
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                if (filteredLimits.isEmpty()) {
                                    Button(
                                        onClick = onOpenWizard,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("dashboard_start_wizard_button")
                                    ) {
                                        Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Start Soraia Setup Wizard")
                                    }
                                } else {
                                    val primaryRule = exceededRules.firstOrNull() ?: filteredLimits.first()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onAddBonusMinutes(primaryRule, 10) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("home_bonus_button")
                                        ) {
                                            Text("+10m Bonus", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Button(
                                            onClick = { onStartTimer(primaryRule) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("home_focus_timer_button")
                                        ) {
                                            Text("Focus Timer", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        OutlinedButton(
                                            onClick = { openExternalUrl(context, GuideCatalog.FAMILY_LINK_URL) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Family Link", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // App Categories breakdown chart
            item {
                CategoryBreakdownCard(items = categoryBreakdown)
            }

            // Per-child Setup Checklist Progress Badges (Family Link + Social Apps)
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f),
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
                            Text(
                                text = "Setup Checklists · ${selectedChild?.name ?: "All Kids"}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "$completedSteps/$totalSteps",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { setupProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(familyLinkGuide).plus(GuideCatalog.socialGuides).forEach { g ->
                                val (d, t) = GuideCatalog.guideCompletion(g, checklists, selectedChildId)
                                Surface(
                                    onClick = { onOpenGuides(g) },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (d == t) {
                                            Icon(
                                                Icons.Default.CheckCircle,
                                                contentDescription = "Complete",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = "${g.title.substringBefore(' ')} $d/$t",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = onOpenWizard, contentPadding = PaddingValues(0.dp)) {
                                Text("Open Setup Wizard")
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            TextButton(
                                onClick = { openExternalUrl(context, GuideCatalog.FAMILY_LINK_URL) },
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text("Family Link")
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }

            // Next recommended guide
            item {
                val (ngDone, ngTotal) = GuideCatalog.guideCompletion(nextGuide, checklists, selectedChildId)
                Surface(
                    onClick = { onOpenGuides(nextGuide) },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Image(
                            painter = painterResource(id = nextGuide.imageRes),
                            contentDescription = nextGuide.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                        )
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "UP NEXT · $ngDone/$ngTotal CONFIGURED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(nextGuide.title, style = MaterialTheme.typography.titleLarge)
                            Text(
                                nextGuide.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { onOpenGuides(nextGuide) }, contentPadding = PaddingValues(0.dp)) {
                                    Text("Continue guide")
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                TextButton(onClick = onOpenLimits) {
                                    Text("Adjust limits")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showAddKidDialog) {
        AddEditChildDialog(
            onDismiss = { showAddKidDialog = false },
            onSave = { name, age, device, limit, preset, photo ->
                onAddChild(name, age, device, limit, preset, photo)
                showAddKidDialog = false
            }
        )
    }
}

@Composable
private fun ProfileAvatarPill(
    label: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    avatar: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        else MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = if (selected) 2.dp else 0.dp
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            avatar()
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HomeActiveTimerCard(
    session: ActiveTimerSession,
    onTogglePause: () -> Unit,
    onStop: () -> Unit
) {
    val accent = when {
        session.exceededFired -> StatusExceeded
        session.warningFired -> StatusWarning
        else -> MaterialTheme.colorScheme.primary
    }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = accent.copy(alpha = 0.12f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_timer_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Timer, contentDescription = "Session timer", tint = accent)
                    }
                    Column {
                        Text(
                            "${session.ruleTitle} · ${session.childName}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            if (session.exceededFired) "Time's up — calm pause"
                            else "${formatClock(session.remainingSeconds)} left",
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Row {
                    IconButton(onClick = onTogglePause) {
                        Icon(
                            imageVector = if (session.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (session.isRunning) "Pause timer" else "Resume timer",
                            tint = accent
                        )
                    }
                    IconButton(onClick = onStop) {
                        Icon(Icons.Default.Stop, contentDescription = "Stop timer")
                    }
                }
            }
            LinearProgressIndicator(
                progress = { session.progressRatio.coerceIn(0f, 1f) },
                color = accent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )
        }
    }
}

@Composable
private fun HomeStatTile(
    value: String,
    label: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = valueColor)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
