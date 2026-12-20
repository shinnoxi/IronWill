package com.example.ironwill.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ironwill.IronWillApplication
import com.example.ironwill.R
import com.example.ironwill.domain.repository.ExerciseRepository
import com.example.ironwill.ui.components.EmptyState
import com.example.ironwill.ui.components.HorizontalSegmentedControl
import com.example.ironwill.ui.components.LoadingState
import com.example.ironwill.ui.components.SearchBar
import com.example.ironwill.ui.components.ScreenHeader
import com.example.ironwill.ui.library.ExerciseCard
import com.example.ironwill.ui.library.LibraryExerciseUi
import com.example.ironwill.ui.library.LibraryViewModel
import com.example.ironwill.ui.theme.Dimens

/**
 * Bottom Sheet for selecting exercises during an active workout.
 * Reuses LibraryViewModel search and filter logic directly to avoid code duplication.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisePickerBottomSheet(
    onExerciseSelected: (LibraryExerciseUi) -> Unit,
    onDismiss: () -> Unit,
    exerciseRepository: ExerciseRepository = (LocalContext.current.applicationContext as IronWillApplication).container.exerciseRepository,
    libraryViewModel: LibraryViewModel = viewModel(factory = LibraryViewModel.provideFactory(exerciseRepository))
) {
    val state by libraryViewModel.state.collectAsState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(horizontal = Dimens.paddingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingLarge)
        ) {
            ScreenHeader(title = stringResource(R.string.select_exercise_title))

            Column(modifier = Modifier.fillMaxWidth()) {
                SearchBar(
                    query = state.searchQuery,
                    onQueryChange = libraryViewModel::onSearchQueryChanged
                )
                HorizontalSegmentedControl(
                    items = state.muscleFilters,
                    selectedItem = state.selectedMuscleFilter,
                    onItemSelected = libraryViewModel::onMuscleFilterSelected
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
                        contentPadding = PaddingValues(bottom = Dimens.paddingLarge)
                    ) {
                        items(state.filteredExercises, key = { it.id }) { exercise ->
                            ExerciseCard(
                                exercise = exercise,
                                onClick = {
                                    onExerciseSelected(exercise)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
