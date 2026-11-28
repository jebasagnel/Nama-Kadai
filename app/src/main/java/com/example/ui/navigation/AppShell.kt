package com.example.ui.navigation

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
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
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.RestaurantProfile
import com.example.data.repository.RestaurantRepository
import com.example.i18n.AppStrings
import com.example.i18n.UiStrings
import com.example.ui.AppUiState
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.ErrorStateView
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
import com.example.util.BackgroundLockGuard
import com.example.util.BiometricHelper
import com.example.util.BusinessDayUtils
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

@Composable
fun KadaiOrderApp(
    onRegisterBackgroundLock: (() -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var authLanguage by rememberSaveable { mutableStateOf(AppLanguage.ENGLISH) }
    var showSplash by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        if (showSplash) {
            delay(680L)
            showSplash = false
        }
    }

    val rootLifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(rootLifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                BackgroundLockGuard.suppressNextStopLock = false
            }
        }
        rootLifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            rootLifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        val auth = Firebase.auth
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose {
            auth.removeAuthStateListener(listener)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val user = currentUser
        if (user == null) {
            DisposableEffect(Unit) {
                onRegisterBackgroundLock {}
                onDispose {}
            }
            KadaiOrderTheme(language = authLanguage) {
                AuthScreen(
                    selectedLanguage = authLanguage,
                    onLanguageSelected = { authLanguage = it },
                    onAuthSuccess = {
                        currentUser = Firebase.auth.currentUser
                    }
                )
            }
        } else {
            key(user.uid) {
                val connectivityObserver = remember(context) { ConnectivityObserver(context.applicationContext) }
                val viewModel: MainViewModel = viewModel(
                    key = user.uid,
                    factory = remember(user.uid, context) {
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
                )

                DisposableEffect(viewModel) {
                    onRegisterBackgroundLock { viewModel.onAppBackgrounded() }
                    onDispose { onRegisterBackgroundLock {} }
                }

                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
                val isSettingsUnlocked by viewModel.isSettingsUnlocked.collectAsStateWithLifecycle()
                val isAppLocked by viewModel.isAppLocked.collectAsStateWithLifecycle()
                val localLanguageOverride by viewModel.localLanguageOverride.collectAsStateWithLifecycle()

                val activeLanguage = (uiState as? AppUiState.Success)?.data?.profile?.appLanguage
                    ?: localLanguageOverride
                    ?: authLanguage
                val strings = remember(activeLanguage) { AppStrings.get(activeLanguage) }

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
                                        onRetry = { viewModel.retry() }
                                    )
                                }
                            }
                        }

                        is AppUiState.Success -> {
                            val snapshot = state.data
                            val profile = snapshot.profile
                            LaunchedEffect(profile?.effectiveAppLockEnabled, profile?.setupCompleted) {
                                viewModel.initializeAppLockIfNeeded(profile)
                            }
                            if (profile == null || !profile.setupCompleted) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    GuidedSetupScreen(
                                        snapshot = snapshot,
                                        defaultOwnerName = user.displayName.orEmpty(),
                                        initialLanguage = activeLanguage,
                                        viewModel = viewModel
                                    )
                                }
                            } else {
                                val appLockActive = isAppLocked && profile.effectiveAppLockEnabled
                                Box(modifier = Modifier.fillMaxSize()) {
                                    AuthenticatedNavRoot(
                                        snapshot = snapshot,
                                        strings = strings,
                                        isOnline = isOnline,
                                        isSettingsUnlocked = isSettingsUnlocked,
                                        isAppLocked = appLockActive,
                                        viewModel = viewModel,
                                        onLogOut = {
                                            viewModel.lockSettings()
                                            signOut(credentialManager, scope) {
                                                currentUser = null
                                            }
                                        }
                                    )

                                    if (appLockActive) {
                                        AppLockOverlay(
                                            profile = profile,
                                            strings = strings,
                                            isSplashVisible = showSplash,
                                            onUnlocked = { viewModel.unlockApp() },
                                            onLogOut = {
                                                viewModel.unlockApp()
                                                viewModel.lockSettings()
                                                signOut(credentialManager, scope) {
                                                    currentUser = null
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(280))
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
        targetValue = if (started) 1f else 0.82f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "splashScale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 360),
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
                .scale(logoScale)
                .alpha(contentAlpha)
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
private fun AppLockOverlay(
    profile: RestaurantProfile,
    strings: UiStrings,
    isSplashVisible: Boolean,
    onUnlocked: () -> Unit,
    onLogOut: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val biometricAvailable = remember(context) { BiometricHelper.isBiometricAvailable(context) }
    val canUseBiometric = biometricAvailable && profile.biometricEnabled
    val hasPasscode = profile.settingsPinHash.isNotBlank()

    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    var hasPromptedThisCycle by remember { mutableStateOf(false) }

    BackHandler(enabled = true) { /* Keep locked */ }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE -> isResumed = false
                Lifecycle.Event.ON_STOP -> {
                    isResumed = false
                    hasPromptedThisCycle = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(canUseBiometric, isResumed, isSplashVisible, hasPromptedThisCycle) {
        if (canUseBiometric && isResumed && !isSplashVisible && !hasPromptedThisCycle) {
            hasPromptedThisCycle = true
            BiometricHelper.showBiometricPrompt(
                context = context,
                title = strings.biometricPromptTitle,
                subtitle = strings.biometricPromptSubtitle,
                negativeButtonText = if (hasPasscode) strings.biometricUsePasscode else strings.cancel,
                onSuccess = onUnlocked,
                onError = { errorMsg = it }
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KolamWhite)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = SurfaceWhite,
            border = BorderStroke(1.dp, Steel),
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_app_logo),
                    contentDescription = strings.appTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                )
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = BananaLeaf, modifier = Modifier.size(28.dp))
                Text(
                    text = profile.restaurantName.ifBlank { strings.appLockedTitle },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = FilterCoffee,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.appLockedPrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = FilterCoffeeMuted,
                    textAlign = TextAlign.Center
                )

                if (canUseBiometric) {
                    Button(
                        onClick = {
                            BiometricHelper.showBiometricPrompt(
                                context = context,
                                title = strings.biometricPromptTitle,
                                subtitle = strings.biometricPromptSubtitle,
                                negativeButtonText = if (hasPasscode) strings.biometricUsePasscode else strings.cancel,
                                onSuccess = onUnlocked,
                                onError = { errorMsg = it }
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("app_lock_fingerprint_button")
                    ) {
                        Icon(AppIcons.Fingerprint, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.unlockWithFingerprint)
                    }
                }

                if (hasPasscode) {
                    PasscodeTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it; errorMsg = null },
                        label = strings.enterPasscodeLabel,
                        strings = strings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_lock_passcode_input")
                    )
                    Button(
                        onClick = {
                            if (BusinessDayUtils.hashPin(pinInput) == profile.settingsPinHash) {
                                onUnlocked()
                            } else {
                                errorMsg = strings.wrongPasscodeError
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("app_lock_unlock_button")
                    ) {
                        Text(strings.unlockButton)
                    }
                } else if (!canUseBiometric) {
                    Button(
                        onClick = onUnlocked,
                        colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.unlockButton)
                    }
                }

                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), color = Chilli, style = MaterialTheme.typography.bodyMedium)
                }

                TextButton(onClick = onLogOut) {
                    Text(strings.navLogOut, color = Chilli)
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedNavRoot(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    isOnline: Boolean,
    isSettingsUnlocked: Boolean,
    isAppLocked: Boolean,
    viewModel: MainViewModel,
    onLogOut: () -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var currentTab by rememberSaveable { mutableStateOf(TopTab.HOME) }
    var ordersCompletedTab by rememberSaveable { mutableStateOf(false) }
    var selectedOrderId by rememberSaveable { mutableStateOf<String?>(null) }

    val navigateTab: (TopTab) -> Unit = { next ->
        if (currentTab == TopTab.SETTINGS && next != TopTab.SETTINGS) {
            viewModel.lockSettings()
        }
        currentTab = next
    }

    NavHost(
        navController = navController,
        startDestination = ROUTE_SHELL
    ) {
        composable(ROUTE_SHELL) {
            AdaptiveMainShell(
                snapshot = snapshot,
                strings = strings,
                isOnline = isOnline,
                currentTab = currentTab,
                ordersCompletedTab = ordersCompletedTab,
                selectedOrderId = selectedOrderId,
                isSettingsUnlocked = isSettingsUnlocked,
                isAppLocked = isAppLocked,
                snackbarHostState = snackbarHostState,
                viewModel = viewModel,
                onSelectTab = navigateTab,
                onOpenNewOrder = {
                    if (currentTab == TopTab.SETTINGS) viewModel.lockSettings()
                    navController.navigate(ROUTE_NEW_ORDER)
                },
                onOpenOrders = { completed, orderId ->
                    if (currentTab == TopTab.SETTINGS) viewModel.lockSettings()
                    ordersCompletedTab = completed
                    selectedOrderId = orderId
                    currentTab = TopTab.ORDERS
                },
                onSelectOrder = { selectedOrderId = it },
                onOpenPayment = { orderId ->
                    navController.navigate("payment/$orderId")
                },
                onShowMessage = { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                },
                onLogOut = onLogOut
            )
        }

        composable(ROUTE_NEW_ORDER) {
            Column(modifier = Modifier.fillMaxSize()) {
                NewOrderScreen(
                    snapshot = snapshot,
                    strings = strings,
                    viewModel = viewModel,
                    onOpenSettings = {
                        navController.popBackStack()
                        currentTab = TopTab.SETTINGS
                    },
                    onOrderSaved = {
                        navController.popBackStack()
                        currentTab = TopTab.HOME
                        scope.launch { snackbarHostState.showSnackbar(strings.orderSavedMsg) }
                    },
                    onExit = {
                        navController.popBackStack()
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
            if (order == null) {
                navController.popBackStack()
            } else {
                PaymentScreen(
                    order = order,
                    snapshot = snapshot,
                    strings = strings,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onDoneToHome = {
                        navController.popBackStack()
                        selectedOrderId = null
                        currentTab = TopTab.HOME
                    }
                )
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
    isAppLocked: Boolean,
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
                        Crossfade(
                            targetState = currentTab,
                            animationSpec = tween(durationMillis = 200),
                            label = "mainTabCrossfade"
                        ) { tab ->
                            when (tab) {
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
                                        isAppLocked = isAppLocked,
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
                        Spacer(Modifier.height(16.dp))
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
