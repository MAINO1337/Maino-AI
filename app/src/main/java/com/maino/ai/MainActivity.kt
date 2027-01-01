package com.maino.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                MainoAiHome()
            }
        }
    }
}

private data class SystemStatus(
    val label: String,
    val value: String,
    val detail: String,
)

@Composable
@Suppress("FunctionNaming", "ktlint:standard:function-naming")
private fun MainoAiHome() {
    val statuses =
        listOf(
            SystemStatus(
                "Cloud intelligence",
                "Not connected",
                "Official SIWC integration is awaiting Android callback verification.",
            ),
            SystemStatus(
                "Offline intelligence",
                "Runtime pending",
                "Local GGUF engine will be added and benchmarked for this device.",
            ),
            SystemStatus(
                "Autonomous agent",
                "Task execution foundation available",
                "Room-backed tasks run through WorkManager when a matching handler is registered; autonomous planning is not implemented.",
            ),
            SystemStatus(
                "Build pipeline",
                "CI verified",
                "GitHub Actions verifies static analysis, unit/integration tests, API 26/34/36 emulators and APK packaging.",
            ),
        )

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("MAINO AI", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Personal AI workspace",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "HONOR GFY-LX2 · Android 14",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(statuses) { status ->
                    StatusCard(status)
                }
            }
        }
    }
}

@Composable
@Suppress("FunctionNaming", "ktlint:standard:function-naming")
private fun StatusCard(status: SystemStatus) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(status.label, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(status.value, style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                status.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
