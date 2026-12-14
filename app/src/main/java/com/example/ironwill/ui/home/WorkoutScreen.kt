package com.example.ironwill.ui.home

import android.Manifest
import android.os.Build
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.ironwill.data.WorkoutDateUtils
import com.example.ironwill.data.WorkoutNotificationManager
import com.example.ironwill.data.WorkoutRepository
import com.example.ironwill.ui.theme.*
import kotlinx.coroutines.delay
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(
    onFinish: () -> Unit,
    onDiscard: () -> Unit
) {
    val context = LocalContext.current
    var pendingPhotoUri by remember { mutableStateOf<android.net.Uri?>(null) }

    // Request POST_NOTIFICATIONS permission on Android 13+ (API 33+)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            Toast.makeText(context, "Workout photo saved successfully!", Toast.LENGTH_SHORT).show()
        }
    }

    val title by ActiveWorkoutManager.workoutTitle.collectAsState()
    val elapsedSeconds by ActiveWorkoutManager.elapsedSeconds.collectAsState()
    val exercises by ActiveWorkoutManager.exercises.collectAsState()
    val restActive by ActiveWorkoutManager.restTimerActive.collectAsState()
    val restRemaining by ActiveWorkoutManager.restTimeRemaining.collectAsState()

    var showDiscardDialog by remember { mutableStateOf(false) }
    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var newExerciseName by remember { mutableStateOf("") }
    var isEditingTitle by remember { mutableStateOf(false) }
    var editableTitle by remember { mutableStateOf(title) }

    // Tick elapsed time and update live system notification
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            ActiveWorkoutManager.tickTimer()
        }
    }

    val minutes = elapsedSeconds / 60
    val seconds = elapsedSeconds % 60
    val timeFormatted = String.format("%02d:%02d", minutes, seconds)

    val restInfo = if (restActive) {
        val rMin = restRemaining / 60
        val rSec = restRemaining % 60
        String.format("%02d:%02d", rMin, rSec)
    } else null

    // Update ongoing system notification when elapsed time or rest timer changes
    LaunchedEffect(elapsedSeconds, restActive, restRemaining) {
        WorkoutNotificationManager.showWorkoutNotification(context, title, timeFormatted, restInfo)
    }

    // Cancel notification when leaving the screen if workout finished or discarded
    DisposableEffect(Unit) {
        onDispose {
            if (!ActiveWorkoutManager.isActive.value) {
                WorkoutNotificationManager.cancelNotification(context)
            }
        }
    }

    Scaffold(
        containerColor = SurfaceFloor,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        if (isEditingTitle) {
                            OutlinedTextField(
                                value = editableTitle,
                                onValueChange = { editableTitle = it },
                                singleLine = true,
                                modifier = Modifier.height(50.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                trailingIcon = {
                                    IconButton(onClick = {
                                        if (editableTitle.isNotBlank()) {
                                            ActiveWorkoutManager.updateTitle(editableTitle)
                                        }
                                        isEditingTitle = false
                                    }) {
                                        Icon(Icons.Filled.Check, contentDescription = "Save title", tint = TertiaryGreen)
                                    }
                                }
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable {
                                    editableTitle = title
                                    isEditingTitle = true
                                }
                            ) {
                                Text(text = title, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(text = "Elapsed: $timeFormatted", color = TextSecondary, fontSize = 12.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { showDiscardDialog = true }) {
                        Icon(Icons.Filled.Close, contentDescription = "Discard", tint = ErrorRed)
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            if (exercises.isNotEmpty()) {
                                val durationMin = (elapsedSeconds / 60).coerceAtLeast(1)
                                val currentTime = System.currentTimeMillis()
                                val session = WorkoutSession(
                                    id = currentTime,
                                    title = title,
                                    timeAgo = WorkoutDateUtils.formatTimeAgo(currentTime),
                                    durationMin = durationMin,
                                    exercises = exercises.flatMap { ex ->
                                        ex.sets.map { set ->
                                            ExerciseEntry(
                                                id = set.id,
                                                name = ex.name,
                                                weightKg = set.weightKg.toFloatOrNull() ?: 0f,
                                                reps = set.reps.toIntOrNull() ?: 0,
                                                isPr = false
                                            )
                                        }
                                    },
                                    createdAt = currentTime
                                )
                                WorkoutRepository.add(session)
                                ActiveWorkoutManager.clear()
                                WorkoutNotificationManager.cancelNotification(context)
                                onFinish()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TertiaryGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Finish", color = SurfaceFloor, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceContainer)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(SurfaceFloor)
        ) {
            // Clearly visible Timer & Rest Timer Controls Dashboard Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
                border = BorderStroke(1.dp, SurfaceContainerHighest)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("WORKOUT TIMER", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(text = timeFormatted, color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        }
                        // Quick Rest Timer Control Buttons
                        Column(horizontalAlignment = Alignment.End) {
                            Text("REST TIMER", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            if (restActive) {
                                val rMin = restRemaining / 60
                                val rSec = restRemaining % 60
                                Text(
                                    text = String.format("%02d:%02d", rMin, rSec),
                                    color = TertiaryGreen,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Text("Ready", color = TextSecondary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    // Rest Timer Quick Actions Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (restActive) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { ActiveWorkoutManager.startRestTimer(restRemaining + 30) },
                                    modifier = Modifier.height(32.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryBright)
                                ) {
                                    Text("+30s", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val newRem = (restRemaining - 30).coerceAtLeast(0)
                                        if (newRem > 0) ActiveWorkoutManager.startRestTimer(newRem)
                                        else ActiveWorkoutManager.stopRestTimer()
                                    },
                                    modifier = Modifier.height(32.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)
                                ) {
                                    Text("-30s", fontSize = 12.sp)
                                }
                            }
                            Button(
                                onClick = { ActiveWorkoutManager.stopRestTimer() },
                                modifier = Modifier.height(32.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                            ) {
                                Text("Skip Rest", fontSize = 12.sp, color = SurfaceFloor, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text("Quick Rest:", color = TextSecondary, fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(60, 90, 120).forEach { secs ->
                                    OutlinedButton(
                                        onClick = { ActiveWorkoutManager.startRestTimer(secs) },
                                        modifier = Modifier.height(32.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryBright)
                                    ) {
                                        Text("${secs}s", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Exercise Cards List (Bottom bar visible so user can navigate tabs)
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp)
            ) {
                items(exercises, key = { it.id }) { exercise ->
                    ExerciseCard(
                        exercise = exercise,
                        onTakePicture = {
                            val photoFile = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "IronWill_${exercise.name.replace(" ", "_")}_${System.currentTimeMillis()}.jpg")
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
                            pendingPhotoUri = uri
                            cameraLauncher.launch(uri)
                        }
                    )
                }

                item {
                    Button(
                        onClick = { showAddExerciseDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceContainerHigh),
                        border = BorderStroke(1.dp, SurfaceContainerHighest)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = PrimaryBright)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Exercise", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Discard Confirmation Dialog
        if (showDiscardDialog) {
            AlertDialog(
                onDismissRequest = { showDiscardDialog = false },
                containerColor = SurfaceContainer,
                title = { Text("Discard Workout?", color = TextPrimary) },
                text = { Text("Are you sure you want to discard this workout? All progress will be lost.", color = TextSecondary) },
                confirmButton = {
                    Button(
                        onClick = {
                            showDiscardDialog = false
                            ActiveWorkoutManager.clear()
                            WorkoutNotificationManager.cancelNotification(context)
                            onDiscard()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                    ) {
                        Text("Discard", color = SurfaceFloor, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDiscardDialog = false }) {
                        Text("Cancel", color = TextSecondary)
                    }
                }
            )
        }

        // Add Exercise Dialog
        if (showAddExerciseDialog) {
            AlertDialog(
                onDismissRequest = { showAddExerciseDialog = false },
                containerColor = SurfaceContainer,
                title = { Text("Add Exercise", color = TextPrimary) },
                text = {
                    OutlinedTextField(
                        value = newExerciseName,
                        onValueChange = { newExerciseName = it },
                        placeholder = { Text("e.g. Bench Press, Squat...", color = TextSecondary) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = PrimaryBright,
                            unfocusedBorderColor = SurfaceContainerHighest
                        )
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (newExerciseName.isNotBlank()) {
                                ActiveWorkoutManager.addExercise(newExerciseName)
                                newExerciseName = ""
                                showAddExerciseDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                    ) {
                        Text("Add", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddExerciseDialog = false }) {
                        Text("Cancel", color = TextSecondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun ExerciseCard(
    exercise: ActiveExerciseModel,
    onTakePicture: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
        border = BorderStroke(1.dp, SurfaceContainerHighest)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Exercise Header with camera and delete buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = exercise.name,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onTakePicture,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = "Capture exercise photo",
                            tint = PrimaryBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { ActiveWorkoutManager.removeExercise(exercise.id) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Remove exercise",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Sets Table Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Set", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp), textAlign = TextAlign.Center)
                Text("Previous", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f), textAlign = TextAlign.Center)
                Text("kg", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text("Reps", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.width(40.dp))
            }

            // Sets Rows
            exercise.sets.forEach { set ->
                SetRow(exerciseId = exercise.id, set = set)
            }

            // Add Set Button
            Button(
                onClick = { ActiveWorkoutManager.addSet(exercise.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceContainerHigh)
            ) {
                Text("Add Set", color = PrimaryBright, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SetRow(exerciseId: Long, set: ActiveSet) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Set number badge
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (set.isDone) TertiaryGreen.copy(alpha = 0.2f) else SurfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = set.setNumber.toString(),
                color = if (set.isDone) TertiaryGreen else TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Previous
        Text(
            text = set.previous,
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.weight(1.2f),
            textAlign = TextAlign.Center
        )

        // Weight kg input
        OutlinedTextField(
            value = set.weightKg,
            onValueChange = { ActiveWorkoutManager.updateSet(exerciseId, set.id, it, set.reps, set.isDone) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center, color = TextPrimary, fontSize = 13.sp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceContainerHigh,
                unfocusedContainerColor = SurfaceContainerHigh,
                focusedBorderColor = PrimaryBright,
                unfocusedBorderColor = Color.Transparent
            ),
            shape = RoundedCornerShape(8.dp)
        )

        // Reps input
        OutlinedTextField(
            value = set.reps,
            onValueChange = { ActiveWorkoutManager.updateSet(exerciseId, set.id, set.weightKg, it, set.isDone) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center, color = TextPrimary, fontSize = 13.sp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceContainerHigh,
                unfocusedContainerColor = SurfaceContainerHigh,
                focusedBorderColor = PrimaryBright,
                unfocusedBorderColor = Color.Transparent
            ),
            shape = RoundedCornerShape(8.dp)
        )

        // Done Checkbox button
        IconButton(
            onClick = {
                val newDone = !set.isDone
                ActiveWorkoutManager.updateSet(exerciseId, set.id, set.weightKg, set.reps, newDone)
                if (newDone) {
                    ActiveWorkoutManager.startRestTimer(90)
                }
            },
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (set.isDone) TertiaryGreen else SurfaceContainerHigh)
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Done",
                tint = if (set.isDone) SurfaceFloor else TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
