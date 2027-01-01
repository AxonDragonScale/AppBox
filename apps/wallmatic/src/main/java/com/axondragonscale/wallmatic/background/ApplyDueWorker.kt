package com.axondragonscale.wallmatic.background

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.axondragonscale.commons.catchingSuspend
import com.axondragonscale.commons.logW
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Runs the due cycle off the broadcast receiver's main thread in a process-durable job. */
class ApplyDueWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {

    companion object {
        const val WORK_NAME = "wallpaper_apply_due"
        private const val TAG = "ApplyDueWorker"
        private const val MAX_RETRIES = 2

        fun enqueue(workManager: WorkManager) = workManager.enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<ApplyDueWorker>()
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .build(),
        )
    }

    private val updateCoordinator: UpdateCoordinator by inject()

    override suspend fun doWork(): Result {
        val outcome = TAG.catchingSuspend(onFinally = {}) { updateCoordinator.applyIfDue() }
        if (outcome.isSuccess()) return Result.success()

        TAG.logW { "ApplyDueWorker threw; attempt $runAttemptCount" }
        return if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
    }

}
