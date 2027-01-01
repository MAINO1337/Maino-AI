package com.maino.ai

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.maino.ai.data.local.AgentTaskRepository
import com.maino.ai.data.local.AgentTaskStatus
import com.maino.ai.data.local.MainoDatabase
import com.maino.ai.data.work.AgentTaskQueueService
import com.maino.ai.data.work.AgentTaskWorkScheduler
import com.maino.ai.data.work.AgentTaskWorkerFactory
import com.maino.ai.domain.agent.AgentTaskExecutionResult
import com.maino.ai.domain.agent.AgentTaskProcessorRegistry
import kotlinx.coroutines.runBlocking
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkManagerTest {
    @Test
    fun enqueueRunsRegisteredHandlerAndCompletesRoomTask() =
        runBlocking {
            registry.register("test.work.enqueue") { task, saveCheckpoint ->
                saveCheckpoint("saved:${task.payload}")
                AgentTaskExecutionResult.Completed
            }
            val task =
                AgentTaskQueueService(repository, scheduler).enqueue(
                    kind = "test.work.enqueue",
                    payload = "payload",
                )

            assertEquals(AgentTaskStatus.COMPLETED.name, repository.getTask(task.id)?.status)
            assertEquals("saved:payload", repository.getTask(task.id)?.checkpoint)
        }

    @Test
    fun retryableFailureSchedulesDelayedRetryUsingTestDriver() =
        runBlocking {
            val attempts = AtomicInteger()
            registry.register("test.work.retry") { _, _ ->
                if (attempts.getAndIncrement() == 0) {
                    AgentTaskExecutionResult.RetryableFailure(
                        message = "Temporary test failure.",
                        retryDelayMs = 60_000L,
                    )
                } else {
                    AgentTaskExecutionResult.Completed
                }
            }
            val task = repository.enqueue("test.work.retry", "retry payload")
            val firstWorkId = scheduler.schedule()

            assertEquals(
                WorkInfo.State.SUCCEEDED,
                workManager.getWorkInfoById(firstWorkId).get()?.state,
            )
            val delayedWork =
                workManager
                    .getWorkInfosForUniqueWork(AgentTaskWorkScheduler.UNIQUE_WORK_NAME)
                    .get()
                    .firstOrNull { it.id != firstWorkId && it.state == WorkInfo.State.ENQUEUED }
            assertNotNull(delayedWork)

            testClock.addAndGet(60_000L)
            testDriver.setInitialDelayMet(delayedWork!!.id)

            assertEquals(
                WorkInfo.State.SUCCEEDED,
                workManager.getWorkInfoById(delayedWork.id).get()?.state,
            )
            assertEquals(2, attempts.get())
            assertEquals(AgentTaskStatus.COMPLETED.name, repository.getTask(task.id)?.status)
        }

    @Test
    fun networkConstraintBlocksWorkUntilTestDriverSatisfiesIt() =
        runBlocking {
            registry.register("test.work.network") { _, _ ->
                AgentTaskExecutionResult.Completed
            }
            val task = repository.enqueue("test.work.network", "network payload")
            val workId = scheduler.schedule(requiresNetwork = true)

            assertEquals(
                WorkInfo.State.ENQUEUED,
                workManager.getWorkInfoById(workId).get()?.state,
            )
            testDriver.setAllConstraintsMet(workId)

            assertEquals(
                WorkInfo.State.SUCCEEDED,
                workManager.getWorkInfoById(workId).get()?.state,
            )
            assertEquals(AgentTaskStatus.COMPLETED.name, repository.getTask(task.id)?.status)
        }

    @Test
    fun persistedRunningTaskIsRecoveredAfterSimulatedProcessDeath() =
        runBlocking {
            val databaseName = "work-manager-recovery-${UUID.randomUUID()}.db"
            context.deleteDatabase(databaseName)
            val firstDatabase =
                Room
                    .databaseBuilder(
                        context,
                        MainoDatabase::class.java,
                        databaseName,
                    ).build()
            val firstRepository = AgentTaskRepository(firstDatabase.agentTaskDao()) { testClock.get() }
            val task = firstRepository.enqueue("test.work.recovery", "recovery payload")
            assertEquals(task.id, firstRepository.claimNextReady()?.id)
            firstDatabase.close()

            val reopenedDatabase =
                Room
                    .databaseBuilder(
                        context,
                        MainoDatabase::class.java,
                        databaseName,
                    ).build()
            try {
                workerRepository = AgentTaskRepository(reopenedDatabase.agentTaskDao()) { testClock.get() }
                registry.register("test.work.recovery") { _, _ ->
                    AgentTaskExecutionResult.Completed
                }
                val workId = scheduler.schedule(requiresNetwork = true)

                assertEquals(
                    WorkInfo.State.ENQUEUED,
                    workManager.getWorkInfoById(workId).get()?.state,
                )
                testDriver.setAllConstraintsMet(workId)

                assertEquals(
                    WorkInfo.State.SUCCEEDED,
                    workManager.getWorkInfoById(workId).get()?.state,
                )
                assertEquals(
                    AgentTaskStatus.COMPLETED.name,
                    workerRepository.getTask(task.id)?.status,
                )
            } finally {
                reopenedDatabase.close()
                workerRepository = repository
                context.deleteDatabase(databaseName)
            }
        }

    @Test
    fun duplicateQueueRequestsDoNotExecuteTheSameTaskTwice() =
        runBlocking {
            val executions = AtomicInteger()
            registry.register("test.work.duplicate") { _, _ ->
                executions.incrementAndGet()
                AgentTaskExecutionResult.Completed
            }
            val task = repository.enqueue("test.work.duplicate", "once")
            val firstWorkId = scheduler.schedule()
            val secondWorkId = scheduler.schedule()

            assertEquals(
                WorkInfo.State.SUCCEEDED,
                workManager.getWorkInfoById(firstWorkId).get()?.state,
            )
            assertEquals(
                WorkInfo.State.SUCCEEDED,
                workManager.getWorkInfoById(secondWorkId).get()?.state,
            )
            assertEquals(1, executions.get())
            assertEquals(AgentTaskStatus.COMPLETED.name, repository.getTask(task.id)?.status)
        }

    @Test
    fun unknownTaskKindFailsClosedInsteadOfMarkingItCompleted() =
        runBlocking {
            val task = repository.enqueue("test.work.unregistered", "unsupported")
            val workId = scheduler.schedule()

            assertEquals(
                WorkInfo.State.SUCCEEDED,
                workManager.getWorkInfoById(workId).get()?.state,
            )
            assertEquals(AgentTaskStatus.FAILED.name, repository.getTask(task.id)?.status)
            assertTrue(repository.getTask(task.id)?.lastError?.contains("No task handler") == true)
        }

    companion object {
        private lateinit var context: Context
        private lateinit var database: MainoDatabase
        private lateinit var repository: AgentTaskRepository
        private lateinit var workerRepository: AgentTaskRepository
        private lateinit var registry: AgentTaskProcessorRegistry
        private lateinit var workManager: WorkManager
        private lateinit var scheduler: AgentTaskWorkScheduler
        private lateinit var testDriver: androidx.work.testing.TestDriver
        private val testClock = AtomicLong(System.currentTimeMillis())

        @BeforeClass
        @JvmStatic
        fun setUpWorkManager() {
            context = ApplicationProvider.getApplicationContext()
            database =
                Room
                    .inMemoryDatabaseBuilder(context, MainoDatabase::class.java)
                    .allowMainThreadQueries()
                    .build()
            repository = AgentTaskRepository(database.agentTaskDao()) { testClock.get() }
            workerRepository = repository
            registry = AgentTaskProcessorRegistry()
            val workerFactory =
                AgentTaskWorkerFactory(
                    processorRegistry = registry,
                    repositoryProvider = { workerRepository },
                )
            val configuration =
                Configuration
                    .Builder()
                    .setWorkerFactory(workerFactory)
                    .build()
            WorkManagerTestInitHelper.initializeTestWorkManager(
                context,
                configuration,
                WorkManagerTestInitHelper.ExecutorsMode.LEGACY_OVERRIDE_WITH_SYNCHRONOUS_EXECUTORS,
            )
            workManager = WorkManager.getInstance(context)
            scheduler = AgentTaskWorkScheduler(workManager)
            testDriver = requireNotNull(WorkManagerTestInitHelper.getTestDriver(context))
        }

        @AfterClass
        @JvmStatic
        fun tearDownWorkManager() {
            workManager.cancelAllWork().result.get()
            WorkManagerTestInitHelper.closeWorkDatabase()
            database.close()
        }
    }
}
