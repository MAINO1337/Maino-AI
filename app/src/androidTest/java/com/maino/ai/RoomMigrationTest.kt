package com.maino.ai

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.maino.ai.data.local.MainoDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomMigrationTest {
    @get:Rule
    val migrationTestHelper =
        MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            MainoDatabase::class.java,
        )

    @Test
    fun initialSchemaPreservesExistingRowsWhenOpenedByCurrentDatabase() =
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val databaseName = "room-schema-validation.db"
            context.deleteDatabase(databaseName)

            val versionOneDatabase = migrationTestHelper.createDatabase(databaseName, 1)
            versionOneDatabase.execSQL(
                """
                INSERT INTO agent_tasks (
                    id, kind, payload, status, priority, createdAtEpochMs,
                    updatedAtEpochMs, availableAtEpochMs, attemptCount, maxAttempts,
                    dependencyId, checkpoint, lastError
                ) VALUES (
                    'schema-seed', 'agent.plan', '{}', 'PENDING', 0, 100,
                    100, 100, 0, 3, NULL, NULL, NULL
                )
                """.trimIndent(),
            )
            versionOneDatabase.close()

            val currentDatabase =
                Room
                    .databaseBuilder(
                        context,
                        MainoDatabase::class.java,
                        databaseName,
                    )
                    .build()
            try {
                val stored = currentDatabase.agentTaskDao().getById("schema-seed")
                assertNotNull(stored)
                assertEquals("agent.plan", stored?.kind)
                assertEquals("PENDING", stored?.status)
            } finally {
                currentDatabase.close()
                context.deleteDatabase(databaseName)
            }
        }
}
