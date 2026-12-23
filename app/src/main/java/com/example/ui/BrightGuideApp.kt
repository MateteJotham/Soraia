package com.example.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.performSignOut
import com.example.data.DisplayMode
import com.example.data.ParentGuide
import com.example.data.ParentRepository
import com.example.data.UiState
import com.example.ui.components.GuardianAvatarModal
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GuidesScreen
import com.example.ui.screens.LimitsScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.SetupWizardScreen
import com.example.ui.theme.BrightGuideTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    GUIDES(
        R.string.nav_guides,
        Icons.AutoMirrored.Filled.MenuBook,
        Icons.AutoMirrored.Outlined.MenuBook,
        "nav_guides"
    ),
    LIMITS(R.string.nav_limits, Icons.Filled.Timer, Icons.Outlined.Timer, "nav_limits"),
    NEWS(R.string.nav_news, Icons.Filled.Newspaper, Icons.Outlined.Newspaper, "nav_news"),
    ALERTS(
        R.string.nav_alerts,
        Icons.Filled.NotificationsActive,
        Icons.Outlined.Notifications,
        "nav_alerts"
    )
}

@Composable
fun BrightGuideApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        BrightGuideTheme(darkTheme = isSystemInDarkTheme()) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        key(user.uid) {
            AuthenticatedShell(
                uid = user.uid,
                parentName = user.displayName ?: "",
                parentEmail = user.email ?: ""
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    uid: String,
    parentName: String,
    parentEmail: String
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: KindredViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance(
                    appContext.getString(R.string.firestore_database_id)
                )
                KindredViewModel(
                    repository = ParentRepository(db),
                    appContext = appContext
                )
            }
        }
    )

    val childrenState by viewModel.childrenState.collectAsStateWithLifecycle()
    val limitsState by viewModel.limitsState.collectAsStateWithLifecycle()
    val checklistsState by viewModel.checklistsState.collectAsStateWithLifecycle()
    val alertsState by viewModel.alertsState.collectAsStateWithLifecycle()
    val reviewedAppsState by viewModel.reviewedAppsState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val displayMode by viewModel.displayMode.collectAsStateWithLifecycle()
    val selectedChildId by viewModel.selectedChildId.collectAsStateWithLifecycle()
    val activeTimer by viewModel.activeTimer.collectAsStateWithLifecycle()
    val offlineSuggestion by viewModel.offlineSuggestion.collectAsStateWithLifecycle()
    val showSetupWizard by viewModel.showSetupWizard.collectAsStateWithLifecycle()
    val wizardDismissed by viewModel.wizardDismissedThisSession.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val resolvedDarkTheme = when (displayMode) {
        DisplayMode.SYSTEM -> isSystemInDarkTheme()
        DisplayMode.LIGHT -> false
        DisplayMode.DARK -> true
    }

    val helpfulTipIds = remember(preferences.helpfulTipIds) { preferences.helpfulTipIds.toSet() }

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var selectedGuide by remember { mutableStateOf<ParentGuide?>(null) }
    var showGuardianModal by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(childrenState, limitsState, wizardDismissed) {
        val noChildren = childrenState is UiState.Success && (childrenState as UiState.Success).data.isEmpty()
        val noLimits = limitsState is UiState.Success && (limitsState as UiState.Success).data.isEmpty()
        if (noChildren && noLimits && !wizardDismissed && !showSetupWizard) {
            viewModel.openSetupWizard()
        }
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val unreadAlertsCount = remember(alertsState) {
        (alertsState as? UiState.Success)?.data?.count { !it.acknowledged } ?: 0
    }
    val allLimits = (limitsState as? UiState.Success)?.data.orEmpty()

    val cycleDisplayMode: () -> Unit = {
        val next = when (displayMode) {
            DisplayMode.SYSTEM -> DisplayMode.LIGHT
            DisplayMode.LIGHT -> DisplayMode.DARK
            DisplayMode.DARK -> DisplayMode.SYSTEM
        }
        viewModel.setDisplayMode(next)
    }

    BrightGuideTheme(darkTheme = resolvedDarkTheme) {
        if (showSetupWizard) {
            val checklists = (checklistsState as? UiState.Success)?.data.orEmpty()
            SetupWizardScreen(
                checklists = checklists,
                activeChildId = selectedChildId,
                onToggleStep = viewModel::toggleChecklistStep,
                onSendTestAlert = viewModel::sendTestAlert,
                onComplete = viewModel::completeOnboardingSetup,
                onDismiss = viewModel::closeSetupWizard
            )
            return@BrightGuideTheme
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        currentTab = tab
                                        if (tab != AppTab.GUIDES) selectedGuide = null
                                    },
                                    icon = {
                                        TabIcon(
                                            tab = tab,
                                            selected = selected,
                                            unreadAlertsCount = unreadAlertsCount
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        currentTab = tab
                                        if (tab != AppTab.GUIDES) selectedGuide = null
                                    },
                                    icon = {
                                        TabIcon(
                                            tab = tab,
                                            selected = selected,
                                            unreadAlertsCount = unreadAlertsCount
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (currentTab) {
                            AppTab.HOME -> DashboardScreen(
                                parentName = parentName,
                                guardianAvatarPreset = preferences.parsedGuardianPreset,
                                guardianAvatarPhotoBase64 = preferences.guardianAvatarPhotoBase64,
                                displayMode = displayMode,
                                dailyTipDismissedDate = preferences.dailyTipDismissedDate,
                                helpfulTipIds = helpfulTipIds,
                                childrenState = childrenState,
                                limitsState = limitsState,
                                checklistsState = checklistsState,
                                alertsState = alertsState,
                                selectedChildId = selectedChildId,
                                activeTimer = activeTimer,
                                offlineSuggestion = offlineSuggestion,
                                onSelectChild = viewModel::selectChild,
                                onCycleDisplayMode = cycleDisplayMode,
                                onOpenGuardianProfile = { showGuardianModal = true },
                                onDismissDailyTip = viewModel::dismissDailyTip,
                                onToggleHelpfulTip = viewModel::toggleHelpfulTip,
                                onAddChild = { n, a, d, l, preset, photo ->
                                    viewModel.addChild(n, a, d, l, preset, photo)
                                },
                                onOpenWizard = viewModel::openSetupWizard,
                                onOpenGuides = { guide ->
                                    selectedGuide = guide
                                    currentTab = AppTab.GUIDES
                                },
                                onOpenLimits = { currentTab = AppTab.LIMITS },
                                onOpenAlerts = { currentTab = AppTab.ALERTS },
                                onAddBonusMinutes = viewModel::addBonusMinutes,
                                onStartTimer = viewModel::startSessionTimer,
                                onTogglePauseTimer = viewModel::togglePauseTimer,
                                onStopTimer = {
                                    viewModel.stopSessionTimer(saveUsage = true, showBreakTip = true)
                                },
                                onDismissOfflineSuggestion = viewModel::dismissOfflineSuggestion
                            )

                            AppTab.GUIDES -> GuidesScreen(
                                childrenState = childrenState,
                                selectedChildId = selectedChildId,
                                checklistsState = checklistsState,
                                helpfulTipIds = helpfulTipIds,
                                selectedGuide = selectedGuide,
                                onSelectChild = viewModel::selectChild,
                                onSelectGuide = { selectedGuide = it },
                                onToggleStep = viewModel::toggleChecklistStep,
                                onToggleHelpfulTip = viewModel::toggleHelpfulTip
                            )

                            AppTab.LIMITS -> LimitsScreen(
                                childrenState = childrenState,
                                limitsState = limitsState,
                                alertsState = alertsState,
                                reviewedAppsState = reviewedAppsState,
                                selectedChildId = selectedChildId,
                                activeTimer = activeTimer,
                                onSelectChild = viewModel::selectChild,
                                onAddChild = { n, a, d, l, preset, photo ->
                                    viewModel.addChild(n, a, d, l, preset, photo)
                                },
                                onUpdateChild = viewModel::updateChild,
                                onDeleteChild = viewModel::deleteChild,
                                onAddRule = viewModel::addLimitRule,
                                onUpdateRule = viewModel::updateLimitRule,
                                onAdjustRuleCap = viewModel::adjustRuleCap,
                                onApplyPreset = viewModel::applySchedulePreset,
                                onDeleteRule = viewModel::deleteLimitRule,
                                onLogMinutes = viewModel::logMinutesForRule,
                                onResetRule = viewModel::resetRuleToday,
                                onStartTimer = viewModel::startSessionTimer,
                                onTogglePauseTimer = viewModel::togglePauseTimer,
                                onResetActiveTimer = viewModel::resetActiveTimer,
                                onExtendActiveTimer = viewModel::extendActiveTimer,
                                onStopActiveTimer = {
                                    viewModel.stopSessionTimer(saveUsage = true, showBreakTip = true)
                                },
                                onAddReviewedApp = viewModel::addReviewedApp,
                                onUpdateReviewedApp = viewModel::updateReviewedApp,
                                onDeleteReviewedApp = viewModel::deleteReviewedApp
                            )

                            AppTab.NEWS -> NewsScreen(
                                helpfulTipIds = helpfulTipIds,
                                onToggleHelpfulTip = viewModel::toggleHelpfulTip,
                                onOpenGuide = { guide ->
                                    selectedGuide = guide
                                    currentTab = AppTab.GUIDES
                                }
                            )

                            AppTab.ALERTS -> AlertsScreen(
                                parentEmail = parentEmail,
                                parentName = parentName,
                                guardianAvatarPreset = preferences.parsedGuardianPreset,
                                guardianAvatarPhotoBase64 = preferences.guardianAvatarPhotoBase64,
                                displayMode = displayMode,
                                alertsState = alertsState,
                                onOpenGuardianProfile = { showGuardianModal = true },
                                onSetDisplayMode = viewModel::setDisplayMode,
                                onResetAllTimers = { viewModel.resetAllTimersToday(allLimits) },
                                onSendTestAlert = viewModel::sendTestAlert,
                                onAcknowledgeAlert = viewModel::acknowledgeAlert,
                                onDeleteAlert = viewModel::deleteAlert,
                                onClearAllAlerts = viewModel::clearAllAlerts,
                                onOpenWizard = viewModel::openSetupWizard,
                                onSignOut = {
                                    viewModel.stopSessionTimer(saveUsage = false, showBreakTip = false)
                                    performSignOut(credentialManager, scope)
                                }
                            )
                        }
                    }
                }
            }

            if (showGuardianModal) {
                GuardianAvatarModal(
                    guardianName = parentName,
                    guardianEmail = parentEmail,
                    currentPhotoBase64 = preferences.guardianAvatarPhotoBase64,
                    currentPreset = preferences.parsedGuardianPreset,
                    onDismiss = { showGuardianModal = false },
                    onSave = { preset, photoBase64 ->
                        viewModel.saveGuardianAvatar(preset, photoBase64)
                        showGuardianModal = false
                    }
                )
            }
        }
    }
}

@Composable
private fun TabIcon(
    tab: AppTab,
    selected: Boolean,
    unreadAlertsCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    val desc = stringResource(tab.labelRes)
    if (tab == AppTab.ALERTS && unreadAlertsCount > 0) {
        BadgedBox(
            badge = {
                Badge { Text(unreadAlertsCount.coerceAtMost(9).toString()) }
            }
        ) {
            Icon(imageVector = icon, contentDescription = desc)
        }
    } else {
        Icon(imageVector = icon, contentDescription = desc)
    }
}
