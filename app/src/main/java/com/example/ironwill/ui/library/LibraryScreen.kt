package com.example.ironwill.ui.library

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ironwill.IronWillApplication
import com.example.ironwill.R
import com.example.ironwill.data.WorkoutDateUtils
import com.example.ironwill.data.WorkoutRepository
import com.example.ironwill.ui.components.AppTextField
import com.example.ironwill.ui.components.EmptyState
import com.example.ironwill.ui.components.HorizontalSegmentedControl
import com.example.ironwill.ui.components.LoadingState
import com.example.ironwill.ui.components.ScreenHeader
import com.example.ironwill.ui.components.SearchBar
import com.example.ironwill.ui.home.ExerciseEntry
import com.example.ironwill.ui.home.WorkoutSession
import com.example.ironwill.ui.theme.Dimens
import com.example.ironwill.ui.theme.IronWillTheme

@Composable
fun LibraryScreen(
    onExerciseClick: (LibraryExerciseUi) -> Unit = {},
    onAddExerciseClick: () -> Unit = {},
    viewModel: LibraryViewModel = viewModel(
        factory = LibraryViewModel.provideFactory(
            (LocalContext.current.applicationContext as IronWillApplication).container.exerciseRepository
        )
    )
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var selectedExercise by remember { mutableStateOf<LibraryExerciseUi?>(null) }

    LibraryContent(
        state = state,
        onQueryChange = viewModel::onSearchQueryChanged,
        onFilterSelected = viewModel::onMuscleFilterSelected,
        onExerciseClick = { exercise ->
            selectedExercise = exercise
            onExerciseClick(exercise)
        },
        onAddExerciseClick = onAddExerciseClick
    )

    selectedExercise?.let { exercise ->
        AddToWorkoutDialog(
            exerciseName = exercise.name,
            onDismiss = { selectedExercise = null },
            onConfirm = { weight, sets, reps ->
                val now = System.currentTimeMillis()
                val entries = (1..sets).map { n ->
                    ExerciseEntry(
                        id = now + n,
                        name = exercise.name,
                        weightKg = weight,
                        reps = reps,
                        isPr = false
                    )
                }
                WorkoutRepository.add(
                    WorkoutSession(
                        id = now,
                        title = exercise.name,
                        timeAgo = WorkoutDateUtils.formatTimeAgo(now),
                        durationMin = 1,
                        exercises = entries,
                        createdAt = now
                    )
                )
                Toast.makeText(context, "${exercise.name} added", Toast.LENGTH_SHORT).show()
                selectedExercise = null
            }
        )
    }
}

@Composable
private fun AddToWorkoutDialog(
    exerciseName: String,
    onDismiss: () -> Unit,
    onConfirm: (weight: Float, sets: Int, reps: Int) -> Unit
) {
    var weightInput by remember { mutableStateOf("") }
    var setsInput by remember { mutableStateOf("3") }
    var repsInput by remember { mutableStateOf("10") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = exerciseName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                Text("Weight (kg)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AppTextField(
                    value = weightInput,
                    onValueChange = { weightInput = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                    placeholder = "Weight",
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Text("Sets", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AppTextField(
                    value = setsInput,
                    onValueChange = { setsInput = it.filter { c -> c.isDigit() }.take(2) },
                    placeholder = "Sets",
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Text("Reps", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AppTextField(
                    value = repsInput,
                    onValueChange = { repsInput = it.filter { c -> c.isDigit() }.take(3) },
                    placeholder = "Reps",
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val w = weightInput.toFloatOrNull() ?: 0f
                val s = (setsInput.toIntOrNull() ?: 3).coerceIn(1, 20)
                val r = repsInput.toIntOrNull() ?: 10
                onConfirm(w, s, r)
            }) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun LibraryContent(
    state: LibraryUiState,
    onQueryChange: (String) -> Unit,
    onFilterSelected: (String) -> Unit,
    onExerciseClick: (LibraryExerciseUi) -> Unit,
    onAddExerciseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = Dimens.paddingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingLarge)
        ) {
            Spacer(modifier = Modifier.height(Dimens.spacingSmall))

            ScreenHeader(
                title = stringResource(R.string.exercise_library_title),
                endAction = {
                    IconButton(onClick = onAddExerciseClick) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.add_exercise_desc),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                SearchBar(
                    query = state.searchQuery,
                    onQueryChange = onQueryChange
                )
                HorizontalSegmentedControl(
                    items = state.muscleFilters,
                    selectedItem = state.selectedMuscleFilter,
                    onItemSelected = onFilterSelected
                )
            }

            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingState()
                    }
                }
                state.filteredExercises.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(
                            title = stringResource(R.string.no_exercises_title),
                            subtitle = stringResource(R.string.no_exercises_subtitle)
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                        contentPadding = PaddingValues(bottom = Dimens.bottomNavHeight)
                    ) {
                        items(state.filteredExercises, key = { it.id }) { exercise ->
                            ExerciseCard(
                                exercise = exercise,
                                onClick = { onExerciseClick(exercise) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LibraryContentPreview() {
    IronWillTheme {
        LibraryContent(
            state = LibraryUiState(
                exercises = listOf(
                    LibraryExerciseUi("1", "Barbell Bench Press", "Chest", "Barbell"),
                    LibraryExerciseUi("2", "Lat Pulldown", "Back", "Cable")
                )
            ),
            onQueryChange = {},
            onFilterSelected = {},
            onExerciseClick = {},
            onAddExerciseClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LibraryContentEmptyPreview() {
    IronWillTheme {
        LibraryContent(
            state = LibraryUiState(
                searchQuery = "Nonexistent",
                exercises = listOf(
                    LibraryExerciseUi("1", "Barbell Bench Press", "Chest", "Barbell")
                )
            ),
            onQueryChange = {},
            onFilterSelected = {},
            onExerciseClick = {},
            onAddExerciseClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LibraryContentLoadingPreview() {
    IronWillTheme {
        LibraryContent(
            state = LibraryUiState(isLoading = true),
            onQueryChange = {},
            onFilterSelected = {},
            onExerciseClick = {},
            onAddExerciseClick = {}
        )
    }
}