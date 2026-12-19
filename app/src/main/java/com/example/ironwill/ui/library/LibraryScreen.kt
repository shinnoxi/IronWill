package com.example.ironwill.ui.library

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ironwill.IronWillApplication
import com.example.ironwill.R
import com.example.ironwill.ui.components.EmptyState
import com.example.ironwill.ui.components.HorizontalSegmentedControl
import com.example.ironwill.ui.components.LoadingState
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

    LibraryContent(
        state = state,
        onQueryChange = viewModel::onSearchQueryChanged,
        onFilterSelected = viewModel::onMuscleFilterSelected,
        onExerciseClick = onExerciseClick,
        onAddExerciseClick = onAddExerciseClick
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
