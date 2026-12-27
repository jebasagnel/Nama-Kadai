package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class WidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        if (!KadaiWidgetUpdater.hasPinnedWidgets(applicationContext)) {
            return Result.success()
        }
        KadaiWidgetUpdater.refreshAllBlocking(applicationContext)
        return Result.success()
    }
}

object KadaiWidgetUpdater {
    private const val PERIODIC_WORK_NAME = "kadai_widget_periodic_refresh"
    private val updateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshMutex = Mutex()
    private val isRefreshing = AtomicBoolean(false)
    private val pendingRerun = AtomicBoolean(false)

    fun hasPinnedWidgets(context: Context): Boolean {
        val appContext = context.applicationContext
        val manager = runCatching { AppWidgetManager.getInstance(appContext) }.getOrNull() ?: return false
        return hasPinnedInstances(manager, appContext, QuickBillWidgetReceiver::class.java) ||
            hasPinnedInstances(manager, appContext, SalesPulseWidgetReceiver::class.java) ||
            hasPinnedInstances(manager, appContext, ActiveFloorWidgetReceiver::class.java) ||
            hasPinnedInstances(manager, appContext, KitchenQueueWidgetReceiver::class.java)
    }

    private fun hasPinnedInstances(
        manager: AppWidgetManager?,
        appContext: Context,
        receiverClass: Class<*>
    ): Boolean {
        if (manager == null) return false
        return runCatching {
            manager.getAppWidgetIds(ComponentName(appContext, receiverClass)).isNotEmpty()
        }.getOrDefault(false)
    }

    /**
     * Coalesces rapid back-to-back refresh triggers (e.g., order save + snapshot sync)
     * into serialized background updates without launching overlapping Glance sessions.
     */
    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        pendingRerun.set(true)
        if (!isRefreshing.compareAndSet(false, true)) {
            return
        }
        updateScope.launch {
            try {
                while (pendingRerun.getAndSet(false)) {
                    refreshAllBlocking(appContext)
                }
            } finally {
                isRefreshing.set(false)
                if (pendingRerun.get()) {
                    refreshAll(appContext)
                }
            }
        }
    }

    suspend fun refreshAllBlocking(context: Context) {
        val appContext = context.applicationContext
        refreshMutex.withLock {
            val manager = runCatching { AppWidgetManager.getInstance(appContext) }.getOrNull()
            if (hasPinnedInstances(manager, appContext, QuickBillWidgetReceiver::class.java)) {
                try {
                    QuickBillWidget().updateAll(appContext)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
            if (hasPinnedInstances(manager, appContext, SalesPulseWidgetReceiver::class.java)) {
                try {
                    SalesPulseWidget().updateAll(appContext)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
            if (hasPinnedInstances(manager, appContext, ActiveFloorWidgetReceiver::class.java)) {
                try {
                    ActiveFloorWidget().updateAll(appContext)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
            if (hasPinnedInstances(manager, appContext, KitchenQueueWidgetReceiver::class.java)) {
                try {
                    KitchenQueueWidget().updateAll(appContext)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
        }
    }

    fun schedulePeriodicRefresh(context: Context) {
        val appContext = context.applicationContext
        runCatching {
            val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(
                30L,
                TimeUnit.MINUTES
            ).build()
            WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
