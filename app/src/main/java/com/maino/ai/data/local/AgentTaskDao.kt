package com.maino.ai.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AgentTaskDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(task: AgentTaskEntity)

    @Query("SELECT * FROM agent_tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AgentTaskEntity?

    @Query("SELECT * FROM agent_tasks ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<AgentTaskEntity>>

    @Query(
        """
        SELECT * FROM agent_tasks
        WHERE status = 'PENDING'
          AND availableAtEpochMs <= :now
          AND (
              dependencyId IS NULL OR dependencyId IN (
                  SELECT id FROM agent_tasks WHERE status = 'COMPLETED'
              )
          )
        ORDER BY priority DESC, createdAtEpochMs ASC
        LIMIT 1
        """,
    )
    suspend fun getNextReady(now: Long): AgentTaskEntity?

    @Query(
        """
        UPDATE agent_tasks
        SET status = 'RUNNING',
            updatedAtEpochMs = :now,
            attemptCount = attemptCount + 1
        WHERE id = :id AND status = 'PENDING' AND availableAtEpochMs <= :now
        """,
    )
    suspend fun markRunning(
        id: String,
        now: Long,
    ): Int

    @Transaction
    suspend fun claimNextReady(now: Long): AgentTaskEntity? {
        val candidate = getNextReady(now) ?: return null
        val claimed = markRunning(candidate.id, now)
        return if (claimed == 1) {
            candidate.copy(
                status = AgentTaskStatus.RUNNING.name,
                updatedAtEpochMs = now,
                attemptCount = candidate.attemptCount + 1,
            )
        } else {
            null
        }
    }

    @Query(
        """
        UPDATE agent_tasks
        SET status = 'COMPLETED', updatedAtEpochMs = :now, lastError = NULL
        WHERE id = :id AND status = 'RUNNING'
        """,
    )
    suspend fun markCompleted(
        id: String,
        now: Long,
    ): Int

    @Query(
        """
        UPDATE agent_tasks
        SET status = :nextStatus,
            updatedAtEpochMs = :now,
            availableAtEpochMs = :availableAt,
            lastError = :error
        WHERE id = :id AND status = 'RUNNING'
        """,
    )
    suspend fun recordFailure(
        id: String,
        nextStatus: String,
        availableAt: Long,
        error: String,
        now: Long,
    ): Int

    @Query(
        """
        UPDATE agent_tasks
        SET checkpoint = :checkpoint, updatedAtEpochMs = :now
        WHERE id = :id AND status = 'RUNNING'
        """,
    )
    suspend fun saveCheckpoint(
        id: String,
        checkpoint: String,
        now: Long,
    ): Int

    @Query(
        """
        UPDATE agent_tasks
        SET status = 'CANCELLED', updatedAtEpochMs = :now
        WHERE id = :id AND status IN ('PENDING')
        """,
    )
    suspend fun cancelPending(
        id: String,
        now: Long,
    ): Int

    @Query("UPDATE agent_tasks SET status = 'PENDING', updatedAtEpochMs = :now WHERE status = 'RUNNING'")
    suspend fun recoverInterruptedTasks(now: Long): Int

    @Query("SELECT id FROM agent_tasks WHERE dependencyId = :dependencyId AND status = 'PENDING'")
    suspend fun getPendingDependentIds(dependencyId: String): List<String>

    @Query(
        """
        UPDATE agent_tasks
        SET status = 'FAILED', updatedAtEpochMs = :now, lastError = :error
        WHERE dependencyId = :dependencyId AND status = 'PENDING'
        """,
    )
    suspend fun failPendingDependents(
        dependencyId: String,
        error: String,
        now: Long,
    ): Int

    @Query(
        """
        SELECT MIN(availableAtEpochMs) FROM agent_tasks
        WHERE status = 'PENDING'
          AND (
              dependencyId IS NULL OR dependencyId IN (
                  SELECT id FROM agent_tasks WHERE status = 'COMPLETED'
              )
          )
        """,
    )
    suspend fun getNextReadyAt(): Long?

    @Query("SELECT COUNT(*) FROM agent_tasks")
    suspend fun count(): Int
}
