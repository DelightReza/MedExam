package com.medexam.app.presentation.navigation

import androidx.navigation.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navHost
import androidx.navigation.compose.rememberNavController
import com.medexam.app.presentation.ui.home.HomeScreen
import com.medexam.app.presentation.ui.mocktest.MockTestScreen
import com.medexam.app.presentation.ui.practice.PracticeScreen
import com.medexam.app.presentation.ui.progress.ProgressScreen
import com.medexam.app.presentation.ui.question.QuestionDetailScreen
import com.medexam.app.presentation.ui.settings.SettingsScreen
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.navigation.compose.hiltViewModel

@AndroidEntryPoint
class MainActivity : androidx.activity.ComponentActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            com.medexam.app.ui.theme.MedExamTheme {
                val navController = rememberNavController()
                NavHost(navController, startDestination = "home") {
                    composable("home") {
                        HomeScreen(navController = navController)
                    }
                    composable("practice") {
                        PracticeScreen(navController = navController)
                    }
                    composable("mocktest") {
                        MockTestScreen(navController = navController)
                    }
                    composable("progress") {
                        ProgressScreen(navController = navController)
                    }
                    composable("settings") {
                        SettingsScreen(navController = navController)
                    }
                    composable(
                        route = "question/$questionId",
                        arguments = listOf(androidx.navigation.navArgument("questionId") { type = androidx.navigation.NavType.StringType })
                    ) { backStackEntry ->
                        val questionId = backStackEntry.getString() ?: ""
                        QuestionDetailScreen(questionId = questionId, navController = navController)
                    }
                    composable(
                        route = "practice/session/$sessionId",
                        arguments = listOf(androidx.navigation.navArgument("sessionId") { type = androidx.navigation.NavType.StringType })
                    ) { backStackEntry ->
                        val sessionId = backStackEntry.getString() ?: ""
                        PracticeSessionScreen(sessionId = sessionId, navController = navController)
                    }
                    composable(
                        route = "mocktest/attempt/$attemptId",
                        arguments = listOf(androidx.navigation.navArgument("attemptId") { type = androidx.navigation.NavType.StringType })
                    ) { backStackEntry ->
                        val attemptId = backStackEntry.getString() ?: ""
                        MockTestAttemptScreen(attemptId = attemptId, navController = navController)
                    }
                    composable(
                        route = "results/session/$sessionId",
                        arguments = listOf(androidx.navigation.navArgument("sessionId") { type = androidx.navigation.NavType.StringType })
                    ) { backStackEntry ->
                        val sessionId = backStackEntry.getString() ?: ""
                        SessionResultScreen(sessionId = sessionId, navController = navController)
                    }
                    composable(
                        route = "results/mocktest/$attemptId",
                        arguments = listOf(androidx.navigation.navArgument("attemptId") { type = androidx.navigation.NavType.StringType })
                    ) { backStackEntry ->
                        val attemptId = backStackEntry.getString() ?: ""
                        MockTestResultScreen(attemptId = attemptId, navController = navController)
                    }
                }
            }
        }
    }
}

// Screen composables with Hilt ViewModel injection
@Composable
fun HomeScreen(navController: androidx.navigation.NavController) {
    val viewModel: HomeViewModel = hiltViewModel()
    HomeScreenContent(viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

@Composable
fun PracticeScreen(navController: androidx.navigation.NavController) {
    val viewModel: PracticeViewModel = hiltViewModel()
    PracticeScreenContent(viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

@Composable
fun MockTestScreen(navController: androidx.navigation.NavController) {
    val viewModel: MockTestViewModel = hiltViewModel()
    MockTestScreenContent(viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

@Composable
fun ProgressScreen(navController: androidx.navigation.NavController) {
    val viewModel: ProgressViewModel = hiltViewModel()
    ProgressScreenContent(viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

@Composable
fun SettingsScreen(navController: androidx.navigation.NavController) {
    val viewModel: SettingsViewModel = hiltViewModel()
    SettingsScreenContent(viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

@Composable
fun QuestionDetailScreen(questionId: String, navController: androidx.navigation.NavController) {
    val viewModel: QuestionDetailViewModel = hiltViewModel()
    QuestionDetailScreenContent(questionId = questionId, viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

@Composable
fun PracticeSessionScreen(sessionId: String, navController: androidx.navigation.NavController) {
    val viewModel: PracticeViewModel = hiltViewModel()
    PracticeSessionScreenContent(sessionId = sessionId, viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

@Composable
fun MockTestAttemptScreen(attemptId: String, navController: androidx.navigation.NavController) {
    val viewModel: MockTestViewModel = hiltViewModel()
    MockTestAttemptScreenContent(attemptId = attemptId, viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

@Composable
fun SessionResultScreen(sessionId: String, navController: androidx.navigation.NavController) {
    val viewModel: ResultViewModel = hiltViewModel()
    SessionResultScreenContent(sessionId = sessionId, viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

@Composable
fun MockTestResultScreen(attemptId: String, navController: androidx.navigation.NavController) {
    val viewModel: ResultViewModel = hiltViewModel()
    MockTestResultScreenContent(attemptId = attemptId, viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

// Placeholder ViewModels for screens not yet created
@dagger.hilt.android.lifecycle.HiltViewModel
class QuestionDetailViewModel @javax.inject.Inject constructor() : androidx.lifecycle.ViewModel()

@dagger.hilt.android.lifecycle.HiltViewModel
class ResultViewModel @javax.inject.Inject constructor() : androidx.lifecycle.ViewModel()