package com.example.ironwill.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ironwill.R
import com.example.ironwill.domain.model.UserSettings
import com.example.ironwill.domain.model.WeightUnit
import com.example.ironwill.ui.components.*
import com.example.ironwill.ui.theme.Dimens
import com.example.ironwill.ui.theme.IronWillTheme

// Predefined default rest timer options in seconds
private val REST_TIMER_OPTIONS = listOf(60, 90, 120, 180)

@Composable
fun AccountScreen(
    onSignOut: () -> Unit = {},
    onVideoClick: (WorkoutVideoUi) -> Unit = {},
    viewModel: AccountViewModel = viewModel(factory = AccountViewModel.provideFactory())
) {
    val state by viewModel.state.collectAsState()

    AccountContent(
        state = state,
        onWeightUnitChanged = viewModel::onWeightUnitChanged,
        onRestTimerChanged = viewModel::onRestTimerChanged,
        onNotificationsToggled = viewModel::onNotificationsToggled,
        onSignOut = onSignOut,
        onVideoClick = onVideoClick
    )
}

@Composable
fun AccountContent(
    state: AccountUiState,
    onWeightUnitChanged: (WeightUnit) -> Unit,
    onRestTimerChanged: (Int) -> Unit,
    onNotificationsToggled: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onVideoClick: (WorkoutVideoUi) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = Dimens.paddingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingLarge),
            contentPadding = PaddingValues(top = Dimens.paddingSmall, bottom = Dimens.bottomNavHeight)
        ) {
            // Screen Header
            item {
                ScreenHeader(title = stringResource(R.string.account_title))
            }

            // 1. Profile Header Card
            item {
                AppCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(Dimens.buttonHeightStandard)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(Dimens.iconSizeLarge)
                            )
                        }
                        Column {
                            Text(
                                text = state.userDisplayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = state.userEmail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2. Settings Card
            item {
                AppCard {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium)) {
                        Text(
                            text = stringResource(R.string.account_settings_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // Weight Unit SegmentedControl
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingExtraSmall)) {
                            Text(
                                text = stringResource(R.string.weight_unit_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SegmentedControl(
                                items = WeightUnit.entries,
                                selectedItem = state.userSettings.weightUnit,
                                onItemSelected = onWeightUnitChanged,
                                labelProvider = { it.name }
                            )
                        }

                        // Default Rest Timer SegmentedControl
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingExtraSmall)) {
                            Text(
                                text = stringResource(R.string.default_rest_timer_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SegmentedControl(
                                items = REST_TIMER_OPTIONS,
                                selectedItem = state.userSettings.defaultRestTimerSeconds,
                                onItemSelected = onRestTimerChanged,
                                labelProvider = { "${it}s" }
                            )
                        }

                        // Notifications Switch Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.push_notifications_label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Switch(
                                checked = state.userSettings.isNotificationsEnabled,
                                onCheckedChange = onNotificationsToggled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }

            // 3. Workout Videos History Section
            item {
                SectionHeader(title = stringResource(R.string.recorded_videos_title))
            }

            if (state.workoutVideos.isEmpty()) {
                item {
                    AppCard {
                        EmptyState(
                            title = stringResource(R.string.no_videos_title),
                            subtitle = stringResource(R.string.no_videos_subtitle)
                        )
                    }
                }
            } else {
                items(state.workoutVideos, key = { it.id }) { video ->
                    WorkoutVideoCard(
                        video = video,
                        onClick = { onVideoClick(video) }
                    )
                }
            }

            // 4. Sign Out Button
            item {
                PrimaryButton(
                    onClick = onSignOut,
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ) {
                    Text(
                        text = stringResource(R.string.sign_out),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AccountContentPreview() {
    IronWillTheme {
        AccountContent(
            state = AccountUiState(
                workoutVideos = listOf(
                    WorkoutVideoUi("1", "Bench Press Form Check", "Yesterday, 4:30 PM"),
                    WorkoutVideoUi("2", "Squat 100kg Heavy Set", "3 days ago")
                )
            ),
            onWeightUnitChanged = {},
            onRestTimerChanged = {},
            onNotificationsToggled = {},
            onSignOut = {},
            onVideoClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AccountContentEmptyPreview() {
    IronWillTheme {
        AccountContent(
            state = AccountUiState(
                workoutVideos = emptyList()
            ),
            onWeightUnitChanged = {},
            onRestTimerChanged = {},
            onNotificationsToggled = {},
            onSignOut = {},
            onVideoClick = {}
        )
    }
}
