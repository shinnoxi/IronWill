package com.example.ironwill.ui.home

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ironwill.ui.theme.PrimaryBlue
import com.example.ironwill.ui.theme.SurfaceContainer
import com.example.ironwill.ui.theme.SurfaceContainerHigh
import com.example.ironwill.ui.theme.SurfaceContainerHighest
import com.example.ironwill.ui.theme.SurfaceFloor
import com.example.ironwill.ui.theme.TertiaryGreen
import com.example.ironwill.ui.theme.TextPrimary
import com.example.ironwill.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale

private val CardDark = SurfaceContainerHigh
private val CardInnerDark = SurfaceContainer
private val BorderSubtle = SurfaceContainerHighest
private val AccentGreen = TertiaryGreen
private val PrBadgeBg = SurfaceContainerHigh

@Composable
fun HomeScreen(
    onProfileClick: () -> Unit = {},
    onStartWorkout: () -> Unit = {},
    viewModel: HomeViewModel = viewModel()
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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
        ) {
            // 0. Resume Workout Banner if active
            if (isWorkoutActive) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onStartWorkout() },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = TertiaryGreen.copy(alpha = 0.15f)),
                        border = BorderStroke(1.dp, TertiaryGreen)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(TertiaryGreen)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(text = "Workout in Progress", color = TertiaryGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(text = activeWorkoutTitle, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Button(
                                onClick = { onStartWorkout() },
                                colors = ButtonDefaults.buttonColors(containerColor = TertiaryGreen),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Resume", color = SurfaceFloor, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 1. Top Bar (Home + Profile Icon)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Home",
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(CardDark)
                            .clickable { onProfileClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = "Profile",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 2. Greeting & Week Badge
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = viewModel.dynamicGreeting,
                            color = TextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(AccentGreen)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "WEEK ${viewModel.weekOfBlock} OF BLOCK",
                                color = AccentGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                    Text(
                        text = "Ready for today's session? Push hypertrophy is queued.",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
            }

            // 3. Log Session Card (+ Start Empty Workout & Saved Routines)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "LOG SESSION",
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp
                                )
                            }
                            Text(
                                text = "Gym Mode Active",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }

                        Button(
                            onClick = {
                                viewModel.startEmptyWorkout { onStartWorkout() }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Start Empty Workout",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SAVED ROUTINES",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = "${viewModel.savedRoutines.size} active",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showGoalDialog = true },
                        title = "Workouts",
                        mainValue = "${viewModel.workoutsCompletedThisWeek}",
                        subValue = "/${viewModel.weeklyWorkoutGoal}",
                        footer = "this week"
                    )

                    StatCard(
                        modifier = Modifier.weight(1f),
                        title = "Volume",
                        mainValue = formatVolumeShort(viewModel.totalVolumeKg),
                        subValue = "",
                        footer = "kg lifted"
                    )

                    StatCard(
                        modifier = Modifier.weight(1f),
                        title = "Streak",
                        mainValue = "${viewModel.activeStreakDays}",
                        subValue = " d",
                        footer = "active streak",
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = "Streak",
                                tint = AccentGreen,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            // 5. Recent Workouts Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Workouts",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (showAllWorkouts) "Show less" else "View all>",
                        color = PrimaryBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { showAllWorkouts = !showAllWorkouts }
                    )
                }
            }

            // 6. Recent Workouts List
            items(displayedWorkouts, key = { it.id }) { session ->
                RecentWorkoutCard(session = session)
            }
        }

        // نافذة تعديل هدف التمارين الأسبوعي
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
        shape = RoundedCornerShape(12.dp),
        color = CardInnerDark,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = routine.title,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                if (routine.isNextUp) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(PrimaryBlue)
                    )
                }
            }
            Text(
                text = routine.muscles,
                color = TextSecondary,
                fontSize = 11.sp,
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
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                trailingIcon?.invoke()
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = mainValue,
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                if (subValue.isNotEmpty()) {
                    Text(
                        text = subValue,
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }
            Text(
                text = footer,
                color = TextSecondary,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun RecentWorkoutCard(session: WorkoutSession) {
    val numberFormatter = remember { NumberFormat.getNumberInstance(Locale.US) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = session.title,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${session.timeAgo}  •  ${session.durationMin} min  •  ${session.exercises.size} exercises",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${numberFormatter.format(session.totalVolumeKg)} kg",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "work volume",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            val topEx = session.highlightExercise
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
                            tint = TextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = session.customHighlightText,
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    session.rpeText?.let {
                        Text(text = it, color = TextSecondary, fontSize = 12.sp)
                    }
                }
            } else if (topEx != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = CardInnerDark
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (topEx.isPr) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = PrBadgeBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEvents,
                                        contentDescription = "PR",
                                        tint = AccentGreen,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = "PR",
                                        color = AccentGreen,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        val weightClean = if (topEx.weightKg % 1f == 0f) {
                            topEx.weightKg.toInt().toString()
                        } else {
                            topEx.weightKg.toString()
                        }
                        Text(
                            text = "${topEx.name} $weightClean kg × ${topEx.reps} reps",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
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
        containerColor = CardDark,
        title = { Text("Weekly Workout Goal", color = TextPrimary) },
        text = {
            OutlinedTextField(
                value = goalInput,
                onValueChange = { goalInput = it },
                label = { Text("Workouts per week (1-14)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = darkTextFieldColors()
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(goalInput.toIntOrNull() ?: currentGoal) },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
            ) {
                Text("Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun darkTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedBorderColor = PrimaryBlue,
    unfocusedBorderColor = BorderSubtle,
    focusedLabelColor = PrimaryBlue,
    unfocusedLabelColor = TextSecondary
)

private fun formatVolumeShort(volumeKg: Int): String {
    return if (volumeKg >= 1000) {
        String.format(Locale.US, "%.1fk", volumeKg / 1000.0)
    } else {
        volumeKg.toString()
    }
}
