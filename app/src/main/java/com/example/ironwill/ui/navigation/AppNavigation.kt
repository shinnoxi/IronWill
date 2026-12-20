package com.example.ironwill.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import com.example.ironwill.ui.home.HomeScreen
import com.example.ironwill.ui.home.WorkoutScreen
import com.example.ironwill.ui.library.LibraryScreen
import com.example.ironwill.ui.stats.StatsScreen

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
