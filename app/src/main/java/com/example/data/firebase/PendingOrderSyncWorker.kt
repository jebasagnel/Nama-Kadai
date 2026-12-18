package com.example.data.firebase

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import com.example.data.local.KadaiLocalDatabase
import com.example.data.repository.RestaurantRepository
import com.example.widget.KadaiWidgetUpdater
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

enum class WorkerSyncOutcome {
    SUCCESS,
    RETRY
}

object PendingOrderSyncExecution {
    const val DEFAULT_BATCH_SIZE = OrderReplaySyncEngine.DEFAULT_BATCH_SIZE
    const val MAX_BATCHES_PER_RUN = 5

    suspend fun runBoundedReplay(
        batchSize: Int = DEFAULT_BATCH_SIZE,
        maxBatches: Int = MAX_BATCHES_PER_RUN,
        replayExecutor: suspend (Int) -> ReplaySyncResult
    ): WorkerSyncOutcome {
        return try {
            var batchesRun = 0
            while (batchesRun < maxBatches) {
                val outcome = replayExecutor(batchSize)
                batchesRun++
                when {
                    outcome.unauthenticated -> return WorkerSyncOutcome.SUCCESS
                    outcome.permissionDenied -> return WorkerSyncOutcome.SUCCESS
                    outcome.transientFailureCount > 0 -> return WorkerSyncOutcome.RETRY
                    outcome.remainingPendingCount <= 0 -> return WorkerSyncOutcome.SUCCESS
                    outcome.attemptedCount == 0 -> return WorkerSyncOutcome.SUCCESS
                    outcome.syncedCount == 0 -> return WorkerSyncOutcome.SUCCESS
                }
            }
            WorkerSyncOutcome.RETRY
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            WorkerSyncOutcome.RETRY
        }
    }
}

class PendingOrderSyncWorker internal constructor(
    appContext: Context,
    params: WorkerParameters,
    private val replayExecutor: suspend (Int) -> ReplaySyncResult
) : CoroutineWorker(appContext, params) {

    constructor(appContext: Context, params: WorkerParameters) : this(
        appContext = appContext,
        params = params,
        replayExecutor = { batchSize ->
            val dao = KadaiLocalDatabase.getInstance(appContext).orderRecordDao()
            RestaurantRepository(appContext).replayPendingOrders(
                orderRecordDao = dao,
                batchSize = batchSize
            )
        }
    )

    override suspend fun doWork(): Result {
        val outcome = PendingOrderSyncExecution.runBoundedReplay(
            batchSize = DEFAULT_BATCH_SIZE,
            maxBatches = MAX_BATCHES_PER_RUN,
            replayExecutor = replayExecutor
        )
        KadaiWidgetUpdater.refreshAllBlocking(applicationContext)
        return when (outcome) {
            WorkerSyncOutcome.SUCCESS -> Result.success()
            WorkerSyncOutcome.RETRY -> Result.retry()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "kadai_pending_order_sync"
        const val DEFAULT_BATCH_SIZE = PendingOrderSyncExecution.DEFAULT_BATCH_SIZE
        const val MAX_BATCHES_PER_RUN = PendingOrderSyncExecution.MAX_BATCHES_PER_RUN
    }
}

object PendingOrderSyncScheduler {
    const val UNIQUE_WORK_NAME = PendingOrderSyncWorker.UNIQUE_WORK_NAME
    val WORK_POLICY = ExistingWorkPolicy.KEEP
    val REQUIRED_NETWORK_TYPE = NetworkType.CONNECTED
    val BACKOFF_POLICY = BackoffPolicy.EXPONENTIAL

    fun buildWorkRequest(
        backoffDelayMillis: Long = WorkRequest.MIN_BACKOFF_MILLIS
    ): OneTimeWorkRequest {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(REQUIRED_NETWORK_TYPE)
            .build()
        return OneTimeWorkRequestBuilder<PendingOrderSyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(
                BACKOFF_POLICY,
                backoffDelayMillis.coerceAtLeast(WorkRequest.MIN_BACKOFF_MILLIS),
                TimeUnit.MILLISECONDS
            )
            .build()
    }

    fun enqueue(context: Context) {
        enqueue(WorkManager.getInstance(context.applicationContext))
    }

    fun enqueue(workManager: WorkManager) {
        runCatching {
            workManager.enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                WORK_POLICY,
                buildWorkRequest()
            )
        }
    }
}
