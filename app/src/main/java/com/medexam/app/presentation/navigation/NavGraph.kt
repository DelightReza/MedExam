package com.medexam.app.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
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

// Screen composables with Hilt ViewModel injection using standard viewModel()
@Composable
fun HomeScreen(navController: androidx.navigation.NavController) {
    val viewModel: com.medexam.app.presentation.ui.home.HomeViewModel = viewModel()
    HomeScreenContent(viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

@Composable
fun PracticeScreen(navController: androidx.navigation.NavController) {
    val viewModel: com.medexam.app.presentation.ui.practice.PracticeViewModel = viewModel()
    PracticeScreenContent(viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

@Composable
fun MockTestScreen(navController: androidx.navigation.NavController) {
    val viewModel: com.medexam.app.presentation.ui.mocktest.MockTestViewModel = viewModel()
    MockTestScreenContent(viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

@Composable
fun ProgressScreen(navController: androidx.navigation.NavController) {
    val viewModel: com.medexam.app.presentation.ui.progress.ProgressViewModel = viewModel()
    ProgressScreenContent(viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

@Composable
fun SettingsScreen(navController: androidx.navigation.NavController) {
    val viewModel: com.medexam.app.presentation.ui.settings.SettingsViewModel = viewModel()
    SettingsScreenContent(viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

@Composable
fun QuestionDetailScreen(questionId: String, navController: androidx.navigation.NavController) {
    val viewModel: com.medexam.app.presentation.ui.question.QuestionDetailViewModel = viewModel()
    QuestionDetailScreenContent(questionId = questionId, viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

@Composable
fun PracticeSessionScreen(sessionId: String, navController: androidx.navigation.NavController) {
    val viewModel: com.medexam.app.presentation.ui.practice.PracticeViewModel = viewModel()
    PracticeSessionScreenContent(sessionId = sessionId, viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

@Composable
fun MockTestAttemptScreen(attemptId: String, navController: androidx.navigation.NavController) {
    val viewModel: com.medexam.app.presentation.ui.mocktest.MockTestViewModel = viewModel()
    MockTestAttemptScreenContent(attemptId = attemptId, viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

@Composable
fun SessionResultScreen(sessionId: String, navController: androidx.navigation.NavController) {
    val viewModel: com.medexam.app.presentation.ui.results.ResultViewModel = viewModel()
    SessionResultScreenContent(sessionId = sessionId, viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

@Composable
fun MockTestResultScreen(attemptId: String, navController: androidx.navigation.NavController) {
    val viewModel: com.medexam.app.presentation.ui.results.ResultViewModel = viewModel()
    MockTestResultScreenContent(attemptId = attemptId, viewModel = viewModel, onNavigate = { route ->
        navController.navigate(route)
    })
}

// Placeholder ViewModels for screens not yet created
@dagger.hilt.android.lifecycle.HiltViewModel
class QuestionDetailViewModel @javax.inject.Inject constructor() : androidx.lifecycle.ViewModel()

@dagger.hilt.android.lifecycle.HiltViewModel
class ResultViewModel @javax.inject.Inject constructor() : androidx.lifecycle.ViewModel()