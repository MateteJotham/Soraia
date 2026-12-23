package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AgeGroup
import com.example.data.DeviceType
import com.example.data.GuideCatalog
import com.example.data.formatMinutes
import com.example.notifications.LimitNotificationHelper
import com.example.ui.components.openDeviceSettings
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.StatusHealthy

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupWizardScreen(
    checklists: Map<String, Boolean>,
    activeChildId: String,
    onToggleStep: (guideId: String, rawStepKey: String, childId: String, completed: Boolean) -> Unit,
    onSendTestAlert: () -> Unit,
    onComplete: (
        childName: String,
        ageGroup: AgeGroup,
        deviceType: DeviceType,
        totalDailyMinutes: Int,
        warningPercent: Int,
        createStarterRules: Boolean
    ) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val totalSteps = 5
    var stepIndex by remember { mutableIntStateOf(0) }

    var childName by remember { mutableStateOf("") }
    var ageGroup by remember { mutableStateOf(AgeGroup.AGES_6_9) }
    var deviceType by remember { mutableStateOf(DeviceType.TABLET) }
    var dailyMinutes by remember { mutableIntStateOf(AgeGroup.AGES_6_9.recommendedDailyMinutes) }
    var warningPercent by remember { mutableIntStateOf(80) }
    var createStarterRules by remember { mutableStateOf(true) }
    var hasNotifPermission by remember {
        mutableStateOf(LimitNotificationHelper.hasNotificationPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    BackHandler {
        if (stepIndex > 0) stepIndex -= 1 else onDismiss()
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (stepIndex + 1).toFloat() / totalSteps.toFloat(),
        animationSpec = tween(350),
        label = "wizard_progress"
    )

    Surface(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { if (stepIndex > 0) stepIndex -= 1 else onDismiss() },
                        modifier = Modifier.testTag("wizard_back_button")
                    ) {
                        Icon(
                            imageVector = if (stepIndex > 0) Icons.AutoMirrored.Filled.ArrowBack else Icons.Default.Close,
                            contentDescription = if (stepIndex > 0) "Previous step" else "Close Soraia setup"
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_soraia_logo),
                            contentDescription = "Soraia logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(7.dp))
                        )
                        Text(
                            text = "Soraia Setup · ${stepIndex + 1} of $totalSteps",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("wizard_skip_button")
                    ) {
                        Text("Skip")
                    }
                }

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                )

                AnimatedContent(
                    targetState = stepIndex,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    label = "wizard_step_content"
                ) { current ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (current) {
                            0 -> {
                                Text(
                                    text = "Let's welcome your family to Soraia",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Text(
                                    text = "Add a child profile so Soraia can tailor calm daily goals, starter category limits, and checklists.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                OutlinedTextField(
                                    value = childName,
                                    onValueChange = { if (it.length <= 40) childName = it },
                                    label = { Text("Child's first name or nickname") },
                                    placeholder = { Text("e.g., Maya") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("wizard_child_name_input")
                                )

                                Text("Age band", style = MaterialTheme.typography.titleSmall)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AgeGroup.entries.forEach { group ->
                                        FilterChip(
                                            selected = ageGroup == group,
                                            onClick = {
                                                ageGroup = group
                                                dailyMinutes = group.recommendedDailyMinutes
                                            },
                                            label = { Text(group.label) }
                                        )
                                    }
                                }

                                Text("Primary device", style = MaterialTheme.typography.titleSmall)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DeviceType.entries.forEach { device ->
                                        FilterChip(
                                            selected = deviceType == device,
                                            onClick = { deviceType = device },
                                            label = { Text(device.label) }
                                        )
                                    }
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Daily screen-time rhythm", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = formatMinutes(dailyMinutes),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Slider(
                                            value = dailyMinutes.toFloat(),
                                            onValueChange = { dailyMinutes = (it.toInt() / 15) * 15 },
                                            valueRange = 30f..360f
                                        )
                                        Text(
                                            text = "Gentle starting point for ${ageGroup.label}: ${formatMinutes(ageGroup.recommendedDailyMinutes)}/day",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            1 -> {
                                Image(
                                    painter = painterResource(id = R.drawable.img_guide_browsing),
                                    contentDescription = "Safe browsing setup",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(MaterialTheme.shapes.large)
                                )
                                Text(
                                    text = "Calm browsing guardrails",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Text(
                                    text = "Check off each layer as you set it up. You can revisit these anytime in Guides.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val browsingGuide = GuideCatalog.guides.first { it.id == "guide_browsing" }
                                browsingGuide.steps.forEach { step ->
                                    val done = GuideCatalog.isStepCompleted(checklists, activeChildId, step.stepKey)
                                    WizardCheckRow(
                                        title = step.title,
                                        detail = step.detail,
                                        checked = done,
                                        actionLabel = step.actionLabel,
                                        onAction = step.actionUrl?.let { url -> { openExternalUrl(context, url) } },
                                        onToggle = { onToggleStep(browsingGuide.id, step.stepKey, activeChildId, !done) }
                                    )
                                }
                                OutlinedButton(
                                    onClick = { openDeviceSettings(context, Settings.ACTION_WIRELESS_SETTINGS) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text("Open Network & Private DNS")
                                }
                            }

                            2 -> {
                                Image(
                                    painter = painterResource(id = R.drawable.img_guide_apps),
                                    contentDescription = "Kids apps recommendations",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(MaterialTheme.shapes.large)
                                )
                                Text(
                                    text = "Pick kid-appropriate apps",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Text(
                                    text = "Start with ad-free learning tools and safer browsers sized for your child's stage.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                GuideCatalog.kidApps.take(4).forEach { app ->
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(app.name, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    "${app.kind.label} · ${app.ageBadge}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    app.supervisionNote,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { openExternalUrl(context, app.playStoreUrl) }) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                    contentDescription = "Open ${app.name}",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            3 -> {
                                Image(
                                    painter = painterResource(id = R.drawable.img_guide_familylink),
                                    contentDescription = "Google Family Link setup",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(MaterialTheme.shapes.large)
                                )
                                Text(
                                    text = "Pair with Google Family Link",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Text(
                                    text = "Soraia guides your habits and alerts—pair it with Google Family Link for hard OS-level app locks.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val flGuide = GuideCatalog.guides.first { it.id == "guide_family_link" }
                                flGuide.steps.forEach { step ->
                                    val done = GuideCatalog.isStepCompleted(checklists, activeChildId, step.stepKey)
                                    WizardCheckRow(
                                        title = step.title,
                                        detail = step.detail,
                                        checked = done,
                                        actionLabel = step.actionLabel,
                                        onAction = step.actionUrl?.let { url -> { openExternalUrl(context, url) } },
                                        onToggle = { onToggleStep(flGuide.id, step.stepKey, activeChildId, !done) }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { openExternalUrl(context, GuideCatalog.FAMILY_LINK_URL) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Family Link")
                                    }
                                    OutlinedButton(
                                        onClick = { openDeviceSettings(context, Settings.ACTION_SETTINGS) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Phone Settings")
                                    }
                                }
                            }

                            4 -> {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = "Notifications",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Text(
                                    text = "Turn on gentle chimes",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Text(
                                    text = "Receive calm on-device alerts when a tracked activity approaches or passes its daily cap.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (hasNotifPermission) "Notifications enabled" else "Allow notifications",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = if (hasNotifPermission) StatusHealthy else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Privacy-first: no SMS, call log, or notification snooping.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                                Button(
                                                    onClick = {
                                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                    }
                                                ) {
                                                    Text("Enable")
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "Enabled",
                                                    tint = StatusHealthy
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Heads-up warning at", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "$warningPercent%",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Slider(
                                            value = warningPercent.toFloat(),
                                            onValueChange = { warningPercent = (it.toInt() / 5) * 5 },
                                            valueRange = 50f..95f
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Create starter category limits", style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    "Adds Browsing, Video, Games, and Learning caps for ${ageGroup.label}.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Switch(
                                                checked = createStarterRules,
                                                onCheckedChange = { createStarterRules = it }
                                            )
                                        }
                                    }
                                }

                                OutlinedButton(
                                    onClick = onSendTestAlert,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text("Send Test Alert")
                                }
                            }
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (stepIndex > 0) {
                            OutlinedButton(
                                onClick = { stepIndex -= 1 },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                            ) {
                                Text("Back")
                            }
                        }
                        Button(
                            onClick = {
                                if (stepIndex < totalSteps - 1) {
                                    stepIndex += 1
                                } else {
                                    onComplete(
                                        childName,
                                        ageGroup,
                                        deviceType,
                                        dailyMinutes,
                                        warningPercent,
                                        createStarterRules
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(50.dp)
                                .testTag("wizard_primary_button")
                        ) {
                            Text(if (stepIndex < totalSteps - 1) "Continue" else "Finish Setup")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardCheckRow(
    title: String,
    detail: String,
    checked: Boolean,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    onToggle: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (checked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { onToggle() }
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = if (checked) "Configured" else "Pending",
                    tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            if (actionLabel != null && onAction != null) {
                TextButton(
                    onClick = onAction,
                    modifier = Modifier.padding(start = 42.dp)
                ) {
                    Text(actionLabel)
                    Spacer(modifier = Modifier.size(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
