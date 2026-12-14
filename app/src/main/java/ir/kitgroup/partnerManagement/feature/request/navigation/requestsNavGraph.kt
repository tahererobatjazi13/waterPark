package ir.kitgroup.partnerManagement.feature.request.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import ir.kitgroup.partnerManagement.feature.home.navigation.BottomNavItem
import ir.kitgroup.partnerManagement.feature.request.ui.RequestListScreen
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.navigation
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.ui.components.CustomHeader
import ir.kitgroup.partnerManagement.core.ui.theme.LocalPartnerManagementColors
import ir.kitgroup.partnerManagement.feature.request.ui.add.AddEditRequestScreen
import ir.kitgroup.partnerManagement.feature.request.ui.detail.RequestDetailScreen
import ir.kitgroup.partnerManagement.navigation.Screen

fun NavGraphBuilder.requestsNavGraph(
    navController: NavController
) {
    navigation(
        startDestination = BottomNavItem.Requests.route,
        route = "request_graph"
    ) {
        // =====================================================
        // Requests - Main Tab
        // =====================================================
        composable(
            route = BottomNavItem.Requests.route,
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
        ) {
            val appColors = LocalPartnerManagementColors.current
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(appColors.screenBackground)
            ) {
                CustomHeader(
                    title = stringResource(R.string.nav_requests),
                    showBackButton = false
                )

                RequestListScreen(
                    onRequestClick = { visitorRequestId ->
                        navController.navigate(
                            Screen.RequestDetail.createRoute(visitorRequestId)
                        )
                    },
                    onAddRequestClick = {
                        navController.navigate(
                            Screen.AddEditRequest.createRoute()
                        )
                    }
                )
            }
        }

        // =====================================================
        // Add / Edit Request
        // =====================================================
        composable(
            route = Screen.AddEditRequest.route,
            arguments = listOf(
                navArgument("visitorRequestId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },

                ),
            enterTransition = { fadeIn(tween(250)) },
            exitTransition = { fadeOut(tween(200)) },
            popEnterTransition = { fadeIn(tween(250)) },
            popExitTransition = { fadeOut(tween(200)) }
        ) { backStackEntry ->
            val visitorRequestId = backStackEntry.arguments?.getString("visitorRequestId")
            val isEditMode = !visitorRequestId.isNullOrBlank()

            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                CustomHeader(
                    title = if (isEditMode) {
                        R.string.label_visitor_request_update
                    } else {
                        R.string.label_visitor_request
                    },
                    showBackButton = true,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )

                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    AddEditRequestScreen(
                        onSuccessSave = {
                            navController.popBackStack()
                        }
                    )
                }
            }
        }
    }

    // =====================================================
    // Request Detail
    // =====================================================
    composable(
        route = Screen.RequestDetail.route,
        arguments = listOf(
            navArgument("visitorRequestId") {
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
        val visitorRequestId = backStackEntry.arguments?.getString("visitorRequestId")

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            CustomHeader(
                title = stringResource(
                    R.string.label_request_details
                ),
                showBackButton = true,
                onBackClick = {
                    navController.popBackStack()
                }
            )

            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                RequestDetailScreen(
                    visitorRequestId = visitorRequestId.orEmpty(),
                    onEditClick = { id ->
                        navController.navigate(
                            Screen.AddEditRequest.createRoute(id)
                        )
                    },
                    onStatusChangeSuccess = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}
