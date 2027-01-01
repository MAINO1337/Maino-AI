package com.maino.ai.data.work

import com.maino.ai.data.local.AgentTaskEntity
import com.maino.ai.data.local.AgentTaskRepository

class AgentTaskQueueService(
    private val repository: AgentTaskRepository,
    private val scheduler: AgentTaskWorkScheduler,
) {
    suspend fun enqueue(
        kind: String,
        payload: String,
        priority: Int = 0,
        dependencyId: String? = null,
        maxAttempts: Int = 3,
        requiresNetwork: Boolean = false,
    ): AgentTaskEntity {
        val task =
            repository.enqueue(
                kind = kind,
                payload = payload,
                priority = priority,
                dependencyId = dependencyId,
                maxAttempts = maxAttempts,
            )
        scheduler.schedule(requiresNetwork = requiresNetwork)
        return task
    }

    suspend fun cancel(taskId: String) {
        repository.cancel(taskId)
        scheduler.schedule()
    }
}
