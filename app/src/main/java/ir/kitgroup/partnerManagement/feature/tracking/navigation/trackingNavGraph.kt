package ir.kitgroup.partnerManagement.feature.tracking.navigation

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
import ir.kitgroup.partnerManagement.feature.tracking.LatestTrackingScreen
import ir.kitgroup.partnerManagement.feature.tracking.VisitorRouteMapScreen
import ir.kitgroup.partnerManagement.feature.tracking.VisitorRouteScreen
import ir.kitgroup.partnerManagement.navigation.Screen


fun NavGraphBuilder.trackingNavGraph(navController: NavController) {

    // =====================================================
    //  Latest Tracking  List
    // =====================================================
    composable(Screen.VisitorRoute.route,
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
        }) {

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            CustomHeader(
                title = stringResource(
                    R.string.label_latest_tracking_visitor_map
                ),
                showBackButton = true,
                onBackClick = {
                    navController.popBackStack()
                }
            )
            Box(
                modifier = Modifier.fillMaxSize()
            ) {

                LatestTrackingScreen(
                    onVisitorClick = { id, name, selectedDate ->
                        navController.navigate(
                            Screen.VisitorRouteDate.createRoute(
                                id = id,
                                name = name,
                                date = selectedDate
                            )
                        )
                    }
                )
            }
        }
    }

    // =====================================================
    // Visitor Route
    // =====================================================
    composable(
        route = Screen.VisitorRouteDate.route,
        arguments = listOf(
            navArgument("visitorId") { type = NavType.StringType },
            navArgument("name") { type = NavType.StringType }, navArgument("date") {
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
        val vid = backStackEntry.arguments?.getString("visitorId") ?: return@composable
        val vname = backStackEntry.arguments?.getString("name").orEmpty()
        val initialDate = backStackEntry.arguments?.getString("date")

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            CustomHeader(
                title = stringResource(
                    R.string.label_route_by_date_time
                ),
                showBackButton = true,
                onBackClick = {
                    navController.popBackStack()
                }
            )

            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                VisitorRouteScreen(
                    visitorId = vid,
                    visitorName = vname,
                    initialDate = initialDate,
                    onShowRoute = { id, from, to, type ->
                        navController.navigate(
                            Screen.VisitorRouteMap.createRoute(
                                id,
                                from,
                                to,
                                type
                            )
                        )
                    }
                )
            }
        }
    }

    // =====================================================
    // Visitor Route Map
    // =====================================================

    composable(
        route = Screen.VisitorRouteMap.route,
        arguments = listOf(
            navArgument("visitorId") {
                type = NavType.StringType
            },
            navArgument("from") {
                type = NavType.LongType
            },
            navArgument("to") {
                type = NavType.LongType
            },
            navArgument("type") {
                type = NavType.StringType
                defaultValue = "car"
            }
        ),
        enterTransition = { fadeIn(tween(250)) },
        exitTransition = { fadeOut(tween(200)) },
        popEnterTransition = { fadeIn(tween(250)) },
        popExitTransition = { fadeOut(tween(200)) }
    ) { backStackEntry ->
        val visitorId = backStackEntry.arguments
            ?.getString("visitorId")
            ?: return@composable

        val from = backStackEntry.arguments
            ?.getLong("from")
            ?: return@composable

        val to = backStackEntry.arguments
            ?.getLong("to")
            ?: return@composable

        val type = backStackEntry.arguments
            ?.getString("type") ?: "car"

        VisitorRouteMapScreen(
            visitorId = visitorId,
            from = from,
            to = to,
            travelType = type, onBack = {
                navController.popBackStack()
            }
        )
    }
}
