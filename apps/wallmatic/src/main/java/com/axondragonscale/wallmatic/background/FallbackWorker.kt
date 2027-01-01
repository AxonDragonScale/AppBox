package com.axondragonscale.wallmatic.background

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.axondragonscale.commons.catchingSuspend
import com.axondragonscale.commons.logW
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Periodic safety net: re-evaluates the rule in case the tick alarm was dropped. */
class FallbackWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {

    companion object {
        private const val TAG = "FallbackWorker"
        private const val MAX_RETRIES = 2
    }

    private val updateCoordinator: UpdateCoordinator by inject()

    override suspend fun doWork(): Result {
        val outcome = TAG.catchingSuspend(onFinally = {}) { updateCoordinator.applyIfDue() }
        if (outcome.isSuccess()) return Result.success()

        TAG.logW { "FallbackWorker threw; attempt $runAttemptCount" }
        return if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
    }

}
