package com.maino.ai.data.local

import kotlinx.coroutines.flow.Flow
import java.util.UUID

class AgentTaskRepository(
    private val dao: AgentTaskDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeTasks(): Flow<List<AgentTaskEntity>> = dao.observeAll()

    suspend fun getTask(id: String): AgentTaskEntity? = dao.getById(id)

    suspend fun enqueue(
        kind: String,
        payload: String,
        priority: Int = 0,
        dependencyId: String? = null,
        maxAttempts: Int = 3,
    ): AgentTaskEntity {
        require(kind.isNotBlank()) { "Task kind must not be blank." }
        require(payload.isNotBlank()) { "Task payload must not be blank." }
        require(payload.length <= MAX_PAYLOAD_LENGTH) { "Task payload exceeds the size limit." }
        require(maxAttempts in 1..MAX_ATTEMPTS_LIMIT) { "maxAttempts is outside the supported range." }

        if (dependencyId != null) {
            val dependency =
                dao.getById(dependencyId)
                    ?: throw IllegalArgumentException("Dependency does not exist.")
            val dependencyIsUsable =
                dependency.status != AgentTaskStatus.FAILED.name &&
                    dependency.status != AgentTaskStatus.CANCELLED.name
            require(dependencyIsUsable) {
                "A failed or cancelled task cannot be used as a dependency."
            }
        }

        val now = clock()
        val task =
            AgentTaskEntity(
                id = UUID.randomUUID().toString(),
                kind = kind.trim(),
                payload = payload,
                priority = priority,
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
                maxAttempts = maxAttempts,
                dependencyId = dependencyId,
            )
        dao.insert(task)
        return task
    }

    suspend fun claimNextReady(): AgentTaskEntity? = dao.claimNextReady(clock())

    suspend fun recoverInterruptedTasks(): Int = dao.recoverInterruptedTasks(clock())

    suspend fun nextReadyDelayMs(): Long? =
        dao.getNextReadyAt()?.let { availableAt ->
            (availableAt - clock()).coerceAtLeast(0L)
        }

    suspend fun failDependents(
        taskId: String,
        reason: String,
    ) {
        require(reason.isNotBlank())
        val pendingParents = ArrayDeque<String>()
        val visited = mutableSetOf<String>()
        pendingParents.addLast(taskId)
        while (pendingParents.isNotEmpty()) {
            val parentId = pendingParents.removeFirst()
            if (!visited.add(parentId)) continue
            val dependentIds = dao.getPendingDependentIds(parentId)
            dao.failPendingDependents(
                dependencyId = parentId,
                error = "Dependency '$parentId' failed: $reason",
                now = clock(),
            )
            pendingParents.addAll(dependentIds)
        }
    }

    suspend fun complete(id: String) {
        check(dao.markCompleted(id, clock()) == 1) {
            "Only a running task can be completed."
        }
    }

    suspend fun checkpoint(
        id: String,
        value: String,
    ) {
        require(value.length <= MAX_CHECKPOINT_LENGTH) { "Checkpoint exceeds the size limit." }
        check(dao.saveCheckpoint(id, value, clock()) == 1) {
            "Only a running task can be checkpointed."
        }
    }

    suspend fun recordFailure(
        id: String,
        error: String,
        retryable: Boolean,
        retryDelayMs: Long = DEFAULT_RETRY_DELAY_MS,
    ) {
        require(error.isNotBlank()) { "Failure reason must not be blank." }
        require(retryDelayMs >= 0) { "Retry delay cannot be negative." }
        val task = dao.getById(id) ?: throw IllegalArgumentException("Task does not exist.")
        check(task.status == AgentTaskStatus.RUNNING.name) {
            "Only a running task can record a failure."
        }
        val canRetry = retryable && task.attemptCount < task.maxAttempts
        val nextStatus = if (canRetry) AgentTaskStatus.PENDING else AgentTaskStatus.FAILED
        val availableAt = if (canRetry) clock() + retryDelayMs else clock()
        check(
            dao.recordFailure(
                id = id,
                nextStatus = nextStatus.name,
                availableAt = availableAt,
                error = error.take(MAX_ERROR_LENGTH),
                now = clock(),
            ) == 1,
        ) { "Task state changed before failure could be recorded." }
    }

    suspend fun cancel(id: String) {
        check(dao.cancelPending(id, clock()) == 1) {
            "Only a pending task can be cancelled."
        }
        failDependents(id, "Dependency was cancelled.")
    }

    private companion object {
        const val MAX_PAYLOAD_LENGTH = 1_000_000
        const val MAX_CHECKPOINT_LENGTH = 256_000
        const val MAX_ERROR_LENGTH = 2_000
        const val MAX_ATTEMPTS_LIMIT = 10
        const val DEFAULT_RETRY_DELAY_MS = 30_000L
    }
}
