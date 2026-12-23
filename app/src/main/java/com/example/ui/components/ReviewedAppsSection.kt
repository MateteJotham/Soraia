package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ActivityCategory
import com.example.data.AppAuditStatus
import com.example.data.ChildProfile
import com.example.data.GuideCatalog
import com.example.data.ReviewedApp
import com.example.ui.theme.StatusExceeded
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusWarning

@Composable
fun ReviewedAppsSection(
    children: List<ChildProfile>,
    apps: List<ReviewedApp>,
    selectedChildId: String,
    onAddApp: (
        childId: String,
        childName: String,
        appName: String,
        category: ActivityCategory,
        status: AppAuditStatus,
        notes: String
    ) -> Unit,
    onUpdateApp: (
        appId: String,
        childId: String,
        childName: String,
        appName: String,
        category: ActivityCategory,
        status: AppAuditStatus,
        notes: String
    ) -> Unit,
    onDeleteApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }
    var editingApp by remember { mutableStateOf<ReviewedApp?>(null) }
    var statusFilter by remember { mutableStateOf<AppAuditStatus?>(null) }

    val scopedApps = remember(apps, selectedChildId, statusFilter) {
        apps.filter { app ->
            (selectedChildId == "all" || app.childId == selectedChildId || app.childId == "all") &&
                (statusFilter == null || app.parsedStatus == statusFilter)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Reviewed / Installed Apps (${scopedApps.size})",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Manual guardian audit log synced to your account",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = {
                    editingApp = null
                    showDialog = true
                },
                modifier = Modifier.testTag("add_reviewed_app_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Log App")
            }
        }

        // Honest scope & Family Link handoff banner
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Manual inventory notice",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "This is a manual inventory you maintain—Soraia does not scan your child's phone in the background. Use Google Family Link as the handoff layer for hard OS-level app locks, install approvals, and bedtime enforcement.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                TextButton(
                    onClick = { openExternalUrl(context, GuideCatalog.FAMILY_LINK_URL) },
                    modifier = Modifier.testTag("reviewed_apps_open_family_link")
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Open Google Family Link")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                }
            }
        }

        // Audit status filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = statusFilter == null,
                onClick = { statusFilter = null },
                label = { Text("All") },
                modifier = Modifier.testTag("reviewed_filter_all")
            )
            AppAuditStatus.entries.forEach { st ->
                FilterChip(
                    selected = statusFilter == st,
                    onClick = { statusFilter = st },
                    label = { Text(st.shortLabel) },
                    modifier = Modifier.testTag("reviewed_filter_${st.name.lowercase()}")
                )
            }
        }

        if (scopedApps.isEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No apps logged yet for this view. Tap \"Log App\" to track what's installed and whether it needs a Family Link lock.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            scopedApps.forEach { app ->
                val badgeColor = when (app.parsedStatus) {
                    AppAuditStatus.ALLOWED -> StatusHealthy
                    AppAuditStatus.NEEDS_FAMILY_LINK_LOCK -> StatusExceeded
                    AppAuditStatus.WATCHLIST -> StatusWarning
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reviewed_app_card_${app.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = app.appName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = badgeColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = app.parsedStatus.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeColor,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${app.childName} · ${app.parsedCategory.label} · Checked ${app.lastCheckedDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (app.notes.isNotBlank()) {
                                Text(
                                    text = app.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    editingApp = app
                                    showDialog = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit reviewed app",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteApp(app.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete reviewed app",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        ReviewedAppDialog(
            existing = editingApp,
            children = children,
            defaultChildId = selectedChildId,
            onDismiss = {
                showDialog = false
                editingApp = null
            },
            onSave = { childId, childName, appName, category, status, notes ->
                val cur = editingApp
                if (cur == null) onAddApp(childId, childName, appName, category, status, notes)
                else onUpdateApp(cur.id, childId, childName, appName, category, status, notes)
                showDialog = false
                editingApp = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewedAppDialog(
    existing: ReviewedApp?,
    children: List<ChildProfile>,
    defaultChildId: String,
    onDismiss: () -> Unit,
    onSave: (
        childId: String,
        childName: String,
        appName: String,
        category: ActivityCategory,
        status: AppAuditStatus,
        notes: String
    ) -> Unit
) {
    var selectedChildId by remember { mutableStateOf(existing?.childId ?: defaultChildId) }
    var appName by remember { mutableStateOf(existing?.appName ?: "") }
    var category by remember { mutableStateOf(existing?.parsedCategory ?: ActivityCategory.GAMING) }
    var status by remember { mutableStateOf(existing?.parsedStatus ?: AppAuditStatus.WATCHLIST) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Log Reviewed App" else "Update App Audit") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = appName,
                    onValueChange = { if (it.length <= 60) appName = it },
                    label = { Text("App name") },
                    placeholder = { Text("e.g., Roblox, YouTube, Discord") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reviewed_app_name_input")
                )

                Text("Child profile", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedChildId == "all",
                        onClick = { selectedChildId = "all" },
                        label = { Text("All Kids") }
                    )
                    children.forEach { child ->
                        FilterChip(
                            selected = selectedChildId == child.id,
                            onClick = { selectedChildId = child.id },
                            label = { Text(child.name) }
                        )
                    }
                }

                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ActivityCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.shortLabel) }
                        )
                    }
                }

                Text("Audit status", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppAuditStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 240) notes = it },
                    label = { Text("Supervision notes (optional)") },
                    placeholder = { Text("e.g., Turn off chat, cap at 30m in Family Link") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reviewed_app_notes_input")
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val childName = children.firstOrNull { it.id == selectedChildId }?.name ?: "All Kids"
                    onSave(selectedChildId, childName, appName.trim(), category, status, notes.trim())
                },
                enabled = appName.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_reviewed_app_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
