package com.example.ironwill.ui.navigation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ironwill.IronWillApplication
import com.example.ironwill.R
import com.example.ironwill.domain.model.AuthState
import com.example.ironwill.ui.account.AccountScreen
import com.example.ironwill.ui.auth.AuthViewModel
import com.example.ironwill.ui.auth.LoginScreen
import com.example.ironwill.ui.auth.SignUpScreen
import com.example.ironwill.ui.auth.VerifyEmailScreen
import com.example.ironwill.ui.auth.components.AuthPasswordField
import com.example.ironwill.ui.auth.components.evaluatePasswordStrength
import com.example.ironwill.ui.components.LoadingState
import com.example.ironwill.ui.home.HomeScreen
import com.example.ironwill.ui.home.WorkoutScreen
import com.example.ironwill.ui.library.LibraryScreen
import com.example.ironwill.ui.stats.StatsScreen
import com.example.ironwill.ui.theme.Dimens
import kotlinx.coroutines.launch

object Routes {
    const val LOGIN = "login"
    const val SIGN_UP = "signup"
    const val VERIFY_EMAIL = "verify_email"
    const val HOME = "home"
    const val LIBRARY = "library"
    const val STATS = "stats"
    const val ACCOUNT = "account"
    const val WORKOUT = "workout"
}

private data class BottomNavItem(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
)

@Composable
fun AppNavigation(
    isPasswordResetPending: Boolean = false,
    onPasswordResetHandled: () -> Unit = {},
    authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.provideFactory(
            (LocalContext.current.applicationContext as IronWillApplication).container.authRepository
        )
    )
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val authState by authViewModel.authState.collectAsState()

    if (isPasswordResetPending) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            if (authState is AuthState.Authenticated) {
                SetNewPasswordDialog(
                    onDismiss = {
                        authViewModel.signOut()
                        onPasswordResetHandled()
                    }
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium)
                ) {
                    LoadingState()
                    TextButton(
                        onClick = {
                            authViewModel.signOut()
                            onPasswordResetHandled()
                        }
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            }
        }
        return
    }

    if (authState is AuthState.Loading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            LoadingState()
        }
        return
    }

    val bottomNavItems = listOf(
        BottomNavItem(Routes.HOME, R.string.nav_home, Icons.Default.Home),
        BottomNavItem(Routes.LIBRARY, R.string.nav_library, Icons.Default.FitnessCenter),
        BottomNavItem(Routes.STATS, R.string.nav_stats, Icons.Default.BarChart),
        BottomNavItem(Routes.ACCOUNT, R.string.nav_account, Icons.Default.Person)
    )

    val showBottomBar = currentRoute != null && currentRoute !in listOf(
        Routes.LOGIN,
        Routes.SIGN_UP,
        Routes.VERIFY_EMAIL,
        "${Routes.VERIFY_EMAIL}/{email}"
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.background,
                    tonalElevation = 0.dp
                ) {
                    bottomNavItems.forEach { item ->
                        val isSelected = currentRoute == item.route
                        val label = stringResource(item.labelRes)
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(text = label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = if (authState is AuthState.Authenticated) Routes.HOME else Routes.LOGIN,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.LOGIN) {
                LoginScreen(
                    onLoginSuccess = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    },
                    onNavigateToSignUp = {
                        navController.navigate(Routes.SIGN_UP)
                    },
                    viewModel = authViewModel
                )
            }

            composable(Routes.SIGN_UP) {
                SignUpScreen(
                    onSignUpSuccess = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    },
                    onSignUpPendingVerification = { targetEmail ->
                        navController.navigate("${Routes.VERIFY_EMAIL}/$targetEmail") {
                            popUpTo(Routes.SIGN_UP) { inclusive = true }
                        }
                    },
                    onNavigateToLogin = {
                        navController.popBackStack()
                    },
                    viewModel = authViewModel
                )
            }

            composable("${Routes.VERIFY_EMAIL}/{email}") { backStackEntry ->
                val email = backStackEntry.arguments?.getString("email") ?: ""
                VerifyEmailScreen(
                    email = email,
                    onContinueToLogin = {
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    },
                    onNavigateBack = {
                        navController.navigate(Routes.SIGN_UP) {
                            popUpTo(Routes.LOGIN)
                        }
                    },
                    viewModel = authViewModel
                )
            }

            composable(Routes.HOME) {
                HomeScreen(
                    onStartWorkout = {
                        navController.navigate(Routes.WORKOUT)
                    }
                )
            }

            composable(Routes.WORKOUT) {
                WorkoutScreen(
                    onFinish = {
                        navController.popBackStack()
                    },
                    onDiscard = {
                        navController.popBackStack()
                    }
                )
            }

            composable(Routes.LIBRARY) {
                LibraryScreen(
                    onExerciseClick = { _ -> },
                    onAddExerciseClick = { }
                )
            }

            composable(Routes.STATS) {
                StatsScreen()
            }

            composable(Routes.ACCOUNT) {
                AccountScreen(
                    onSignOut = {
                        authViewModel.signOut()
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    onVideoClick = { _ -> }
                )
            }
        }
    }
}

@Composable
private fun SetNewPasswordDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val authRepository = (context.applicationContext as IronWillApplication).container.authRepository
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val passwordLengthText = stringResource(R.string.password_strong_length_error)
    val passwordLetterText = stringResource(R.string.password_letter_error)
    val passwordSymbolText = stringResource(R.string.password_symbol_error)
    val passwordsMismatchText = stringResource(R.string.passwords_do_not_match)
    val successText = stringResource(R.string.password_updated_success)

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = {
            Text(
                text = stringResource(R.string.new_password_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium)) {
                AuthPasswordField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        errorText = null
                    },
                    placeholder = stringResource(R.string.new_password_placeholder),
                    isError = errorText != null
                )
                AuthPasswordField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        errorText = null
                    },
                    placeholder = stringResource(R.string.confirm_password_placeholder),
                    isError = errorText != null,
                    errorMessage = errorText
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    val strength = evaluatePasswordStrength(newPassword)
                    when {
                        !strength.hasMinLength -> errorText = passwordLengthText
                        !strength.hasLetter -> errorText = passwordLetterText
                        !strength.hasSymbol -> errorText = passwordSymbolText
                        newPassword != confirmPassword -> errorText = passwordsMismatchText
                        else -> {
                            isSaving = true
                            scope.launch {
                                authRepository.updatePassword(newPassword).fold(
                                    onSuccess = {
                                        Toast.makeText(context, successText, Toast.LENGTH_LONG).show()
                                        onDismiss()
                                    },
                                    onFailure = { err ->
                                        isSaving = false
                                        errorText = err.message ?: "Failed to update password"
                                    }
                                )
                            }
                        }
                    }
                }
            ) {
                Text(stringResource(R.string.update_password))
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
