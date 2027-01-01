package com.axondragonscale.wallmatic.background

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.axondragonscale.commons.catchingSuspend
import com.axondragonscale.commons.logW
import com.axondragonscale.wallmatic.model.TargetScreen
import com.axondragonscale.wallmatic.model.WallpaperUpdateResult
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Runs a tile-triggered immediate apply durably and records its outcome for tile feedback. */
class ApplyNowWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {

    companion object {
        const val TARGET_KEY = "target"
        private const val TAG = "ApplyNowWorker"

        fun enqueue(workManager: WorkManager, target: TargetScreen) = workManager.enqueueUniqueWork(
            "wallpaper_apply_now_${target.name}",
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<ApplyNowWorker>()
                .setInputData(workDataOf(TARGET_KEY to target.name))
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .build(),
        )
    }

    private val updateCoordinator: UpdateCoordinator by inject()

    override suspend fun doWork(): Result {
        val target = inputData.getString(TARGET_KEY)
            ?.let { name -> TargetScreen.entries.firstOrNull { it.name == name } }
        if (target == null) {
            TAG.logW { "Missing or invalid target: ${inputData.getString(TARGET_KEY)}" }
            return Result.failure()
        }

        val outcome = TAG.catchingSuspend(onFinally = {}) { updateCoordinator.applyNow(target) }
        val result = outcome.getSuccessResultOrNull()
        if (outcome.isFailure() || result !is WallpaperUpdateResult.Updated) {
            TileFeedback.record(applicationContext, target, TileFeedback.State.FAILED)
            TAG.logW { "Manual tile apply failed. target: $target, result: $result" }
            return Result.failure()
        }
        TileFeedback.record(applicationContext, target, TileFeedback.State.SUCCESS)
        return Result.success()
    }

}
