package com.example.ironwill.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ironwill.data.fake.FakeSettingsRepository
import com.example.ironwill.domain.model.WeightUnit
import com.example.ironwill.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AccountViewModel(
    private val settingsRepository: SettingsRepository = FakeSettingsRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(
        AccountUiState(
            workoutVideos = listOf(
                WorkoutVideoUi("1", "Bench Press Form Check", "Yesterday, 4:30 PM"),
                WorkoutVideoUi("2", "Squat 100kg Heavy Set", "3 days ago")
            )
        )
    )
    val state: StateFlow<AccountUiState> = _state.asStateFlow()

    init {
        observeSettings()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.observeSettings().collect { settings ->
                _state.update { it.copy(userSettings = settings) }
            }
        }
    }

    fun onWeightUnitChanged(unit: WeightUnit) {
        viewModelScope.launch {
            settingsRepository.updateWeightUnit(unit)
        }
    }

    fun onRestTimerChanged(seconds: Int) {
        viewModelScope.launch {
            settingsRepository.updateDefaultRestTimer(seconds)
        }
    }

    fun onNotificationsToggled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateNotificationsEnabled(enabled)
        }
    }

    companion object {
        fun provideFactory(repository: SettingsRepository = FakeSettingsRepository()): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AccountViewModel(repository) as T
                }
            }
    }
}
