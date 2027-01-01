package com.maino.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.maino.ai.data.local.PersonalityPreferencesRepository
import com.maino.ai.data.local.mainoSettingsDataStore
import com.maino.ai.domain.personality.PersonalityProfile
import com.maino.ai.presentation.personality.PersonalityViewModel
import com.maino.ai.presentation.personality.PersonalityViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val repository =
                remember {
                    PersonalityPreferencesRepository(applicationContext.mainoSettingsDataStore)
                }
            val factory = remember(repository) { PersonalityViewModelFactory(repository) }
            val personalityViewModel: PersonalityViewModel = viewModel(factory = factory)
            val selectedPersonality by personalityViewModel.selectedPersonality.collectAsState()

            MaterialTheme {
                MainoAiHome(
                    selectedPersonality = selectedPersonality,
                    onPersonalitySelected = personalityViewModel::selectPersonality,
                )
            }
        }
    }
}

private data class SystemStatus(
    val label: String,
    val value: String,
    val detail: String,
)

private fun systemStatuses() =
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
            "Not initialized",
            "Persistent task queue and repository executor are not implemented.",
        ),
        SystemStatus(
            "Build pipeline",
            "CI verified",
            "APK files are CI verification artifacts only; no APK is released.",
        ),
    )

@Composable
@Suppress("FunctionNaming", "ktlint:standard:function-naming")
private fun MainoAiHome(
    selectedPersonality: PersonalityProfile,
    onPersonalitySelected: (PersonalityProfile) -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            WorkspaceHeader()
            PersonalitySelector(
                selectedPersonality = selectedPersonality,
                onPersonalitySelected = onPersonalitySelected,
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("status-list"),
            ) {
                items(systemStatuses()) { status ->
                    StatusCard(status)
                }
            }
        }
    }
}

@Composable
@Suppress("FunctionNaming", "ktlint:standard:function-naming")
private fun WorkspaceHeader() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("FunctionNaming", "ktlint:standard:function-naming")
private fun PersonalitySelector(
    selectedPersonality: PersonalityProfile,
    onPersonalitySelected: (PersonalityProfile) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Conversation personality", style = MaterialTheme.typography.titleMedium)
            Text(
                "Choose how Maino communicates. Maino remains transparent that it is an AI.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PersonalityProfile.entries.forEach { profile ->
                    FilterChip(
                        selected = profile == selectedPersonality,
                        onClick = { onPersonalitySelected(profile) },
                        label = { Text(profile.displayName) },
                        modifier = Modifier.testTag("personality-" + profile.id),
                    )
                }
            }
            Text(
                selectedPersonality.description,
                style = MaterialTheme.typography.bodyMedium,
            )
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
