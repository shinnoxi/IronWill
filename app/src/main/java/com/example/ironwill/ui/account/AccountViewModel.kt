package com.example.ironwill.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ironwill.data.fake.FakeSettingsRepository
import com.example.ironwill.domain.model.AuthState
import com.example.ironwill.domain.model.WeightUnit
import com.example.ironwill.domain.repository.AuthRepository
import com.example.ironwill.domain.repository.SettingsRepository
import com.example.ironwill.domain.repository.WorkoutVideoRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AccountViewModel(
    private val settingsRepository: SettingsRepository = FakeSettingsRepository(),
    private val authRepository: AuthRepository? = null,
    private val workoutVideoRepository: WorkoutVideoRepository? = null
) : ViewModel() {

    private val _state = MutableStateFlow(AccountUiState())
    val state: StateFlow<AccountUiState> = _state.asStateFlow()

    init {
        observeSettings()
        observeUser()
        observeWorkoutVideos()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.observeSettings().collect { settings ->
                _state.update { it.copy(userSettings = settings) }
            }
        }
    }

    private fun observeUser() {
        authRepository?.let { repo ->
            viewModelScope.launch {
                repo.authState.collect { authState ->
                    when (authState) {
                        is AuthState.Authenticated -> {
                            _state.update {
                                it.copy(
                                    userDisplayName = authState.user.displayName,
                                    userEmail = authState.user.email,
                                    userAvatarUrl = authState.user.avatarUrl
                                )
                            }
                        }
                        else -> {
                            _state.update {
                                it.copy(
                                    userDisplayName = "Athlete",
                                    userEmail = "",
                                    userAvatarUrl = null
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeWorkoutVideos() {
        val videoRepo = workoutVideoRepository ?: return
        viewModelScope.launch {
            val videosFlow = if (authRepository != null) {
                authRepository.authState
                    .map { (it as? AuthState.Authenticated)?.user?.id }
                    .distinctUntilChanged()
                    .flatMapLatest { userId -> videoRepo.observeVideos(userId) }
            } else {
                videoRepo.observeVideos(null)
            }

            val dateFormat = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
            videosFlow.collect { videos ->
                val uiVideos = videos.map { video ->
                    WorkoutVideoUi(
                        id = video.id,
                        exerciseName = video.exerciseName,
                        dateFormatted = dateFormat.format(Date(video.createdAt)),
                        videoUri = video.videoUri
                    )
                }
                _state.update { it.copy(workoutVideos = uiVideos) }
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
        fun provideFactory(
            repository: SettingsRepository = FakeSettingsRepository(),
            authRepository: AuthRepository? = null,
            workoutVideoRepository: WorkoutVideoRepository? = null
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AccountViewModel(repository, authRepository, workoutVideoRepository) as T
                }
            }
    }
}
