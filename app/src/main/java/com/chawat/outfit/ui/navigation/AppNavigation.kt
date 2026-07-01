package com.chawat.outfit.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.chawat.outfit.ui.screens.home.HomeScreen
import com.chawat.outfit.feature.scanner.ScanCardScreen
import com.chawat.outfit.feature.scanner.ReviewCardScreen
import com.chawat.outfit.ui.screens.detail.DetailScreen
import com.chawat.outfit.feature.settings.SettingsScreen
import com.chawat.outfit.feature.settings.GuideScreen
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Scan : Screen("scan")
    object Review : Screen("review/{parsedJson}") {
        fun createRoute(parsedJson: String) = "review/$parsedJson"
    }
    object Detail : Screen("detail/{storeId}") {
        fun createRoute(storeId: Int) = "detail/$storeId"
    }
    object Settings : Screen("settings")
    object Guide : Screen("guide")
}

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController, 
        startDestination = Screen.Home.route,
        enterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Left,
                animationSpec = tween(300)
            )
        },
        exitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Left,
                animationSpec = tween(300)
            )
        },
        popEnterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(300)
            )
        },
        popExitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(300)
            )
        }
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToScan = { navController.navigate(Screen.Scan.route) },
                onNavigateToDetail = { storeId -> navController.navigate(Screen.Detail.createRoute(storeId)) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
            )
        }
        composable(Screen.Scan.route) {
            ScanCardScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToReview = { parsedJson ->
                    navController.popBackStack() // Remove scan screen
                    navController.navigate(Screen.Review.createRoute(parsedJson)) 
                }
            )
        }
        composable(Screen.Review.route) { backStackEntry ->
            val parsedJsonEncoded = backStackEntry.arguments?.getString("parsedJson") ?: ""
            ReviewCardScreen(
                parsedJsonEncoded = parsedJsonEncoded,
                onNavigateBack = { navController.popBackStack() },
                onSaveSuccess = { storeId ->
                    navController.popBackStack(Screen.Home.route, inclusive = false)
                    navController.navigate(Screen.Detail.createRoute(storeId))
                },
                onViewDuplicate = { storeId ->
                    navController.popBackStack(Screen.Home.route, inclusive = false)
                    navController.navigate(Screen.Detail.createRoute(storeId))
                }
            )
        }
        composable(Screen.Detail.route) { backStackEntry ->
            val storeId = backStackEntry.arguments?.getString("storeId")?.toIntOrNull()
            DetailScreen(
                storeId = storeId,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToEdit = { parsedJson ->
                    navController.navigate(Screen.Review.createRoute(parsedJson))
                }
            )
        }
        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToGuide = { navController.navigate(Screen.Guide.route) }
            )
        }
        composable(Screen.Guide.route) {
            GuideScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
