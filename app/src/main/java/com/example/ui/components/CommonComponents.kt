package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.ActivityCategory
import com.example.data.formatMinutes
import com.example.ui.theme.CategoryBrowsingColor
import com.example.ui.theme.CategoryGamingColor
import com.example.ui.theme.CategoryLearningColor
import com.example.ui.theme.CategorySocialColor
import com.example.ui.theme.CategoryVideoColor
import com.example.ui.theme.StatusExceeded
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusWarning

fun categoryColor(category: ActivityCategory): Color = when (category) {
    ActivityCategory.BROWSING -> CategoryBrowsingColor
    ActivityCategory.VIDEO -> CategoryVideoColor
    ActivityCategory.GAMING -> CategoryGamingColor
    ActivityCategory.SOCIAL -> CategorySocialColor
    ActivityCategory.LEARNING -> CategoryLearningColor
}

fun categoryIcon(category: ActivityCategory): ImageVector = when (category) {
    ActivityCategory.BROWSING -> Icons.Default.Language
    ActivityCategory.VIDEO -> Icons.Default.PlayCircle
    ActivityCategory.GAMING -> Icons.Default.SportsEsports
    ActivityCategory.SOCIAL -> Icons.Default.ChatBubble
    ActivityCategory.LEARNING -> Icons.AutoMirrored.Filled.MenuBook
}

fun statusColorForRatio(ratio: Float): Color = when {
    ratio >= 1f -> StatusExceeded
    ratio >= 0.8f -> StatusWarning
    else -> StatusHealthy
}

fun openExternalUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        // Safely ignore if no browser/store handler is present on device
    }
}

fun openDeviceSettings(context: Context, action: String = Settings.ACTION_SETTINGS) {
    val intent = Intent(action).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
            // No-op fallback
        }
    }
}

fun openAppNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        openDeviceSettings(context)
    }
}

@Composable
fun DailyUsageRing(
    usedMinutes: Int,
    limitMinutes: Int,
    modifier: Modifier = Modifier,
    size: Dp = 172.dp,
    strokeWidth: Dp = 16.dp
) {
    val safeLimit = limitMinutes.coerceAtLeast(1)
    val rawRatio = usedMinutes.toFloat() / safeLimit.toFloat()
    val animatedSweep by animateFloatAsState(
        targetValue = (rawRatio.coerceIn(0f, 1f)) * 360f,
        animationSpec = tween(durationMillis = 650),
        label = "usage_ring_sweep"
    )
    val arcColor = statusColorForRatio(rawRatio)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val statusText = when {
        rawRatio >= 1f -> "Limit passed"
        rawRatio >= 0.8f -> "Nearing limit"
        else -> "On track"
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedSweep > 0f) {
                drawArc(
                    color = arcColor,
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formatMinutes(usedMinutes),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "of ${formatMinutes(safeLimit)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = arcColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = arcColor,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}

data class CategoryBreakdownItem(
    val category: ActivityCategory,
    val usedMinutes: Int,
    val limitMinutes: Int
)

@Composable
fun CategoryBreakdownCard(
    items: List<CategoryBreakdownItem>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "App Categories Today",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Default.Devices,
                    contentDescription = "Category breakdown",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            if (items.isEmpty()) {
                Text(
                    text = "Add activity rules to see a daily breakdown across Browsing, Video, Gaming, Social, and Learning.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                items.forEach { entry ->
                    val ratio = entry.usedMinutes.toFloat() / entry.limitMinutes.coerceAtLeast(1).toFloat()
                    val animatedProgress by animateFloatAsState(
                        targetValue = ratio.coerceIn(0f, 1f),
                        animationSpec = tween(500),
                        label = "cat_bar_${entry.category.name}"
                    )
                    val barColor = if (ratio >= 1f) StatusExceeded else categoryColor(entry.category)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(categoryColor(entry.category).copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = categoryIcon(entry.category),
                                        contentDescription = entry.category.label,
                                        tint = categoryColor(entry.category),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = entry.category.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (ratio >= 1f) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Limit exceeded",
                                        tint = StatusExceeded,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = "${formatMinutes(entry.usedMinutes)} / ${formatMinutes(entry.limitMinutes)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (ratio >= 1f) StatusExceeded else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (ratio >= 1f) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedProgress)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(barColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExceededAlertBanner(
    exceededCount: Int,
    warningCount: Int,
    latestTitle: String,
    onViewAlerts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isExceeded = exceededCount > 0
    val containerColor = if (isExceeded) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val contentColor = if (isExceeded) {
        StatusExceeded
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Surface(
        onClick = onViewAlerts,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = containerColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(contentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Limit notification alert",
                    tint = contentColor
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isExceeded) {
                        if (exceededCount == 1) "Limit passed: $latestTitle" else "$exceededCount daily limits passed"
                    } else {
                        "$warningCount activity nearing limit"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor
                )
                Text(
                    text = "Tap to review real-time alerts and pause routines.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
        }
    }
}
