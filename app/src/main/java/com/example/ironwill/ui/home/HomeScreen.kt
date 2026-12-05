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
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.NumberFormat
import java.util.Locale

// ألوان مطابقة تماماً للصورة
private val BgDark = Color(0xFF111214)
private val CardDark = Color(0xFF1C1E22)
private val CardInnerDark = Color(0xFF141518)
private val BorderSubtle = Color(0xFF2A2D34)
private val PrimaryBlue = Color(0xFF4F6DF5)
private val AccentGreen = Color(0xFF22C55E)
private val PrBadgeBg = Color(0xFF143524)
private val TextPrimary = Color(0xFFF3F4F6)
private val TextSecondary = Color(0xFF9CA3AF)

@Composable
fun HomeScreen(
    onProfileClick: () -> Unit = {},
    viewModel: HomeViewModel = viewModel()
) {
    var showAllWorkouts by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }

    val displayedWorkouts = if (showAllWorkouts) {
        viewModel.recentWorkouts
    } else {
        viewModel.recentWorkouts.take(3)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = BgDark
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
        ) {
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
                            text = "Good evening, ${viewModel.userName}",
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
                            onClick = { viewModel.startEmptyWorkout() },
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
                                    onClick = { viewModel.startFromRoutine(routine) }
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
                    // Workouts Card (اضغطي عليه لتعديل الهدف الأسبوعي)
                    StatCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showGoalDialog = true },
                        title = "Workouts",
                        mainValue = "${viewModel.workoutsCompletedThisWeek}",
                        subValue = "/${viewModel.weeklyWorkoutGoal}",
                        footer = "this week"
                    )

                    // Volume Card
                    StatCard(
                        modifier = Modifier.weight(1f),
                        title = "Volume",
                        mainValue = formatVolumeShort(viewModel.totalVolumeKg),
                        subValue = "",
                        footer = "kg lifted"
                    )

                    // Streak Card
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

        // نافذة إضافة تمرينة جديدة وتسجيل التمارين والعدات
        if (viewModel.isWorkoutDialogOpen) {
            ActiveWorkoutDialog(viewModel = viewModel)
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

            // الشريط الداخلي لأهم تمرينة أو PR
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
private fun ActiveWorkoutDialog(viewModel: HomeViewModel) {
    var exerciseName by remember { mutableStateOf("") }
    var weightText by remember { mutableStateOf("") }
    var repsText by remember { mutableStateOf("") }
    var isPr by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = { viewModel.isWorkoutDialogOpen = false }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CardDark),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Log Workout Session",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                // اسم التمرينة والمدة
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = viewModel.activeWorkoutTitle,
                        onValueChange = { viewModel.activeWorkoutTitle = it },
                        label = { Text("Workout Name", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(2f),
                        colors = darkTextFieldColors()
                    )
                    OutlinedTextField(
                        value = viewModel.activeWorkoutDuration,
                        onValueChange = { viewModel.activeWorkoutDuration = it },
                        label = { Text("Min", fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = darkTextFieldColors()
                    )
                }

                HorizontalDivider(color = BorderSubtle)

                // إضافة تمرين جديد (اسم + وزن + عدات)
                Text(
                    text = "Add Exercise",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                OutlinedTextField(
                    value = exerciseName,
                    onValueChange = { exerciseName = it },
                    placeholder = { Text("e.g. Bench Press", color = TextSecondary) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = darkTextFieldColors()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        placeholder = { Text("kg", color = TextSecondary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        colors = darkTextFieldColors()
                    )
                    OutlinedTextField(
                        value = repsText,
                        onValueChange = { repsText = it },
                        placeholder = { Text("Reps", color = TextSecondary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = darkTextFieldColors()
                    )
                    FilterChip(
                        selected = isPr,
                        onClick = { isPr = !isPr },
                        label = { Text("PR", fontSize = 12.sp) }
                    )
                    IconButton(
                        onClick = {
                            val w = weightText.toFloatOrNull() ?: 0f
                            val r = repsText.toIntOrNull() ?: 0
                            if (exerciseName.isNotBlank() && w > 0f && r > 0) {
                                viewModel.addExerciseToActiveSession(exerciseName, w, r, isPr)
                                exerciseName = ""
                                weightText = ""
                                repsText = ""
                                isPr = false
                            }
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(PrimaryBlue)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add", tint = Color.White)
                    }
                }

                // قائمة التمارين المضافة في الجلسة الحالية
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(viewModel.activeExercises, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CardInnerDark
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = item.name + if (item.isPr) " (PR)" else "",
                                        color = if (item.isPr) AccentGreen else TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${item.weightKg} kg × ${item.reps} reps",
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.removeExerciseFromActiveSession(item.id) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Delete",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // أزرار الإلغاء أو الحفظ وإنهاء التمرين
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { viewModel.isWorkoutDialogOpen = false }) {
                        Text("Cancel", color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { viewModel.finishAndSaveWorkout() },
                        enabled = viewModel.activeExercises.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen)
                    ) {
                        Text(
                            text = "Finish Workout",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold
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