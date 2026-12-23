package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppAgeBand
import com.example.data.BrowserExtraTip
import com.example.data.ChildProfile
import com.example.data.GuideCatalog
import com.example.data.GuideTopic
import com.example.data.KidAppRecommendation
import com.example.data.KidToolKind
import com.example.data.ParentGuide
import com.example.data.SafetyTipCard
import com.example.data.UiState
import com.example.ui.components.AccountSecurityAuditSection
import com.example.ui.components.AgeReadinessSection
import com.example.ui.components.ChildAvatar
import com.example.ui.components.ConversationScriptsSection
import com.example.ui.components.WeeklyFamilyCheckInCard
import com.example.ui.components.WeeklyTipsDeckCard
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusWarning

@Composable
fun GuidesScreen(
    childrenState: UiState<List<ChildProfile>>,
    selectedChildId: String,
    checklistsState: UiState<Map<String, Boolean>>,
    helpfulTipIds: Set<String>,
    selectedGuide: ParentGuide?,
    onSelectChild: (String) -> Unit,
    onSelectGuide: (ParentGuide?) -> Unit,
    onToggleStep: (guideId: String, rawStepKey: String, childId: String, completed: Boolean) -> Unit,
    onToggleHelpfulTip: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val children = (childrenState as? UiState.Success)?.data.orEmpty()
    val checklists = (checklistsState as? UiState.Success)?.data.orEmpty()
    val selectedChild = children.firstOrNull { it.id == selectedChildId }
    val checklistScopeLabel = selectedChild?.name ?: "All Kids"

    var activeTopic by remember { mutableStateOf(GuideTopic.ALL) }
    var activeAgeBand by remember { mutableStateOf(AppAgeBand.ALL) }

    if (selectedGuide != null) {
        BackHandler { onSelectGuide(null) }
        GuideDetailView(
            guide = selectedGuide,
            childId = selectedChildId,
            childLabel = checklistScopeLabel,
            checklists = checklists,
            onBack = { onSelectGuide(null) },
            onToggleStep = onToggleStep,
            modifier = modifier
        )
        return
    }

    val familyLinkGuide = remember { GuideCatalog.guides.first { it.id == "guide_family_link" } }
    val socialGuides = remember { GuideCatalog.socialGuides }
    val remainingGuides = remember {
        GuideCatalog.guides.filter { it.id != "guide_family_link" && !it.isSocialSetup }
    }
    val filteredApps = remember(activeAgeBand) {
        if (activeAgeBand == AppAgeBand.ALL) GuideCatalog.kidApps
        else GuideCatalog.kidApps.filter { it.ageBand == activeAgeBand }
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Soraia Guides",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Calm, step-by-step checklists for Family Link, social apps, kid-safe tools, and everyday safety.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Per-child checklist scope switcher
            if (children.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Checklist progress for: $checklistScopeLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = selectedChildId == "all",
                                onClick = { onSelectChild("all") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Groups,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("All Kids") },
                                modifier = Modifier.testTag("guide_scope_all")
                            )
                            children.forEach { child ->
                                FilterChip(
                                    selected = selectedChildId == child.id,
                                    onClick = { onSelectChild(child.id) },
                                    leadingIcon = {
                                        ChildAvatar(
                                            photoBase64 = child.avatarPhotoBase64,
                                            preset = child.parsedAvatarPreset,
                                            size = 20.dp,
                                            contentDescription = "${child.name} avatar"
                                        )
                                    },
                                    label = { Text(child.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag("guide_scope_${child.id}")
                                )
                            }
                        }
                    }
                }
            }

            // Topic filter chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GuideTopic.entries.forEach { topic ->
                        FilterChip(
                            selected = activeTopic == topic,
                            onClick = { activeTopic = topic },
                            label = { Text(topic.label) },
                            modifier = Modifier.testTag("guide_topic_${topic.name.lowercase()}")
                        )
                    }
                }
            }

            // 1. Google Family Link
            if (activeTopic == GuideTopic.ALL || activeTopic == GuideTopic.FAMILY_LINK) {
                item(key = "header_family_link") {
                    SectionHeader(
                        title = "Start with OS-Level Controls",
                        subtitle = "Soraia tracks habits and alerts; Google Family Link enforces hard device locks."
                    )
                }
                item(key = familyLinkGuide.id) {
                    GuideCard(
                        guide = familyLinkGuide,
                        checklists = checklists,
                        childId = selectedChildId,
                        onClick = { onSelectGuide(familyLinkGuide) }
                    )
                }
            }

            // 2. Post-Family Link Section: Common Social & Video Apps
            if (activeTopic == GuideTopic.ALL || activeTopic == GuideTopic.SOCIAL_APPS) {
                item(key = "header_social_apps") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = "Common Social & Video Apps",
                            subtitle = "Practical teen setup checklists for TikTok, Instagram, and Facebook & Messenger."
                        )
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = StatusWarning.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "Regional notice",
                                    tint = StatusWarning,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "There is no official kids version of TikTok, Instagram, or Facebook. (Messenger Kids is a separate app in select regions.) Teen supervision features roll out differently by country—verify each setting inside the app.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                items(socialGuides, key = { it.id }) { guide ->
                    GuideCard(
                        guide = guide,
                        checklists = checklists,
                        childId = selectedChildId,
                        onClick = { onSelectGuide(guide) }
                    )
                }
            }

            // 3. Curated Kids Apps, Kid-Safe Browsers & AI/Learning Tools
            if (activeTopic == GuideTopic.ALL || activeTopic == GuideTopic.KID_APPS) {
                item(key = "header_kid_apps") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = "Kids Apps, Browsers & AI Learning Tools",
                            subtitle = "Curated alternatives grouped by age band with honest parent supervision notes."
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppAgeBand.entries.forEach { band ->
                                FilterChip(
                                    selected = activeAgeBand == band,
                                    onClick = { activeAgeBand = band },
                                    label = { Text(band.label) },
                                    modifier = Modifier.testTag("app_age_${band.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
                items(filteredApps, key = { "${it.ageBand}_${it.name}" }) { app ->
                    KidAppCard(app = app)
                }
            }

            // 4. Browser Add-ons / Extras subsection
            if (activeTopic == GuideTopic.ALL || activeTopic == GuideTopic.KID_APPS || activeTopic == GuideTopic.BROWSING) {
                item(key = "header_browser_extras") {
                    SectionHeader(
                        title = "Browser Add-ons & Extras",
                        subtitle = "SafeSearch, ad/tracker reduction, bookmarks, and honest Android browser caveats."
                    )
                }
                items(GuideCatalog.browserExtras, key = { it.title }) { extra ->
                    BrowserExtraCard(extra = extra)
                }
            }

            // 5. Safety Tips
            if (activeTopic == GuideTopic.ALL || activeTopic == GuideTopic.SAFETY) {
                item(key = "header_safety_tips") {
                    SectionHeader(
                        title = "Everyday Safety Tips",
                        subtitle = "Quick conversation starters on privacy, AI prompts, scam checks, and healthy breaks."
                    )
                }
                items(GuideCatalog.safetyTips, key = { it.id }) { tip ->
                    SafetyTipCardView(tip = tip)
                }
            }

            // 6. Remaining Guides (Safe Browsing & DNS, Habits)
            val filteredRemaining = remainingGuides.filter {
                activeTopic == GuideTopic.ALL || it.topic == activeTopic
            }
            if (filteredRemaining.isNotEmpty()) {
                item(key = "header_more_guides") {
                    SectionHeader(
                        title = "Browsing & Calm Routines",
                        subtitle = "Layer reliable DNS filtering with predictable family agreements."
                    )
                }
                items(filteredRemaining, key = { it.id }) { guide ->
                    GuideCard(
                        guide = guide,
                        checklists = checklists,
                        childId = selectedChildId,
                        onClick = { onSelectGuide(guide) }
                    )
                }
            }

            // 7. Learning-First Extras (Scripts, Readiness, 2FA Audit, Weekly Check-In, Weekly Tips Deck)
            if (activeTopic == GuideTopic.ALL || activeTopic == GuideTopic.SAFETY || activeTopic == GuideTopic.HABITS) {
                item(key = "extras_conversation_scripts") {
                    ConversationScriptsSection()
                }
                item(key = "extras_readiness_milestones") {
                    AgeReadinessSection()
                }
                item(key = "extras_security_audit") {
                    AccountSecurityAuditSection(
                        childId = selectedChildId,
                        childLabel = checklistScopeLabel,
                        checklists = checklists,
                        onToggleStep = onToggleStep
                    )
                }
                item(key = "extras_weekly_checkin") {
                    WeeklyFamilyCheckInCard()
                }
                item(key = "extras_weekly_tips_deck") {
                    WeeklyTipsDeckCard(
                        helpfulTipIds = helpfulTipIds,
                        onToggleHelpfulTip = onToggleHelpfulTip
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier.padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GuideCard(
    guide: ParentGuide,
    checklists: Map<String, Boolean>,
    childId: String,
    onClick: () -> Unit
) {
    val (done, total) = GuideCatalog.guideCompletion(guide, checklists, childId)
    val allDone = total > 0 && done == total

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("guide_card_${guide.id}")
    ) {
        Column {
            if (!guide.isSocialSetup) {
                Image(
                    painter = painterResource(id = guide.imageRes),
                    contentDescription = guide.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                )
            }
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (guide.isSocialSetup) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${guide.topic.label} · ${guide.ageRange}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (guide.isSocialSetup) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${guide.readMinutes} min",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = guide.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = guide.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { if (total > 0) done.toFloat() / total else 0f },
                        color = if (allDone) StatusHealthy else MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (allDone) StatusHealthy.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "$done/$total configured",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (allDone) StatusHealthy else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KidAppCard(app: KidAppRecommendation) {
    val context = LocalContext.current
    val kindColor = when (app.kind) {
        KidToolKind.APP -> MaterialTheme.colorScheme.primary
        KidToolKind.BROWSER -> MaterialTheme.colorScheme.tertiary
        KidToolKind.AI_LEARNING -> StatusHealthy
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kid_app_${app.name.lowercase().replace(" ", "_")}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = kindColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = app.kind.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = kindColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = app.ageBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Replaces: ${app.replaces}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { openExternalUrl(context, app.playStoreUrl) },
                    modifier = Modifier.testTag("open_app_${app.name.lowercase().replace(" ", "_")}")
                ) {
                    Text("Get")
                }
            }
            Text(
                text = app.whyItHelps,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Parent note: ${app.supervisionNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun BrowserExtraCard(extra: BrowserExtraTip) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = extra.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = extra.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Caveat: ${extra.caveat}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SafetyTipCardView(tip: SafetyTipCard) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("safety_tip_${tip.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = tip.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = tip.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            tip.bullets.forEach { bullet ->
                Text(
                    text = "• $bullet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = tip.parentLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun GuideDetailView(
    guide: ParentGuide,
    childId: String,
    childLabel: String,
    checklists: Map<String, Boolean>,
    onBack: () -> Unit,
    onToggleStep: (guideId: String, rawStepKey: String, childId: String, completed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val (done, total) = GuideCatalog.guideCompletion(guide, checklists, childId)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = guide.imageRes),
                        contentDescription = guide.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .padding(12.dp)
                            .align(Alignment.TopStart)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("guide_detail_back")) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to guides"
                            )
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${guide.topic.label} · ${guide.ageRange}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (done == total) StatusHealthy.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "$done/$total configured · $childLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (done == total) StatusHealthy else MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = guide.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = guide.summary,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (guide.noteBanner != null) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = StatusWarning.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Important note",
                                tint = StatusWarning,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = guide.noteBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            items(guide.steps, key = { it.stepKey }) { step ->
                val checked = GuideCatalog.isStepCompleted(checklists, childId, step.stepKey)
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onToggleStep(guide.id, step.stepKey, childId, !checked) }
                        .testTag("guide_step_${step.stepKey}")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleStep(guide.id, step.stepKey, childId, !checked) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = step.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = step.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (checked) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Step completed",
                                    tint = StatusHealthy,
                                    modifier = Modifier.padding(top = 12.dp)
                                )
                            }
                        }
                        if (step.actionLabel != null && step.actionUrl != null) {
                            TextButton(
                                onClick = { openExternalUrl(context, step.actionUrl) },
                                modifier = Modifier.padding(start = 42.dp)
                            ) {
                                Text(step.actionLabel)
                                Spacer(modifier = Modifier.width(4.dp))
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

            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = "Parent tip",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Column {
                            Text(
                                text = "Soraia parent tip",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = guide.proTip,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
