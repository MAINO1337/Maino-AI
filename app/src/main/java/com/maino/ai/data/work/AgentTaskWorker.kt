package com.maino.ai.data.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.maino.ai.data.local.AgentTaskRepository
import com.maino.ai.domain.agent.AgentTaskExecutionResult
import com.maino.ai.domain.agent.AgentTaskProcessorRegistry
import kotlinx.coroutines.CancellationException

class AgentTaskWorker(
    appContext: Context,
    workerParameters: WorkerParameters,
    private val repository: AgentTaskRepository,
    private val processorRegistry: AgentTaskProcessorRegistry,
    private val scheduler: AgentTaskWorkScheduler,
) : CoroutineWorker(appContext, workerParameters) {
    override suspend fun doWork(): Result {
        var claimedTaskId: String? = null
        return try {
            repository.recoverInterruptedTasks()
            val task = repository.claimNextReady()
            if (task == null) {
                scheduleNextReadyTask()
                return Result.success()
            }
            claimedTaskId = task.id
            when (
                val result =
                    processorRegistry.execute(task) { checkpoint ->
                        repository.checkpoint(task.id, checkpoint)
                    }
            ) {
                AgentTaskExecutionResult.Completed -> repository.complete(task.id)
                is AgentTaskExecutionResult.RetryableFailure ->
                    repository.recordFailure(
                        id = task.id,
                        error = result.message,
                        retryable = true,
                        retryDelayMs = result.retryDelayMs,
                    )
                is AgentTaskExecutionResult.PermanentFailure ->
                    repository.recordFailure(
                        id = task.id,
                        error = result.message,
                        retryable = false,
                    )
            }
            scheduleNextReadyTask()
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            val taskId = claimedTaskId
            if (taskId == null) {
                Result.retry()
            } else {
                val failureRecorded =
                    runCatching {
                        repository.recordFailure(
                            id = taskId,
                            error = failure.message ?: failure.javaClass.simpleName,
                            retryable = true,
                            retryDelayMs = AgentTaskExecutionResult.DEFAULT_RETRY_DELAY_MS,
                        )
                    }.isSuccess
                if (failureRecorded) {
                    scheduleNextReadyTask()
                    Result.success()
                } else {
                    Result.retry()
                }
            }
        }
    }

    private suspend fun scheduleNextReadyTask() {
        repository.nextReadyDelayMs()?.let { delayMs ->
            scheduler.schedule(delayMs = delayMs)
        }
    }
}
