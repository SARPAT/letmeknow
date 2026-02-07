package com.patel.letmeknow.presentation.navigation

sealed class Screen(val route: String) {
    data object Map : Screen("map")
    data object ReminderList : Screen("reminder_list")
    data object CreateReminder : Screen("create_reminder/{lat}/{lng}/{radius}") {
        fun createRoute(lat: Double, lng: Double, radius: Float): String =
            "create_reminder/$lat/$lng/$radius"
    }
    data object EditReminder : Screen("edit_reminder/{reminderId}") {
        fun createRoute(reminderId: Long): String =
            "edit_reminder/$reminderId"
    }
    data object Logs : Screen("logs")
}
