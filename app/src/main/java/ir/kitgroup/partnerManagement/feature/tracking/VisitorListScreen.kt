package ir.kitgroup.partnerManagement.feature.tracking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
/*
import com.google.android.gms.maps.model.CameraPosition
*/
import ir.kitgroup.partnerManagement.core.database.entity.VisitorEntity
import ir.kitgroup.partnerManagement.core.ui.components.CustomHeader
import ir.kitgroup.partnerManagement.core.ui.theme.Green
import ir.kitgroup.partnerManagement.feature.report.ui.visitor.VisitorListViewModel

// ایمپورت‌های نقشه نشان (بر پایه MapLibre)
//import org.maplibre.android.maps.MapView
//import org.maplibre.android.maps.Style
//import org.maplibre.android.geometry.LatLng
//import org.maplibre.android.annotations.MarkerOptions
//import org.maplibre.android.maps.MapLibreMap
//import org.maplibre.android.camera.CameraUpdateFactory
//import org.maplibre.android.camera.CameraPosition
//


@Composable
fun VisitorListScreen(
    onBack: () -> Unit,
    onVisitorClick: (id: String, name: String) -> Unit,
    viewModel: VisitorListViewModel = hiltViewModel()
) {
    val visitors by viewModel.visitors.collectAsState()
    val now = remember { System.currentTimeMillis() }

    val fakeVisitors = remember(now) {
        listOf(
            FakeVisitor(
                visitor = VisitorEntity(visitorId = "visitor-001", name = "علی رضایی", code = "V-1001", mobile = "09121234567"),
                lastActiveTime = now - 2 * 60 * 1000L,
                latitude = 35.7219,
                longitude = 51.3347
            ),
            FakeVisitor(
                visitor = VisitorEntity(visitorId = "visitor-002", name = "مریم احمدی", code = "V-1002", mobile = "09123456789"),
                lastActiveTime = now - 18 * 60 * 1000L,
                latitude = 35.7000,
                longitude = 51.4000
            ),
            FakeVisitor(
                visitor = VisitorEntity(visitorId = "visitor-003", name = "حسین کریمی", code = "V-1003", mobile = "09129876543"),
                lastActiveTime = now - 4 * 60 * 1000L,
                latitude = 35.7500,
                longitude = 51.3000
            ),
            FakeVisitor(
                visitor = VisitorEntity(visitorId = "visitor-004", name = "زهرا محمدی", code = "V-1004", mobile = "09127654321"),
                lastActiveTime = now - 45 * 60 * 1000L,
                latitude = 35.6800,
                longitude = 51.3800
            )
        )
    }

    var selectedVisitorId by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CustomHeader(
                title = "رهگیری ویزیتورها روی نقشه نشان",
                showBackButton = true,
                onBackClick = onBack
            )
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
        ) {
            // ================= دسترسی به لیست (نیمه بالا) =================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.5f)
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(fakeVisitors, key = { it.visitor.visitorId }) { fake ->
                        val v = fake.visitor
                        val name = v.name ?: v.code ?: v.visitorId
                        val lastActive = fake.lastActiveTime
                        val online = now - lastActive <= ONLINE_WINDOW_MS
                        val isSelected = selectedVisitorId == v.visitorId

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedVisitorId = v.visitorId
                                    onVisitorClick(v.visitorId, name)
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected)
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                else
                                    MaterialTheme.colorScheme.surface
                            ),
                            border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(14.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(if (online) Green else Color.Gray, CircleShape)
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (online) "آخرین حضور: هم اکنون" else "آخرین حضور: ${formatLastSeenTime(lastActive)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (online) Green.copy(alpha = 0.12f) else Color.Gray.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = if (online) "آنلاین" else "آفلاین",
                                        color = if (online) Green else Color.Gray,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

            // ================= نمایش نقشه نشان (نیمه پایین) =================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.5f)
            ) {
             /*   VisitorsMapSection(
                    visitors = fakeVisitors,
                    selectedVisitorId = selectedVisitorId,
                    modifier = Modifier.fillMaxSize()
                )*/
            }
        }
    }
}

private fun formatLastSeenTime(timestamp: Long): String {
    val elapsed = (System.currentTimeMillis() - timestamp).coerceAtLeast(0L)
    val minutes = elapsed / 60_000L

    return when {
        minutes < 1 -> "همین الان"
        minutes < 60 -> "$minutes دقیقه پیش"
        minutes < 24 * 60 -> {
            val hours = minutes / 60
            val remainingMinutes = minutes % 60
            if (remainingMinutes == 0L) "$hours ساعت پیش"
            else "$hours ساعت و $remainingMinutes دقیقه پیش"
        }
        else -> {
            val formatter = java.text.SimpleDateFormat("HH:mm", java.util.Locale("fa", "IR"))
            "آخرین فعالیت: ساعت ${formatter.format(java.util.Date(timestamp))}"
        }
    }
}

/*
@Composable
fun VisitorsMapSection(
    visitors: List<FakeVisitor>,
    selectedVisitorId: String?,
    modifier: Modifier = Modifier
) {
    var mapController by remember { mutableStateOf<MapLibreMap?>(null) }

    // جابجایی خودکار دوربین نقشه روی ویزیتوری که کاربر در لیست بالا کلیک کرده است
    LaunchedEffect(selectedVisitorId) {
        selectedVisitorId?.let { id ->
            visitors.find { it.visitor.visitorId == id }?.let { target ->
                mapController?.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(
                        LatLng(target.latitude, target.longitude),
                        14.0
                    )
                )
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            MapView(ctx).apply {
                onCreate(null)
                getMapAsync { map ->
                    mapController = map
                    map.setStyle(Style.Builder().fromUri(Style.NESHAN_STANDARD_LIGHT)) {
                        // قرار دادن مارکر برای هر ویزیتور روی نقشه نشان
                        visitors.forEach { fake ->
                            val v = fake.visitor
                            val name = v.name ?: v.code ?: "ویزیتور"
                            map.addMarker(
                                MarkerOptions()
                                    .position(LatLng(fake.latitude, fake.longitude))
                                    .title(name)
                                    .snippet(v.mobile ?: "")
                            )
                        }

                        // تنظیم موقعیت اولیه دوربین روی اولین ویزیتور
                        if (visitors.isNotEmpty()) {
                            map.cameraPosition = CameraPosition.Builder()
                                .target(LatLng(visitors[0].latitude, visitors[0].longitude))
                                .zoom(12.0)
                                .build()
                        }
                    }
                }
            }
        }
    )
}
*/
