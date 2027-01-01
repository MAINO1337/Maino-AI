package com.maino.ai.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class AgentTaskStatus {
    PENDING,
    RUNNING,
    COMPLETED,
    FAILED,
    CANCELLED,
}

@Entity(
    tableName = "agent_tasks",
    indices = [
        Index(value = ["status", "availableAtEpochMs", "priority", "createdAtEpochMs"]),
        Index(value = ["dependencyId"]),
    ],
)
data class AgentTaskEntity(
    @PrimaryKey
    val id: String,
    val kind: String,
    val payload: String,
    val status: String = AgentTaskStatus.PENDING.name,
    val priority: Int = 0,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val availableAtEpochMs: Long = createdAtEpochMs,
    val attemptCount: Int = 0,
    val maxAttempts: Int = 3,
    val dependencyId: String? = null,
    val checkpoint: String? = null,
    val lastError: String? = null,
)
