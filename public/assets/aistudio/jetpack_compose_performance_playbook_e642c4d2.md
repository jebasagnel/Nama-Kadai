# Non-Disruptive Jetpack Compose Performance Playbook (`skill.md`)
> **Target Framework:** Jetpack Compose (Kotlin / Android) + Firebase Firestore  
> **Objective:** Eliminate slow, overlapping page transitions and UI lag (60–120 FPS) **without altering existing business logic, Firestore sync/isolation, data models, or system/OS settings.**

---

## 🛡️ Non-Disruptive Optimization Principles

When optimizing **Nama-Kadai Order Assist**, all changes must be **drop-in and zero-risk**:
1. **Zero Business Logic Mutation:** Do not alter ViewModel billing math, Firestore `users/{uid}` paths, offline caching, or authentication flows.
2. **Zero System / Extra Module Overhead:** No OS-level changes, no extra `:benchmark` modules, and no risky mutable collection overrides.
3. **Phase-Level Offloading & Opaque Surfaces:** Eliminate visual page overlap during transitions and shift animated reads out of the **Composition phase** into **Draw/Layout phases**.

---

## 🧭 Optimization 1: Crisp, Non-Overlapping Navigation (`NavHost`)

Slow or "overlapping" transitions happen when default crossfades (`fadeIn` + `fadeOut`) render transparent screens on top of each other, or when rapid double-taps trigger stacked navigation events.

### 1.1 Solid Opaque Root Surfaces (Stops Visual Overlap)
* **Impact:** Guarantees the incoming screen cleanly covers the outgoing screen with zero ghosting or bleed-through.
* **Risk:** **Zero.**

```kotlin
// ✅ Wrap every screen root in an opaque Surface
@Composable
fun OrdersScreen(...) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        // Screen content
    }
}
```

### 1.2 Fast Slide Transitions & Instant Tab Switches
* Use a snappy `160ms` horizontal slide for pushed detail screens, and `EnterTransition.None` / `ExitTransition.None` for bottom navigation tabs so tab switching feels instantaneous.

```kotlin
NavHost(
    navController = navController,
    startDestination = "home",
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
    // Define destinations
}
```

### 1.3 Prevent Double-Tap Overlapping Triggers
```kotlin
// ✅ Guard navigation calls so rapid taps never stack duplicate transitions
fun NavController.navigateSafely(route: String) {
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
        navigate(route) {
            launchSingleTop = true
        }
    }
}
```

---

## ⚡ Optimization 2: Phase Deferral for Smooth Animations

Reading animated `alpha` or `offset` values directly inside a Composable body forces Compose to re-execute the UI tree on every frame (60–120 times per second). Deferring those reads to the **Draw** or **Layout** phase keeps transitions butter-smooth.

### 2.1 Defer Alpha, Scale, & Rotation to Draw Phase (`graphicsLayer`)
```kotlin
// ❌ UNOPTIMIZED: Recomposes on every animation frame
val alpha by animateFloatAsState(targetValue = targetAlpha, label = "Alpha")
Box(modifier = Modifier.alpha(alpha))

// ✅ OPTIMIZED: Executes directly in the GPU Draw pass
val alpha by animateFloatAsState(targetValue = targetAlpha, label = "Alpha")
Box(
    modifier = Modifier.graphicsLayer {
        this.alpha = alpha
    }
)
```

### 2.2 Defer Position Offsets to Layout Phase (`IntOffset`)
```kotlin
// ❌ UNOPTIMIZED: Re-measures layout geometry on every frame
val offsetX by animateDpAsState(targetValue = targetOffset, label = "Offset")
Box(modifier = Modifier.offset(x = offsetX, y = 0.dp))

// ✅ OPTIMIZED: Evaluates position shift directly in Layout phase
val offsetXPx by animateIntAsState(targetValue = targetOffsetPx, label = "Offset")
Box(
    modifier = Modifier.offset {
        IntOffset(x = offsetXPx, y = 0)
    }
)
```

---

## 📜 Optimization 3: Smooth Lists, Filtering, & Scroll Thresholds

Menu grids, category tabs, and order histories must not rebuild rows or filter data on the main UI thread while a screen is sliding in.

### 3.1 Always Provide Stable Keys in `LazyColumn` / `LazyVerticalGrid`
```kotlin
// ✅ Stable keys prevent Compose from recreating unaffected rows
LazyColumn {
    items(
        items = orders,
        key = { order -> order.id }
    ) { order ->
        OrderRow(order = order)
    }
}
```

### 3.2 Filter Scroll Thresholds with `derivedStateOf`
```kotlin
// ✅ Recomposes strictly when boolean flips (true <-> false), not on every pixel
val showCompactHeader by remember {
    derivedStateOf { scrollState.firstVisibleItemIndex > 0 }
}
```

### 3.3 Memoize Derived Lists & Totals with `remember`
```kotlin
// ✅ Avoids re-filtering menu items on unrelated UI recompositions
val filteredItems = remember(menuItems, selectedCategoryId, searchQuery) {
    menuItems.filter { item ->
        (selectedCategoryId == null || item.categoryId == selectedCategoryId) &&
            item.name.contains(searchQuery, ignoreCase = true)
    }
}
```

---

## 🔒 Optimization 4: Safe Lifecycle State Collection & Off-Main-Thread Work

Keep Firestore real-time listeners and offline sync untouched in the repository/ViewModel layer, while ensuring the UI pauses active state collection when screens are off-screen.

### 4.1 Drop-in Replacement: `collectAsStateWithLifecycle()`
```kotlin
// ❌ UNOPTIMIZED: Continues collecting UI state when screen is stopped
val uiState by viewModel.uiState.collectAsState()

// ✅ OPTIMIZED: Pauses UI collection on STOPPED and resumes on STARTED
val uiState by viewModel.uiState.collectAsStateWithLifecycle()
```

### 4.2 Keep Heavy Sorting & Billing Math Off the UI Thread
* Run heavy list sorting, CSV/report generation, and order aggregations inside `viewModelScope.launch(Dispatchers.Default)` (and local I/O on `Dispatchers.IO`) so the main UI thread stays dedicated to rendering smooth 60fps transitions.

---

## 📋 Implementation Checklist

| Optimization Step | Implementation Method | Impact & Safety |
| :--- | :--- | :--- |
| **Stop Page Overlap** | Opaque `Surface(color = MaterialTheme.colorScheme.background)` on all screen roots | Eliminates transparent ghosting (**Zero risk**) |
| **Snappy Transitions** | `160ms` slide in `NavHost`, `None` for bottom tabs, `navigateSafely` guard | Instant feel, prevents double-tap stacking (**Zero risk**) |
| **Animation Deferral** | `graphicsLayer { ... }` & `IntOffset` lambdas | Bypasses Composition phase (**Zero risk**) |
| **List & Scroll Speed** | Stable `key` in Lazy lists, `derivedStateOf`, `remember(...)` | Smooth scrolling & transitions (**Zero risk**) |
| **Lifecycle Collection** | `collectAsStateWithLifecycle()` + `Dispatchers.Default` for heavy math | Prevents background UI work (**Zero risk**) |