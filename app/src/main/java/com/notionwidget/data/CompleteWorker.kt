package com.notionwidget.data

import android.content.Context
import android.os.Build
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf

/**
 * Battery saver blocks the network of background processes, which is what a widget tap runs in.
 * Expedited jobs with a network constraint are exempt. Below Android 12 expedited work needs a
 * foreground-service notification, so there it stays a normal job.
 */
fun OneTimeWorkRequest.Builder.expeditedIfSupported(): OneTimeWorkRequest.Builder = apply {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
}

/** Sends "done" to Notion; waits for a connection and retries network errors. */
class CompleteWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val pageId = inputData.getString(PAGE_ID) ?: return Result.failure()
        val statusType = inputData.getString(STATUS_TYPE) ?: return Result.failure()
        val handled = TaskRepository(applicationContext).sendDone(pageId, statusType, lastAttempt = runAttemptCount >= 3)
        return if (handled) Result.success() else Result.retry()
    }

    companion object {
        private const val PAGE_ID = "pageId"
        private const val STATUS_TYPE = "statusType"

        fun enqueue(context: Context, pageId: String, statusType: String) {
            val request = OneTimeWorkRequestBuilder<CompleteWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setInputData(workDataOf(PAGE_ID to pageId, STATUS_TYPE to statusType))
                .expeditedIfSupported()
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork("complete_$pageId", ExistingWorkPolicy.KEEP, request)
        }
    }
}
