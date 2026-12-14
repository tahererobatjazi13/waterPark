package ir.kitgroup.partnerManagement.feature.tracking

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.network.model.RouteMapLibre

@Composable
fun VisitorRouteMapScreen(
    visitorId: String,
    from: Long,
    to: Long,
    travelType: String,    onBack: () -> Unit,

    viewModel: VisitorRouteViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(visitorId, from, to, travelType) {
        viewModel.loadVisitorRoute(
            visitorId = visitorId,
            fromTimestamp = from,
            toTimestamp = to,
            travelType = travelType
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background

    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {       Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.label_routing),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp, end = 16.dp)
                )
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.Close, contentDescription = "بستن")
                }
            }
            // نقشه همراه با ترسیم خط مسیر و مارکرهای توقف
            RouteMapLibre(
                modifier = Modifier.fillMaxSize(),
                route = state.route,
                stops = state.waypoints
            )

            // وضعیت لودینگ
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

            // نمایش پیام خطا یا اطلاع‌رسانی
            if (state.error != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                     //   .align(Alignment.BottomCenter),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Text(
                        text = state.error!!,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
    }
    }
}
