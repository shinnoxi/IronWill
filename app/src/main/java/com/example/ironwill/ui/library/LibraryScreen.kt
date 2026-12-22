package com.example.ironwill.ui.library

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ironwill.IronWillApplication
import com.example.ironwill.R
import com.example.ironwill.domain.model.Exercise
import com.example.ironwill.ui.components.AppCard
import com.example.ironwill.ui.components.AppTextField
import com.example.ironwill.ui.components.EmptyState
import com.example.ironwill.ui.components.HorizontalSegmentedControl
import com.example.ironwill.ui.components.LoadingState
import com.example.ironwill.ui.components.PrimaryButton
import com.example.ironwill.ui.components.SearchBar
import com.example.ironwill.ui.components.ScreenHeader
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
    val selectedExercise by viewModel.selectedExercise.collectAsState()
    var showAddExerciseSheet by remember { mutableStateOf(false) }

    LibraryContent(
        state = state,
        onQueryChange = viewModel::onSearchQueryChanged,
        onFilterSelected = viewModel::onMuscleFilterSelected,
        onExerciseClick = { exercise ->
            viewModel.selectExercise(exercise.id)
            onExerciseClick(exercise)
        },
        onAddExerciseClick = {
            showAddExerciseSheet = true
            onAddExerciseClick()
        }
    )

    selectedExercise?.let { exercise ->
        ExerciseDetailBottomSheet(
            exercise = exercise,
            onDismiss = viewModel::clearSelectedExercise
        )
    }

    if (showAddExerciseSheet) {
        val muscleCategories = remember(state.muscleFilters) {
            state.muscleFilters.filterNot { it.equals("All", ignoreCase = true) }
        }
        AddExerciseBottomSheet(
            muscleCategories = muscleCategories,
            initialMuscle = state.selectedMuscleFilter.takeIf {
                !it.equals("All", ignoreCase = true) && it in muscleCategories
            } ?: muscleCategories.firstOrNull().orEmpty(),
            onSave = { name, primaryMuscle, equipment, notes ->
                viewModel.insertCustomExercise(
                    name = name,
                    primaryMuscle = primaryMuscle,
                    equipment = equipment,
                    notes = notes
                )
                showAddExerciseSheet = false
            },
            onDismiss = { showAddExerciseSheet = false }
        )
    }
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
            
            // Header with title and add icon button aligned to the end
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

            // Visually connected block: SearchBar directly above HorizontalSegmentedControl
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseDetailBottomSheet(
    exercise: Exercise,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.paddingMedium)
                .padding(bottom = Dimens.paddingLarge),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium)
        ) {
            Text(
                text = exercise.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                    val primary = exercise.primaryMuscles
                        .joinToString(", ") { it.replaceFirstChar { c -> c.uppercase() } }
                        .ifBlank { exercise.category.replaceFirstChar { it.uppercase() } }
                    Text(
                        text = "${stringResource(R.string.primary_muscle_label)}: $primary",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (exercise.secondaryMuscles.isNotEmpty()) {
                        val secondary = exercise.secondaryMuscles
                            .joinToString(", ") { it.replaceFirstChar { c -> c.uppercase() } }
                        Text(
                            text = "${stringResource(R.string.secondary_muscles_label)}: $secondary",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${stringResource(R.string.equipment_label)}: ${exercise.equipment?.replaceFirstChar { it.uppercase() } ?: "Bodyweight"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${stringResource(R.string.level_label)}: ${exercise.level.replaceFirstChar { it.uppercase() }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = stringResource(R.string.instructions_label),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (exercise.instructions.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_instructions_available),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                    exercise.instructions.forEachIndexed { index, step ->
                        Text(
                            text = "${index + 1}. $step",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddExerciseBottomSheet(
    muscleCategories: List<String>,
    initialMuscle: String,
    onSave: (name: String, primaryMuscle: String, equipment: String, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf(false) }
    var selectedMuscle by remember { mutableStateOf(initialMuscle) }
    var equipment by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = Dimens.paddingMedium)
                .padding(bottom = Dimens.paddingLarge),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium)
        ) {
            Text(
                text = stringResource(R.string.create_custom_exercise_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            AppTextField(
                value = name,
                onValueChange = {
                    name = it
                    if (nameError && it.isNotBlank()) {
                        nameError = false
                    }
                },
                label = stringResource(R.string.exercise_name_label),
                placeholder = stringResource(R.string.exercise_name_placeholder),
                isError = nameError,
                errorMessage = stringResource(R.string.exercise_name_required),
                singleLine = true
            )

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingExtraSmall)) {
                Text(
                    text = stringResource(R.string.primary_muscle_label),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalSegmentedControl(
                    items = muscleCategories,
                    selectedItem = selectedMuscle,
                    onItemSelected = { selectedMuscle = it }
                )
            }

            AppTextField(
                value = equipment,
                onValueChange = { equipment = it },
                label = stringResource(R.string.equipment_label),
                placeholder = stringResource(R.string.equipment_placeholder),
                singleLine = true
            )

            AppTextField(
                value = notes,
                onValueChange = { notes = it },
                label = stringResource(R.string.notes_instructions_label),
                placeholder = stringResource(R.string.notes_instructions_placeholder),
                singleLine = false
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                PrimaryButton(
                    onClick = {
                        if (name.isBlank()) {
                            nameError = true
                        } else {
                            onSave(name, selectedMuscle, equipment, notes)
                        }
                    },
                    modifier = Modifier.weight(2f)
                ) {
                    Text(
                        text = stringResource(R.string.save_exercise),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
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
