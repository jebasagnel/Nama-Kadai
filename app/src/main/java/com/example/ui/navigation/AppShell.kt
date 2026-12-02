package com.example.ui.navigation

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.data.model.AppLanguage
import com.example.data.repository.RestaurantRepository
import com.example.data.repository.ReturningSecurityPrefs
import com.example.util.ImageUtils
import com.example.i18n.AppStrings
import com.example.i18n.UiStrings
import com.example.security.AppSettingsSessionManager
import com.example.security.PinSecurity
import com.example.security.SessionGateViewModel
import com.example.ui.AppUiState
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.ReturningAuthAccount
import com.example.ui.auth.signOut
import com.example.ui.components.ErrorStateView
import com.example.ui.components.FloatingPillBottomBar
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
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.BananaLeafSoft
import com.example.ui.theme.Chilli
import com.example.ui.theme.FilterCoffee
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.KadaiOrderTheme
import com.example.ui.theme.KolamWhite
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Turmeric
import com.example.util.ConnectivityObserver
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class TopTab {
    HOME, ORDERS, SALES, SETTINGS
}

private const val ROUTE_SHELL = "shell"
private const val ROUTE_NEW_ORDER = "new_order"
private const val ROUTE_PAYMENT = "payment/{orderId}"

private fun NavController.navigateSafely(route: String) {
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
        navigate(route) {
            launchSingleTop = true
        }
    }
}

private fun NavController.popBackStackSafely() {
    if (currentBackStackEntry?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.STARTED) == true) {
        popBackStack()
    }
}

@Composable
fun KadaiOrderApp(
    sessionGateViewModel: SessionGateViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val isSessionUnlocked by sessionGateViewModel.isSessionUnlocked.collectAsStateWithLifecycle()
    val pendingPasswordResetPrompt by sessionGateViewModel.pendingPasswordResetPrompt.collectAsStateWithLifecycle()
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isAuthStateResolved by remember { mutableStateOf(false) }
    var returningPrefs by remember { mutableStateOf<ReturningSecurityPrefs?>(null) }
    var isReturningPrefsResolved by remember { mutableStateOf(false) }
    var readyUid by remember { mutableStateOf<String?>(null) }
    var isLoggingOut by remember { mutableStateOf(false) }
    var isSwitchingAccount by remember { mutableStateOf(false) }
    var authLanguage by rememberSaveable { mutableStateOf(AppLanguage.ENGLISH) }
    var minSplashElapsed by remember { mutableStateOf(false) }

    val showSplash = !isAuthStateResolved ||
        !minSplashElapsed ||
        (currentUser != null && !isSessionUnlocked && !isReturningPrefsResolved)

    LaunchedEffect(Unit) {
        delay(220L)
        minSplashElapsed = true
    }

    LaunchedEffect(Unit) {
        delay(1500L)
        if (!isAuthStateResolved) {
            currentUser = Firebase.auth.currentUser
            isAuthStateResolved = true
        }
    }

    DisposableEffect(Unit) {
        val auth = Firebase.auth
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            AppSettingsSessionManager.onAuthUidChanged(user?.uid)
            if (user == null) {
                readyUid = null
                returningPrefs = null
                isReturningPrefsResolved = false
                sessionGateViewModel.lockSession()
            }
            currentUser = user
            isAuthStateResolved = true
        }
        auth.addAuthStateListener(listener)
        onDispose {
            auth.removeAuthStateListener(listener)
        }
    }

    LaunchedEffect(currentUser?.uid, isAuthStateResolved, isSessionUnlocked) {
        val activeUser = currentUser
        if (isAuthStateResolved && activeUser != null && !isSessionUnlocked) {
            isReturningPrefsResolved = false
            AccountCacheManager.ensureIsolatedForUser(context.applicationContext, activeUser.uid)
            readyUid = activeUser.uid
            returningPrefs = RestaurantRepository(context.applicationContext)
                .fetchReturningUserSecurityPrefs(activeUser.uid)
            isReturningPrefsResolved = true
        } else if (activeUser == null) {
            returningPrefs = null
            isReturningPrefsResolved = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val user = currentUser
        if (!isAuthStateResolved) {
            KadaiOrderTheme(language = authLanguage) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {}
            }
        } else if (user == null) {
            KadaiOrderTheme(language = authLanguage) {
                AuthScreen(
                    selectedLanguage = authLanguage,
                    onLanguageSelected = { authLanguage = it },
                    onAuthSuccess = {
                        currentUser = Firebase.auth.currentUser
                        sessionGateViewModel.unlockSession()
                    }
                )
            }
        } else if (!isSessionUnlocked) {
            if (!isReturningPrefsResolved) {
                KadaiOrderTheme(language = authLanguage) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {}
                }
            } else {
                val prefs = returningPrefs ?: ReturningSecurityPrefs()
                val returningLanguage = if (prefs.hasProfile) prefs.language else authLanguage
                KadaiOrderTheme(language = returningLanguage) {
                    AuthScreen(
                        selectedLanguage = returningLanguage,
                        onLanguageSelected = { authLanguage = it },
                        onAuthSuccess = {
                            currentUser = Firebase.auth.currentUser
                            sessionGateViewModel.unlockSession()
                        },
                        returningAccount = ReturningAuthAccount(
                            uid = user.uid,
                            email = user.email.orEmpty()
                                .ifBlank { user.displayName.orEmpty().ifBlank { user.uid } },
                            settingsPinHash = prefs.settingsPinHash,
                            biometricEnabled = prefs.biometricEnabled
                        ),
                        isSplashVisible = showSplash,
                        isSwitchingAccount = isSwitchingAccount,
                        onReturningUnlocked = { promptPasswordReset ->
                            currentUser = Firebase.auth.currentUser
                            sessionGateViewModel.unlockSession(promptPasswordReset = promptPasswordReset)
                        },
                        onSwitchAccount = {
                            isSwitchingAccount = true
                            readyUid = null
                            returningPrefs = null
                            isReturningPrefsResolved = false
                            signOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                onBeforeFirebaseSignOut = {
                                    AccountCacheManager.teardownAndClearCache(context.applicationContext) {}
                                },
                                onSignOutComplete = {
                                    sessionGateViewModel.lockSession()
                                    isSwitchingAccount = false
                                    currentUser = null
                                }
                            )
                        }
                    )
                }
            }
        } else {
            LaunchedEffect(user.uid, isLoggingOut) {
                if (!isLoggingOut && readyUid != user.uid) {
                    AccountCacheManager.ensureIsolatedForUser(context.applicationContext, user.uid)
                    readyUid = user.uid
                }
            }

            if (isLoggingOut || readyUid != user.uid) {
                KadaiOrderTheme(language = authLanguage) {
                    Scaffold(containerColor = KolamWhite) { innerPadding ->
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
                key(user.uid) {
                    val sessionViewModelStore = remember(user.uid) { ViewModelStore() }
                    val connectivityObserver = remember(user.uid, context) {
                        ConnectivityObserver(context.applicationContext)
                    }
                    val factory = remember(user.uid, context) {
                        object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return MainViewModel(
                                    repository = RestaurantRepository(context.applicationContext),
                                    connectivityObserver = connectivityObserver,
                                    currentUserId = user.uid
                                ) as T
                            }
                        }
                    }
                    val viewModel: MainViewModel = remember(user.uid, sessionViewModelStore) {
                        ViewModelProvider(sessionViewModelStore, factory)[user.uid, MainViewModel::class.java]
                    }

                    DisposableEffect(user.uid, sessionViewModelStore) {
                        onDispose {
                            sessionViewModelStore.clear()
                            ImageUtils.clearMemoryCache()
                        }
                    }

                    LaunchedEffect(user.uid, viewModel) {
                        viewModel.onSessionStarted()
                    }

                    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
                    val isSettingsUnlocked by viewModel.isSettingsUnlocked.collectAsStateWithLifecycle()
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
                        isReturningPrefsResolved = false
                        signOut(
                            credentialManager = credentialManager,
                            scope = scope,
                            onBeforeFirebaseSignOut = {
                                AccountCacheManager.teardownAndClearCache(context.applicationContext) {
                                    sessionViewModelStore.clear()
                                }
                            },
                            onSignOutComplete = {
                                sessionGateViewModel.lockSession()
                                isLoggingOut = false
                                currentUser = null
                            }
                        )
                    }

                    val performLogout: () -> Unit = {
                        val hasPending = (uiState as? AppUiState.Success)?.data?.hasPendingWrites == true
                        if (hasPending) {
                            unsyncedLogoutError = null
                            showUnsyncedLogoutDialog = true
                        } else {
                            executeLogoutNow()
                        }
                    }

                    val lifecycleOwner = LocalLifecycleOwner.current
                    DisposableEffect(lifecycleOwner, viewModel) {
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_RESUME) {
                                viewModel.onAppForegrounded()
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(observer)
                        }
                    }

                    KadaiOrderTheme(language = activeLanguage) {
                    when (val state = uiState) {
                        is AppUiState.Loading -> {
                            Scaffold(containerColor = KolamWhite) { innerPadding ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    AnimatedVisibility(visible = !isOnline) {
                                        OfflineBanner(strings.offlineBanner)
                                    }
                                    SkeletonLoadingCards()
                                }
                            }
                        }

                        is AppUiState.Error -> {
                            Scaffold(containerColor = KolamWhite) { innerPadding ->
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
                                        message = state.message,
                                        retryLabel = strings.tryAgain,
                                        onRetry = { viewModel.retry() },
                                        secondaryLabel = strings.navLogOut,
                                        onSecondary = performLogout
                                    )
                                }
                            }
                        }

                        is AppUiState.Success -> {
                            val snapshot = state.data
                            val profile = snapshot.profile
                            if (profile == null && snapshot.isProfileFromCache) {
                                Scaffold(containerColor = KolamWhite) { innerPadding ->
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
                                                onSecondary = performLogout
                                            )
                                        }
                                    }
                                }
                            } else if (profile == null || !profile.setupCompleted) {
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    color = MaterialTheme.colorScheme.background
                                ) {
                                    GuidedSetupScreen(
                                        snapshot = snapshot,
                                        defaultOwnerName = user.displayName.orEmpty(),
                                        initialLanguage = activeLanguage,
                                        viewModel = viewModel
                                    )
                                }
                            } else {
                                AuthenticatedNavRoot(
                                    snapshot = snapshot,
                                    strings = strings,
                                    isOnline = isOnline,
                                    isSettingsUnlocked = isSettingsUnlocked,
                                    viewModel = viewModel,
                                    onLogOut = performLogout
                                )
                            }
                        }
                    }

                    if (showUnsyncedLogoutDialog) {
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
                                            color = Chilli,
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
                                    Text(strings.cancel, color = FilterCoffee)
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
                                            Text(strings.discardAndLogOut, color = Chilli)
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
                                            colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                                            modifier = Modifier.testTag("unsynced_logout_sync")
                                        ) {
                                            Text(strings.syncAndLogOut)
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = { executeLogoutNow() },
                                        colors = ButtonDefaults.buttonColors(containerColor = Chilli),
                                        modifier = Modifier.testTag("unsynced_logout_discard")
                                    ) {
                                        Text(strings.discardAndLogOut)
                                    }
                                }
                            }
                        )
                    }

                    if (pendingPasswordResetPrompt) {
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
                                            color = Chilli,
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
                                    Text(strings.skipForNow, color = FilterCoffee)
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
                                    colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                                    modifier = Modifier.testTag("save_reset_app_password_button")
                                ) {
                                    Text(strings.saveNewPassword)
                                }
                            }
                        )
                    }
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
            .background(KolamWhite)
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
                color = SurfaceWhite,
                border = BorderStroke(3.dp, BananaLeaf.copy(alpha = 0.25f)),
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
                color = FilterCoffee
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Turmeric)
            )
        }
    }
}

@Composable
private fun AuthenticatedNavRoot(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    isOnline: Boolean,
    isSettingsUnlocked: Boolean,
    viewModel: MainViewModel,
    onLogOut: () -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(viewModel) {
        viewModel.backgroundSyncErrors.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(TopTab.HOME) }
    var ordersCompletedTab by rememberSaveable { mutableStateOf(false) }
    var selectedOrderId by rememberSaveable { mutableStateOf<String?>(null) }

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
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                AdaptiveMainShell(
                    snapshot = snapshot,
                    strings = strings,
                    isOnline = isOnline,
                    currentTab = currentTab,
                    ordersCompletedTab = ordersCompletedTab,
                    selectedOrderId = selectedOrderId,
                    isSettingsUnlocked = isSettingsUnlocked,
                    snackbarHostState = snackbarHostState,
                    viewModel = viewModel,
                    onSelectTab = navigateTab,
                    onOpenNewOrder = {
                        navController.navigateSafely(ROUTE_NEW_ORDER)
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

        composable(ROUTE_NEW_ORDER) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                NewOrderScreen(
                    snapshot = snapshot,
                    strings = strings,
                    viewModel = viewModel,
                    onOpenSettings = {
                        navController.popBackStackSafely()
                        currentTab = TopTab.SETTINGS
                    },
                    onOrderSaved = {
                        navController.popBackStackSafely()
                        currentTab = TopTab.HOME
                        scope.launch { snackbarHostState.showSnackbar(strings.orderSavedMsg) }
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

        composable(
            route = ROUTE_PAYMENT,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
        ) { entry ->
            val orderId = entry.arguments?.getString("orderId").orEmpty()
            val order = snapshot.orders.firstOrNull { it.id == orderId }
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                if (order == null) {
                    LaunchedEffect(orderId) {
                        navController.popBackStackSafely()
                    }
                } else {
                    PaymentScreen(
                        order = order,
                        snapshot = snapshot,
                        strings = strings,
                        viewModel = viewModel,
                        onBack = { navController.popBackStackSafely() },
                        onDoneToHome = {
                            navController.popBackStackSafely()
                            selectedOrderId = null
                            currentTab = TopTab.HOME
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdaptiveMainShell(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    isOnline: Boolean,
    currentTab: TopTab,
    ordersCompletedTab: Boolean,
    selectedOrderId: String?,
    isSettingsUnlocked: Boolean,
    snackbarHostState: SnackbarHostState,
    viewModel: MainViewModel,
    onSelectTab: (TopTab) -> Unit,
    onOpenNewOrder: () -> Unit,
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

    BackHandler(enabled = currentTab != TopTab.HOME) {
        if (currentTab == TopTab.ORDERS && selectedOrderId != null) {
            onSelectOrder(null)
        } else {
            onSelectTab(TopTab.HOME)
        }
    }

    BackHandler(enabled = currentTab == TopTab.HOME) {
        showCloseDialog = true
    }

    val restaurantTitle = snapshot.profile?.restaurantName?.ifBlank { strings.appTitle } ?: strings.appTitle
    val ownerName = snapshot.profile?.ownerName.orEmpty()
    val mobileNumber = snapshot.profile?.mobileNumber.orEmpty()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val width = maxWidth

        val scaffoldContent: @Composable (showMenuButton: Boolean) -> Unit = { showMenuButton ->
            val showCompactBottomBar = showMenuButton && !(currentTab == TopTab.ORDERS && selectedOrderId != null)
            Scaffold(
                containerColor = KolamWhite,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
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
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = SurfaceWhite,
                            titleContentColor = FilterCoffee,
                            navigationIconContentColor = FilterCoffee
                        )
                    )
                },
                bottomBar = {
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
                            onSelectSales = { onSelectTab(TopTab.SALES) },
                            onSelectSettings = { onSelectTab(TopTab.SETTINGS) }
                        )
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    AnimatedVisibility(visible = !isOnline) {
                        OfflineBanner(strings.offlineBanner)
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (currentTab) {
                            TopTab.HOME -> {
                                HomeScreen(
                                    snapshot = snapshot,
                                    strings = strings,
                                    onOpenNewOrder = onOpenNewOrder,
                                    onOpenSales = { onSelectTab(TopTab.SALES) },
                                    onOpenOrdersTab = { completed -> onOpenOrders(completed, null) },
                                    onOpenOrderDetail = { orderId -> onOpenOrders(false, orderId) }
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
                                    isUnlocked = isSettingsUnlocked,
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

        when {
            width > 1200.dp -> {
                PermanentNavigationDrawer(
                    drawerContent = {
                        PermanentDrawerSheet(
                            drawerContainerColor = SurfaceWhite,
                            modifier = Modifier.width(280.dp)
                        ) {
                            DrawerMenuContent(
                                ownerName = ownerName,
                                restaurantName = restaurantTitle,
                                mobileNumber = mobileNumber,
                                currentTab = currentTab,
                                strings = strings,
                                onSelectTab = onSelectTab,
                                onLogOut = onLogOut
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
                        containerColor = SurfaceWhite,
                        contentColor = FilterCoffee,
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
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            onClick = onOpenNewOrder,
                            shape = CircleShape,
                            color = Turmeric,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("rail_new_order")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = strings.newOrder,
                                    tint = FilterCoffee
                                )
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
                            onClick = { onSelectTab(TopTab.SALES) }
                        )
                        RailItem(
                            selected = currentTab == TopTab.SETTINGS,
                            icon = Icons.Rounded.Settings,
                            label = strings.navSettings,
                            tag = "rail_settings",
                            onClick = { onSelectTab(TopTab.SETTINGS) }
                        )
                        Spacer(Modifier.weight(1f))
                        NavigationRailItem(
                            selected = false,
                            onClick = onLogOut,
                            icon = {
                                Icon(
                                    imageVector = AppIcons.Logout,
                                    contentDescription = strings.navLogOut,
                                    tint = Chilli
                                )
                            },
                            label = {
                                Text(
                                    text = strings.navLogOut,
                                    color = Chilli,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag("rail_logout")
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(Steel)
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
                            drawerContainerColor = SurfaceWhite,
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
                                    onSelectTab(tab)
                                },
                                onLogOut = {
                                    scope.launch { drawerState.close() }
                                    onLogOut()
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
                    Text(strings.stay, color = FilterCoffee)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCloseDialog = false
                        (context as? Activity)?.finish()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                    modifier = Modifier.testTag("close_confirm_button")
                ) {
                    Text(strings.close)
                }
            }
        )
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
    onLogOut: () -> Unit
) {
    Column(modifier = Modifier.fillMaxHeight()) {
        Surface(
            color = BananaLeaf,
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
        HorizontalDivider(color = Steel)
        Spacer(Modifier.height(6.dp))

        NavigationDrawerItem(
            selected = false,
            onClick = onLogOut,
            icon = {
                Icon(
                    imageVector = AppIcons.Logout,
                    contentDescription = null,
                    tint = Chilli
                )
            },
            label = {
                Text(
                    text = strings.navLogOut,
                    color = Chilli,
                    fontWeight = FontWeight.SemiBold
                )
            },
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .testTag("drawer_logout")
        )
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
            selectedContainerColor = BananaLeafSoft,
            selectedIconColor = BananaLeaf,
            selectedTextColor = BananaLeaf,
            unselectedIconColor = FilterCoffeeMuted,
            unselectedTextColor = FilterCoffee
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
            selectedIconColor = BananaLeaf,
            selectedTextColor = BananaLeaf,
            indicatorColor = BananaLeafSoft,
            unselectedIconColor = FilterCoffeeMuted,
            unselectedTextColor = FilterCoffee
        ),
        modifier = Modifier.testTag(tag)
    )
}
