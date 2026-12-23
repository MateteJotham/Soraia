package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityCategory
import com.example.data.AgeGroup
import com.example.data.AlertSeverity
import com.example.data.AppAuditStatus
import com.example.data.AvatarPreset
import com.example.data.ChildProfile
import com.example.data.DeviceType
import com.example.data.DisplayMode
import com.example.data.GuideCatalog
import com.example.data.GuardianAvatarPreset
import com.example.data.LimitAlert
import com.example.data.LimitRule
import com.example.data.ParentRepository
import com.example.data.ReviewedApp
import com.example.data.SchedulePreset
import com.example.data.UiState
import com.example.data.UserPreferences
import com.example.data.todayIsoDate
import com.example.notifications.LimitNotificationHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ActiveTimerSession(
    val limitId: String,
    val ruleTitle: String,
    val childName: String,
    val baseUsedMinutes: Int,
    val dailyLimitMinutes: Int,
    val warningPercent: Int,
    val elapsedSeconds: Int = 0,
    val isRunning: Boolean = true,
    val warningFired: Boolean = false,
    val exceededFired: Boolean = false
) {
    val totalUsedMinutes: Int get() = baseUsedMinutes + (elapsedSeconds / 60)
    val remainingSeconds: Int
        get() = ((dailyLimitMinutes * 60) - (baseUsedMinutes * 60 + elapsedSeconds)).coerceAtLeast(0)
    val progressRatio: Float
        get() = ((baseUsedMinutes * 60f + elapsedSeconds) / (dailyLimitMinutes * 60f).coerceAtLeast(1f))
}

class KindredViewModel(
    private val repository: ParentRepository,
    appContext: Context
) : ViewModel() {

    private val context: Context = appContext.applicationContext

    val childrenState: StateFlow<UiState<List<ChildProfile>>> = repository.observeChildren()
        .map<List<ChildProfile>, UiState<List<ChildProfile>>> { UiState.Success(it) }
        .catch { error -> handleStreamError(error, "Could not load kid profiles.") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val limitsState: StateFlow<UiState<List<LimitRule>>> = repository.observeLimits()
        .map<List<LimitRule>, UiState<List<LimitRule>>> { UiState.Success(it) }
        .catch { error -> handleStreamError(error, "Could not load activity limits.") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val checklistsState: StateFlow<UiState<Map<String, Boolean>>> = repository.observeChecklists()
        .map<Map<String, Boolean>, UiState<Map<String, Boolean>>> { UiState.Success(it) }
        .catch { error -> handleStreamError(error, "Could not load checklist progress.") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val alertsState: StateFlow<UiState<List<LimitAlert>>> = repository.observeAlerts()
        .map<List<LimitAlert>, UiState<List<LimitAlert>>> { UiState.Success(it) }
        .catch { error -> handleStreamError(error, "Could not load alert log.") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val preferences: StateFlow<UserPreferences> = repository.observePreferences()
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(UserPreferences())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPreferences())

    val displayMode: StateFlow<DisplayMode> = preferences
        .map { it.parsedDisplayMode }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DisplayMode.SYSTEM)

    val reviewedAppsState: StateFlow<UiState<List<ReviewedApp>>> = repository.observeReviewedApps()
        .map<List<ReviewedApp>, UiState<List<ReviewedApp>>> { UiState.Success(it) }
        .catch { error -> handleStreamError(error, "Could not load reviewed apps.") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _selectedChildId = MutableStateFlow("all")
    val selectedChildId: StateFlow<String> = _selectedChildId.asStateFlow()

    private val _activeTimer = MutableStateFlow<ActiveTimerSession?>(null)
    val activeTimer: StateFlow<ActiveTimerSession?> = _activeTimer.asStateFlow()

    private val _offlineSuggestion = MutableStateFlow<String?>(null)
    val offlineSuggestion: StateFlow<String?> = _offlineSuggestion.asStateFlow()

    private val _showSetupWizard = MutableStateFlow(false)
    val showSetupWizard: StateFlow<Boolean> = _showSetupWizard.asStateFlow()

    private val _wizardDismissedThisSession = MutableStateFlow(false)
    val wizardDismissedThisSession: StateFlow<Boolean> = _wizardDismissedThisSession.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var timerJob: Job? = null

    private suspend fun kotlinx.coroutines.flow.FlowCollector<UiState<Nothing>>.handleStreamError(
        error: Throwable,
        fallback: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        emit(UiState.Error(firestoreError?.localizedMessage ?: error.localizedMessage ?: fallback))
    }

    fun selectChild(childId: String) {
        _selectedChildId.value = childId
    }

    fun setDisplayMode(mode: DisplayMode) {
        viewModelScope.launch {
            repository.savePreferences(preferences.value.copy(displayMode = mode.name))
                .onSuccess { _statusMessage.value = "Display mode set to ${mode.label}." }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Could not save display mode." }
        }
    }

    fun saveGuardianAvatar(preset: GuardianAvatarPreset, photoBase64: String) {
        viewModelScope.launch {
            val updated = preferences.value.copy(
                guardianAvatarPreset = preset.name,
                guardianAvatarPhotoBase64 = photoBase64.take(45000)
            )
            repository.savePreferences(updated)
                .onSuccess { _statusMessage.value = "Guardian avatar saved." }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Could not save guardian avatar." }
        }
    }

    fun dismissDailyTip(dateIso: String) {
        viewModelScope.launch {
            repository.savePreferences(preferences.value.copy(dailyTipDismissedDate = dateIso))
        }
    }

    fun toggleHelpfulTip(tipId: String) {
        viewModelScope.launch {
            val current = preferences.value.helpfulTipIds.toMutableList()
            val added = if (current.contains(tipId)) {
                current.remove(tipId)
                false
            } else {
                current.add(tipId)
                true
            }
            repository.savePreferences(preferences.value.copy(helpfulTipIds = current.takeLast(100)))
                .onSuccess {
                    _statusMessage.value = if (added) "Tip saved as helpful." else "Removed from saved tips."
                }
        }
    }

    fun addReviewedApp(
        childId: String,
        childName: String,
        appName: String,
        category: ActivityCategory,
        status: AppAuditStatus,
        notes: String
    ) {
        viewModelScope.launch {
            repository.addReviewedApp(childId, childName, appName, category, status, notes)
                .onSuccess { _statusMessage.value = "Logged ${appName.trim()} in Reviewed Apps." }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Could not log app." }
        }
    }

    fun updateReviewedApp(
        appId: String,
        childId: String,
        childName: String,
        appName: String,
        category: ActivityCategory,
        status: AppAuditStatus,
        notes: String
    ) {
        viewModelScope.launch {
            repository.updateReviewedApp(appId, childId, childName, appName, category, status, notes)
                .onSuccess { _statusMessage.value = "Updated ${appName.trim()} audit." }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Could not update app." }
        }
    }

    fun deleteReviewedApp(appId: String) {
        viewModelScope.launch {
            repository.deleteReviewedApp(appId)
                .onSuccess { _statusMessage.value = "Removed app from review log." }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Could not delete app." }
        }
    }

    fun dismissOfflineSuggestion() {
        _offlineSuggestion.value = null
    }

    fun openSetupWizard() {
        _showSetupWizard.value = true
    }

    fun closeSetupWizard() {
        _wizardDismissedThisSession.value = true
        _showSetupWizard.value = false
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun addChild(
        name: String,
        ageGroup: AgeGroup,
        deviceType: DeviceType,
        totalDailyLimitMinutes: Int,
        avatarPreset: AvatarPreset = AvatarPreset.SPROUT,
        avatarPhotoBase64: String = "",
        onCreated: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.addChild(name, ageGroup, deviceType, totalDailyLimitMinutes, avatarPreset, avatarPhotoBase64)
                .onSuccess { id ->
                    _selectedChildId.value = id
                    _statusMessage.value = "Added ${name.trim()} to your family."
                    onCreated?.invoke(id)
                }
                .onFailure { e ->
                    _statusMessage.value = e.localizedMessage ?: "Failed to add kid profile."
                }
        }
    }

    fun updateChild(
        childId: String,
        name: String,
        ageGroup: AgeGroup,
        deviceType: DeviceType,
        totalDailyLimitMinutes: Int,
        avatarPreset: AvatarPreset,
        avatarPhotoBase64: String
    ) {
        viewModelScope.launch {
            repository.updateChild(childId, name, ageGroup, deviceType, totalDailyLimitMinutes, avatarPreset, avatarPhotoBase64)
                .onSuccess { _statusMessage.value = "Updated ${name.trim()}'s profile." }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Could not update profile." }
        }
    }

    fun deleteChild(childId: String) {
        viewModelScope.launch {
            repository.deleteChild(childId)
                .onSuccess {
                    if (_selectedChildId.value == childId) _selectedChildId.value = "all"
                    _statusMessage.value = "Profile removed."
                }
                .onFailure { e ->
                    _statusMessage.value = e.localizedMessage ?: "Failed to remove profile."
                }
        }
    }

    fun completeOnboardingSetup(
        childName: String,
        ageGroup: AgeGroup,
        deviceType: DeviceType,
        totalDailyMinutes: Int,
        warningPercent: Int,
        createStarterRules: Boolean
    ) {
        viewModelScope.launch {
            val cleanName = childName.trim()
            if (cleanName.isNotEmpty()) {
                repository.addChild(
                    name = cleanName,
                    ageGroup = ageGroup,
                    deviceType = deviceType,
                    totalDailyLimitMinutes = totalDailyMinutes
                ).onSuccess { childId ->
                    _selectedChildId.value = childId
                    if (createStarterRules) {
                        val browsingCap = (totalDailyMinutes * 0.25).toInt().coerceIn(15, 90)
                        val videoCap = (totalDailyMinutes * 0.35).toInt().coerceIn(20, 120)
                        val gamingCap = (totalDailyMinutes * 0.25).toInt().coerceIn(15, 90)
                        val socialCap = (totalDailyMinutes * 0.25).toInt().coerceIn(15, 90)
                        val learningCap = (totalDailyMinutes * 0.35).toInt().coerceIn(20, 120)

                        repository.addLimitRule(childId, cleanName, "Web Browsing", ActivityCategory.BROWSING, browsingCap, warningPercent, 15, true)
                        repository.addLimitRule(childId, cleanName, "Video & Streaming", ActivityCategory.VIDEO, videoCap, warningPercent, 30, true)
                        repository.addLimitRule(childId, cleanName, "Games & Play", ActivityCategory.GAMING, gamingCap, warningPercent, 20, true)
                        if (ageGroup == AgeGroup.AGES_10_12 || ageGroup == AgeGroup.AGES_13_15 || ageGroup == AgeGroup.AGES_16_17) {
                            repository.addLimitRule(childId, cleanName, "Social & Chat", ActivityCategory.SOCIAL, socialCap, warningPercent, 15, true)
                        }
                        repository.addLimitRule(childId, cleanName, "Reading & Learning", ActivityCategory.LEARNING, learningCap, 90, 0, false)
                    }
                    _statusMessage.value = "Welcome to Soraia! Guardrails are ready for $cleanName."
                }.onFailure { e ->
                    _statusMessage.value = e.localizedMessage ?: "Could not save onboarding profile."
                }
            }
            _wizardDismissedThisSession.value = true
            _showSetupWizard.value = false
        }
    }

    fun addLimitRule(
        childId: String,
        childName: String,
        title: String,
        category: ActivityCategory,
        dailyLimitMinutes: Int,
        warningPercent: Int,
        weekendBonusMinutes: Int,
        notificationsEnabled: Boolean
    ) {
        viewModelScope.launch {
            repository.addLimitRule(
                childId, childName, title, category,
                dailyLimitMinutes, warningPercent, weekendBonusMinutes, notificationsEnabled
            ).onSuccess {
                _statusMessage.value = "Saved limit: ${title.trim()}."
            }.onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Failed to create rule."
            }
        }
    }

    fun updateLimitRule(
        limitId: String,
        childId: String,
        childName: String,
        title: String,
        category: ActivityCategory,
        dailyLimitMinutes: Int,
        warningPercent: Int,
        weekendBonusMinutes: Int,
        notificationsEnabled: Boolean
    ) {
        viewModelScope.launch {
            repository.updateLimitRule(
                limitId, childId, childName, title, category,
                dailyLimitMinutes, warningPercent, weekendBonusMinutes, notificationsEnabled
            ).onSuccess {
                _statusMessage.value = "Updated ${title.trim()}."
            }.onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Failed to update rule."
            }
        }
    }

    fun adjustRuleCap(rule: LimitRule, newDailyMinutes: Int) {
        val safe = newDailyMinutes.coerceIn(5, 360)
        viewModelScope.launch {
            repository.updateLimitCap(rule.id, safe)
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Could not update limit." }
        }
    }

    fun addBonusMinutes(rule: LimitRule, bonusMinutes: Int) {
        val nextCap = (rule.dailyLimitMinutes.toInt() + bonusMinutes).coerceIn(5, 720)
        val today = todayIsoDate()
        viewModelScope.launch {
            repository.updateLimitCap(rule.id, nextCap)
                .onSuccess {
                    repository.logAlert(
                        limitId = rule.id,
                        childName = rule.childName,
                        ruleTitle = rule.title,
                        severity = AlertSeverity.OVERRIDE,
                        usedMinutes = rule.effectiveUsedMinutes(today),
                        limitMinutes = nextCap,
                        message = "Parent granted +${bonusMinutes}m bonus time (${rule.dailyLimitMinutes}m → ${nextCap}m)."
                    )
                    _statusMessage.value = "Added +${bonusMinutes}m bonus for ${rule.childName}."
                }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Could not add bonus." }
        }
    }

    fun applySchedulePreset(preset: SchedulePreset, targetRules: List<LimitRule>) {
        if (targetRules.isEmpty()) {
            _statusMessage.value = "Add a limit rule first to apply ${preset.label}."
            return
        }
        val today = todayIsoDate()
        viewModelScope.launch {
            targetRules.forEach { rule ->
                val cap = when (rule.parsedCategory) {
                    ActivityCategory.BROWSING -> preset.browsingMinutes
                    ActivityCategory.VIDEO -> preset.videoMinutes
                    ActivityCategory.GAMING -> preset.gamingMinutes
                    ActivityCategory.SOCIAL -> preset.socialMinutes
                    ActivityCategory.LEARNING -> preset.learningMinutes
                }
                repository.updateLimitCap(rule.id, cap)
            }
            val label = targetRules.first().childName
            repository.logAlert(
                limitId = "preset_${preset.name.lowercase()}",
                childName = label,
                ruleTitle = "${preset.label} Preset",
                severity = AlertSeverity.OVERRIDE,
                usedMinutes = targetRules.sumOf { it.effectiveUsedMinutes(today) },
                limitMinutes = targetRules.sumOf {
                    when (it.parsedCategory) {
                        ActivityCategory.BROWSING -> preset.browsingMinutes
                        ActivityCategory.VIDEO -> preset.videoMinutes
                        ActivityCategory.GAMING -> preset.gamingMinutes
                        ActivityCategory.SOCIAL -> preset.socialMinutes
                        ActivityCategory.LEARNING -> preset.learningMinutes
                    }
                }.coerceIn(1, 720),
                message = "Applied ${preset.label} preset: ${preset.subtitle}."
            )
            _statusMessage.value = "Applied ${preset.label} limits."
        }
    }

    fun deleteLimitRule(limitId: String) {
        viewModelScope.launch {
            if (_activeTimer.value?.limitId == limitId) stopSessionTimer(saveUsage = false)
            repository.deleteLimitRule(limitId)
                .onSuccess { _statusMessage.value = "Limit rule removed." }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Failed to remove rule." }
        }
    }

    fun logMinutesForRule(rule: LimitRule, minutesToAdd: Int) {
        val today = todayIsoDate()
        val currentUsed = rule.effectiveUsedMinutes(today)
        val updatedUsed = (currentUsed + minutesToAdd).coerceIn(0, 1440)
        val warningThreshold = (rule.dailyLimitMinutes * rule.warningPercent / 100.0).toInt().coerceAtLeast(1)

        val shouldWarn = rule.notificationsEnabled &&
            updatedUsed >= warningThreshold &&
            updatedUsed < rule.dailyLimitMinutes &&
            rule.warningNotifiedDate != today

        val shouldExceed = rule.notificationsEnabled &&
            updatedUsed >= rule.dailyLimitMinutes &&
            rule.exceededNotifiedDate != today

        val nextWarnDate = if (shouldWarn) today else rule.warningNotifiedDate.takeIf { rule.lastResetDate == today } ?: ""
        val nextExceedDate = if (shouldExceed) today else rule.exceededNotifiedDate.takeIf { rule.lastResetDate == today } ?: ""

        viewModelScope.launch {
            repository.updateLimitUsage(
                limitId = rule.id,
                usedMinutes = updatedUsed,
                lastResetDate = today,
                warningNotifiedDate = nextWarnDate,
                exceededNotifiedDate = nextExceedDate
            ).onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Could not log minutes."
                return@launch
            }

            if (shouldExceed) {
                triggerLimitAlert(rule, updatedUsed, AlertSeverity.EXCEEDED)
                _offlineSuggestion.value = GuideCatalog.offlineBreakSuggestions.random()
            } else if (shouldWarn) {
                triggerLimitAlert(rule, updatedUsed, AlertSeverity.WARNING)
            } else {
                _statusMessage.value = "Logged +${minutesToAdd}m for ${rule.title} ($updatedUsed/${rule.dailyLimitMinutes}m)."
            }
        }
    }

    fun resetRuleToday(rule: LimitRule) {
        viewModelScope.launch {
            if (_activeTimer.value?.limitId == rule.id) stopSessionTimer(saveUsage = false)
            repository.updateLimitUsage(rule.id, 0, todayIsoDate(), "", "")
                .onSuccess { _statusMessage.value = "Reset today's timer for ${rule.title}." }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Could not reset timer." }
        }
    }

    fun resetAllTimersToday(rules: List<LimitRule>) {
        if (rules.isEmpty()) return
        stopSessionTimer(saveUsage = false)
        val today = todayIsoDate()
        viewModelScope.launch {
            rules.forEach { rule ->
                repository.updateLimitUsage(rule.id, 0, today, "", "")
            }
            _statusMessage.value = "Reset today's timers across ${rules.size} rules."
        }
    }

    fun toggleChecklistStep(guideId: String, rawStepKey: String, childId: String, completed: Boolean) {
        viewModelScope.launch {
            repository.setChecklistStep(guideId, rawStepKey, childId, completed)
                .onFailure { e ->
                    _statusMessage.value = e.localizedMessage ?: "Failed to save checklist step."
                }
        }
    }

    fun startSessionTimer(rule: LimitRule) {
        val today = todayIsoDate()
        val baseUsed = rule.effectiveUsedMinutes(today)
        val limitSecs = (rule.dailyLimitMinutes * 60).toInt()
        val warningSecs = (limitSecs * (rule.warningPercent / 100.0)).toInt()
        val elapsedAlready = baseUsed * 60

        val session = ActiveTimerSession(
            limitId = rule.id,
            ruleTitle = rule.title,
            childName = rule.childName,
            baseUsedMinutes = baseUsed,
            dailyLimitMinutes = rule.dailyLimitMinutes.toInt(),
            warningPercent = rule.warningPercent.toInt(),
            elapsedSeconds = 0,
            isRunning = true,
            warningFired = elapsedAlready >= warningSecs,
            exceededFired = elapsedAlready >= limitSecs
        )
        _activeTimer.value = session
        _offlineSuggestion.value = null
        scheduleAlarmsForSession(session)
        startTicker()
        _statusMessage.value = "Soraia timer started for ${rule.title}."
    }

    fun togglePauseTimer() {
        val current = _activeTimer.value ?: return
        val next = current.copy(isRunning = !current.isRunning)
        _activeTimer.value = next
        if (next.isRunning) {
            scheduleAlarmsForSession(next)
            startTicker()
        } else {
            timerJob?.cancel()
            LimitNotificationHelper.cancelTimerAlarms(context)
        }
    }

    fun extendActiveTimer(extraMinutes: Int) {
        val current = _activeTimer.value ?: return
        val nextCap = (current.dailyLimitMinutes + extraMinutes).coerceIn(5, 720)
        val updated = current.copy(
            dailyLimitMinutes = nextCap,
            exceededFired = false
        )
        _activeTimer.value = updated
        scheduleAlarmsForSession(updated)
        viewModelScope.launch {
            repository.updateLimitCap(current.limitId, nextCap)
            repository.logAlert(
                limitId = current.limitId,
                childName = current.childName,
                ruleTitle = current.ruleTitle,
                severity = AlertSeverity.OVERRIDE,
                usedMinutes = updated.totalUsedMinutes,
                limitMinutes = nextCap,
                message = "Extended active timer by +${extraMinutes}m."
            )
        }
        _statusMessage.value = "Extended ${current.ruleTitle} by +${extraMinutes}m."
    }

    fun resetActiveTimer() {
        val current = _activeTimer.value ?: return
        val reset = current.copy(
            elapsedSeconds = 0,
            baseUsedMinutes = 0,
            warningFired = false,
            exceededFired = false
        )
        _activeTimer.value = reset
        scheduleAlarmsForSession(reset)
        viewModelScope.launch {
            repository.updateLimitUsage(current.limitId, 0, todayIsoDate(), "", "")
        }
        _statusMessage.value = "Timer reset for ${current.ruleTitle}."
    }

    fun stopSessionTimer(saveUsage: Boolean = true, showBreakTip: Boolean = false) {
        timerJob?.cancel()
        LimitNotificationHelper.cancelTimerAlarms(context)
        val finished = _activeTimer.value
        _activeTimer.value = null
        if (saveUsage && finished != null) {
            val minutesToPersist = finished.totalUsedMinutes + if (finished.elapsedSeconds % 60 >= 30) 1 else 0
            viewModelScope.launch {
                repository.updateLimitUsage(
                    limitId = finished.limitId,
                    usedMinutes = minutesToPersist,
                    lastResetDate = todayIsoDate()
                )
            }
            if (showBreakTip) {
                _offlineSuggestion.value = GuideCatalog.offlineBreakSuggestions.random()
            }
        }
    }

    private fun scheduleAlarmsForSession(session: ActiveTimerSession) {
        val currentTotalSecs = session.baseUsedMinutes * 60 + session.elapsedSeconds
        val limitSecs = session.dailyLimitMinutes * 60
        val warningSecs = (limitSecs * session.warningPercent / 100.0).toInt()
        val warnIn = if (!session.warningFired && warningSecs > currentTotalSecs) {
            warningSecs - currentTotalSecs
        } else null
        val exceedIn = if (!session.exceededFired && limitSecs > currentTotalSecs) {
            limitSecs - currentTotalSecs
        } else null
        LimitNotificationHelper.scheduleTimerAlarms(
            context = context,
            childName = session.childName,
            ruleTitle = session.ruleTitle,
            warningInSeconds = warnIn,
            exceededInSeconds = exceedIn
        )
    }

    private fun startTicker() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _activeTimer.value ?: break
                if (!current.isRunning) break
                val nextElapsed = current.elapsedSeconds + 1
                val totalSecs = current.baseUsedMinutes * 60 + nextElapsed
                val limitSecs = current.dailyLimitMinutes * 60
                val warningSecs = (limitSecs * current.warningPercent / 100.0).toInt()

                var warnFired = current.warningFired
                var exceedFired = current.exceededFired

                if (!warnFired && totalSecs >= warningSecs && totalSecs < limitSecs) {
                    warnFired = true
                    val rule = currentRuleById(current.limitId)
                    if (rule != null && rule.notificationsEnabled) {
                        triggerLimitAlert(rule, totalSecs / 60, AlertSeverity.WARNING)
                    }
                }
                if (!exceedFired && totalSecs >= limitSecs) {
                    exceedFired = true
                    val rule = currentRuleById(current.limitId)
                    if (rule != null && rule.notificationsEnabled) {
                        triggerLimitAlert(rule, totalSecs / 60, AlertSeverity.EXCEEDED)
                    }
                    _offlineSuggestion.value = GuideCatalog.offlineBreakSuggestions.random()
                }

                _activeTimer.value = current.copy(
                    elapsedSeconds = nextElapsed,
                    warningFired = warnFired,
                    exceededFired = exceedFired
                )

                if (nextElapsed % 60 == 0) {
                    val today = todayIsoDate()
                    repository.updateLimitUsage(
                        limitId = current.limitId,
                        usedMinutes = current.baseUsedMinutes + (nextElapsed / 60),
                        lastResetDate = today,
                        warningNotifiedDate = if (warnFired) today else null,
                        exceededNotifiedDate = if (exceedFired) today else null
                    )
                }
            }
        }
    }

    private fun currentRuleById(limitId: String): LimitRule? {
        val state = limitsState.value
        return if (state is UiState.Success) state.data.firstOrNull { it.id == limitId } else null
    }

    private fun triggerLimitAlert(rule: LimitRule, usedMinutes: Int, severity: AlertSeverity) {
        val (title, body) = when (severity) {
            AlertSeverity.EXCEEDED ->
                "Limit passed: ${rule.title}" to
                    "${rule.childName} reached $usedMinutes/${rule.dailyLimitMinutes} min for ${rule.title}. Time for a calm pause."
            AlertSeverity.WARNING ->
                "Almost there: ${rule.title}" to
                    "${rule.childName} has used $usedMinutes/${rule.dailyLimitMinutes} min for ${rule.title} (${rule.warningPercent}% chime)."
            AlertSeverity.OVERRIDE ->
                "Limit updated: ${rule.title}" to
                    "Updated ${rule.title} for ${rule.childName}."
            AlertSeverity.TEST ->
                "Soraia Test Alert" to
                    "Gentle habit alerts are working! You'll be notified when limits approach or pass."
        }
        LimitNotificationHelper.postLimitNotification(context, title, body, severity)
        _statusMessage.value = "$title — $body"
        viewModelScope.launch {
            repository.logAlert(
                limitId = rule.id,
                childName = rule.childName,
                ruleTitle = rule.title,
                severity = severity,
                usedMinutes = usedMinutes,
                limitMinutes = rule.dailyLimitMinutes.toInt(),
                message = body
            )
        }
    }

    fun sendTestAlert() {
        val posted = LimitNotificationHelper.postLimitNotification(
            context = context,
            title = "Soraia Test Alert",
            body = "Notifications are active! Soraia will gently notify you when limits approach or pass.",
            severity = AlertSeverity.TEST
        )
        viewModelScope.launch {
            repository.logAlert(
                limitId = "test",
                childName = "Household",
                ruleTitle = "Test Notification",
                severity = AlertSeverity.TEST,
                usedMinutes = 0,
                limitMinutes = 60,
                message = if (posted) {
                    "System notification delivered."
                } else {
                    "Logged in Soraia. Enable notification permission for system banners."
                }
            )
        }
        _statusMessage.value = if (posted) {
            "Test alert sent! Check your notification shade."
        } else {
            "Enable notification permission to receive system banner alerts."
        }
    }

    fun acknowledgeAlert(alertId: String) {
        viewModelScope.launch {
            repository.acknowledgeAlert(alertId)
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Failed to update alert." }
        }
    }

    fun deleteAlert(alertId: String) {
        viewModelScope.launch {
            repository.deleteAlert(alertId)
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Failed to delete alert." }
        }
    }

    fun clearAllAlerts(alerts: List<LimitAlert>) {
        viewModelScope.launch {
            alerts.forEach { repository.deleteAlert(it.id) }
            _statusMessage.value = "Alert history cleared."
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        LimitNotificationHelper.cancelTimerAlarms(context)
        super.onCleared()
    }
}
