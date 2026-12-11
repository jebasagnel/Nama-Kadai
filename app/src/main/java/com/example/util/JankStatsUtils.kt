package com.example.util

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalView
import androidx.metrics.performance.PerformanceMetricsState
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun rememberMetricsStateHolder(): PerformanceMetricsState.Holder? {
    val view = LocalView.current
    return remember(view) {
        runCatching { PerformanceMetricsState.getHolderForHierarchy(view) }.getOrNull()
    }
}

@Composable
fun TrackScreenJankState(
    screenName: String,
    activeOrdersCount: Int? = null
) {
    val metricsHolder = rememberMetricsStateHolder()

    DisposableEffect(metricsHolder, screenName) {
        val state = metricsHolder?.state
        state?.putState("Screen", screenName)
        onDispose {
            state?.removeState("Screen")
            state?.removeState("ActiveOrders")
        }
    }

    LaunchedEffect(metricsHolder, activeOrdersCount) {
        val state = metricsHolder?.state ?: return@LaunchedEffect
        if (activeOrdersCount != null) {
            state.putState("ActiveOrders", activeOrdersCount.toString())
        } else {
            state.removeState("ActiveOrders")
        }
    }
}

@Composable
fun TrackScrollJankState(
    scrollKey: String,
    listState: LazyListState
) {
    val metricsHolder = rememberMetricsStateHolder()

    LaunchedEffect(metricsHolder, listState, scrollKey) {
        val state = metricsHolder?.state ?: return@LaunchedEffect
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { isScrolling ->
                if (isScrolling) {
                    state.putState("Scroll", scrollKey)
                } else {
                    state.removeState("Scroll")
                }
            }
    }

    DisposableEffect(metricsHolder, scrollKey) {
        onDispose {
            metricsHolder?.state?.removeState("Scroll")
        }
    }
}

@Composable
fun TrackGridScrollJankState(
    scrollKey: String,
    gridState: LazyGridState
) {
    val metricsHolder = rememberMetricsStateHolder()

    LaunchedEffect(metricsHolder, gridState, scrollKey) {
        val state = metricsHolder?.state ?: return@LaunchedEffect
        snapshotFlow { gridState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { isScrolling ->
                if (isScrolling) {
                    state.putState("Scroll", scrollKey)
                } else {
                    state.removeState("Scroll")
                }
            }
    }

    DisposableEffect(metricsHolder, scrollKey) {
        onDispose {
            metricsHolder?.state?.removeState("Scroll")
        }
    }
}
