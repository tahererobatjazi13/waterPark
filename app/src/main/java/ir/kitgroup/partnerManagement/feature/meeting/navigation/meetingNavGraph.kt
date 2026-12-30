package ir.kitgroup.partnerManagement.feature.meeting.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navigation
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.ui.components.CustomHeader
import ir.kitgroup.partnerManagement.core.ui.theme.LocalPartnerManagementColors
import ir.kitgroup.partnerManagement.feature.home.navigation.BottomNavItem
import ir.kitgroup.partnerManagement.feature.meeting.trip.VisitRouteMapScreen
import ir.kitgroup.partnerManagement.feature.meeting.ui.add.AddEditMeetingScreen
import ir.kitgroup.partnerManagement.feature.meeting.ui.detail.MeetingDetailScreen
import ir.kitgroup.partnerManagement.feature.meeting.ui.list.MeetingsListScreen
import ir.kitgroup.partnerManagement.navigation.Screen

fun NavGraphBuilder.meetingNavGraph(
    navController: NavController
) {
    navigation(
        startDestination = BottomNavItem.Meetings.route,
        route = "meeting_graph"
    ) {
        // =====================================================
        // Meetings - Main Tab
        // =====================================================
        composable(
            route = BottomNavItem.Meetings.route,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            val appColors = LocalPartnerManagementColors.current
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(appColors.screenBackground)
            ) {
                CustomHeader(
                    title = stringResource(R.string.nav_meetings),
                    showBackButton = false
                )

                MeetingsListScreen(
                    onMeetingClick = { meetingId ->
                        navController.navigate(
                            Screen.MeetingDetail.createRoute(meetingId)
                        )
                    },
                    onAddMeetingClick = {
                        navController.navigate(
                            Screen.AddMeeting.createRoute()
                        )
                    },
                    onNavigateToOptimizedRoute = { sortedIds ->
                        val idsParam = sortedIds.joinToString(",")
                        navController.navigate("visitor_route_map_optimized/$idsParam")
                    }
                )
            }
        }

        // =====================================================
        // Meeting Detail
        // =====================================================
        composable(
            route = Screen.MeetingDetail.route,
            arguments = listOf(
                navArgument("meetingId") {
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
            val meetingId = backStackEntry.arguments?.getString("meetingId")

            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                CustomHeader(
                    title = stringResource(R.string.label_meeting_details),
                    showBackButton = true,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )

                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    MeetingDetailScreen(
                        meetingId = meetingId.orEmpty(),
                        onEditClick = { id ->
                            navController.navigate(
                                Screen.AddMeeting.createRoute(id)
                            )
                        },
                        onStatusChangeSuccess = {
                            navController.popBackStack()
                        },
                        onOrganizationClick = { orgId ->
                            navController.navigate(
                                Screen.OrganizationDetail.createRoute(orgId)
                            )
                        },
                        onAssignStandClick = { orgId, meetId ->
                            navController.navigate(
                                Screen.AddAssignedStandsOrganization.createRoute(
                                    organizationId = orgId,
                                    meetingId = meetId
                                )
                            )
                        },
                        onAssignSerialClick = { orgId, meetId ->
                            navController.navigate(
                                Screen.AddSerialOffer.createRoute(
                                    organizationId = orgId,
                                    meetingId = meetId
                                )
                            )
                        },
                        onLocationClick = { latitude, longitude ->
                            if (latitude != null && longitude != null && latitude != 0.0 && longitude != 0.0) {
                                navController.navigate(
                                    Screen.MapScreen.createRoute(
                                        latitude = latitude,
                                        longitude = longitude,
                                        isReadOnly = true
                                    )
                                )
                            }
                        }
                    )
                }
            }
        }

        // =====================================================
        // Add / Edit Meeting
        // =====================================================
        composable(
            route = Screen.AddMeeting.route,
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
                },
                navArgument("organizationIds") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val meetingId = backStackEntry.arguments?.getString("meetingId")
            val organizationIds = backStackEntry.arguments?.getString("organizationIds")
            val isBatchMode = !organizationIds.isNullOrBlank()
            val isEditMode = !isBatchMode && !meetingId.isNullOrBlank()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                CustomHeader(
                    title = when {
                        isBatchMode -> "ثبت بازدید گروهی"
                        isEditMode -> stringResource(R.string.label_edit_visit)
                        else -> stringResource(R.string.label_submit_visit)
                    },
                    showBackButton = true,
                    onBackClick = { navController.popBackStack() }
                )

                AddEditMeetingScreen(
                    onSuccessSave = {
                        navController.popBackStack()
                    }
                )
            }
        }

        // =====================================================
        // Visitor Route Map (منتقل‌شده به درون meeting_graph همراه با لغو انیمیشن خروج)
        // =====================================================
        composable(
            route = "visitor_route_map_optimized/{sortedIds}",
            arguments = listOf(navArgument("sortedIds") { type = NavType.StringType }),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) { backStackEntry ->
            val sortedIdsStr = backStackEntry.arguments?.getString("sortedIds") ?: ""
            val sortedIds = sortedIdsStr.split(",").filter { it.isNotBlank() }

            VisitRouteMapScreen(
                sortedIds = sortedIds,
                viewModel = hiltViewModel(),
                onBack = { navController.popBackStack() }
            )
        }
    }
}
