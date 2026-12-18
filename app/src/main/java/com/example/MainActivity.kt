package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Display
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.metrics.performance.JankStats
import androidx.metrics.performance.PerformanceMetricsState
import com.example.notifications.SmartShiftNotificationHelper
import com.example.ui.navigation.KadaiOrderApp
import com.example.widget.KadaiWidgetRoutes

class MainActivity : FragmentActivity() {

    private var jankStats: JankStats? = null
    private var pendingDeepLinkTab by mutableStateOf<String?>(null)
    private var pendingWidgetRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            window.decorView.defaultFocusHighlightEnabled = false
        }
        configureMaxRefreshRate()
        pendingDeepLinkTab = intent?.getStringExtra(SmartShiftNotificationHelper.EXTRA_DEEP_LINK_TAB)
        pendingWidgetRoute = intent?.getStringExtra(KadaiWidgetRoutes.EXTRA_WIDGET_ROUTE)
        setContent {
            KadaiOrderApp(
                deepLinkTab = pendingDeepLinkTab,
                onConsumeDeepLinkTab = { pendingDeepLinkTab = null },
                widgetRoute = pendingWidgetRoute,
                onConsumeWidgetRoute = { pendingWidgetRoute = null }
            )
        }
        setupJankStats()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val tabExtra = intent.getStringExtra(SmartShiftNotificationHelper.EXTRA_DEEP_LINK_TAB)
        if (!tabExtra.isNullOrBlank()) {
            pendingDeepLinkTab = tabExtra
        }
        val widgetExtra = intent.getStringExtra(KadaiWidgetRoutes.EXTRA_WIDGET_ROUTE)
        if (!widgetExtra.isNullOrBlank()) {
            pendingWidgetRoute = widgetExtra
        }
    }

    override fun onResume() {
        super.onResume()
        jankStats?.isTrackingEnabled = true
    }

    override fun onPause() {
        jankStats?.isTrackingEnabled = false
        super.onPause()
    }

    private fun setupJankStats() {
        runCatching {
            val metricsStateHolder = PerformanceMetricsState.getHolderForHierarchy(window.decorView)
            metricsStateHolder.state?.putState("Activity", "MainActivity")
            jankStats = JankStats.createAndTrack(window) { frameData ->
                if (frameData.isJank && BuildConfig.DEBUG) {
                    val uiMs = frameData.frameDurationUiNanos / 1_000_000L
                    Log.d("KadaiJank", "Jank frame (${uiMs}ms) states=${frameData.states}")
                }
            }
        }
    }

    /**
     * Selects the highest refresh rate mode available at the active display resolution
     * so 60Hz devices stay at 60 FPS and 90/120Hz+ devices run at their native max FPS.
     */
    private fun configureMaxRefreshRate() {
        runCatching {
            val activeDisplay: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            }
            val currentMode = activeDisplay?.mode ?: return
            val bestMode = activeDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: currentMode

            val params = window.attributes
            params.preferredDisplayModeId = bestMode.modeId
            params.preferredRefreshRate = bestMode.refreshRate
            window.attributes = params
        }
    }
}
