package com.maino.ai.domain.agent

import com.maino.ai.data.local.AgentTaskEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentTaskProcessorRegistryTest {
    @Test
    fun unknownTaskKindFailsClosed() =
        runBlocking {
            val registry = AgentTaskProcessorRegistry()
            val result = registry.execute(testTask("unknown")) {}

            assertTrue(result is AgentTaskExecutionResult.PermanentFailure)
            val failure = result as AgentTaskExecutionResult.PermanentFailure
            assertTrue(failure.message.contains("No task handler"))
        }

    @Test
    fun registeredHandlerReceivesTaskAndPersistsCheckpoint() =
        runBlocking {
            val registry = AgentTaskProcessorRegistry()
            var savedCheckpoint: String? = null
            registry.register("agent.plan") { task, saveCheckpoint ->
                assertEquals("payload", task.payload)
                saveCheckpoint("step-2")
                AgentTaskExecutionResult.Completed
            }

            val result = registry.execute(testTask("agent.plan")) { savedCheckpoint = it }

            assertEquals(AgentTaskExecutionResult.Completed, result)
            assertEquals("step-2", savedCheckpoint)
        }

    private fun testTask(kind: String) =
        AgentTaskEntity(
            id = "task-id",
            kind = kind,
            payload = "payload",
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L,
        )
}
