package ir.kitgroup.partnerManagement.feature.organization.navigation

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
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navigation
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.ui.components.CustomHeader
import ir.kitgroup.partnerManagement.feature.home.navigation.BottomNavItem
import ir.kitgroup.partnerManagement.feature.neshan.NeshanLocationScreen
import ir.kitgroup.partnerManagement.feature.organization.ui.detail.visitor.AssignVisitorScreen
import ir.kitgroup.partnerManagement.feature.organization.ui.add.AddEditOrganizationScreen
import ir.kitgroup.partnerManagement.feature.organization.ui.add.MapScreen
import ir.kitgroup.partnerManagement.feature.organization.ui.detail.OrganizationDetailScreen
import ir.kitgroup.partnerManagement.feature.organization.ui.list.OrganizationsListScreen
import ir.kitgroup.partnerManagement.navigation.Screen

fun NavGraphBuilder.organizationNavGraph(
    navController: NavController
) {
    navigation(
        startDestination = BottomNavItem.Organizations.route,
        route = "organization_graph"
    ) {

        // لیست سازمان‌ها
        composable(
            route = BottomNavItem.Organizations.route,
            enterTransition = { fadeIn(tween(250)) },
            exitTransition = { fadeOut(tween(200)) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {

                CustomHeader(
                    title = stringResource(R.string.nav_organizations),
                    showBackButton = false
                )

                OrganizationsListScreen(
                    onOrganizationClick = { organizationId ->
                        navController.navigate(
                            Screen.OrganizationDetail.createRoute(organizationId)
                        )
                    },
                    onAddOrganizationClick = {
                        navController.navigate(
                            Screen.AddOrganization.route
                        )
                    },
                    onBatchAddMeetingClick = { orgIds ->
                        val idsString = orgIds.joinToString(",")
                        navController.navigate(
                            Screen.AddMeeting.createRoute(
                                meetingId = null,
                                organizationId = orgIds.firstOrNull(),
                                organizationIds = idsString
                            )
                        )
                    }
                )
            }
        }

        // افزودن سازمان
        composable(
            route = Screen.AddOrganization.route,
            enterTransition = { fadeIn(tween(250)) },
            exitTransition = { fadeOut(tween(200)) },
            popEnterTransition = { fadeIn(tween(250)) },
            popExitTransition = { fadeOut(tween(200)) }
        ) { backStackEntry ->

            val latitude = backStackEntry.savedStateHandle
                .get<Any>("selected_latitude")?.toString()?.toDoubleOrNull()

            val longitude = backStackEntry.savedStateHandle
                .get<Any>("selected_longitude")?.toString()?.toDoubleOrNull()
            Column(
                modifier = Modifier.fillMaxSize()
            ) {

                CustomHeader(
                    title = stringResource(
                        R.string.label_add_new_organization
                    ),

                    showBackButton = true,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )

                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    AddEditOrganizationScreen(
                        onSuccessSave = {
                            navController.popBackStack()
                        },
                        onSelectLocationClick = {
                            navController.navigate("map_screen")
                        },
                        selectedLatitude = latitude,
                        selectedLongitude = longitude
                    )
                }
            }


        }

        // ویرایش سازمان
        composable(
            route = Screen.EditOrganization.route,
            arguments = listOf(
                navArgument("organizationId") {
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

            val organizationId = backStackEntry.arguments?.getString("organizationId")

            val latitude = backStackEntry.savedStateHandle
                .get<Any>("selected_latitude")?.toString()?.toDoubleOrNull()

            val longitude = backStackEntry.savedStateHandle
                .get<Any>("selected_longitude")?.toString()?.toDoubleOrNull()
            val isEditMode = !organizationId.isNullOrBlank()


            Column(
                modifier = Modifier.fillMaxSize()
            ) {

                CustomHeader(
                    title = if (isEditMode) {
                        R.string.label_edit_organization
                    } else {
                        R.string.label_add_new_organization
                    },
                    showBackButton = true,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )

                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    AddEditOrganizationScreen(
                        onSuccessSave = {
                            val popped = navController.popBackStack(
                                route = Screen.OrganizationDetail.route,
                                inclusive = true
                            )
                            if (!popped) {
                                navController.popBackStack()
                            }
                        },
                        onSelectLocationClick = {
                            navController.navigate("map_screen")
                        },
                        selectedLatitude = latitude,
                        selectedLongitude = longitude
                    )
                }
            }

        }

        // جزئیات سازمان
        composable(
            route = Screen.OrganizationDetail.route,
            arguments = listOf(
                navArgument("organizationId") {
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
            val organizationId = backStackEntry.arguments?.getString("organizationId")
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                CustomHeader(
                    title = stringResource(
                        R.string.label_details
                    ),
                    showBackButton = true,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )

                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    OrganizationDetailScreen(
                        organizationId = organizationId!!,
                        onStatusChangeSuccess = {
                            navController.popBackStack(
                                route = BottomNavItem.Organizations.route,
                                inclusive = false
                            )
                        },
                        onEditClick = {
                            navController.navigate(
                                Screen.EditOrganization.createRoute(
                                    organizationId
                                )
                            )
                        },
                        onMeetingClick = { meetingId ->
                            navController.navigate(
                                Screen.MeetingDetail.createRoute(meetingId)
                            )
                        },
                        onAddMeetingClick = {
                            navController.navigate(
                                Screen.AddMeeting.createRoute(
                                    organizationId = organizationId
                                )
                            )
                        },
                        onAssignVisitorClick = {
                            navController.navigate(
                                "assign_visitor/$organizationId"
                            )
                        },
                        onEditVisitorClick = {
                            // TODO
                        },
                        onDeleteVisitorClick = {
                            // TODO
                        },
                        onAssignStandsClick = {
                            navController.navigate(
                                Screen.AddAssignedStandsOrganization
                                    .createRoute(organizationId)
                            )
                        },
                        onAssignContractClick = {
                            navController.navigate(
                                Screen.AddContract.createRoute(
                                    organizationId = organizationId
                                )
                            )
                        },
                        onViewItemDetailsClick = { allocation ->
                            navController.navigate(
                                Screen.AssignedStandsDetail
                                    .createRoute(
                                        assignedStandId = allocation.assignedStand.assignedStandId
                                    )
                            )
                        },
                        onContractClick = { contract ->
                            navController.navigate(
                                Screen.ContractDetail.createRoute(contract.contractId)
                            )
                        },
                        onAddTicketOfferClick = {
                            navController.navigate(
                                Screen.AddSerialOffer.createRoute(organizationId)
                            )
                        }, navController = navController
                    )
                }
            }


        }

        composable(
            route = Screen.AssignVisitor.route,
            arguments = listOf(
                navArgument("organizationId") {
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


            val organizationId = backStackEntry.arguments?.getString("organizationId")
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                CustomHeader(
                    title = stringResource(
                        R.string.label_assigning_visitor_organization
                    ),
                    showBackButton = true,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )

                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    AssignVisitorScreen(
                        organizationId = organizationId,
                    )
                }
            }


        }
    }

    composable(
        route = "map_screen?lat={lat}&lng={lng}&isReadOnly={isReadOnly}",
        arguments = listOf(
            navArgument("lat") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
            navArgument("lng") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
            navArgument("isReadOnly") {
                type = NavType.BoolType
                defaultValue = false
            }
        ),
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None }
    ) { backStackEntry ->
        val lat = backStackEntry.arguments?.getString("lat")?.toDoubleOrNull()
        val lng = backStackEntry.arguments?.getString("lng")?.toDoubleOrNull()
        val isReadOnly = backStackEntry.arguments?.getBoolean("isReadOnly") ?: false

        MapScreen(
            navController = navController,
            initialLatitude = lat,
            initialLongitude = lng,
            isReadOnly = isReadOnly,
            onBackClick = {
                navController.popBackStack()
            }
        )
    }
    composable(
        route = Screen.OrganizationLocation.route,
        arguments = listOf(
            navArgument("lat") {
                type = NavType.StringType
            },
            navArgument("lng") {
                type = NavType.StringType
            }
        ),
        enterTransition = {
            fadeIn(tween(250))
        },
        exitTransition = {
            fadeOut(tween(200))
        },
        popEnterTransition = {
            fadeIn(tween(250))
        },
        popExitTransition = {
            fadeOut(tween(200))
        }
    ) { backStackEntry ->

        NeshanLocationScreen(
            lat = backStackEntry.arguments
                ?.getString("lat")
                ?.toDoubleOrNull() ?: 0.0,

            lng = backStackEntry.arguments
                ?.getString("lng")
                ?.toDoubleOrNull() ?: 0.0,

            onBack = {
                navController.popBackStack()
            }
        )
    }

}