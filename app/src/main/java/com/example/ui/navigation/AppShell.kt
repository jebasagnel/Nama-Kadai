package com.example.ui.navigation

import android.app.Activity
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Settings
import com.example.ui.theme.AppIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.firebase.AccountCacheManager
import com.example.data.firebase.FirestoreKitchenGateway
import com.example.data.firebase.PendingOrderSyncScheduler
import com.example.data.local.KadaiLocalDatabase
import com.example.data.local.OrderSyncState
import com.example.data.local.RoomOrderDraftRepository
import com.example.kds.CapabilityGate
import com.example.kds.DeviceRole
import com.example.kds.KitchenDeviceSecurityPolicy
import com.example.kds.PinProtectedTarget
import com.example.ui.kds.KitchenQueueScreen
import com.example.ui.kds.OwnerPinGuardDialog
import com.example.ui.kds.playKitchenChimeSafely
import com.example.ui.components.triggerKitchenOrderVibration
import com.example.data.model.AppLanguage
import com.example.data.model.DiningTable
import com.example.data.preferences.AppThemeController
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.FileComboStore
import com.example.data.preferences.FileDietaryStore
import com.example.data.preferences.SharedPrefsAppUpdatePrefs
import com.example.data.preferences.SharedPrefsBillAdjustmentPrefs
import com.example.data.preferences.SharedPrefsCombosPrefs
import com.example.data.preferences.SharedPrefsDietaryDisplayPrefs
import com.example.data.preferences.SharedPrefsKdsPrefs
import com.example.data.preferences.SharedPrefsSmartAlertPrefs
import com.example.data.preferences.SharedPrefsTableManagementPrefs
import com.example.data.repository.PreviewSandboxRepository
import com.example.data.repository.RestaurantRepository
import com.example.data.repository.ReturningSecurityPrefs
import com.example.notifications.SmartShiftAlarmScheduler
import com.example.notifications.SmartShiftNotificationHelper
import com.example.util.ImageUtils
import com.example.i18n.AppStrings
import com.example.i18n.UiStrings
import com.example.security.AppSettingsSessionManager
import com.example.security.AuthEnvironmentGuard
import com.example.security.AuthGatewayFactory
import com.example.security.AuthSession
import com.example.security.InputSanitizer
import com.example.security.NoOpPreviewAuditTracker
import com.example.security.PinSecurity
import com.example.security.SessionGateViewModel
import com.example.ui.AppUiState
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.ReturningAuthAccount
import com.example.ui.components.AppUpdateBannerHost
import com.example.ui.components.ErrorStateView
import com.example.ui.components.FloatingBottomBarClearance
import com.example.ui.components.FloatingPillBottomBar
import com.example.ui.components.LocalFloatingBottomBarInset
import com.example.ui.components.MandatoryUpdateBlockingHost
import com.example.ui.components.OfflineBanner
import com.example.ui.components.PasscodeTextField
import com.example.ui.components.SkeletonLoadingCards
import com.example.ui.home.HomeScreen
import com.example.ui.orders.NewOrderScreen
import com.example.ui.orders.OrdersScreen
import com.example.ui.orders.PaymentScreen
import com.example.ui.sales.SalesScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.setup.GuidedSetupScreen
import com.example.ui.theme.KadaiTheme
import com.example.ui.theme.KadaiOrderTheme
import com.example.util.AppUpdateInstaller
import com.example.util.AppUpdateRepository
import com.example.util.ConnectivityObserver
import com.example.util.TrackScreenJankState
import com.example.widget.KadaiWidgetCacheSync
import com.example.widget.KadaiWidgetRoutes
import com.example.widget.KadaiWidgetUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal enum class TopTab {
    HOME, ORDERS, SALES, SETTINGS
}

internal fun computeTabSlideDirection(currentIndex: Int, targetIndex: Int): Int =
    if (targetIndex > currentIndex) 1 else -1

internal const val ROUTE_SHELL = "shell"
internal const val ROUTE_NEW_ORDER = "new_order"
internal const val ROUTE_NEW_ORDER_ARG = "preselectTableId"
internal const val ROUTE_NEW_ORDER_PATTERN = "$ROUTE_NEW_ORDER?$ROUTE_NEW_ORDER_ARG={$ROUTE_NEW_ORDER_ARG}"
internal const val ROUTE_PAYMENT = "payment/{orderId}"
internal const val ROUTE_PAYMENT_QUICK = "payment_quick"

internal fun shouldPopBackStackSafely(
    currentRoute: String?,
    hasPreviousEntry: Boolean,
    isStartedOrResumed: Boolean
): Boolean {
    if (currentRoute == null) return false
    if (currentRoute == ROUTE_SHELL) return false
    if (!hasPreviousEntry) return false
    return isStartedOrResumed
}

internal fun shouldPopToShellSafely(
    currentRoute: String?,
    isStartedOrResumed: Boolean
): Boolean {
    if (currentRoute == null) return false
    if (currentRoute == ROUTE_SHELL) return false
    return isStartedOrResumed
}

private fun NavController.navigateSafely(route: String) {
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
        navigate(route) {
            launchSingleTop = true
        }
    }
}

private fun NavController.popBackStackSafely(): Boolean {
    val current = currentBackStackEntry
    val canPop = shouldPopBackStackSafely(
        currentRoute = current?.destination?.route,
        hasPreviousEntry = previousBackStackEntry != null,
        isStartedOrResumed = current?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.STARTED) == true
    )
    return if (canPop) popBackStack() else false
}

private fun NavController.popToShellSafely(): Boolean {
    val current = currentBackStackEntry
    val canPop = shouldPopToShellSafely(
        currentRoute = current?.destination?.route,
        isStartedOrResumed = current?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.STARTED) == true
    )
    return if (canPop) popBackStack(ROUTE_SHELL, inclusive = false) else false
}

@Composable
fun KadaiOrderApp(
    sessionGateViewModel: SessionGateViewModel = viewModel(),
    deepLinkTab: String? = null,
    onConsumeDeepLinkTab: () -> Unit = {},
    widgetRoute: String? = null,
    onConsumeWidgetRoute: () -> Unit = {}
) {
    val context = LocalContext.current
    val rootView = LocalView.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(context) {
        AppThemeController.ensureLoaded(context.applicationContext)
    }
    val themeMode by AppThemeController.themeMode.collectAsStateWithLifecycle()
    val systemInDarkTheme = isSystemInDarkTheme()
    val isDarkTheme = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> systemInDarkTheme
    }

    DisposableEffect(rootView) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            rootView.defaultFocusHighlightEnabled = false
        }
        onDispose {}
    }

    val (authGateway, previewAuditTracker) = remember(context) {
        AuthGatewayFactory.create(context = context.applicationContext)
    }
    val isPreviewSandbox = authGateway.isSandboxMode && AuthEnvironmentGuard.isCurrentBuildSandboxEnabled()

    val isSessionUnlocked by sessionGateViewModel.isSessionUnlocked.collectAsStateWithLifecycle()
    var authSession by remember(authGateway) { mutableStateOf(authGateway.currentSession()) }
    var isAuthStateResolved by remember(isPreviewSandbox) { mutableStateOf(isPreviewSandbox) }
    var returningPrefs by remember { mutableStateOf<ReturningSecurityPrefs?>(null) }
    var isReturningPrefsResolved by remember(isPreviewSandbox) { mutableStateOf(isPreviewSandbox) }
    var readyUid by remember { mutableStateOf<String?>(null) }
    var isLoggingOut by remember { mutableStateOf(false) }
    var isSwitchingAccount by remember { mutableStateOf(false) }
    var authLanguage by rememberSaveable { mutableStateOf(AppLanguage.ENGLISH) }
    var minSplashElapsed by remember { mutableStateOf(false) }
    var policyCheckAttempt by remember { mutableIntStateOf(0) }
    var preferServerPolicyCheck by remember { mutableStateOf(false) }
    val kdsPrefs = remember(context) { SharedPrefsKdsPrefs(context.applicationContext) }

    val showSplash = !isPreviewSandbox && (
        !isAuthStateResolved ||
            !minSplashElapsed ||
            (authSession.uidOrNull != null && !isSessionUnlocked && !isReturningPrefsResolved)
        )

    LaunchedEffect(Unit) {
        delay(220L)
        minSplashElapsed = true
    }

    LaunchedEffect(authGateway) {
        delay(1500L)
        if (!isAuthStateResolved) {
            authSession = authGateway.currentSession()
            isAuthStateResolved = true
        }
    }

    LaunchedEffect(authGateway, isPreviewSandbox) {
        authGateway.observeSession().collect { session ->
            val uid = session.uidOrNull
            AppSettingsSessionManager.onAuthUidChanged(uid)
            if (isPreviewSandbox && session is AuthSession.PreviewSandboxUser) {
                isReturningPrefsResolved = true
                isAuthStateResolved = true
                authSession = session
                sessionGateViewModel.unlockSession()
                AppSettingsSessionManager.grant(session.uid)
            } else {
                if (uid == null) {
                    readyUid = null
                    returningPrefs = null
                    isReturningPrefsResolved = false
                    preferServerPolicyCheck = false
                    sessionGateViewModel.lockSession()
                }
                authSession = session
                isAuthStateResolved = true
            }
        }
    }

    LaunchedEffect(authSession.uidOrNull, isAuthStateResolved, isSessionUnlocked, policyCheckAttempt) {
        val activeSession = authSession
        val activeUid = activeSession.uidOrNull
        if (isAuthStateResolved && activeUid != null && isPreviewSandbox && activeSession is AuthSession.PreviewSandboxUser) {
            AccountCacheManager.ensureIsolatedForUser(context.applicationContext, activeUid)
            readyUid = activeUid
            isReturningPrefsResolved = true
        } else if (isAuthStateResolved && activeUid != null && !isSessionUnlocked) {
            isReturningPrefsResolved = false
            AccountCacheManager.ensureIsolatedForUser(context.applicationContext, activeUid)
            readyUid = activeUid
            val deviceKey = kdsPrefs.getDeviceKey(activeUid)
            returningPrefs = RestaurantRepository(context.applicationContext)
                .fetchReturningUserSecurityPrefs(
                    userId = activeUid,
                    deviceKey = deviceKey,
                    preferServer = preferServerPolicyCheck
                )
            preferServerPolicyCheck = false
            isReturningPrefsResolved = true
        } else if (activeUid == null) {
            returningPrefs = null
            isReturningPrefsResolved = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val activeSession = authSession
        val activeUid = activeSession.uidOrNull
        if (!isAuthStateResolved) {
            KadaiOrderTheme(language = authLanguage, darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {}
            }
        } else if (activeUid == null) {
            KadaiOrderTheme(language = authLanguage, darkTheme = isDarkTheme) {
                AuthScreen(
                    selectedLanguage = authLanguage,
                    onLanguageSelected = { authLanguage = it },
                    onAuthSuccess = {
                        // Force fail-closed server verification of ShopKdsPolicy & ShopDeviceBinding
                        // before granting access on fresh / reinstalled sign-ins.
                        preferServerPolicyCheck = true
                        returningPrefs = null
                        isReturningPrefsResolved = false
                        authSession = authGateway.currentSession()
                    }
                )
            }
        } else if (!isSessionUnlocked) {
            if (!isReturningPrefsResolved) {
                KadaiOrderTheme(language = authLanguage, darkTheme = isDarkTheme) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {}
                }
            } else {
                val prefs = returningPrefs ?: ReturningSecurityPrefs()
                val returningLanguage = if (prefs.hasProfile) prefs.language else authLanguage
                val gateStrings = remember(returningLanguage) { AppStrings.get(returningLanguage) }
                val localKdsConfig = remember(activeUid, prefs) { kdsPrefs.getConfig(activeUid) }
                val trustedCounterUid = remember(activeUid, prefs) { kdsPrefs.getTrustedCounterUid() }
                val resolution = remember(activeUid, localKdsConfig, trustedCounterUid, prefs) {
                    KitchenDeviceSecurityPolicy.resolvePostAuthDeviceState(
                        localConfig = localKdsConfig,
                        localTrustedCounterUid = trustedCounterUid,
                        currentUid = activeUid,
                        cloudPolicy = prefs.kdsPolicy,
                        cloudDevice = prefs.deviceBinding,
                        hasConfiguredPin = prefs.settingsPinHash.isNotBlank()
                    )
                }

                if (prefs.networkVerificationFailed && !prefs.permissionDenied) {
                    KadaiOrderTheme(language = returningLanguage, darkTheme = isDarkTheme) {
                        OfflineSecurityVerificationGate(
                            strings = gateStrings,
                            onRetry = {
                                preferServerPolicyCheck = true
                                isReturningPrefsResolved = false
                                policyCheckAttempt++
                            },
                            onSwitchAccount = {
                                isSwitchingAccount = true
                                readyUid = null
                                returningPrefs = null
                                isReturningPrefsResolved = false
                                preferServerPolicyCheck = false
                                scope.launch {
                                    authGateway.signOut(
                                        credentialManager = credentialManager,
                                        context = context,
                                        onBeforeFirebaseSignOut = {
                                            AccountCacheManager.teardownAndClearCache(context.applicationContext) {}
                                        }
                                    )
                                    sessionGateViewModel.lockSession()
                                    isSwitchingAccount = false
                                    authSession = authGateway.currentSession()
                                }
                            }
                        )
                    }
                } else if (resolution.forceOpenKitchenQueue) {
                    LaunchedEffect(activeUid, prefs, resolution) {
                        kdsPrefs.clearCounterTrust(activeUid)
                        kdsPrefs.setKdsEnabled(activeUid, resolution.effectiveKdsEnabled)
                        kdsPrefs.setDeviceRole(activeUid, DeviceRole.KITCHEN)
                        kdsPrefs.setOwnerPinGuardEnabled(activeUid, resolution.effectiveOwnerPinGuard)
                        sessionGateViewModel.unlockSession()
                    }
                    KadaiOrderTheme(language = returningLanguage, darkTheme = isDarkTheme) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background
                        ) {}
                    }
                } else if ((prefs.profileConfirmedMissing && prefs.settingsPinHash.isBlank()) || prefs.permissionDenied) {
                    LaunchedEffect(activeUid, prefs) {
                        sessionGateViewModel.unlockSession()
                    }
                    KadaiOrderTheme(language = authLanguage, darkTheme = isDarkTheme) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background
                        ) {}
                    }
                } else {
                    KadaiOrderTheme(language = returningLanguage, darkTheme = isDarkTheme) {
                        AuthScreen(
                            selectedLanguage = returningLanguage,
                            onLanguageSelected = { authLanguage = it },
                            onAuthSuccess = {
                                authSession = authGateway.currentSession()
                                sessionGateViewModel.unlockSession()
                            },
                            returningAccount = ReturningAuthAccount(
                                uid = activeUid,
                                email = activeSession.emailOrEmpty
                                    .ifBlank { activeSession.displayNameOrEmpty.ifBlank { activeUid } },
                                settingsPinHash = prefs.settingsPinHash,
                                biometricEnabled = prefs.biometricEnabled,
                                allowBiometricUnlock = resolution.allowBiometricUnlock,
                                allowForgotPinReset = resolution.allowForgotPinReset
                            ),
                            isSplashVisible = showSplash,
                            isSwitchingAccount = isSwitchingAccount,
                            onReturningUnlocked = { promptPasswordReset ->
                                authSession = authGateway.currentSession()
                                sessionGateViewModel.unlockSession(promptPasswordReset = promptPasswordReset)
                            },
                            onSwitchAccount = {
                                isSwitchingAccount = true
                                readyUid = null
                                returningPrefs = null
                                isReturningPrefsResolved = false
                                preferServerPolicyCheck = false
                                scope.launch {
                                    authGateway.signOut(
                                        credentialManager = credentialManager,
                                        context = context,
                                        onBeforeFirebaseSignOut = {
                                            AccountCacheManager.teardownAndClearCache(context.applicationContext) {}
                                        }
                                    )
                                    sessionGateViewModel.lockSession()
                                    isSwitchingAccount = false
                                    authSession = authGateway.currentSession()
                                }
                            }
                        )
                    }
                }
            }
        } else {
            LaunchedEffect(activeUid, isLoggingOut) {
                if (!isLoggingOut && readyUid != activeUid) {
                    AccountCacheManager.ensureIsolatedForUser(context.applicationContext, activeUid)
                    readyUid = activeUid
                }
            }

            if (isLoggingOut || readyUid != activeUid) {
                KadaiOrderTheme(language = authLanguage, darkTheme = isDarkTheme) {
                    Scaffold(containerColor = KadaiTheme.colors.kolamWhite) { innerPadding ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            SkeletonLoadingCards()
                        }
                    }
                }
            } else {
                key(activeUid) {
                    val sessionViewModelStore = remember(activeUid) { ViewModelStore() }
                    val connectivityObserver = remember(activeUid, context) {
                        ConnectivityObserver(context.applicationContext)
                    }
                    val repository = remember(activeUid, isPreviewSandbox, previewAuditTracker) {
                        if (isPreviewSandbox && AuthEnvironmentGuard.isCurrentBuildSandboxEnabled()) {
                            PreviewSandboxRepository(
                                sandboxUid = activeUid,
                                auditTracker = previewAuditTracker,
                                isAllowed = true
                            )
                        } else {
                            RestaurantRepository(context.applicationContext)
                        }
                    }
                    val factory = remember(activeUid, context, repository, isPreviewSandbox) {
                        object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                val appCtx = context.applicationContext
                                val updatePrefs = SharedPrefsAppUpdatePrefs(appCtx)
                                return MainViewModel(
                                    repository = repository,
                                    connectivityObserver = connectivityObserver,
                                    currentUserId = activeUid,
                                    tableManagementPrefs = SharedPrefsTableManagementPrefs(appCtx),
                                    combosPrefs = SharedPrefsCombosPrefs(appCtx),
                                    comboStore = FileComboStore(appCtx),
                                    dietaryStore = FileDietaryStore(appCtx),
                                    dietaryDisplayPrefs = SharedPrefsDietaryDisplayPrefs(appCtx),
                                    billAdjustmentPrefs = SharedPrefsBillAdjustmentPrefs(appCtx),
                                    appUpdateRepository = AppUpdateRepository(
                                        context = appCtx,
                                        updatePrefs = updatePrefs
                                    ),
                                    smartAlertPrefs = SharedPrefsSmartAlertPrefs(appCtx),
                                    onScheduleSmartAlerts = {
                                        SmartShiftAlarmScheduler.rescheduleAll(appCtx, activeUid)
                                    },
                                    onCancelSmartAlerts = {
                                        SmartShiftAlarmScheduler.cancelAll(appCtx)
                                    },
                                    appUpdatePrefs = updatePrefs,
                                    onShowUpdateReminderNotification = { title, body ->
                                        SmartShiftNotificationHelper.showAppUpdateReminderNotification(
                                            context = appCtx,
                                            title = title,
                                            body = body
                                        )
                                    },
                                    onCanRequestPackageInstalls = {
                                        AppUpdateInstaller.canRequestPackageInstalls(appCtx)
                                    },
                                    onLaunchUpdateInstaller = { apkFile ->
                                        AppUpdateInstaller.launchPackageInstaller(appCtx, apkFile)
                                    },
                                    orderDraftRepository = RoomOrderDraftRepository(
                                        KadaiLocalDatabase.getInstance(appCtx).orderDraftDao()
                                    ),
                                    orderRecordDao = KadaiLocalDatabase.getInstance(appCtx).orderRecordDao(),
                                    onEnqueuePendingOrderSync = {
                                        PendingOrderSyncScheduler.enqueue(appCtx)
                                    },
                                    onNotifyKitchenOrder = { dispatch ->
                                        SmartShiftNotificationHelper.showKitchenOrderNotification(
                                            context = appCtx,
                                            notificationId = dispatch.notificationId,
                                            title = dispatch.title,
                                            body = dispatch.body,
                                            playSound = dispatch.soundEnabled && !dispatch.isAppInForeground,
                                            enableVibration = dispatch.hapticsEnabled && !dispatch.isAppInForeground
                                        )
                                    },
                                    onSyncWidgetSnapshot = { snap, bizDate ->
                                        KadaiWidgetCacheSync.syncSnapshotToRoom(
                                            context = appCtx,
                                            uid = activeUid,
                                            snapshot = snap,
                                            todayBizDate = bizDate
                                        )
                                    },
                                    onRefreshWidgets = {
                                        KadaiWidgetUpdater.refreshAll(appCtx)
                                    },
                                    isPreviewSandbox = isPreviewSandbox,
                                    previewAuditTracker = if (isPreviewSandbox) previewAuditTracker else NoOpPreviewAuditTracker,
                                    kdsPrefs = SharedPrefsKdsPrefs(appCtx),
                                    kitchenTicketDao = KadaiLocalDatabase.getInstance(appCtx).kitchenTicketDao(),
                                    kitchenRemoteGateway = if (isPreviewSandbox) null else FirestoreKitchenGateway(appCtx)
                                ) as T
                            }
                        }
                    }
                    val viewModel: MainViewModel = remember(activeUid, sessionViewModelStore) {
                        ViewModelProvider(sessionViewModelStore, factory)[activeUid, MainViewModel::class.java]
                    }

                    DisposableEffect(activeUid, sessionViewModelStore) {
                        onDispose {
                            sessionViewModelStore.clear()
                            ImageUtils.clearMemoryCache()
                        }
                    }

                    LaunchedEffect(activeUid, viewModel) {
                        val appCtx = context.applicationContext
                        SmartShiftNotificationHelper.ensureChannels(appCtx)
                        KadaiWidgetUpdater.schedulePeriodicRefresh(appCtx)
                        viewModel.onSessionStarted()
                    }
                    val kdsConfigForSync by viewModel.kdsConfig.collectAsStateWithLifecycle()
                    LaunchedEffect(viewModel, kdsConfigForSync.kdsEnabled) {
                        viewModel.startKdsSyncIfEnabled()
                    }
                    LaunchedEffect(viewModel, context) {
                        val appCtx = context.applicationContext
                        viewModel.kitchenIncomingAlerts.collect { alert ->
                            if (alert.hapticsEnabled) {
                                triggerKitchenOrderVibration(appCtx)
                            }
                            if (alert.soundEnabled) {
                                playKitchenChimeSafely(appCtx)
                            }
                        }
                    }

                    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                    val localLanguageOverride by viewModel.localLanguageOverride.collectAsStateWithLifecycle()

                    val activeLanguage = (uiState as? AppUiState.Success)?.data?.profile?.appLanguage
                        ?: localLanguageOverride
                        ?: authLanguage
                    val strings = remember(activeLanguage) { AppStrings.get(activeLanguage) }

                    var showUnsyncedLogoutDialog by remember { mutableStateOf(false) }
                    var isSyncingBeforeLogout by remember { mutableStateOf(false) }
                    var unsyncedLogoutError by remember { mutableStateOf<String?>(null) }

                    val executeLogoutNow: () -> Unit = {
                        showUnsyncedLogoutDialog = false
                        unsyncedLogoutError = null
                        viewModel.onUserLoggedOut()
                        isLoggingOut = true
                        readyUid = null
                        returningPrefs = null
                        isReturningPrefsResolved = isPreviewSandbox
                        scope.launch {
                            authGateway.signOut(
                                credentialManager = credentialManager,
                                context = context,
                                onBeforeFirebaseSignOut = {
                                    AccountCacheManager.teardownAndClearCache(context.applicationContext) {
                                        sessionViewModelStore.clear()
                                    }
                                    KadaiWidgetUpdater.refreshAll(context.applicationContext)
                                }
                            )
                            if (!isPreviewSandbox) {
                                sessionGateViewModel.lockSession()
                            } else {
                                viewModel.onSessionStarted()
                            }
                            isLoggingOut = false
                            authSession = authGateway.currentSession()
                        }
                    }

                    val performLogout: () -> Unit = {
                        if (viewModel.hasPendingWrites.value) {
                            unsyncedLogoutError = null
                            showUnsyncedLogoutDialog = true
                        } else {
                            executeLogoutNow()
                        }
                    }

                    val lifecycleOwner = LocalLifecycleOwner.current
                    DisposableEffect(lifecycleOwner, viewModel) {
                        val observer = LifecycleEventObserver { _, event ->
                            when (event) {
                                Lifecycle.Event.ON_RESUME -> viewModel.onAppForegrounded()
                                Lifecycle.Event.ON_PAUSE -> viewModel.onAppBackgrounded()
                                else -> Unit
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(observer)
                        }
                    }

                    KadaiOrderTheme(language = activeLanguage, darkTheme = isDarkTheme) {
                        when (val state = uiState) {
                            is AppUiState.Loading -> {
                                Scaffold(containerColor = KadaiTheme.colors.kolamWhite) { innerPadding ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(innerPadding)
                                    ) {
                                        OfflineBannerHost(viewModel.isOnline, strings.offlineBanner)
                                        SkeletonLoadingCards()
                                    }
                                }
                            }

                            is AppUiState.Error -> {
                                ErrorStateHost(
                                    message = state.message,
                                    isOnlineFlow = viewModel.isOnline,
                                    strings = strings,
                                    onRetry = { viewModel.retry() },
                                    onLogOut = performLogout
                                )
                            }

                            is AppUiState.Success -> {
                                val snapshot = state.data
                                val profile = snapshot.profile
                                if (profile == null) {
                                    MissingProfileRecoveryHost(
                                        snapshot = snapshot,
                                        defaultOwnerName = activeSession.displayNameOrEmpty,
                                        initialLanguage = activeLanguage,
                                        strings = strings,
                                        viewModel = viewModel,
                                        onLogOut = performLogout
                                    )
                                } else if (!profile.setupCompleted) {
                                    Surface(
                                        modifier = Modifier.fillMaxSize(),
                                        color = MaterialTheme.colorScheme.background
                                    ) {
                                        GuidedSetupScreen(
                                            snapshot = snapshot,
                                            defaultOwnerName = activeSession.displayNameOrEmpty,
                                            initialLanguage = activeLanguage,
                                            viewModel = viewModel
                                        )
                                    }
                                } else {
                                    AuthenticatedNavRoot(
                                        snapshot = snapshot,
                                        strings = strings,
                                        viewModel = viewModel,
                                        isPreviewSandbox = isPreviewSandbox,
                                        deepLinkTab = deepLinkTab,
                                        onConsumeDeepLinkTab = onConsumeDeepLinkTab,
                                        widgetRoute = widgetRoute,
                                        onConsumeWidgetRoute = onConsumeWidgetRoute,
                                        onLogOut = performLogout
                                    )
                                }
                            }
                        }

                        if (showUnsyncedLogoutDialog) {
                            val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
                            AlertDialog(
                                onDismissRequest = {
                                    if (!isSyncingBeforeLogout) showUnsyncedLogoutDialog = false
                                },
                                title = { Text(strings.unsyncedLogoutTitle, fontWeight = FontWeight.Bold) },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            if (isOnline) strings.unsyncedLogoutOnlineMsg
                                            else strings.unsyncedLogoutOfflineMsg
                                        )
                                        if (!unsyncedLogoutError.isNullOrBlank()) {
                                            Text(
                                                text = unsyncedLogoutError.orEmpty(),
                                                color = KadaiTheme.colors.chilli,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                },
                                dismissButton = {
                                    TextButton(
                                        enabled = !isSyncingBeforeLogout,
                                        onClick = { showUnsyncedLogoutDialog = false },
                                        modifier = Modifier.testTag("unsynced_logout_cancel")
                                    ) {
                                        Text(strings.cancel, color = KadaiTheme.colors.filterCoffee)
                                    }
                                },
                                confirmButton = {
                                    if (isOnline) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(
                                                enabled = !isSyncingBeforeLogout,
                                                onClick = { executeLogoutNow() },
                                                modifier = Modifier.testTag("unsynced_logout_discard")
                                            ) {
                                                Text(strings.discardAndLogOut, color = KadaiTheme.colors.chilli)
                                            }
                                            Button(
                                                enabled = !isSyncingBeforeLogout,
                                                onClick = {
                                                    isSyncingBeforeLogout = true
                                                    unsyncedLogoutError = null
                                                    scope.launch {
                                                        val res = viewModel.flushPendingWrites()
                                                        isSyncingBeforeLogout = false
                                                        res.onSuccess { executeLogoutNow() }
                                                        res.onFailure {
                                                            unsyncedLogoutError = it.localizedMessage
                                                        }
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                                                modifier = Modifier.testTag("unsynced_logout_sync")
                                            ) {
                                                Text(strings.syncAndLogOut)
                                            }
                                        }
                                    } else {
                                        Button(
                                            onClick = { executeLogoutNow() },
                                            colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.chilli),
                                            modifier = Modifier.testTag("unsynced_logout_discard")
                                        ) {
                                            Text(strings.discardAndLogOut)
                                        }
                                    }
                                }
                            )
                        }

                        PasswordResetPromptHost(
                            sessionGateViewModel = sessionGateViewModel,
                            viewModel = viewModel,
                            strings = strings
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(160))
        ) {
            SplashOverlay()
        }
    }
}

@Composable
private fun SplashOverlay() {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }

    val logoScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.90f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "splashScale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "splashAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KadaiTheme.colors.kolamWhite)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .graphicsLayer {
                    scaleX = logoScale
                    scaleY = logoScale
                    alpha = contentAlpha
                }
                .padding(24.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = KadaiTheme.colors.surfaceWhite,
                border = BorderStroke(3.dp, KadaiTheme.colors.bananaLeaf.copy(alpha = 0.25f)),
                shadowElevation = 6.dp
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_app_logo),
                    contentDescription = "KadaiOrder",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(108.dp)
                        .clip(CircleShape)
                )
            }
            Text(
                text = "KadaiOrder",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = KadaiTheme.colors.filterCoffee
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(KadaiTheme.colors.turmeric)
            )
        }
    }
}

@Composable
private fun OfflineBannerHost(
    isOnlineFlow: StateFlow<Boolean>,
    offlineText: String
) {
    val isOnline by isOnlineFlow.collectAsStateWithLifecycle()
    AnimatedVisibility(visible = !isOnline) {
        OfflineBanner(offlineText)
    }
}

@Composable
private fun ErrorStateHost(
    message: String,
    isOnlineFlow: StateFlow<Boolean>,
    strings: UiStrings,
    onRetry: () -> Unit,
    onLogOut: () -> Unit
) {
    val isOnline by isOnlineFlow.collectAsStateWithLifecycle()
    Scaffold(containerColor = KadaiTheme.colors.kolamWhite) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AnimatedVisibility(visible = !isOnline) {
                OfflineBanner(strings.offlineBanner)
            }
            ErrorStateView(
                message = message,
                retryLabel = strings.tryAgain,
                onRetry = onRetry,
                secondaryLabel = strings.navLogOut,
                onSecondary = onLogOut
            )
        }
    }
}

@Composable
private fun MissingProfileRecoveryHost(
    snapshot: RestaurantSnapshot,
    defaultOwnerName: String,
    initialLanguage: AppLanguage,
    strings: UiStrings,
    viewModel: MainViewModel,
    onLogOut: () -> Unit
) {
    val isProfileFromCache by viewModel.isProfileFromCache.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    if (isProfileFromCache) {
        Scaffold(containerColor = KadaiTheme.colors.kolamWhite) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (isOnline) Arrangement.Top else Arrangement.Center
            ) {
                AnimatedVisibility(visible = !isOnline) {
                    OfflineBanner(strings.offlineBanner)
                }
                if (isOnline) {
                    SkeletonLoadingCards()
                } else {
                    ErrorStateView(
                        message = "Connect to the internet once to restore your restaurant profile.",
                        retryLabel = strings.tryAgain,
                        onRetry = { viewModel.retry() },
                        secondaryLabel = strings.navLogOut,
                        onSecondary = onLogOut
                    )
                }
            }
        }
    } else {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            GuidedSetupScreen(
                snapshot = snapshot,
                defaultOwnerName = defaultOwnerName,
                initialLanguage = initialLanguage,
                viewModel = viewModel
            )
        }
    }
}

@Composable
private fun PasswordResetPromptHost(
    sessionGateViewModel: SessionGateViewModel,
    viewModel: MainViewModel,
    strings: UiStrings
) {
    val pendingPasswordResetPrompt by sessionGateViewModel.pendingPasswordResetPrompt.collectAsStateWithLifecycle()
    if (!pendingPasswordResetPrompt) return

    var newPwd by remember { mutableStateOf("") }
    var confirmPwd by remember { mutableStateOf("") }
    var resetPwdError by remember { mutableStateOf<String?>(null) }
    var isSavingResetPwd by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {
            if (!isSavingResetPwd) sessionGateViewModel.dismissPasswordResetPrompt()
        },
        title = { Text(strings.resetAppPasswordPromptTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.resetAppPasswordPromptMsg, style = MaterialTheme.typography.bodyMedium)
                PasscodeTextField(
                    value = newPwd,
                    onValueChange = { newPwd = it; resetPwdError = null },
                    label = strings.newPasscodeLabel,
                    strings = strings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_app_password_input")
                )
                PasscodeTextField(
                    value = confirmPwd,
                    onValueChange = { confirmPwd = it; resetPwdError = null },
                    label = strings.confirmPasscodeLabel,
                    strings = strings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_app_password_confirm_input")
                )
                if (!resetPwdError.isNullOrBlank()) {
                    Text(
                        text = resetPwdError.orEmpty(),
                        color = KadaiTheme.colors.chilli,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSavingResetPwd,
                onClick = { sessionGateViewModel.dismissPasswordResetPrompt() },
                modifier = Modifier.testTag("skip_reset_app_password_button")
            ) {
                Text(strings.skipForNow, color = KadaiTheme.colors.filterCoffee)
            }
        },
        confirmButton = {
            Button(
                enabled = !isSavingResetPwd,
                onClick = {
                    when {
                        !PinSecurity.isValidPinFormat(newPwd) ->
                            resetPwdError = strings.errPasscodeRule
                        newPwd != confirmPwd ->
                            resetPwdError = strings.errPasscodeMismatch
                        else -> {
                            isSavingResetPwd = true
                            viewModel.updateSettingsPasscode(PinSecurity.hashPin(newPwd.trim())) { res ->
                                isSavingResetPwd = false
                                res.onSuccess { sessionGateViewModel.dismissPasswordResetPrompt() }
                                res.onFailure { resetPwdError = it.localizedMessage }
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                modifier = Modifier.testTag("save_reset_app_password_button")
            ) {
                Text(strings.saveNewPassword)
            }
        }
    )
}

@Composable
private fun AuthenticatedNavRoot(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    isPreviewSandbox: Boolean = false,
    deepLinkTab: String? = null,
    onConsumeDeepLinkTab: () -> Unit = {},
    widgetRoute: String? = null,
    onConsumeWidgetRoute: () -> Unit = {},
    onLogOut: () -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val tableManagementEnabled by viewModel.tableManagementEnabled.collectAsStateWithLifecycle()
    val quickPayNowEnabled by viewModel.quickPayNowEnabled.collectAsStateWithLifecycle()
    val quickCheckoutDraft by viewModel.quickCheckoutDraft.collectAsStateWithLifecycle()
    val currentBizDate by viewModel.currentBusinessDate.collectAsStateWithLifecycle()
    val ongoingDraft by viewModel.ongoingOrderDraft.collectAsStateWithLifecycle()
    val isDraftLoaded by viewModel.isDraftLoaded.collectAsStateWithLifecycle()

    var currentNavRoute by remember { mutableStateOf<String?>(ROUTE_SHELL) }
    LaunchedEffect(navController, viewModel) {
        navController.currentBackStackEntryFlow.collect { entry ->
            val route = entry.destination.route
            currentNavRoute = route
            val isCartRoute = route == ROUTE_NEW_ORDER || route?.startsWith(ROUTE_NEW_ORDER) == true
            val isPaymentRoute = route == ROUTE_PAYMENT_QUICK || route?.startsWith("payment") == true
            viewModel.setRouteActiveOrderState(
                isEditingCart = isCartRoute,
                isViewingPaymentOrUpi = isPaymentRoute
            )
        }
    }
    DisposableEffect(viewModel) {
        onDispose {
            viewModel.setRouteActiveOrderState(isEditingCart = false, isViewingPaymentOrUpi = false)
        }
    }

    LaunchedEffect(viewModel) {
        while (true) {
            delay(30_000L)
            viewModel.refreshBusinessDateClock()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.backgroundSyncErrors.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val kdsConfigForNav by viewModel.kdsConfig.collectAsStateWithLifecycle()
    val isDedicatedKitchenMode = kdsConfigForNav.kdsEnabled && kdsConfigForNav.deviceRole == DeviceRole.KITCHEN

    LaunchedEffect(isDedicatedKitchenMode, currentNavRoute) {
        if (isDedicatedKitchenMode && currentNavRoute != null && currentNavRoute != ROUTE_SHELL) {
            navController.popToShellSafely()
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(TopTab.HOME) }
    var ordersCompletedTab by rememberSaveable { mutableStateOf(false) }
    var selectedOrderId by rememberSaveable { mutableStateOf<String?>(null) }
    var hasAutoRestoredDraftThisSession by rememberSaveable { mutableStateOf(false) }

    var openKitchenFromDeepLink by remember { mutableStateOf(false) }

    LaunchedEffect(deepLinkTab, isDedicatedKitchenMode) {
        if (!deepLinkTab.isNullOrBlank()) {
            if (isDedicatedKitchenMode) {
                selectedOrderId = null
                hasAutoRestoredDraftThisSession = true
                navController.popToShellSafely()
                onConsumeDeepLinkTab()
                return@LaunchedEffect
            }
            if (deepLinkTab == SmartShiftNotificationHelper.DEEP_LINK_KITCHEN) {
                selectedOrderId = null
                hasAutoRestoredDraftThisSession = true
                openKitchenFromDeepLink = true
                navController.popToShellSafely()
                onConsumeDeepLinkTab()
                return@LaunchedEffect
            }
            val target = TopTab.entries.firstOrNull { it.name == deepLinkTab } ?: TopTab.HOME
            selectedOrderId = null
            ordersCompletedTab = false
            currentTab = target
            hasAutoRestoredDraftThisSession = true
            navController.popToShellSafely()
            onConsumeDeepLinkTab()
        }
    }

    LaunchedEffect(widgetRoute, isDedicatedKitchenMode) {
        if (!widgetRoute.isNullOrBlank()) {
            if (isDedicatedKitchenMode) {
                selectedOrderId = null
                hasAutoRestoredDraftThisSession = true
                navController.popToShellSafely()
                onConsumeWidgetRoute()
                return@LaunchedEffect
            }
            selectedOrderId = null
            ordersCompletedTab = false
            hasAutoRestoredDraftThisSession = true
            when (widgetRoute) {
                KadaiWidgetRoutes.ROUTE_SALES -> {
                    currentTab = TopTab.SALES
                    navController.popToShellSafely()
                }
                KadaiWidgetRoutes.ROUTE_ORDERS -> {
                    currentTab = TopTab.ORDERS
                    navController.popToShellSafely()
                }
                KadaiWidgetRoutes.ROUTE_TABLES -> {
                    currentTab = TopTab.HOME
                    navController.popToShellSafely()
                }
                KadaiWidgetRoutes.ROUTE_KITCHEN -> {
                    currentTab = TopTab.HOME
                    openKitchenFromDeepLink = true
                    navController.popToShellSafely()
                }
                KadaiWidgetRoutes.ROUTE_NEW_ORDER -> {
                    currentTab = TopTab.HOME
                    navController.popToShellSafely()
                    var attempts = 0
                    while (attempts < 20 &&
                        navController.currentBackStackEntry?.lifecycle?.currentState != Lifecycle.State.RESUMED
                    ) {
                        delay(30L)
                        attempts++
                    }
                    if (navController.currentBackStackEntry?.destination?.route == ROUTE_SHELL) {
                        navController.navigateSafely(ROUTE_NEW_ORDER)
                    }
                }
            }
            onConsumeWidgetRoute()
        }
    }

    LaunchedEffect(
        isDraftLoaded,
        ongoingDraft,
        deepLinkTab,
        widgetRoute,
        currentNavRoute,
        tableManagementEnabled,
        quickPayNowEnabled,
        isDedicatedKitchenMode
    ) {
        if (isDedicatedKitchenMode || hasAutoRestoredDraftThisSession || !isDraftLoaded) return@LaunchedEffect
        val draft = ongoingDraft
        val shouldRestore = deepLinkTab.isNullOrBlank() &&
            widgetRoute.isNullOrBlank() &&
            currentNavRoute == ROUTE_SHELL &&
            draft != null &&
            draft.hasMeaningfulContent(tableManagementEnabled, quickPayNowEnabled) &&
            draft.hasCartItems
        if (shouldRestore) {
            hasAutoRestoredDraftThisSession = true
            var attempts = 0
            while (attempts < 20 &&
                navController.currentBackStackEntry?.lifecycle?.currentState != Lifecycle.State.RESUMED
            ) {
                delay(30L)
                attempts++
            }
            if (navController.currentBackStackEntry?.destination?.route == ROUTE_SHELL) {
                navController.navigateSafely(ROUTE_NEW_ORDER)
            }
        } else if (draft == null || !draft.hasCartItems) {
            hasAutoRestoredDraftThisSession = true
        }
    }

    val navigateTab: (TopTab) -> Unit = { next ->
        currentTab = next
    }

    NavHost(
        navController = navController,
        startDestination = ROUTE_SHELL,
        enterTransition = {
            slideInHorizontally(
                initialOffsetX = { fullWidth -> fullWidth },
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
            )
        },
        exitTransition = {
            slideOutHorizontally(
                targetOffsetX = { fullWidth -> -fullWidth / 4 },
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
            )
        },
        popEnterTransition = {
            slideInHorizontally(
                initialOffsetX = { fullWidth -> -fullWidth / 4 },
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
            )
        },
        popExitTransition = {
            slideOutHorizontally(
                targetOffsetX = { fullWidth -> fullWidth },
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
            )
        }
    ) {
        composable(
            route = ROUTE_SHELL,
            enterTransition = { EnterTransition.None },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { fullWidth -> -fullWidth / 4 },
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                )
            },
            popEnterTransition = {
                slideInHorizontally(
                    initialOffsetX = { fullWidth -> -fullWidth / 4 },
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                )
            },
            popExitTransition = { ExitTransition.None }
        ) {
            LaunchedEffect(Unit) {
                if (viewModel.quickCheckoutDraft.value != null) {
                    viewModel.clearQuickCheckoutDraft()
                }
            }
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                AdaptiveMainShell(
                    snapshot = snapshot,
                    strings = strings,
                    currentBizDate = currentBizDate,
                    currentTab = currentTab,
                    ordersCompletedTab = ordersCompletedTab,
                    selectedOrderId = selectedOrderId,
                    snackbarHostState = snackbarHostState,
                    viewModel = viewModel,
                    isPreviewSandbox = isPreviewSandbox,
                    openKitchenFromDeepLink = openKitchenFromDeepLink,
                    onConsumeOpenKitchenDeepLink = { openKitchenFromDeepLink = false },
                    onSelectTab = navigateTab,
                    onOpenNewOrder = {
                        navController.navigateSafely(ROUTE_NEW_ORDER)
                    },
                    onOpenTableNewOrder = { table ->
                        val encoded = Uri.encode(table.id)
                        navController.navigateSafely("$ROUTE_NEW_ORDER?$ROUTE_NEW_ORDER_ARG=$encoded")
                    },
                    onOpenOrders = { completed, orderId ->
                        ordersCompletedTab = completed
                        selectedOrderId = orderId
                        currentTab = TopTab.ORDERS
                    },
                    onSelectOrder = { selectedOrderId = it },
                    onOpenPayment = { orderId ->
                        navController.navigateSafely("payment/$orderId")
                    },
                    onShowMessage = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    onLogOut = onLogOut
                )
            }
        }

        composable(
            route = ROUTE_NEW_ORDER_PATTERN,
            arguments = listOf(
                navArgument(ROUTE_NEW_ORDER_ARG) {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { entry ->
            if (isDedicatedKitchenMode) {
                LaunchedEffect(isDedicatedKitchenMode) {
                    navController.popToShellSafely()
                }
                return@composable
            }
            val preselectTableId = entry.arguments?.getString(ROUTE_NEW_ORDER_ARG).orEmpty()
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                NewOrderScreen(
                    snapshot = snapshot,
                    strings = strings,
                    viewModel = viewModel,
                    tableManagementEnabled = tableManagementEnabled,
                    quickPayNowEnabled = quickPayNowEnabled,
                    preselectTableId = preselectTableId,
                    onOpenSettings = {
                        navController.popBackStackSafely()
                        currentTab = TopTab.SETTINGS
                    },
                    onOrderSaved = {
                        navController.popBackStackSafely()
                        currentTab = TopTab.HOME
                        scope.launch { snackbarHostState.showSnackbar(strings.orderSavedMsg) }
                    },
                    onQuickCheckout = { lines, customerName ->
                        viewModel.setQuickCheckoutDraft(lines, customerName)
                        navController.navigateSafely(ROUTE_PAYMENT_QUICK)
                    },
                    onOpenOrder = { targetOrderId ->
                        navController.popBackStackSafely()
                        ordersCompletedTab = false
                        selectedOrderId = targetOrderId
                        currentTab = TopTab.ORDERS
                    },
                    onExit = {
                        navController.popBackStackSafely()
                    }
                )
            }
        }

        composable(ROUTE_PAYMENT_QUICK) {
            if (isDedicatedKitchenMode) {
                LaunchedEffect(isDedicatedKitchenMode) {
                    navController.popToShellSafely()
                }
                return@composable
            }
            var retainedDraft by remember { mutableStateOf(quickCheckoutDraft) }
            val currentQuickDraft = quickCheckoutDraft
            if (currentQuickDraft != null && currentQuickDraft.lines.isNotEmpty()) {
                retainedDraft = currentQuickDraft
            }
            var isExiting by remember { mutableStateOf(false) }
            val activeDraft = retainedDraft
            TrackScreenJankState("PaymentQuick")
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                if (activeDraft == null || activeDraft.lines.isEmpty()) {
                    LaunchedEffect(isExiting, activeDraft) {
                        if (!isExiting) {
                            isExiting = true
                            navController.popBackStackSafely()
                        }
                    }
                } else {
                    PaymentScreen(
                        order = com.example.data.model.RestaurantOrder(
                            id = "quick_draft",
                            orderType = com.example.data.model.OrderType.TAKEAWAY.name,
                            tableName = strings.quickCheckoutLabel,
                            takeawayCode = strings.quickCheckoutLabel,
                            customerName = activeDraft.customerName,
                            lines = activeDraft.lines,
                            totalPaise = activeDraft.calculatedTotalPaise
                        ),
                        snapshot = snapshot,
                        strings = strings,
                        viewModel = viewModel,
                        isQuickCheckout = true,
                        onPaymentRecordedMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        },
                        onBack = {
                            if (!isExiting) {
                                isExiting = true
                                navController.popBackStackSafely()
                            }
                        },
                        onDoneToHome = {
                            if (!isExiting) {
                                isExiting = true
                                selectedOrderId = null
                                ordersCompletedTab = false
                                currentTab = TopTab.HOME
                                viewModel.clearQuickCheckoutDraft()
                                if (!navController.popToShellSafely()) {
                                    navController.popBackStackSafely()
                                }
                            }
                        }
                    )
                }
            }
        }

        composable(
            route = ROUTE_PAYMENT,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
        ) { entry ->
            if (isDedicatedKitchenMode) {
                LaunchedEffect(isDedicatedKitchenMode) {
                    navController.popToShellSafely()
                }
                return@composable
            }
            val orderId = entry.arguments?.getString("orderId").orEmpty()
            val liveOrder = snapshot.orders.firstOrNull { it.id == orderId }
            var retainedOrder by remember(orderId) { mutableStateOf(liveOrder) }
            if (liveOrder != null && retainedOrder == null) {
                retainedOrder = liveOrder
            }
            val activeOrder = liveOrder ?: retainedOrder
            var initiallyValid by remember(orderId) {
                mutableStateOf(
                    InputSanitizer.isValidDocumentId(orderId) &&
                        liveOrder?.statusEnum == com.example.data.model.OrderStatus.ORDERED
                )
            }
            val cancelledByKitchenOrCounter = liveOrder?.statusEnum == com.example.data.model.OrderStatus.CANCELLED
            val canStayOnPayment = initiallyValid && !cancelledByKitchenOrCounter
            var isExiting by remember(orderId) { mutableStateOf(false) }
            TrackScreenJankState("Payment")
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                if (activeOrder == null || !canStayOnPayment) {
                    LaunchedEffect(orderId, canStayOnPayment, cancelledByKitchenOrCounter, isExiting) {
                        if (!isExiting) {
                            isExiting = true
                            if (cancelledByKitchenOrCounter) {
                                scope.launch {
                                    snackbarHostState.showSnackbar(strings.kdsOrderCancelledByKitchenMsg)
                                }
                            }
                            navController.popBackStackSafely()
                        }
                    }
                } else {
                    PaymentScreen(
                        order = activeOrder,
                        snapshot = snapshot,
                        strings = strings,
                        viewModel = viewModel,
                        onPaymentRecordedMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        },
                        onBack = {
                            if (!isExiting) {
                                isExiting = true
                                navController.popBackStackSafely()
                            }
                        },
                        onDoneToHome = {
                            if (!isExiting) {
                                isExiting = true
                                selectedOrderId = null
                                ordersCompletedTab = false
                                currentTab = TopTab.HOME
                                if (!navController.popToShellSafely()) {
                                    navController.popBackStackSafely()
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    MandatoryUpdateBlockingHost(viewModel = viewModel, strings = strings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdaptiveMainShell(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    currentBizDate: String,
    currentTab: TopTab,
    ordersCompletedTab: Boolean,
    selectedOrderId: String?,
    snackbarHostState: SnackbarHostState,
    viewModel: MainViewModel,
    isPreviewSandbox: Boolean = false,
    openKitchenFromDeepLink: Boolean = false,
    onConsumeOpenKitchenDeepLink: () -> Unit = {},
    onSelectTab: (TopTab) -> Unit,
    onOpenNewOrder: () -> Unit,
    onOpenTableNewOrder: (DiningTable) -> Unit = { onOpenNewOrder() },
    onOpenOrders: (completedTab: Boolean, orderId: String?) -> Unit,
    onSelectOrder: (String?) -> Unit,
    onOpenPayment: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onLogOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showCloseDialog by remember { mutableStateOf(false) }
    var isPeekingKitchen by remember { mutableStateOf(false) }
    var showExitKitchenPinDialog by remember { mutableStateOf(false) }
    var showReportsPinDialog by remember { mutableStateOf(false) }
    val kdsConfig by viewModel.kdsConfig.collectAsStateWithLifecycle()
    val tableManagementEnabled by viewModel.tableManagementEnabled.collectAsStateWithLifecycle()
    val hasConfiguredPin = !snapshot.profile?.settingsPinHash.isNullOrBlank()
    val isDedicatedKitchenMode = kdsConfig.kdsEnabled && kdsConfig.deviceRole == DeviceRole.KITCHEN

    val requestSelectTab: (TopTab) -> Unit = { target ->
        if (target == TopTab.SALES &&
            CapabilityGate.requiresOwnerPin(kdsConfig.ownerPinGuardEnabled, hasConfiguredPin, PinProtectedTarget.REPORTS) &&
            !viewModel.isSettingsUnlocked.value
        ) {
            showReportsPinDialog = true
        } else {
            onSelectTab(target)
        }
    }

    LaunchedEffect(kdsConfig.kdsEnabled, tableManagementEnabled) {
        if (!kdsConfig.kdsEnabled || !tableManagementEnabled) {
            isPeekingKitchen = false
        }
    }

    LaunchedEffect(openKitchenFromDeepLink, kdsConfig.kdsEnabled, tableManagementEnabled) {
        if (openKitchenFromDeepLink) {
            if (kdsConfig.kdsEnabled && tableManagementEnabled) {
                isPeekingKitchen = true
            }
            onConsumeOpenKitchenDeepLink()
        }
    }

    BackHandler(enabled = !isDedicatedKitchenMode && !isPeekingKitchen && currentTab != TopTab.HOME) {
        if (currentTab == TopTab.ORDERS && selectedOrderId != null) {
            onSelectOrder(null)
        } else {
            onSelectTab(TopTab.HOME)
        }
    }

    BackHandler(enabled = !isDedicatedKitchenMode && !isPeekingKitchen && currentTab == TopTab.HOME) {
        showCloseDialog = true
    }

    val restaurantTitle = snapshot.profile?.restaurantName?.ifBlank { strings.appTitle } ?: strings.appTitle
    val ownerName = snapshot.profile?.ownerName.orEmpty()
    val mobileNumber = snapshot.profile?.mobileNumber.orEmpty()

    if (isDedicatedKitchenMode || isPeekingKitchen) {
        KitchenQueueScreen(
            shopTitle = restaurantTitle,
            currentBizDate = currentBizDate,
            strings = strings,
            viewModel = viewModel,
            isDedicatedKitchenMode = isDedicatedKitchenMode,
            syncPillContent = {
                SyncStatusPill(
                    viewModel = viewModel,
                    strings = strings,
                    onClick = { viewModel.replayPendingOrdersNonBlocking() }
                )
            },
            onExitToCounter = {
                if (isDedicatedKitchenMode) {
                    if (CapabilityGate.requiresOwnerPin(
                            ownerPinGuardEnabled = kdsConfig.ownerPinGuardEnabled,
                            hasConfiguredPin = hasConfiguredPin,
                            target = PinProtectedTarget.EXIT_KITCHEN_MODE
                        )
                    ) {
                        showExitKitchenPinDialog = true
                    } else {
                        viewModel.setDeviceRole(DeviceRole.COUNTER)
                    }
                } else {
                    isPeekingKitchen = false
                }
            },
            onShowMessage = onShowMessage,
            snackbarHostState = snackbarHostState
        )
        if (showExitKitchenPinDialog) {
            val expectedPinHash = snapshot.profile?.settingsPinHash.orEmpty()
            OwnerPinGuardDialog(
                strings = strings,
                onVerifyPin = { input -> viewModel.verifySettingsPin(input, expectedPinHash) },
                onSuccess = {
                    showExitKitchenPinDialog = false
                    viewModel.authorizeCounterRoleAfterPinVerified()
                },
                onDismiss = { showExitKitchenPinDialog = false }
            )
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val width = maxWidth

        val showNewOrderForTab = true

        val scaffoldContent: @Composable (showMenuButton: Boolean) -> Unit = { showMenuButton ->
            val showCompactBottomBar = showMenuButton && !(currentTab == TopTab.ORDERS && selectedOrderId != null)
            val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val floatingBarInset = if (showCompactBottomBar) {
                FloatingBottomBarClearance + navBarBottom
            } else {
                0.dp
            }
            val topBarScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
            CompositionLocalProvider(LocalFloatingBottomBarInset provides floatingBarInset) {
            Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = KadaiTheme.colors.kolamWhite,
                modifier = Modifier.nestedScroll(topBarScrollBehavior.nestedScrollConnection),
                contentWindowInsets = if (showCompactBottomBar) {
                    WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                } else {
                    WindowInsets.systemBars
                },
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = if (showCompactBottomBar) {
                            Modifier
                                .navigationBarsPadding()
                                .padding(bottom = FloatingBottomBarClearance)
                        } else {
                            Modifier
                        }
                    )
                },
                topBar = {
                    TopAppBar(
                        scrollBehavior = topBarScrollBehavior,
                        title = {
                            Text(
                                text = restaurantTitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            if (showMenuButton) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("drawer_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Menu,
                                        contentDescription = strings.openMenuDesc
                                    )
                                }
                            }
                        },
                        actions = {
                            if (isPreviewSandbox && AuthEnvironmentGuard.isCurrentBuildSandboxEnabled()) {
                                Surface(
                                    shape = CircleShape,
                                    color = KadaiTheme.colors.turmericSoft,
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .testTag("topbar_preview_sandbox_pill")
                                ) {
                                    Text(
                                        text = "Preview",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = KadaiTheme.colors.filterCoffee,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (kdsConfig.kdsEnabled && tableManagementEnabled) {
                                IconButton(
                                    onClick = { isPeekingKitchen = true },
                                    modifier = Modifier.testTag("topbar_open_kitchen_button")
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Restaurant,
                                        contentDescription = strings.kdsOpenKitchenDesc,
                                        tint = KadaiTheme.colors.filterCoffee
                                    )
                                }
                            }
                            SyncStatusPill(
                                viewModel = viewModel,
                                strings = strings,
                                onClick = { viewModel.replayPendingOrdersNonBlocking() }
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = KadaiTheme.colors.kolamWhite,
                            scrolledContainerColor = KadaiTheme.colors.surfaceWhite,
                            titleContentColor = KadaiTheme.colors.filterCoffee,
                            navigationIconContentColor = KadaiTheme.colors.filterCoffee
                        )
                    )
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    OfflineBannerHost(viewModel.isOnline, strings.offlineBanner)
                    AppUpdateBannerHost(viewModel = viewModel, strings = strings)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = {
                                val direction = computeTabSlideDirection(
                                    currentIndex = initialState.ordinal,
                                    targetIndex = targetState.ordinal
                                )
                                val slideSpec = tween<IntOffset>(
                                    durationMillis = 220,
                                    easing = FastOutSlowInEasing
                                )
                                (slideInHorizontally(animationSpec = slideSpec) { fullWidth ->
                                    direction * fullWidth
                                } togetherWith slideOutHorizontally(animationSpec = slideSpec) { fullWidth ->
                                    -direction * fullWidth
                                }).using(SizeTransform(clip = true))
                            },
                            label = "bottom_tab_transition",
                            modifier = Modifier.fillMaxSize()
                        ) { tab ->
                            when (tab) {
                                TopTab.HOME -> {
                                    val homeTableMgmtEnabled by viewModel.tableManagementEnabled.collectAsStateWithLifecycle()
                                    val homeQuickPayNowEnabled by viewModel.quickPayNowEnabled.collectAsStateWithLifecycle()
                                    val homeOngoingDraft by viewModel.ongoingOrderDraft.collectAsStateWithLifecycle()
                                    HomeScreen(
                                        snapshot = snapshot,
                                        strings = strings,
                                        onOpenNewOrder = onOpenNewOrder,
                                        onOpenTableNewOrder = onOpenTableNewOrder,
                                        onOpenOrdersTab = { completed -> onOpenOrders(completed, null) },
                                        onOpenOrderDetail = { orderId -> onOpenOrders(false, orderId) },
                                        onOpenPayment = onOpenPayment,
                                        tableManagementEnabled = homeTableMgmtEnabled,
                                        quickPayNowEnabled = homeQuickPayNowEnabled,
                                        todayBizDate = currentBizDate,
                                        ongoingDraft = homeOngoingDraft,
                                        onResumeDraft = onOpenNewOrder,
                                        onDiscardDraft = { viewModel.clearOngoingOrderDraft() }
                                    )
                                }

                                TopTab.ORDERS -> {
                                    OrdersScreen(
                                        snapshot = snapshot,
                                        strings = strings,
                                        viewModel = viewModel,
                                        initialTabCompleted = ordersCompletedTab,
                                        selectedOrderId = selectedOrderId,
                                        onSelectOrder = onSelectOrder,
                                        onOpenPayment = onOpenPayment
                                    )
                                }

                                TopTab.SALES -> {
                                    SalesScreen(
                                        snapshot = snapshot,
                                        strings = strings,
                                        viewModel = viewModel
                                    )
                                }

                                TopTab.SETTINGS -> {
                                    SettingsScreen(
                                        snapshot = snapshot,
                                        strings = strings,
                                        viewModel = viewModel,
                                        onLogOut = onLogOut,
                                        onShowMessage = onShowMessage
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (showCompactBottomBar) {
                FloatingPillBottomBar(
                    isHomeSelected = currentTab == TopTab.HOME,
                    isOrdersSelected = currentTab == TopTab.ORDERS,
                    isSalesSelected = currentTab == TopTab.SALES,
                    isSettingsSelected = currentTab == TopTab.SETTINGS,
                    activeOrdersCount = snapshot.activeOrders.size,
                    strings = strings,
                    onSelectHome = { onSelectTab(TopTab.HOME) },
                    onSelectOrders = {
                        if (currentTab == TopTab.ORDERS) {
                            onSelectOrder(null)
                        } else {
                            onSelectTab(TopTab.ORDERS)
                        }
                    },
                    onOpenNewOrder = onOpenNewOrder,
                    onSelectSales = { requestSelectTab(TopTab.SALES) },
                    onSelectSettings = { requestSelectTab(TopTab.SETTINGS) },
                    showNewOrderAction = showNewOrderForTab,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
            }
            }
        }

        when {
            width > 1200.dp -> {
                PermanentNavigationDrawer(
                    drawerContent = {
                        PermanentDrawerSheet(
                            drawerContainerColor = KadaiTheme.colors.surfaceWhite,
                            modifier = Modifier.width(280.dp)
                        ) {
                            DrawerMenuContent(
                                ownerName = ownerName,
                                restaurantName = restaurantTitle,
                                mobileNumber = mobileNumber,
                                currentTab = currentTab,
                                strings = strings,
                                onSelectTab = requestSelectTab,
                                showNewOrderAction = showNewOrderForTab,
                                onOpenNewOrder = onOpenNewOrder
                            )
                        }
                    }
                ) {
                    scaffoldContent(false)
                }
            }

            width >= 600.dp -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = KadaiTheme.colors.surfaceWhite,
                        contentColor = KadaiTheme.colors.filterCoffee,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        Image(
                            painter = painterResource(id = R.drawable.img_app_logo),
                            contentDescription = strings.appTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                        )
                        if (showNewOrderForTab) {
                            Spacer(Modifier.height(14.dp))
                            Surface(
                                onClick = onOpenNewOrder,
                                shape = CircleShape,
                                color = KadaiTheme.colors.turmeric,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("rail_new_order")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = strings.newOrder,
                                        tint = KadaiTheme.colors.onTurmeric
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        RailItem(
                            selected = currentTab == TopTab.HOME,
                            icon = Icons.Rounded.Home,
                            label = strings.navHome,
                            tag = "rail_home",
                            onClick = { onSelectTab(TopTab.HOME) }
                        )
                        RailItem(
                            selected = currentTab == TopTab.ORDERS,
                            icon = AppIcons.ReceiptLong,
                            label = strings.navOrders,
                            tag = "rail_orders",
                            onClick = { onSelectTab(TopTab.ORDERS) }
                        )
                        RailItem(
                            selected = currentTab == TopTab.SALES,
                            icon = AppIcons.BarChart,
                            label = strings.navSales,
                            tag = "rail_sales",
                            onClick = { requestSelectTab(TopTab.SALES) }
                        )
                        RailItem(
                            selected = currentTab == TopTab.SETTINGS,
                            icon = Icons.Rounded.Settings,
                            label = strings.navSettings,
                            tag = "rail_settings",
                            onClick = { requestSelectTab(TopTab.SETTINGS) }
                        )
                        Spacer(Modifier.weight(1f))
                        Spacer(Modifier.height(12.dp))
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(KadaiTheme.colors.steel)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        scaffoldContent(false)
                    }
                }
            }

            else -> {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = KadaiTheme.colors.surfaceWhite,
                            modifier = Modifier.width(292.dp)
                        ) {
                            DrawerMenuContent(
                                ownerName = ownerName,
                                restaurantName = restaurantTitle,
                                mobileNumber = mobileNumber,
                                currentTab = currentTab,
                                strings = strings,
                                onSelectTab = { tab ->
                                    scope.launch { drawerState.close() }
                                    requestSelectTab(tab)
                                },
                                showNewOrderAction = false,
                                onOpenNewOrder = {
                                    scope.launch { drawerState.close() }
                                    onOpenNewOrder()
                                }
                            )
                        }
                    }
                ) {
                    scaffoldContent(true)
                }
            }
        }
    }

    if (showCloseDialog) {
        AlertDialog(
            onDismissRequest = { showCloseDialog = false },
            title = { Text(strings.closeAppTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.closeAppMessage) },
            dismissButton = {
                TextButton(
                    onClick = { showCloseDialog = false },
                    modifier = Modifier.testTag("close_stay_button")
                ) {
                    Text(strings.stay, color = KadaiTheme.colors.filterCoffee)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCloseDialog = false
                        (context as? Activity)?.finish()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                    modifier = Modifier.testTag("close_confirm_button")
                ) {
                    Text(strings.close)
                }
            }
        )
    }

    if (showReportsPinDialog) {
        val expectedPinHash = snapshot.profile?.settingsPinHash.orEmpty()
        OwnerPinGuardDialog(
            strings = strings,
            onVerifyPin = { input -> viewModel.verifySettingsPin(input, expectedPinHash) },
            onSuccess = {
                showReportsPinDialog = false
                viewModel.unlockSettings()
                onSelectTab(TopTab.SALES)
            },
            onDismiss = { showReportsPinDialog = false }
        )
    }
}

@Composable
internal fun SyncStatusPill(
    viewModel: MainViewModel,
    strings: UiStrings,
    onClick: () -> Unit
) {
    val hasPendingWrites by viewModel.hasPendingWrites.collectAsStateWithLifecycle()
    val pendingSyncOrders by viewModel.pendingSyncOrders.collectAsStateWithLifecycle()
    val pendingSyncTickets by viewModel.pendingSyncTickets.collectAsStateWithLifecycle()
    val isCloudSyncing by viewModel.isCloudSyncing.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    val pendingCount = pendingSyncOrders.size + pendingSyncTickets.size
    val hasNeedsAttention = isOnline && !isCloudSyncing && (
        pendingSyncOrders.any {
            it.resolvedSyncState == OrderSyncState.NEEDS_ATTENTION ||
                it.resolvedSyncState == OrderSyncState.NON_TRANSIENT_ERROR
        } || pendingSyncTickets.any {
            it.syncState == OrderSyncState.NEEDS_ATTENTION ||
                it.syncState == OrderSyncState.NON_TRANSIENT_ERROR
        }
    )
    val isSynced = isOnline && !hasPendingWrites && pendingCount == 0 && !isCloudSyncing
    val icon = when {
        hasNeedsAttention -> AppIcons.ErrorOutline
        isSynced -> AppIcons.CloudDone
        isOnline -> AppIcons.Sync
        else -> AppIcons.CloudOff
    }
    val statusDescription = when {
        hasNeedsAttention -> strings.syncStatusNeedsAttention
        isSynced -> strings.syncedStatusLabel
        isOnline -> strings.syncingChangesLabel
        else -> strings.pendingSyncStatusLabel
    }
    val pillBackground = when {
        hasNeedsAttention -> KadaiTheme.colors.chilliSoft
        isSynced -> KadaiTheme.colors.bananaLeafSoft
        else -> KadaiTheme.colors.turmericSoft
    }
    val iconTint = when {
        hasNeedsAttention -> KadaiTheme.colors.chilli
        isSynced -> KadaiTheme.colors.bananaLeaf
        else -> KadaiTheme.colors.filterCoffee
    }
    val labelText = when {
        hasNeedsAttention -> "Sync paused"
        isOnline -> "Syncing"
        else -> "Offline"
    }
    Surface(
        shape = CircleShape,
        color = pillBackground,
        modifier = Modifier
            .padding(end = 6.dp)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(enabled = !isSynced, onClick = onClick)
            .testTag("topbar_sync_status_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = statusDescription,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            if (!isSynced) {
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hasNeedsAttention) KadaiTheme.colors.chilli else KadaiTheme.colors.filterCoffee,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DrawerMenuContent(
    ownerName: String,
    restaurantName: String,
    mobileNumber: String,
    currentTab: TopTab,
    strings: UiStrings,
    onSelectTab: (TopTab) -> Unit,
    showNewOrderAction: Boolean = false,
    onOpenNewOrder: () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxHeight()) {
        Surface(
            color = KadaiTheme.colors.bananaLeafHeader,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_app_logo),
                    contentDescription = strings.appTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = restaurantName,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (ownerName.isNotBlank()) {
                    Text(
                        text = ownerName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (mobileNumber.isNotBlank()) {
                    Text(
                        text = mobileNumber,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (showNewOrderAction) {
            Button(
                onClick = onOpenNewOrder,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = KadaiTheme.colors.turmeric,
                    contentColor = KadaiTheme.colors.onTurmeric
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(48.dp)
                    .testTag("drawer_new_order")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.newOrder, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
        }

        DrawerItem(
            selected = currentTab == TopTab.HOME,
            icon = Icons.Rounded.Home,
            label = strings.navHome,
            tag = "drawer_home",
            onClick = { onSelectTab(TopTab.HOME) }
        )
        DrawerItem(
            selected = currentTab == TopTab.ORDERS,
            icon = AppIcons.ReceiptLong,
            label = strings.navOrders,
            tag = "drawer_orders",
            onClick = { onSelectTab(TopTab.ORDERS) }
        )
        DrawerItem(
            selected = currentTab == TopTab.SALES,
            icon = AppIcons.BarChart,
            label = strings.navSales,
            tag = "drawer_sales",
            onClick = { onSelectTab(TopTab.SALES) }
        )
        DrawerItem(
            selected = currentTab == TopTab.SETTINGS,
            icon = Icons.Rounded.Settings,
            label = strings.navSettings,
            tag = "drawer_settings",
            onClick = { onSelectTab(TopTab.SETTINGS) }
        )

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun DrawerItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        selected = selected,
        onClick = onClick,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null
            )
        },
        label = {
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        },
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = KadaiTheme.colors.bananaLeafSoft,
            selectedIconColor = KadaiTheme.colors.bananaLeaf,
            selectedTextColor = KadaiTheme.colors.bananaLeaf,
            unselectedIconColor = KadaiTheme.colors.filterCoffeeMuted,
            unselectedTextColor = KadaiTheme.colors.filterCoffee
        ),
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .testTag(tag)
    )
}

@Composable
private fun RailItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    NavigationRailItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(imageVector = icon, contentDescription = label) },
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        colors = NavigationRailItemDefaults.colors(
            selectedIconColor = KadaiTheme.colors.bananaLeaf,
            selectedTextColor = KadaiTheme.colors.bananaLeaf,
            indicatorColor = KadaiTheme.colors.bananaLeafSoft,
            unselectedIconColor = KadaiTheme.colors.filterCoffeeMuted,
            unselectedTextColor = KadaiTheme.colors.filterCoffee
        ),
        modifier = Modifier.testTag(tag)
    )
}

@Composable
private fun OfflineSecurityVerificationGate(
    strings: UiStrings,
    onRetry: () -> Unit,
    onSwitchAccount: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KadaiTheme.colors.kolamWhite)
            .systemBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag("security_verify_offline_card"),
            shape = MaterialTheme.shapes.large,
            color = KadaiTheme.colors.surfaceWhite,
            border = BorderStroke(1.dp, KadaiTheme.colors.steel),
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = KadaiTheme.colors.bananaLeafSoft,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = strings.securityVerifyOfflineTitle,
                            tint = KadaiTheme.colors.bananaLeaf,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = strings.securityVerifyOfflineTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = KadaiTheme.colors.filterCoffee,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = strings.securityVerifyOfflineBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KadaiTheme.colors.filterCoffeeMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onRetry,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KadaiTheme.colors.bananaLeaf,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("retry_verification_button")
                ) {
                    Text(
                        text = strings.retryVerificationButton,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onSwitchAccount,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("offline_gate_switch_account_button")
                ) {
                    Text(
                        text = strings.switchAccountSignOut,
                        color = KadaiTheme.colors.filterCoffee,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

