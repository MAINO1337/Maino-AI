package com.maino.ai.data.work

import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Operation
import androidx.work.WorkManager
import java.util.UUID
import java.util.concurrent.TimeUnit

class AgentTaskWorkScheduler(
    private val workManager: WorkManager,
) {
    fun schedule(
        delayMs: Long = 0L,
        requiresNetwork: Boolean = false,
    ): UUID {
        require(delayMs >= 0L)
        val constraints =
            Constraints
                .Builder()
                .apply {
                    if (requiresNetwork) {
                        setRequiredNetworkType(NetworkType.CONNECTED)
                    }
                }.build()
        val request: OneTimeWorkRequest =
            OneTimeWorkRequestBuilder<AgentTaskWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setConstraints(constraints)
                .addTag(QUEUE_TAG)
                .build()
        workManager.enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            request,
        )
        return request.id
    }

    fun ensureScheduled(): UUID {
        val request =
            OneTimeWorkRequestBuilder<AgentTaskWorker>()
                .addTag(QUEUE_TAG)
                .build()
        workManager.enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request,
        )
        return request.id
    }

    fun cancel(): Operation = workManager.cancelUniqueWork(UNIQUE_WORK_NAME)

    companion object {
        const val UNIQUE_WORK_NAME = "maino-agent-task-queue"
        const val QUEUE_TAG = "maino-agent-task"
    }
}
