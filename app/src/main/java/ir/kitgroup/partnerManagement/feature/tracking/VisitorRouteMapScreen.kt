package ir.kitgroup.partnerManagement.feature.tracking

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.feature.neshan.RouteMapLibre
import ir.kitgroup.partnerManagement.feature.tracking.model.RouteWaypoint
import android.graphics.PointF
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.unit.IntOffset
import ir.kitgroup.partnerManagement.core.ui.theme.PartnerManagementTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisitorRouteMapScreen(
    visitorId: String,
    from: Long,
    to: Long,
    travelType: String,
    onBack: () -> Unit,
    viewModel: VisitorRouteViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var clickedWaypoint by remember { mutableStateOf<RouteWaypoint?>(null) }

    var selectedStop by remember {
        mutableStateOf<Pair<RouteWaypoint, PointF>?>(null)
    }


    // ریست شدن مارکر انتخابی در صورت اجرای مجدد یا خالی بودن
    LaunchedEffect(visitorId, from, to, travelType) {
        clickedWaypoint = null
        viewModel.loadVisitorRoute(
            visitorId = visitorId,
            fromTimestamp = from,
            toTimestamp = to,
            travelType = travelType
        )
    }

    LaunchedEffect(state.isEmpty, state.loading) {
        if (state.isEmpty || state.loading) {
            clickedWaypoint = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.label_routing),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            if (!state.loading && state.isEmpty) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            text = stringResource(R.string.error_no_route_for_selected_date),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = stringResource(R.string.error_no_tracking_data_for_selected_period),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // کارت خلاصه مبدا و مقصد در بالای نقشه
                val firstStop = state.waypoints.firstOrNull()
                val lastStop = state.waypoints.takeIf { it.size > 1 }?.lastOrNull()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                ) {
                    // نقشه همراه با ترسیم خط مسیر و مارکرهای توقف
                    RouteMapLibre(
                        modifier = Modifier.fillMaxSize(),
                        route = state.route,
                        stops = state.waypoints,
                        onStopClick = { waypoint, screenPoint ->
                            selectedStop = waypoint to screenPoint
                        }
                    )

                    // بنر اطلاعاتی مبدا و مقصد در بالای نقشه
                    if (firstStop != null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                                .align(Alignment.TopCenter),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // نقطه شروع (مبدا)
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "🟢 شروع مسیر (مبدا)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PartnerManagementTheme.colors.success,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = firstStop.time,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                HorizontalDivider(
                                    modifier = Modifier
                                        .height(24.dp)
                                        .width(1.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )

                                // نقطه پایان (مقصد)
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = "🔴 پایان مسیر (مقصد)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PartnerManagementTheme.colors.error,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = lastStop?.time ?: firstStop.time,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Popup زمان با کلیک روی هر نقطه
                    selectedStop?.let { (waypoint, screenPoint) ->
                        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                            Popup(
                                alignment = Alignment.TopStart,
                                offset = IntOffset(
                                    x = screenPoint.x.toInt(),
                                    y = (screenPoint.y - 70).toInt()
                                ),
                                onDismissRequest = { selectedStop = null },
                                properties = PopupProperties(
                                    focusable = false,
                                    dismissOnBackPress = true,
                                    dismissOnClickOutside = true
                                )
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.inverseSurface,
                                    shadowElevation = 6.dp
                                ) {
                                    Text(
                                        text = "ساعت: ${waypoint.time}",
                                        modifier = Modifier.padding(
                                            horizontal = 10.dp,
                                            vertical = 6.dp
                                        ),
                                        color = MaterialTheme.colorScheme.inverseOnSurface,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // نمایش پیام خطا یا اطلاع‌رسانی در بالای صفحه (تا با کارت مارکر تداخل نداشته باشد)
            if (state.error != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .align(Alignment.TopCenter),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Text(
                        text = state.error!!,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (state.loading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
