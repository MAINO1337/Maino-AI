package com.maino.ai

import android.app.Application
import androidx.work.Configuration
import androidx.work.WorkManager
import com.maino.ai.data.local.AgentTaskRepository
import com.maino.ai.data.local.MainoDatabase
import com.maino.ai.data.work.AgentTaskWorkScheduler
import com.maino.ai.data.work.AgentTaskWorkerFactory
import com.maino.ai.domain.agent.AgentTaskExecutionResult
import com.maino.ai.domain.agent.AgentTaskProcessorRegistry

class MainoApplication : Application(), Configuration.Provider {
    val taskProcessorRegistry =
        AgentTaskProcessorRegistry().apply {
            register("agent.checkpoint") { task, saveCheckpoint ->
                saveCheckpoint(task.payload)
                AgentTaskExecutionResult.Completed
            }
        }

    override val workManagerConfiguration: Configuration
        get() =
            Configuration
                .Builder()
                .setWorkerFactory(
                    AgentTaskWorkerFactory(
                        processorRegistry = taskProcessorRegistry,
                        repositoryProvider = { context ->
                            AgentTaskRepository(MainoDatabase.getInstance(context).agentTaskDao())
                        },
                    ),
                ).build()

    override fun onCreate() {
        super.onCreate()
        AgentTaskWorkScheduler(WorkManager.getInstance(this)).ensureScheduled()
    }
}
