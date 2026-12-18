package com.example.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        KadaiWidgetUpdater.refreshAllBlocking(applicationContext)
        return Result.success()
    }
}

object KadaiWidgetUpdater {
    private const val PERIODIC_WORK_NAME = "kadai_widget_periodic_refresh"
    private val updateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        updateScope.launch {
            refreshAllBlocking(appContext)
        }
    }

    suspend fun refreshAllBlocking(context: Context) {
        val appContext = context.applicationContext
        try {
            QuickBillWidget().updateAll(appContext)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
        try {
            SalesPulseWidget().updateAll(appContext)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
        try {
            ActiveFloorWidget().updateAll(appContext)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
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
