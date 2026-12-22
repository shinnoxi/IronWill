package com.example.ironwill.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ironwill.domain.model.Exercise
import com.example.ironwill.domain.repository.ExerciseRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class LibraryViewModel(
    private val exerciseRepository: ExerciseRepository
) : ViewModel() {

    private val _state = MutableStateFlow(LibraryUiState(isLoading = true))
    val state: StateFlow<LibraryUiState> = _state.asStateFlow()

    private val _selectedExercise = MutableStateFlow<Exercise?>(null)
    val selectedExercise: StateFlow<Exercise?> = _selectedExercise.asStateFlow()

    private val searchQuery = MutableStateFlow("")
    private val selectedMuscle = MutableStateFlow("All")

    private val muscleMapping = mapOf(
        "Chest" to listOf("chest"),
        "Back" to listOf("back", "lats", "lower back", "middle back", "traps"),
        "Shoulders" to listOf("shoulders", "neck"),
        "Arms" to listOf("arms", "biceps", "triceps", "forearms"),
        "Legs" to listOf("legs", "quadriceps", "hamstrings", "calves", "glutes", "abductors", "adductors"),
        "Core" to listOf("core", "abdominals")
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

    fun selectExercise(id: String) {
        viewModelScope.launch {
            _selectedExercise.value = exerciseRepository.getExerciseById(id)
        }
    }

    fun clearSelectedExercise() {
        _selectedExercise.value = null
    }

    fun insertCustomExercise(
        name: String,
        primaryMuscle: String,
        equipment: String,
        notes: String
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return

        val trimmedEquipment = equipment.trim().ifBlank { null }
        val instructions = notes.trim()
            .takeIf { it.isNotEmpty() }
            ?.let { listOf(it) }
            ?: emptyList()

        val customExercise = Exercise(
            id = "custom_${UUID.randomUUID()}",
            name = trimmedName,
            category = "strength",
            level = "custom",
            equipment = trimmedEquipment,
            instructions = instructions,
            imagePaths = emptyList(),
            primaryMuscles = listOf(primaryMuscle.lowercase()),
            secondaryMuscles = emptyList(),
            isCustom = true
        )

        viewModelScope.launch {
            exerciseRepository.insertCustomExercise(customExercise)
        }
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
