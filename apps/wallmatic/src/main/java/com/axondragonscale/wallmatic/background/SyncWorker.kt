package com.axondragonscale.wallmatic.background

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.axondragonscale.commons.catchingSuspend
import com.axondragonscale.commons.logW
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Syncs albums with the filesystem, then repairs the config. Deferred, off the timed path. */
class SyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {

    companion object {
        private const val TAG = "SyncWorker"
        private const val MAX_RETRIES = 2
    }

    private val updateCoordinator: UpdateCoordinator by inject()

    override suspend fun doWork(): Result {
        val outcome = TAG.catchingSuspend(onFinally = {}) { updateCoordinator.refresh() }
        if (outcome.isSuccess()) return Result.success()

        TAG.logW { "SyncWorker threw; attempt $runAttemptCount" }
        return if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
    }

}
