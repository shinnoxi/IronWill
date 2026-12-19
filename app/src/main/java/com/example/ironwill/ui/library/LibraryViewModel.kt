package com.example.ironwill.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ironwill.domain.repository.ExerciseRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class LibraryViewModel(
    private val exerciseRepository: ExerciseRepository
) : ViewModel() {

    private val _state = MutableStateFlow(LibraryUiState(isLoading = true))
    val state: StateFlow<LibraryUiState> = _state.asStateFlow()

    private val searchQuery = MutableStateFlow("")
    private val selectedMuscle = MutableStateFlow("All")

    private val muscleMapping = mapOf(
        "Chest" to listOf("chest"),
        "Back" to listOf("lats", "lower back", "middle back", "traps"),
        "Shoulders" to listOf("shoulders", "neck"),
        "Arms" to listOf("biceps", "triceps", "forearms"),
        "Legs" to listOf("quadriceps", "hamstrings", "calves", "glutes", "abductors", "adductors"),
        "Core" to listOf("abdominals")
    )

    init {
        observeExercises()
    }

    @OptIn(FlowPreview::class)
    private fun observeExercises() {
        viewModelScope.launch {
            // Why: Combine search and muscle filter reactively with debounce on query
            val combinedFlow = searchQuery
                .debounce(300L)
                .distinctUntilChanged()
                .combine(selectedMuscle) { query, muscle ->
                    Pair(query, muscle)
                }

            combinedFlow.collectLatest { (query, muscle) ->
                val musclesList = muscleMapping[muscle] ?: emptyList()
                val hasMuscle = if (muscle.equals("All", ignoreCase = true)) false else true

                exerciseRepository.searchAndFilterExercises(query, hasMuscle, musclesList)
                    .collect { domainExercises ->
                        val uiExercises = domainExercises.map { it.toLibraryUi() }
                        _state.update { 
                            it.copy(
                                exercises = uiExercises, 
                                isLoading = false,
                                searchQuery = query,
                                selectedMuscleFilter = muscle
                            ) 
                        }
                    }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onMuscleFilterSelected(filter: String) {
        selectedMuscle.value = filter
    }

    companion object {
        fun provideFactory(repository: ExerciseRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return LibraryViewModel(repository) as T
                }
            }
    }
}
