package com.maino.ai

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.maino.ai.data.local.AgentTaskRepository
import com.maino.ai.data.local.AgentTaskStatus
import com.maino.ai.data.local.MainoDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomDatabaseTest {
    private lateinit var database: MainoDatabase
    private lateinit var repository: AgentTaskRepository

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(
                    InstrumentationRegistry.getInstrumentation().targetContext,
                    MainoDatabase::class.java,
                ).allowMainThreadQueries()
                .build()
        repository = AgentTaskRepository(database.agentTaskDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun persistsTaskAndSupportsLookup() =
        runBlocking {
            val task =
                repository.enqueue(
                    kind = "agent.plan",
                    payload = """{"goal":"test"}""",
                )

            val stored = repository.getTask(task.id)

            assertNotNull(stored)
            assertEquals(task.id, stored?.id)
            assertEquals(AgentTaskStatus.PENDING.name, stored?.status)
        }

    @Test
    fun dependencyWaitsUntilParentCompletes() =
        runBlocking {
            val parent =
                repository.enqueue(
                    kind = "agent.plan",
                    payload = """{"step":1}""",
                )
            val child =
                repository.enqueue(
                    kind = "agent.execute",
                    payload = """{"step":2}""",
                    dependencyId = parent.id,
                )

            assertEquals(parent.id, repository.claimNextReady()?.id)
            assertNull(repository.claimNextReady())

            repository.complete(parent.id)

            assertEquals(child.id, repository.claimNextReady()?.id)
        }

    @Test
    fun claimedTaskCannotBeClaimedTwice() =
        runBlocking {
            val task =
                repository.enqueue(
                    kind = "agent.plan",
                    payload = """{"goal":"once"}""",
                )

            assertEquals(task.id, repository.claimNextReady()?.id)
            assertNull(repository.claimNextReady())
        }

    @Test
    fun retryIsBoundedByMaximumAttempts() =
        runBlocking {
            val task =
                repository.enqueue(
                    kind = "agent.plan",
                    payload = """{"goal":"retry"}""",
                    maxAttempts = 2,
                )

            repository.claimNextReady()
            repository.recordFailure(task.id, "temporary", retryable = true, retryDelayMs = 0)
            assertEquals(task.id, repository.claimNextReady()?.id)

            repository.recordFailure(task.id, "still failing", retryable = true, retryDelayMs = 0)

            assertEquals(AgentTaskStatus.FAILED.name, repository.getTask(task.id)?.status)
        }

    @Test
    fun rejectsMissingDependencyAndOversizedPayload() =
        runBlocking {
            val missingDependency =
                runCatching {
                    repository.enqueue(
                        kind = "agent.execute",
                        payload = """{"step":2}""",
                        dependencyId = "missing",
                    )
                }
            val oversizedPayload =
                runCatching {
                    repository.enqueue(
                        kind = "agent.plan",
                        payload = "x".repeat(1_000_001),
                    )
                }

            assertTrue(missingDependency.isFailure)
            assertTrue(oversizedPayload.isFailure)
        }

    @Test
    fun cancellingParentMarksDependentTasksFailed() =
        runBlocking {
            val parent = repository.enqueue("agent.plan", "parent")
            val child = repository.enqueue("agent.execute", "child", dependencyId = parent.id)

            repository.cancel(parent.id)

            assertEquals(AgentTaskStatus.CANCELLED.name, repository.getTask(parent.id)?.status)
            assertEquals(AgentTaskStatus.FAILED.name, repository.getTask(child.id)?.status)
            assertNull(repository.claimNextReady())
        }

    @Test
    fun permanentFailureMarksDependentTasksFailed() =
        runBlocking {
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
    fun persistsTaskAcrossDatabaseReopen() =
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val databaseName = "room-persistence-reopen.db"
            context.deleteDatabase(databaseName)

            val firstDatabase =
                Room
                    .databaseBuilder(
                        context,
                        MainoDatabase::class.java,
                        databaseName,
                    ).build()
            val task =
                AgentTaskRepository(firstDatabase.agentTaskDao()).enqueue(
                    kind = "agent.plan",
                    payload = """{"goal":"survive-reopen"}""",
                )
            firstDatabase.close()

            val reopenedDatabase =
                Room
                    .databaseBuilder(
                        context,
                        MainoDatabase::class.java,
                        databaseName,
                    ).build()
            try {
                val stored = AgentTaskRepository(reopenedDatabase.agentTaskDao()).getTask(task.id)
                assertNotNull(stored)
                assertEquals(task.id, stored?.id)
                assertEquals(task.payload, stored?.payload)
            } finally {
                reopenedDatabase.close()
                context.deleteDatabase(databaseName)
            }
        }
}
