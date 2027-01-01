package com.maino.ai.domain.agent

import com.maino.ai.data.local.AgentTaskEntity
import java.util.concurrent.ConcurrentHashMap

sealed interface AgentTaskExecutionResult {
    data object Completed : AgentTaskExecutionResult

    data class RetryableFailure(
        val message: String,
        val retryDelayMs: Long = DEFAULT_RETRY_DELAY_MS,
    ) : AgentTaskExecutionResult {
        init {
            require(message.isNotBlank())
            require(retryDelayMs in 0..MAX_RETRY_DELAY_MS)
        }
    }

    data class PermanentFailure(
        val message: String,
    ) : AgentTaskExecutionResult {
        init {
            require(message.isNotBlank())
        }
    }

    companion object {
        const val DEFAULT_RETRY_DELAY_MS = 30_000L
        const val MAX_RETRY_DELAY_MS = 86_400_000L
    }
}

fun interface AgentTaskHandler {
    suspend fun execute(
        task: AgentTaskEntity,
        saveCheckpoint: suspend (String) -> Unit,
    ): AgentTaskExecutionResult
}

/**
 * Explicit registry for real task handlers. Unknown task kinds fail closed;
 * the worker never marks an unhandled task as completed.
 */
class AgentTaskProcessorRegistry {
    private val handlers = ConcurrentHashMap<String, AgentTaskHandler>()

    fun register(
        kind: String,
        handler: AgentTaskHandler,
    ) {
        require(kind.isNotBlank())
        check(handlers.putIfAbsent(kind, handler) == null) {
            "A handler is already registered for task kind '$kind'."
        }
    }

    suspend fun execute(
        task: AgentTaskEntity,
        saveCheckpoint: suspend (String) -> Unit,
    ): AgentTaskExecutionResult =
        handlers[task.kind]?.execute(task, saveCheckpoint)
            ?: AgentTaskExecutionResult.PermanentFailure(
                "No task handler is registered for kind '${task.kind}'.",
            )
}
