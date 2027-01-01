package com.maino.ai.data.work

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import com.maino.ai.data.local.AgentTaskRepository
import com.maino.ai.data.local.MainoDatabase
import com.maino.ai.domain.agent.AgentTaskProcessorRegistry

class AgentTaskWorkerFactory(
    private val processorRegistry: AgentTaskProcessorRegistry,
    private val repositoryProvider: (Context) -> AgentTaskRepository = { context ->
        AgentTaskRepository(MainoDatabase.getInstance(context).agentTaskDao())
    },
) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? {
        if (workerClassName != AgentTaskWorker::class.java.name) return null
        val scheduler = AgentTaskWorkScheduler(WorkManager.getInstance(appContext))
        return AgentTaskWorker(
            appContext = appContext,
            workerParameters = workerParameters,
            repository = repositoryProvider(appContext),
            processorRegistry = processorRegistry,
            scheduler = scheduler,
        )
    }
}
