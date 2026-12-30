package ir.kitgroup.partnerManagement.feature.ticket_issue.navigation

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
import ir.kitgroup.partnerManagement.feature.ticket_issue.ui.SerialSearchScreen
import ir.kitgroup.partnerManagement.navigation.Screen

fun NavGraphBuilder.serialSearchNavGraph(navController: NavController) {

    // =====================================================
    //  Serial Search
    // =====================================================
    composable(
        route = Screen.SerialSearch.route,
        arguments = listOf(
            navArgument("meetingId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
            navArgument("preselectedOrganizationId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        ),
        enterTransition = { fadeIn(tween(250)) },
        exitTransition = { fadeOut(tween(200)) },
        popEnterTransition = { fadeIn(tween(250)) },
        popExitTransition = { fadeOut(tween(200)) }
    ) { backStackEntry ->

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            CustomHeader(
                title = stringResource(R.string.label_serial_search_title),
                showBackButton = true,
                onBackClick = {
                    navController.popBackStack()
                }
            )

            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                SerialSearchScreen()
            }
        }
    }
}
