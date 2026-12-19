package com.example.ironwill.ui.library

data class LibraryUiState(
    val searchQuery: String = "",
    val selectedMuscleFilter: String = "All",
    val muscleFilters: List<String> = listOf("All", "Chest", "Back", "Shoulders", "Arms", "Legs", "Core"),
    val exercises: List<LibraryExerciseUi> = emptyList(),
    val isLoading: Boolean = false
) {
    val filteredExercises: List<LibraryExerciseUi>
        get() = exercises.filter { exercise ->
            val matchesSearch = exercise.name.contains(searchQuery, ignoreCase = true) ||
                    exercise.primaryMuscle.contains(searchQuery, ignoreCase = true) ||
                    exercise.equipment.contains(searchQuery, ignoreCase = true)
            val matchesMuscle = selectedMuscleFilter == "All" || exercise.primaryMuscle.equals(selectedMuscleFilter, ignoreCase = true)
            matchesSearch && matchesMuscle
        }
}
