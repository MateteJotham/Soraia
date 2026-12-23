package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class DisplayMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromRaw(raw: String): DisplayMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class AgeGroup(val label: String, val shortLabel: String, val recommendedDailyMinutes: Int) {
    AGES_3_5("Ages 3–5", "3–5 yrs", 60),
    AGES_6_9("Ages 6–9", "6–9 yrs", 90),
    AGES_10_12("Ages 10–12", "10–12 yrs", 120),
    AGES_13_15("Ages 13–15", "13–15 yrs", 150),
    AGES_16_17("Ages 16–17", "16–17 yrs", 180);

    companion object {
        fun fromRaw(raw: String): AgeGroup =
            entries.firstOrNull { it.name == raw } ?: AGES_6_9
    }
}

enum class DeviceType(val label: String) {
    PHONE("Phone"),
    TABLET("Tablet"),
    SHARED("Shared Computer");

    companion object {
        fun fromRaw(raw: String): DeviceType =
            entries.firstOrNull { it.name == raw } ?: TABLET
    }
}

enum class AvatarPreset(val label: String, val symbol: String) {
    SPROUT("Sprout", "🌱"),
    STAR("Star", "⭐"),
    COMPASS("Explorer", "🧭"),
    CLOUD("Sky", "☁️"),
    BOOK("Reader", "📚"),
    SUN("Sunny", "☀️");

    companion object {
        fun fromRaw(raw: String): AvatarPreset =
            entries.firstOrNull { it.name == raw } ?: SPROUT
    }
}

enum class ActivityCategory(val label: String, val shortLabel: String) {
    BROWSING("Web Browsing", "Browsing"),
    VIDEO("Streaming & Video", "Video"),
    GAMING("Games & Play", "Gaming"),
    SOCIAL("Messaging & Social", "Social"),
    LEARNING("Reading & Study", "Learning");

    companion object {
        fun fromRaw(raw: String): ActivityCategory =
            entries.firstOrNull { it.name == raw } ?: BROWSING
    }
}

enum class AlertSeverity(val label: String) {
    WARNING("Approaching Limit"),
    EXCEEDED("Limit Passed"),
    OVERRIDE("Limit Override"),
    TEST("Test Alert");

    companion object {
        fun fromRaw(raw: String): AlertSeverity =
            entries.firstOrNull { it.name == raw } ?: WARNING
    }
}

enum class SchedulePreset(
    val label: String,
    val subtitle: String,
    val browsingMinutes: Int,
    val videoMinutes: Int,
    val gamingMinutes: Int,
    val socialMinutes: Int,
    val learningMinutes: Int
) {
    SCHOOL_DAY("School Day", "Steady focus & early wind-down", 30, 35, 30, 30, 60),
    WEEKEND("Weekend", "A little extra room to relax", 45, 75, 60, 45, 45),
    WIND_DOWN("Wind-Down", "Calm evening & screen pause", 15, 20, 15, 15, 45)
}

@Keep
@IgnoreExtraProperties
data class ChildProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val ageGroup: String = AgeGroup.AGES_6_9.name,
    val deviceType: String = DeviceType.TABLET.name,
    val totalDailyLimitMinutes: Long = 90L,
    val avatarPreset: String = AvatarPreset.SPROUT.name,
    val avatarPhotoBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedAgeGroup: AgeGroup get() = AgeGroup.fromRaw(ageGroup)
    val parsedDeviceType: DeviceType get() = DeviceType.fromRaw(deviceType)
    val parsedAvatarPreset: AvatarPreset get() = AvatarPreset.fromRaw(avatarPreset)
}

@Keep
@IgnoreExtraProperties
data class LimitRule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val childId: String = "all",
    val childName: String = "All Kids",
    val title: String = "",
    val category: String = ActivityCategory.BROWSING.name,
    val dailyLimitMinutes: Long = 45L,
    val usedMinutes: Long = 0L,
    val warningPercent: Long = 80L,
    val weekendBonusMinutes: Long = 0L,
    val notificationsEnabled: Boolean = true,
    val lastResetDate: String = todayIsoDate(),
    val warningNotifiedDate: String = "",
    val exceededNotifiedDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: ActivityCategory get() = ActivityCategory.fromRaw(category)

    fun effectiveUsedMinutes(today: String = todayIsoDate()): Int =
        if (lastResetDate == today) usedMinutes.toInt() else 0

    fun usageRatio(today: String = todayIsoDate()): Float {
        val limit = dailyLimitMinutes.toFloat().coerceAtLeast(1f)
        return effectiveUsedMinutes(today) / limit
    }

    fun isWarningReached(today: String = todayIsoDate()): Boolean {
        val used = effectiveUsedMinutes(today)
        val threshold = (dailyLimitMinutes * warningPercent / 100.0).toInt().coerceAtLeast(1)
        return used >= threshold && used < dailyLimitMinutes
    }

    fun isLimitExceeded(today: String = todayIsoDate()): Boolean =
        effectiveUsedMinutes(today) >= dailyLimitMinutes.toInt()
}

@Keep
@IgnoreExtraProperties
data class ChecklistProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val guideId: String = "",
    val stepKey: String = "",
    val childId: String = "all",
    val completed: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LimitAlert(
    @DocumentId val id: String = "",
    val userId: String = "",
    val limitId: String = "",
    val childName: String = "",
    val ruleTitle: String = "",
    val severity: String = AlertSeverity.WARNING.name,
    val usedMinutes: Long = 0L,
    val limitMinutes: Long = 30L,
    val message: String = "",
    val acknowledged: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedSeverity: AlertSeverity get() = AlertSeverity.fromRaw(severity)
}

enum class AppAuditStatus(val label: String, val shortLabel: String) {
    ALLOWED("Allowed", "Allowed"),
    NEEDS_FAMILY_LINK_LOCK("Needs Family Link Lock", "Lock needed"),
    WATCHLIST("Watchlist", "Watchlist");

    companion object {
        fun fromRaw(raw: String): AppAuditStatus =
            entries.firstOrNull { it.name == raw } ?: WATCHLIST
    }
}

enum class GuardianAvatarPreset(val label: String, val symbol: String) {
    HEART("Care", "💛"),
    SHIELD("Guard", "🛡️"),
    LEAF("Calm", "🌿"),
    HOME("Home", "🏡"),
    COMPASS("Guide", "🧭"),
    COFFEE("Parent", "☕");

    companion object {
        fun fromRaw(raw: String): GuardianAvatarPreset =
            entries.firstOrNull { it.name == raw } ?: LEAF
    }
}

@Keep
@IgnoreExtraProperties
data class UserPreferences(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayMode: String = DisplayMode.SYSTEM.name,
    val guardianAvatarPreset: String = GuardianAvatarPreset.LEAF.name,
    val guardianAvatarPhotoBase64: String = "",
    val dailyTipDismissedDate: String = "",
    val helpfulTipIds: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedDisplayMode: DisplayMode get() = DisplayMode.fromRaw(displayMode)
    val parsedGuardianPreset: GuardianAvatarPreset get() = GuardianAvatarPreset.fromRaw(guardianAvatarPreset)
}

@Keep
@IgnoreExtraProperties
data class ReviewedApp(
    @DocumentId val id: String = "",
    val userId: String = "",
    val childId: String = "all",
    val childName: String = "All Kids",
    val appName: String = "",
    val category: String = ActivityCategory.BROWSING.name,
    val auditStatus: String = AppAuditStatus.WATCHLIST.name,
    val notes: String = "",
    val lastCheckedDate: String = todayIsoDate(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: ActivityCategory get() = ActivityCategory.fromRaw(category)
    val parsedStatus: AppAuditStatus get() = AppAuditStatus.fromRaw(auditStatus)
}

fun checklistDocKey(childId: String, rawStepKey: String): String {
    val cleanChild = childId.trim().ifEmpty { "all" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    val cleanStep = rawStepKey.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    return if (cleanChild == "all") cleanStep.take(128) else "${cleanChild}__${cleanStep}".take(128)
}

fun todayIsoDate(): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return fmt.format(Date())
}

fun formatMinutes(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    val hrs = safe / 60
    val mins = safe % 60
    return when {
        hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
        hrs > 0 -> "${hrs}h"
        else -> "${mins}m"
    }
}

fun formatClock(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}

fun formatTimestamp(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
    return fmt.format(timestamp.toDate())
}
