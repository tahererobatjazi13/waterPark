package ir.kitgroup.partnerManagement.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import ir.kitgroup.partnerManagement.feature.attendance.navigation.attendanceNavGraph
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
import ir.kitgroup.partnerManagement.feature.request.navigation.requestsNavGraph
import ir.kitgroup.partnerManagement.feature.stand.navigation.advertisingStandNavGraph
import ir.kitgroup.partnerManagement.feature.ticket_issue.navigation.serialSearchNavGraph
import ir.kitgroup.partnerManagement.feature.tracking.navigation.trackingNavGraph
import ir.kitgroup.partnerManagement.feature.update.AppUpdateDialog
import ir.kitgroup.partnerManagement.feature.update.AppUpdateViewModel


@Composable
fun AppNavigation(
    themeViewModel: ThemeViewModel = hiltViewModel(),
    sessionViewModel: SessionViewModel = hiltViewModel(),
    updateViewModel: AppUpdateViewModel = hiltViewModel()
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
    val updateState by updateViewModel.state.collectAsState()

    val topBarTitle: String? = when (currentRoute) {
        BottomNavItem.Dashboard.route -> null   // هدر داشبورد داخل خود صفحه است
        BottomNavItem.Organizations.route -> stringResource(R.string.nav_organizations)
        BottomNavItem.Meetings.route -> stringResource(R.string.nav_meetings)
        BottomNavItem.Offers.route -> stringResource(R.string.nav_plan_offer)
        BottomNavItem.Requests.route -> stringResource(R.string.nav_requests)
        BottomNavItem.Profile.route -> stringResource(R.string.nav_profile)
        else -> null
    }


    val mainTabRoutes = remember(isSupervisor) {
        buildSet {
            add(BottomNavItem.Dashboard.route)
            add(BottomNavItem.Organizations.route)
            add(BottomNavItem.Meetings.route)
            if (isSupervisor) add(BottomNavItem.Offers.route)
            add(BottomNavItem.Requests.route)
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
                    serialSearchNavGraph(
                        navController = navController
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


                    attendanceNavGraph(navController)
                    trackingNavGraph(navController)
                    organizationNavGraph(navController)
                    meetingNavGraph(navController)
                    offerNavGraph(navController)
                    requestsNavGraph(navController)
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

            AppUpdateDialog(
                state = updateState,
                onContinue = { updateViewModel.onContinue() })
        }
    }
}
