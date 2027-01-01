package com.maino.ai.presentation.personality

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.maino.ai.data.local.PersonalityPreferencesRepository
import com.maino.ai.domain.personality.PersonalityProfile
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PersonalityViewModel(
    private val repository: PersonalityPreferencesRepository,
) : ViewModel() {
    val selectedPersonality: StateFlow<PersonalityProfile> =
        repository.selectedPersonality.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = PersonalityProfile.NATURAL,
        )

    fun selectPersonality(profile: PersonalityProfile) {
        viewModelScope.launch {
            repository.selectPersonality(profile)
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

class PersonalityViewModelFactory(
    private val repository: PersonalityPreferencesRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(PersonalityViewModel::class.java)) {
            "Unsupported ViewModel class: " + modelClass.name
        }
        return PersonalityViewModel(repository) as T
    }
}
