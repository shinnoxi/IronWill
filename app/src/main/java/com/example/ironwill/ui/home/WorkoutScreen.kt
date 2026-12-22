package com.example.ironwill.ui.home

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ironwill.IronWillApplication
import com.example.ironwill.R
import com.example.ironwill.data.WorkoutNotificationManager
import com.example.ironwill.data.worker.WorkoutSyncWorker
import com.example.ironwill.domain.model.UserSettings
import com.example.ironwill.domain.model.WorkoutSession
import com.example.ironwill.domain.model.WorkoutSet
import com.example.ironwill.domain.model.WorkoutVideo
import com.example.ironwill.domain.repository.SettingsRepository
import com.example.ironwill.domain.repository.WorkoutRepository
import com.example.ironwill.domain.repository.WorkoutVideoRepository
import com.example.ironwill.ui.components.AppCard
import com.example.ironwill.ui.components.AppTextField
import com.example.ironwill.ui.theme.Dimens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(
    onFinish: () -> Unit,
    onDiscard: () -> Unit,
    workoutRepository: WorkoutRepository = (LocalContext.current.applicationContext as IronWillApplication).container.workoutRepository,
    workoutVideoRepository: WorkoutVideoRepository = (LocalContext.current.applicationContext as IronWillApplication).container.workoutVideoRepository,
    settingsRepository: SettingsRepository = (LocalContext.current.applicationContext as IronWillApplication).container.settingsRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userSettings by settingsRepository.observeSettings().collectAsState(initial = UserSettings())
    var pendingVideoFilePath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingVideoExerciseName by rememberSaveable { mutableStateOf<String?>(null) }
    val videoSavedMsg = stringResource(R.string.workout_video_saved)
    val videoErrorMsg = stringResource(R.string.workout_video_error)
    val cameraPermissionRequiredMsg = stringResource(R.string.camera_permission_required)
    val noCompletedSetsMsg = stringResource(R.string.no_completed_sets_error)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val videoCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success ->
        val capturedPath = pendingVideoFilePath
        val capturedExercise = pendingVideoExerciseName
        if (success && capturedPath != null && capturedExercise != null) {
            val currentUserId = (context.applicationContext as? IronWillApplication)?.container?.authRepository?.currentUser?.id
            scope.launch {
                val savedUri = WorkoutMediaHelper.saveVideoToGallery(context, File(capturedPath))
                if (savedUri != null) {
                    workoutVideoRepository.insertVideo(
                        WorkoutVideo(
                            id = UUID.randomUUID().toString(),
                            exerciseName = capturedExercise,
                            videoUri = savedUri.toString(),
                            createdAt = System.currentTimeMillis(),
                            ownerUserId = currentUserId
                        )
                    )
                    Toast.makeText(context, videoSavedMsg, Toast.LENGTH_SHORT).show()
                } else {
                    WorkoutMediaHelper.cleanupCancelledFile(capturedPath)
                    Toast.makeText(context, videoErrorMsg, Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            WorkoutMediaHelper.cleanupCancelledFile(capturedPath)
        }
        pendingVideoFilePath = null
        pendingVideoExerciseName = null
    }

    fun launchVideoCaptureFor(exerciseName: String) {
        val pending = WorkoutMediaHelper.createPendingVideoFile(context, exerciseName)
        if (pending == null) {
            Toast.makeText(context, videoErrorMsg, Toast.LENGTH_SHORT).show()
            return
        }
        pendingVideoFilePath = pending.file.absolutePath
        pendingVideoExerciseName = exerciseName
        try {
            videoCaptureLauncher.launch(pending.fileProviderUri)
        } catch (_: ActivityNotFoundException) {
            WorkoutMediaHelper.cleanupCancelledFile(pending.file.absolutePath)
            pendingVideoFilePath = null
            pendingVideoExerciseName = null
            Toast.makeText(context, videoErrorMsg, Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val targetExercise = pendingVideoExerciseName
        if (granted && targetExercise != null) {
            launchVideoCaptureFor(targetExercise)
        } else {
            pendingVideoExerciseName = null
            if (!granted) {
                Toast.makeText(context, cameraPermissionRequiredMsg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val title by ActiveWorkoutManager.workoutTitle.collectAsState()
    val elapsedSeconds by ActiveWorkoutManager.elapsedSeconds.collectAsState()
    val exercises by ActiveWorkoutManager.exercises.collectAsState()
    val restActive by ActiveWorkoutManager.restTimerActive.collectAsState()
    val restRemaining by ActiveWorkoutManager.restTimeRemaining.collectAsState()

    var showDiscardDialog by remember { mutableStateOf(false) }
    var showAddExerciseBottomSheet by remember { mutableStateOf(false) }
    var isEditingTitle by remember { mutableStateOf(false) }
    var editableTitle by remember { mutableStateOf(title) }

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

    LaunchedEffect(elapsedSeconds, restActive, restRemaining, userSettings.isNotificationsEnabled) {
        if (userSettings.isNotificationsEnabled) {
            WorkoutNotificationManager.showWorkoutNotification(context, title, timeFormatted, restInfo)
        } else {
            WorkoutNotificationManager.cancelNotification(context)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (!ActiveWorkoutManager.isActive.value) {
                WorkoutNotificationManager.cancelNotification(context)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        if (isEditingTitle) {
                            AppTextField(
                                value = editableTitle,
                                onValueChange = { editableTitle = it },
                                placeholder = stringResource(R.string.workout_timer_label),
                                singleLine = true,
                                trailingIcon = {
                                    IconButton(onClick = {
                                        if (editableTitle.isNotBlank()) {
                                            ActiveWorkoutManager.updateTitle(editableTitle)
                                        }
                                        isEditingTitle = false
                                    }) {
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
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
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.elapsed_format, timeFormatted),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { showDiscardDialog = true }) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.discard), tint = MaterialTheme.colorScheme.error)
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            // Filter completed sets with valid weight and reps (>0 reps, >=0 weight)
                            val completedSetsByExercise = exercises.mapNotNull { ex ->
                                val validCompletedSets = ex.sets.filter { set ->
                                    val reps = set.reps.toIntOrNull() ?: 0
                                    val weight = set.weightKg.toFloatOrNull() ?: 0f
                                    set.isDone && reps > 0 && weight >= 0f
                                }
                                if (validCompletedSets.isNotEmpty()) {
                                    Pair(ex, validCompletedSets)
                                } else null
                            }

                            // Show toast and cancel finish if no set is marked as completed
                            if (completedSetsByExercise.isEmpty()) {
                                Toast.makeText(context, noCompletedSetsMsg, Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            scope.launch {
                                val durationMin = (elapsedSeconds / 60).coerceAtLeast(1)
                                val currentTime = System.currentTimeMillis()
                                val currentUserId = (context.applicationContext as? IronWillApplication)?.container?.authRepository?.currentUser?.id

                                val workoutSets = completedSetsByExercise.flatMap { (ex, validSets) ->
                                    validSets.mapIndexed { idx, set ->
                                        WorkoutSet(
                                            id = java.util.UUID.randomUUID().toString(),
                                            exerciseId = ex.exerciseId,
                                            exerciseName = ex.name,
                                            setNumber = idx + 1,
                                            weightKg = set.weightKg.toFloatOrNull() ?: 0f,
                                            reps = set.reps.toIntOrNull() ?: 0,
                                            isPr = false,
                                            createdAt = currentTime
                                        )
                                    }
                                }

                                val session = WorkoutSession(
                                    id = java.util.UUID.randomUUID().toString(),
                                    title = title,
                                    startedAt = currentTime,
                                    durationMin = durationMin,
                                    sets = workoutSets,
                                    ownerUserId = currentUserId,
                                    syncStatus = "PENDING",
                                    updatedAt = currentTime
                                )

                                workoutRepository.insertSession(session)
                                WorkoutSyncWorker.enqueue(context)
                                ActiveWorkoutManager.clear()
                                WorkoutNotificationManager.cancelNotification(context)
                                onFinish()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                        shape = RoundedCornerShape(Dimens.cornerRadiusSmall),
                        modifier = Modifier.padding(end = Dimens.paddingSmall)
                    ) {
                        Text(
                            text = stringResource(R.string.finish),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Timer & Rest Timer Dashboard Card
            AppCard(
                modifier = Modifier.padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingSmall)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.workout_timer_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = timeFormatted,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.rest_timer_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                            if (restActive) {
                                val rMin = restRemaining / 60
                                val rSec = restRemaining % 60
                                Text(
                                    text = String.format("%02d:%02d", rMin, rSec),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.ready),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (restActive) {
                            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                                OutlinedButton(
                                    onClick = { ActiveWorkoutManager.startRestTimer(restRemaining + 30) },
                                    modifier = Modifier.height(Dimens.buttonHeightSmall),
                                    contentPadding = PaddingValues(horizontal = Dimens.paddingSmall, vertical = 0.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary)
                                ) {
                                    Text("+30s", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val newRem = (restRemaining - 30).coerceAtLeast(0)
                                        if (newRem > 0) ActiveWorkoutManager.startRestTimer(newRem)
                                        else ActiveWorkoutManager.stopRestTimer()
                                    },
                                    modifier = Modifier.height(Dimens.buttonHeightSmall),
                                    contentPadding = PaddingValues(horizontal = Dimens.paddingSmall, vertical = 0.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text("-30s", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Button(
                                onClick = { ActiveWorkoutManager.stopRestTimer() },
                                modifier = Modifier.height(Dimens.buttonHeightSmall),
                                contentPadding = PaddingValues(horizontal = Dimens.paddingMedium, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text(
                                    text = stringResource(R.string.skip_rest),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onError,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.quick_rest),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                                listOf(60, 90, 120).forEach { secs ->
                                    OutlinedButton(
                                        onClick = { ActiveWorkoutManager.startRestTimer(secs) },
                                        modifier = Modifier.height(Dimens.buttonHeightSmall),
                                        contentPadding = PaddingValues(horizontal = Dimens.paddingSmall, vertical = 0.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary)
                                    ) {
                                        Text("${secs}s", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingLarge),
                contentPadding = PaddingValues(top = Dimens.paddingSmall, bottom = Dimens.bottomNavHeight)
            ) {
                items(exercises, key = { it.id }) { exercise ->
                    ExerciseCard(
                        exercise = exercise,
                        weightUnitLabel = userSettings.weightUnit.name.lowercase(),
                        defaultRestSeconds = userSettings.defaultRestTimerSeconds,
                        onRecordVideo = {
                            val hasCameraPermission = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCameraPermission) {
                                launchVideoCaptureFor(exercise.name)
                            } else {
                                pendingVideoExerciseName = exercise.name
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        }
                    )
                }

                item {
                    Button(
                        onClick = { showAddExerciseBottomSheet = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(Dimens.buttonHeightStandard),
                        shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(Dimens.spacingSmall))
                        Text(
                            text = stringResource(R.string.add_exercise),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Discard Confirmation Dialog
        if (showDiscardDialog) {
            AlertDialog(
                onDismissRequest = { showDiscardDialog = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                title = { Text(stringResource(R.string.discard_workout_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface) },
                text = { Text(stringResource(R.string.discard_workout_message), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                confirmButton = {
                    Button(
                        onClick = {
                            showDiscardDialog = false
                            ActiveWorkoutManager.clear()
                            WorkoutNotificationManager.cancelNotification(context)
                            onDiscard()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text(stringResource(R.string.discard), color = MaterialTheme.colorScheme.onError, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDiscardDialog = false }) {
                        Text(stringResource(R.string.cancel), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        }

        // Exercise Picker Bottom Sheet (replaces free-text dialog)
        if (showAddExerciseBottomSheet) {
            ExercisePickerBottomSheet(
                onExerciseSelected = { selectedExercise ->
                    ActiveWorkoutManager.addExercise(
                        exerciseId = selectedExercise.id,
                        name = selectedExercise.name
                    )
                },
                onDismiss = { showAddExerciseBottomSheet = false }
            )
        }
    }
}

@Composable
private fun ExerciseCard(
    exercise: ActiveExerciseModel,
    weightUnitLabel: String,
    defaultRestSeconds: Int,
    onRecordVideo: () -> Unit
) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingExtraSmall),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onRecordVideo,
                        modifier = Modifier.size(Dimens.buttonHeightSmall)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = stringResource(R.string.record_video_desc),
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(Dimens.iconSizeSmall)
                        )
                    }
                    IconButton(
                        onClick = { ActiveWorkoutManager.removeExercise(exercise.id) },
                        modifier = Modifier.size(Dimens.buttonHeightSmall)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(Dimens.iconSizeSmall)
                        )
                    }
                }
            }

            // Sets Table Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.set), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp), textAlign = TextAlign.Center)
                Text(stringResource(R.string.previous), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f), textAlign = TextAlign.Center)
                Text(weightUnitLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text(stringResource(R.string.reps), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.width(40.dp))
            }

            exercise.sets.forEach { set ->
                SetRow(
                    exerciseId = exercise.id,
                    set = set,
                    defaultRestSeconds = defaultRestSeconds
                )
            }

            Button(
                onClick = { ActiveWorkoutManager.addSet(exercise.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Dimens.buttonHeightSmall),
                shape = RoundedCornerShape(Dimens.cornerRadiusSmall),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Text(
                    text = stringResource(R.string.add_set),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SetRow(exerciseId: Long, set: ActiveSet, defaultRestSeconds: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(Dimens.cornerRadiusSmall))
                .background(if (set.isDone) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = set.setNumber.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = if (set.isDone) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = set.previous,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1.2f),
            textAlign = TextAlign.Center
        )

        TextField(
            value = set.weightKg,
            onValueChange = { ActiveWorkoutManager.updateSet(exerciseId, set.id, it, set.reps, set.isDone) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            shape = RoundedCornerShape(Dimens.cornerRadiusSmall)
        )

        TextField(
            value = set.reps,
            onValueChange = { ActiveWorkoutManager.updateSet(exerciseId, set.id, set.weightKg, it, set.isDone) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            shape = RoundedCornerShape(Dimens.cornerRadiusSmall)
        )

        IconButton(
            onClick = {
                val newDone = !set.isDone
                ActiveWorkoutManager.updateSet(exerciseId, set.id, set.weightKg, set.reps, newDone)
                if (newDone) {
                    ActiveWorkoutManager.startRestTimer(defaultRestSeconds)
                }
            },
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(Dimens.cornerRadiusSmall))
                .background(if (set.isDone) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = if (set.isDone) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(Dimens.iconSizeSmall)
            )
        }
    }
}
