package com.maino.ai.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AgentTaskRepositoryTest {
    @Test
    fun dependenciesAreRespectedAndReadyTasksArePrioritized() =
        runBlocking {
            val repository = AgentTaskRepository(InMemoryAgentTaskDao()) { FIXED_TIME }
            val lowPriority = repository.enqueue("agent.plan", "low", priority = 1)
            val parent = repository.enqueue("agent.plan", "parent", priority = 5)
            val dependent = repository.enqueue("agent.execute", "child", priority = 100, dependencyId = parent.id)

            assertEquals(parent.id, repository.claimNextReady()?.id)
            assertEquals(lowPriority.id, repository.claimNextReady()?.id)
            assertNull(repository.claimNextReady())

            repository.complete(parent.id)

            assertEquals(dependent.id, repository.claimNextReady()?.id)
        }

    @Test
    fun retryWaitsUntilItsBackoffExpiresAndStopsAtMaximumAttempts() =
        runBlocking {
            var now = FIXED_TIME
            val repository = AgentTaskRepository(InMemoryAgentTaskDao()) { now }
            val task = repository.enqueue("agent.plan", "retry", maxAttempts = 2)

            repository.claimNextReady()
            repository.recordFailure(task.id, "temporary", retryable = true, retryDelayMs = RETRY_DELAY_MS)
            assertNull(repository.claimNextReady())

            now += RETRY_DELAY_MS
            assertEquals(task.id, repository.claimNextReady()?.id)

            repository.recordFailure(task.id, "permanent", retryable = true, retryDelayMs = 0)

            assertEquals(AgentTaskStatus.FAILED.name, repository.getTask(task.id)?.status)
        }

    @Test
    fun checkpointIsStoredAndPendingTaskCanBeCancelled() =
        runBlocking {
            val repository = AgentTaskRepository(InMemoryAgentTaskDao()) { FIXED_TIME }
            val running = repository.enqueue("agent.plan", "checkpoint")
            val cancelled = repository.enqueue("agent.plan", "cancel")

            repository.claimNextReady()
            repository.checkpoint(running.id, "step-2")
            repository.cancel(cancelled.id)

            assertEquals("step-2", repository.getTask(running.id)?.checkpoint)
            assertEquals(AgentTaskStatus.CANCELLED.name, repository.getTask(cancelled.id)?.status)
            assertNull(repository.claimNextReady())
        }

    @Test
    fun permanentFailurePropagatesToAllPendingDependents() =
        runBlocking {
            val repository = AgentTaskRepository(InMemoryAgentTaskDao()) { FIXED_TIME }
            val parent = repository.enqueue("agent.plan", "parent")
            val child = repository.enqueue("agent.execute", "child", dependencyId = parent.id)
            val grandchild = repository.enqueue("agent.execute", "grandchild", dependencyId = child.id)

            assertEquals(parent.id, repository.claimNextReady()?.id)
            repository.recordFailure(parent.id, "permanent", retryable = false)
            repository.failDependents(parent.id, "permanent")

            assertEquals(AgentTaskStatus.FAILED.name, repository.getTask(child.id)?.status)
            assertEquals(AgentTaskStatus.FAILED.name, repository.getTask(grandchild.id)?.status)
            assertNull(repository.claimNextReady())
        }

    @Test
    fun cancellingParentFailsPendingDependents() =
        runBlocking {
            val repository = AgentTaskRepository(InMemoryAgentTaskDao()) { FIXED_TIME }
            val parent = repository.enqueue("agent.plan", "parent")
            val child = repository.enqueue("agent.execute", "child", dependencyId = parent.id)

            repository.cancel(parent.id)

            assertEquals(AgentTaskStatus.CANCELLED.name, repository.getTask(parent.id)?.status)
            assertEquals(AgentTaskStatus.FAILED.name, repository.getTask(child.id)?.status)
        }

    @Test
    fun interruptedRunningTaskIsRecoveredAndReadyDelayIsCalculated() =
        runBlocking {
            var now = FIXED_TIME
            val repository = AgentTaskRepository(InMemoryAgentTaskDao()) { now }
            val task = repository.enqueue("agent.plan", "recover")

            repository.claimNextReady()
            assertEquals(AgentTaskStatus.RUNNING.name, repository.getTask(task.id)?.status)
            assertEquals(1, repository.recoverInterruptedTasks())
            assertEquals(AgentTaskStatus.PENDING.name, repository.getTask(task.id)?.status)
            assertEquals(0L, repository.nextReadyDelayMs())

            repository.claimNextReady()
            repository.recordFailure(task.id, "retry", retryable = true, retryDelayMs = RETRY_DELAY_MS)
            assertEquals(RETRY_DELAY_MS, repository.nextReadyDelayMs())

            now += RETRY_DELAY_MS
            assertEquals(0L, repository.nextReadyDelayMs())
        }

    private class InMemoryAgentTaskDao : AgentTaskDao {
        private val tasks = linkedMapOf<String, AgentTaskEntity>()

        override suspend fun insert(task: AgentTaskEntity) {
            tasks[task.id] = task
        }

        override suspend fun getById(id: String): AgentTaskEntity? = tasks[id]

        override fun observeAll(): Flow<List<AgentTaskEntity>> = flowOf(tasks.values.toList())

        override suspend fun getNextReady(now: Long): AgentTaskEntity? =
            tasks.values
                .filter { task ->
                    task.status == AgentTaskStatus.PENDING.name &&
                        task.availableAtEpochMs <= now &&
                        (
                            task.dependencyId == null ||
                                tasks[task.dependencyId]?.status == AgentTaskStatus.COMPLETED.name
                        )
                }.sortedWith(
                    compareByDescending<AgentTaskEntity> { it.priority }
                        .thenBy { it.createdAtEpochMs },
                ).firstOrNull()

        override suspend fun markRunning(
            id: String,
            now: Long,
        ): Int {
            val task = tasks[id]
            if (task == null || task.status != AgentTaskStatus.PENDING.name || task.availableAtEpochMs > now) {
                return 0
            }
            tasks[id] =
                task.copy(
                    status = AgentTaskStatus.RUNNING.name,
                    updatedAtEpochMs = now,
                    attemptCount = task.attemptCount + 1,
                )
            return 1
        }

        override suspend fun claimNextReady(now: Long): AgentTaskEntity? {
            val candidate = getNextReady(now) ?: return null
            return if (markRunning(candidate.id, now) == 1) {
                candidate.copy(
                    status = AgentTaskStatus.RUNNING.name,
                    updatedAtEpochMs = now,
                    attemptCount = candidate.attemptCount + 1,
                )
            } else {
                null
            }
        }

        override suspend fun markCompleted(
            id: String,
            now: Long,
        ): Int {
            val task = tasks[id]
            if (task == null || task.status != AgentTaskStatus.RUNNING.name) {
                return 0
            }
            tasks[id] = task.copy(status = AgentTaskStatus.COMPLETED.name, updatedAtEpochMs = now, lastError = null)
            return 1
        }

        override suspend fun recordFailure(
            id: String,
            nextStatus: String,
            availableAt: Long,
            error: String,
            now: Long,
        ): Int {
            val task = tasks[id]
            if (task == null || task.status != AgentTaskStatus.RUNNING.name) return 0
            tasks[id] =
                task.copy(
                    status = nextStatus,
                    updatedAtEpochMs = now,
                    availableAtEpochMs = availableAt,
                    lastError = error,
                )
            return 1
        }

        override suspend fun saveCheckpoint(
            id: String,
            checkpoint: String,
            now: Long,
        ): Int {
            val task = tasks[id]
            if (task == null || task.status != AgentTaskStatus.RUNNING.name) return 0
            tasks[id] = task.copy(checkpoint = checkpoint, updatedAtEpochMs = now)
            return 1
        }

        override suspend fun cancelPending(
            id: String,
            now: Long,
        ): Int {
            val task = tasks[id]
            if (task == null || task.status != AgentTaskStatus.PENDING.name) return 0
            tasks[id] = task.copy(status = AgentTaskStatus.CANCELLED.name, updatedAtEpochMs = now)
            return 1
        }

        override suspend fun recoverInterruptedTasks(now: Long): Int {
            val runningTasks = tasks.values.filter { it.status == AgentTaskStatus.RUNNING.name }
            runningTasks.forEach { task ->
                tasks[task.id] = task.copy(status = AgentTaskStatus.PENDING.name, updatedAtEpochMs = now)
            }
            return runningTasks.size
        }

        override suspend fun getPendingDependentIds(dependencyId: String): List<String> =
            tasks.values
                .filter {
                    it.dependencyId == dependencyId && it.status == AgentTaskStatus.PENDING.name
                }.map { it.id }

        override suspend fun failPendingDependents(
            dependencyId: String,
            error: String,
            now: Long,
        ): Int {
            val dependents = getPendingDependentIds(dependencyId)
            dependents.forEach { id ->
                val task = tasks.getValue(id)
                tasks[id] =
                    task.copy(
                        status = AgentTaskStatus.FAILED.name,
                        updatedAtEpochMs = now,
                        lastError = error,
                    )
            }
            return dependents.size
        }

        override suspend fun getNextReadyAt(): Long? =
            tasks.values
                .filter { task ->
                    task.status == AgentTaskStatus.PENDING.name &&
                        (
                            task.dependencyId == null ||
                                tasks[task.dependencyId]?.status == AgentTaskStatus.COMPLETED.name
                        )
                }.minOfOrNull { it.availableAtEpochMs }

        override suspend fun count(): Int = tasks.size
    }

    private companion object {
        const val FIXED_TIME = 1_000L
        const val RETRY_DELAY_MS = 50L
    }
}
