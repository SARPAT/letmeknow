package com.patel.letmeknow.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.patel.letmeknow.presentation.create.CreateReminderSheet
import com.patel.letmeknow.presentation.logs.ReminderLogsScreen
import com.patel.letmeknow.presentation.map.MapScreen
import com.patel.letmeknow.presentation.reminderlist.ReminderListScreen

@Composable
fun NavGraph() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.Map.route
    ) {
        composable(Screen.Map.route) { backStackEntry ->
            MapScreen(
                onSetReminder = { lat, lng, radius ->
                    navController.navigate(Screen.CreateReminder.createRoute(lat, lng, radius))
                },
                onViewReminders = {
                    navController.navigate(Screen.ReminderList.route)
                },
                savedStateHandle = backStackEntry.savedStateHandle
            )
        }

        composable(Screen.ReminderList.route) {
            ReminderListScreen(
                onBack = { navController.popBackStack() },
                onEditReminder = { reminderId ->
                    navController.navigate(Screen.EditReminder.createRoute(reminderId))
                },
                onLogs = {
                    navController.navigate(Screen.Logs.route)
                }
            )
        }

        composable(Screen.Logs.route) {
            ReminderLogsScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.CreateReminder.route,
            arguments = listOf(
                navArgument("lat") { type = NavType.FloatType },
                navArgument("lng") { type = NavType.FloatType },
                navArgument("radius") { type = NavType.FloatType }
            )
        ) { backStackEntry ->
            val lat = backStackEntry.arguments?.getFloat("lat")?.toDouble() ?: 0.0
            val lng = backStackEntry.arguments?.getFloat("lng")?.toDouble() ?: 0.0
            val radius = backStackEntry.arguments?.getFloat("radius") ?: 500f
            CreateReminderSheet(
                latitude = lat,
                longitude = lng,
                radius = radius,
                reminderId = null,
                onBack = { navController.popBackStack() },
                onSaved = {
                    navController.previousBackStackEntry?.savedStateHandle?.set("reminder_saved", true)
                    navController.popBackStack()
                },
                onViewOnMap = { updatedRadius ->
                    navController.previousBackStackEntry?.savedStateHandle?.set("returned_radius", updatedRadius)
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.EditReminder.route,
            arguments = listOf(
                navArgument("reminderId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val reminderId = backStackEntry.arguments?.getLong("reminderId") ?: return@composable
            CreateReminderSheet(
                latitude = 0.0,
                longitude = 0.0,
                radius = 500f,
                reminderId = reminderId,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
