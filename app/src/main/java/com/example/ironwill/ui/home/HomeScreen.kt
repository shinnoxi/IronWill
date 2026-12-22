package com.example.ironwill.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.ironwill.IronWillApplication
import com.example.ironwill.R
import com.example.ironwill.data.WorkoutDateUtils
import com.example.ironwill.domain.model.WorkoutSession
import com.example.ironwill.ui.components.*
import com.example.ironwill.ui.theme.Dimens
import com.example.ironwill.ui.theme.IronWillTheme
import java.text.NumberFormat
import java.util.Locale

@Composable
fun HomeScreen(
    onProfileClick: () -> Unit = {},
    onStartWorkout: () -> Unit = {},
    viewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.provideFactory(
            (LocalContext.current.applicationContext as IronWillApplication).container.workoutRepository,
            (LocalContext.current.applicationContext as IronWillApplication).container.authRepository
        )
    )
) {
    var showAllWorkouts by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }

    val recentWorkouts by viewModel.recentWorkouts.collectAsState()
    val displayedWorkouts = if (showAllWorkouts) {
        recentWorkouts
    } else {
        recentWorkouts.take(3)
    }

    val isWorkoutActive by ActiveWorkoutManager.isActive.collectAsState()
    val activeWorkoutTitle by ActiveWorkoutManager.workoutTitle.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Dimens.paddingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingLarge),
            contentPadding = PaddingValues(top = Dimens.paddingMedium, bottom = Dimens.bottomNavHeight)
        ) {
            // 0. Resume Workout Banner if active
            if (isWorkoutActive) {
                item {
                    AppCard(
                        modifier = Modifier.clickable { onStartWorkout() },
                        containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(Dimens.spacingMedium)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.tertiary)
                                )
                                Spacer(modifier = Modifier.width(Dimens.spacingSmall))
                                Column {
                                    Text(
                                        text = stringResource(R.string.workout_in_progress),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = activeWorkoutTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Button(
                                onClick = onStartWorkout,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                                shape = RoundedCornerShape(Dimens.cornerRadiusSmall)
                            ) {
                                Text(
                                    text = stringResource(R.string.resume),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onTertiary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 1. Top Bar (Home + Profile Icon/Avatar)
            item {
                ScreenHeader(
                    title = stringResource(R.string.home_title),
                    endAction = {
                        Box(
                            modifier = Modifier
                                .size(Dimens.buttonHeightSmall)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { onProfileClick() },
                            contentAlignment = Alignment.Center
                        ) {
                            val avatarUrl = viewModel.userAvatarUrl
                            if (!avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = avatarUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(Dimens.iconSizeMedium)
                                )
                            }
                        }
                    }
                )
            }

            // 2. Greeting & Week Badge
            item {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = viewModel.dynamicGreeting,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(Dimens.spacingSmall)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiary)
                            )
                            Spacer(modifier = Modifier.width(Dimens.spacingSmall))
                            Text(
                                text = stringResource(R.string.week_of_block_format, viewModel.weekOfBlock),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.home_greeting_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 3. Log Session Card (+ Start Empty Workout & Saved Routines)
            item {
                AppCard {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(Dimens.iconSizeSmall)
                                )
                                Spacer(modifier = Modifier.width(Dimens.spacingExtraSmall))
                                Text(
                                    text = stringResource(R.string.log_session),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = stringResource(R.string.gym_mode_active),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        PrimaryButton(
                            onClick = { viewModel.startEmptyWorkout { onStartWorkout() } }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(Dimens.iconSizeMedium)
                            )
                            Spacer(modifier = Modifier.width(Dimens.spacingSmall))
                            Text(
                                text = stringResource(R.string.start_empty_workout),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.saved_routines),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.active_routines_count, viewModel.savedRoutines.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium)
                        ) {
                            items(viewModel.savedRoutines) { routine ->
                                RoutineMiniCard(
                                    routine = routine,
                                    onClick = {
                                        viewModel.startFromRoutine(routine) { onStartWorkout() }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 4. Stats Row (Workouts | Volume | Streak)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium)
                ) {
                    StatCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showGoalDialog = true },
                        title = stringResource(R.string.workouts),
                        mainValue = viewModel.workoutsCompletedThisWeek.toString(),
                        subValue = "/${viewModel.weeklyWorkoutGoal}",
                        footer = stringResource(R.string.this_week)
                    )

                    StatCard(
                        modifier = Modifier.weight(1f),
                        title = stringResource(R.string.volume),
                        mainValue = formatVolumeShort(viewModel.totalVolumeKg),
                        subValue = "",
                        footer = stringResource(R.string.kg_lifted)
                    )

                    StatCard(
                        modifier = Modifier.weight(1f),
                        title = stringResource(R.string.streak),
                        mainValue = viewModel.activeStreakDays.toString(),
                        subValue = " d",
                        footer = stringResource(R.string.active_streak),
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(Dimens.iconSizeSmall)
                            )
                        }
                    )
                }
            }

            // 5. Recent Workouts Header
            item {
                SectionHeader(
                    title = stringResource(R.string.recent_workouts),
                    actionText = if (showAllWorkouts) stringResource(R.string.show_less) else stringResource(R.string.view_all),
                    onActionClick = { showAllWorkouts = !showAllWorkouts }
                )
            }

            // 6. Recent Workouts List
            items(displayedWorkouts, key = { it.id }) { session ->
                RecentWorkoutCard(session = session)
            }
        }

        // Weekly workout goal dialog
        if (showGoalDialog) {
            WeeklyGoalDialog(
                currentGoal = viewModel.weeklyWorkoutGoal,
                onDismiss = { showGoalDialog = false },
                onSave = {
                    viewModel.updateWeeklyGoal(it)
                    showGoalDialog = false
                }
            )
        }
    }
}

@Composable
private fun RoutineMiniCard(
    routine: SavedRoutine,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(138.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        Column(
            modifier = Modifier.padding(Dimens.paddingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingExtraSmall)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = routine.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (routine.isNextUp) {
                    Spacer(modifier = Modifier.width(Dimens.spacingSmall))
                    Box(
                        modifier = Modifier
                            .size(Dimens.spacingSmall)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
            Text(
                text = routine.muscles,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    title: String,
    mainValue: String,
    subValue: String,
    footer: String,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    AppCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                trailingIcon?.invoke()
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = mainValue,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subValue.isNotEmpty()) {
                    Text(
                        text = subValue,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }
            Text(
                text = footer,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecentWorkoutCard(session: WorkoutSession) {
    val numberFormatter = remember { NumberFormat.getNumberInstance(Locale.US) }
    val timeAgoStr = WorkoutDateUtils.formatTimeAgo(session.startedAt)

    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingExtraSmall)) {
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$timeAgoStr  •  ${session.durationMin} min  •  ${session.exercisesCount} exercises",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${numberFormatter.format(session.totalVolumeKg)} kg",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.work_volume),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val topEx = session.highlightSet
            if (session.customHighlightText != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(Dimens.iconSizeSmall)
                        )
                        Spacer(modifier = Modifier.width(Dimens.spacingSmall))
                        Text(
                            text = session.customHighlightText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    session.rpeText?.let {
                        Text(text = it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else if (topEx != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Dimens.cornerRadiusSmall),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Dimens.paddingSmall, vertical = Dimens.spacingSmall),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (topEx.isPr) {
                            Surface(
                                shape = RoundedCornerShape(Dimens.spacingExtraSmall),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = Dimens.spacingSmall, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEvents,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(Dimens.spacingMedium)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = stringResource(R.string.pr_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(Dimens.spacingSmall))
                        }
                        val weightClean = if (topEx.weightKg % 1f == 0f) {
                            topEx.weightKg.toInt().toString()
                        } else {
                            topEx.weightKg.toString()
                        }
                        Text(
                            text = "${topEx.exerciseName} $weightClean kg × ${topEx.reps} reps",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyGoalDialog(
    currentGoal: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var goalInput by remember { mutableStateOf(currentGoal.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(R.string.weekly_workout_goal_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            AppTextField(
                value = goalInput,
                onValueChange = { goalInput = it },
                placeholder = stringResource(R.string.workouts_per_week_label),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(goalInput.toIntOrNull() ?: currentGoal) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(
                    text = stringResource(R.string.save),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.cancel),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

private fun formatVolumeShort(volumeKg: Int): String {
    return if (volumeKg >= 1000) {
        String.format(Locale.US, "%.1fk", volumeKg / 1000.0)
    } else {
        volumeKg.toString()
    }
}
