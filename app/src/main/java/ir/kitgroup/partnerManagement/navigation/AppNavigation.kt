package ir.kitgroup.partnerManagement.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.ui.SessionViewModel
import ir.kitgroup.partnerManagement.core.ui.components.CustomHeader
import ir.kitgroup.partnerManagement.core.ui.theme.LocalPartnerManagementColors
import ir.kitgroup.partnerManagement.core.ui.theme.ThemeViewModel
import ir.kitgroup.partnerManagement.core.ui.util.UserRole
import ir.kitgroup.partnerManagement.feature.attendance.AttendanceHistoryScreen
import ir.kitgroup.partnerManagement.feature.contract.navigation.contractNavGraph
import ir.kitgroup.partnerManagement.feature.dashboard.ui.DashboardReportFilterScreen
import ir.kitgroup.partnerManagement.feature.dashboard.ui.DashboardScreen
import ir.kitgroup.partnerManagement.feature.dashboard.ui.MapRoute
import ir.kitgroup.partnerManagement.feature.home.navigation.BottomNavItem
import ir.kitgroup.partnerManagement.feature.home.navigation.BottomNavigationBar
import ir.kitgroup.partnerManagement.feature.login.navigation.authNavGraph
import ir.kitgroup.partnerManagement.feature.meeting.navigation.meetingNavGraph
import ir.kitgroup.partnerManagement.feature.offer.navigation.offerNavGraph
import ir.kitgroup.partnerManagement.feature.organization.navigation.organizationNavGraph
import ir.kitgroup.partnerManagement.feature.profile.navigation.profileNavGraph
import ir.kitgroup.partnerManagement.feature.report.navigation.reportNavGraph
import ir.kitgroup.partnerManagement.feature.stand.navigation.advertisingStandNavGraph
import ir.kitgroup.partnerManagement.feature.tracking.VisitorListScreen/*
import ir.kitgroup.partnerManagement.feature.tracking.VisitorRouteMapScreen*/
import ir.kitgroup.partnerManagement.feature.tracking.VisitorRouteScreen

@Composable
fun AppNavigation(
    themeViewModel: ThemeViewModel = hiltViewModel(),
    sessionViewModel: SessionViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val appColors = LocalPartnerManagementColors.current

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val roleCode by sessionViewModel.roleCode.collectAsState()
    val isSupervisor = remember(roleCode) {
        UserRole.fromCode(roleCode?.toString().orEmpty()) == UserRole.SUPERVISOR
    }

    val userFullName by sessionViewModel.fullName.collectAsState()

    val topBarTitle: String? = when (currentRoute) {
        BottomNavItem.Dashboard.route -> {
            if (!userFullName.isNullOrBlank()) {
                stringResource(R.string.label_welcome_user, userFullName!!.trim())
            } else {
                stringResource(R.string.nav_dashboard)
            }
        }

        BottomNavItem.Dashboard.route -> stringResource(R.string.nav_dashboard)
        BottomNavItem.Organizations.route -> stringResource(R.string.nav_organizations)
        BottomNavItem.Meetings.route -> stringResource(R.string.nav_meetings)
        BottomNavItem.Offers.route -> stringResource(R.string.nav_plan_offer)
        BottomNavItem.Profile.route -> stringResource(R.string.nav_profile)
        else -> null
    }


    val mainTabRoutes = remember(isSupervisor) {
        buildSet {
            add(BottomNavItem.Dashboard.route)
            add(BottomNavItem.Organizations.route)
            add(BottomNavItem.Meetings.route)
            if (isSupervisor) {
                add(BottomNavItem.Offers.route)
            }
            add(BottomNavItem.Profile.route)
        }
    }

    val showBottomBar = currentRoute in mainTabRoutes

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Scaffold(
            containerColor = appColors.screenBackground,
            topBar = {
                if (topBarTitle != null) {
                    CustomHeader(
                        title = topBarTitle,
                        showBackButton = false
                    )
                }
            },
            bottomBar = {
                AnimatedVisibility(
                    visible = showBottomBar,
                    enter = fadeIn(animationSpec = tween(durationMillis = 150)),
                    exit = fadeOut(animationSpec = tween(durationMillis = 100))
                ) {
                    BottomNavigationBar(
                        navController = navController,
                        isSupervisor = isSupervisor
                    )
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(appColors.screenBackground)
                    .padding(bottom = paddingValues.calculateBottomPadding())
            ) {
                NavHost(
                    navController = navController,
                    startDestination = Screen.Splash.route,
                    modifier = Modifier.fillMaxSize()
                ) {
                    authNavGraph(
                        navController = navController,
                        sessionViewModel = sessionViewModel
                    )

                    composable(BottomNavItem.Dashboard.route) {
                        DashboardScreen(navController)
                    }
                    composable(route = Screen.DashboardReportFilter.route) {
                        DashboardReportFilterScreen(navController = navController)
                    }
                    composable(Screen.Map.route) {
                        MapRoute(
                            onBackClick = navController::popBackStack
                        )
                    }
                    composable(Screen.AttendanceHistory.route) {
                        AttendanceHistoryScreen(
                            onBack = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(Screen.VisitorRoute.route) {
                        VisitorListScreen(
                            onBack = { navController.popBackStack() },
                            onVisitorClick = { id, name ->
                                navController.navigate(
                                    Screen.VisitorRouteDate.createRoute(
                                        id,
                                        name
                                    )
                                )
                            }
                        )
                    }

                    composable(
                        route = Screen.VisitorRouteDate.route,
                        arguments = listOf(
                            navArgument("visitorId") { type = NavType.StringType },
                            navArgument("name") { type = NavType.StringType }
                        )
                    ) { entry ->
                        val vid = entry.arguments?.getString("visitorId") ?: return@composable
                        val vname = entry.arguments?.getString("name").orEmpty()
                        VisitorRouteScreen(
                            visitorName = vname,
                            onBack = { navController.popBackStack() },
                            onShowRoute = { from, to ->
                                navController.navigate(
                                    Screen.VisitorRouteMap.createRoute(
                                        vid,
                                        from,
                                        to
                                    )
                                )
                            }
                        )
                    }
                    composable(
                        route = "visitor_route_map/{visitorId}/{from}/{to}",
                        arguments = listOf(
                            navArgument("visitorId") {
                                type = NavType.StringType
                            },
                            navArgument("from") {
                                type = NavType.LongType
                            },
                            navArgument("to") {
                                type = NavType.LongType
                            }
                        )
                    ) { backStackEntry ->

                        val visitorId = backStackEntry.arguments
                            ?.getString("visitorId") ?: return@composable

                        val from = backStackEntry.arguments
                            ?.getLong("from") ?: return@composable

                        val to = backStackEntry.arguments
                            ?.getLong("to") ?: return@composable

                        /* VisitorRouteMapScreen(
                             visitorId = visitorId,
                             from = from,
                             to = to,
                             onBack = {
                                 navController.popBackStack()
                             }
                         )*/
                    }
                    organizationNavGraph(navController)
                    meetingNavGraph(navController)
                    offerNavGraph(navController)
                    contractNavGraph(navController)
                    advertisingStandNavGraph(navController)
                    reportNavGraph(navController)

                    profileNavGraph(
                        navController = navController,
                        sessionViewModel = sessionViewModel,
                        themeViewModel = themeViewModel
                    )
                }
            }
        }
    }
}
