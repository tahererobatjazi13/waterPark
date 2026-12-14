package ir.kitgroup.partnerManagement.feature.attendance.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.ui.components.CustomHeader
import ir.kitgroup.partnerManagement.feature.attendance.AttendanceHistoryScreen
import ir.kitgroup.partnerManagement.feature.neshan.NeshanLocationScreen
import ir.kitgroup.partnerManagement.navigation.Screen


fun NavGraphBuilder.attendanceNavGraph(navController: NavController) {

    // =====================================================
    //  Attendance History
    // =====================================================
    composable(Screen.AttendanceHistory.route,
        arguments = listOf(
            navArgument("visitorId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        ),
        enterTransition = {
            EnterTransition.None
        },
        exitTransition = {
            ExitTransition.None
        },
        popEnterTransition = {
            EnterTransition.None
        },
        popExitTransition = {
            ExitTransition.None
        }
    ) { backStackEntry ->
        val visitorId = backStackEntry.arguments?.getString("visitorId")

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            CustomHeader(
                title = stringResource(
                    R.string.label_attendance_show_list
                ),
                showBackButton = true,
                onBackClick = {
                    navController.popBackStack()
                }
            )
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                AttendanceHistoryScreen(
                    visitorId = visitorId,
                    onBack = { navController.popBackStack() },
                    onLocationClick = { lat, lng ->
                        navController.navigate(Screen.AttendanceLocation.createRoute(lat, lng))
                    }
                )
            }
        }
    }

    // =====================================================
    // Attendance Location
    // =====================================================
    composable(
        route = Screen.AttendanceLocation.route,
        arguments = listOf(
            navArgument("lat") { type = NavType.StringType },
            navArgument("lng") { type = NavType.StringType }
        ),
        enterTransition = { fadeIn(tween(250)) },
        exitTransition = { fadeOut(tween(200)) },
        popEnterTransition = { fadeIn(tween(250)) },
        popExitTransition = { fadeOut(tween(200)) }
    ) { backStackEntry ->
        NeshanLocationScreen(
            lat = backStackEntry.arguments?.getString("lat")?.toDoubleOrNull() ?: 0.0,
            lng = backStackEntry.arguments?.getString("lng")?.toDoubleOrNull() ?: 0.0,
            onBack = { navController.popBackStack() }
        )
    }
}
