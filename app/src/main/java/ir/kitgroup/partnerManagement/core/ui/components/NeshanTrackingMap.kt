package ir.kitgroup.partnerManagement.core.ui.components

import android.content.Context
import android.graphics.PointF
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.kitgroup.partnerManagement.core.network.model.LatestTrackingDto
import ir.kitgroup.partnerManagement.core.ui.util.NESHAN_STYLE_URL
import ir.kitgroup.partnerManagement.core.ui.util.NeshanMapNetwork
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import java.util.Calendar

private const val VISITOR_SOURCE_ID = "visitors-source"
private const val VISITOR_LAYER_ID = "visitors-layer"
private const val ONLINE_THRESHOLD_MINUTES = 15

@Composable
fun NeshanTrackingMap(
    trackingList: List<LatestTrackingDto>,
    selectedVisitorId: String?,
    onVisitorSelected: (String) -> Unit,
    neshanMapKey: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleLoaded by remember { mutableStateOf(false) }
    var mapLoadError by remember { mutableStateOf<String?>(null) }

    val currentOnVisitorSelected by rememberUpdatedState(onVisitorSelected)

    // بررسی اولیه کلید: اگر خالی بود اصلاً نقشه را مقداردهی نکن تا کرش نکند
    if (neshanMapKey.isBlank()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFFF5F5F5)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "کلید نقشه نشان تنظیم نشده یا نامعتبر است.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    val styleUrl = remember(neshanMapKey) {
        if (neshanMapKey.isNotBlank()) 
            "$NESHAN_STYLE_URL?key=$neshanMapKey" 
        else 
            NESHAN_STYLE_URL
    }

    val mapView = remember(context, styleUrl) {

        NeshanMapNetwork.configure(
            context = context,
            apiKey = neshanMapKey
        )

        styleLoaded = false
        mapLibreMap = null
        mapLoadError = null

        createNeshanMapView(
            context = context,
            styleUrl = styleUrl,
            onMapReady = { mapLibreMap = it },
            onStyleLoaded = { styleLoaded = true },
            onVisitorClick = { currentOnVisitorSelected(it) },
            onError = { errorMessage ->
                mapLoadError = errorMessage
            }
        )
    }
    if (mapLoadError != null || mapView == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFFF5F5F5)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = mapLoadError ?: "امکان بارگذاری نقشه وجود ندارد.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { mapView }
    )

    DisposableEffect(mapView, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            try {
                when (event) {
                    Lifecycle.Event.ON_START -> mapView.onStart()
                    Lifecycle.Event.ON_RESUME -> mapView.onResume()
                    Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                    Lifecycle.Event.ON_STOP -> mapView.onStop()
                    else -> Unit
                }
            } catch (e: Exception) {
                Log.e("NeshanMap", "Lifecycle error in MapView", e)
            }
        }

        val state = lifecycleOwner.lifecycle.currentState
        if (state.isAtLeast(Lifecycle.State.STARTED)) {
            try { mapView.onStart() } catch (_: Exception) {}
        }
        if (state.isAtLeast(Lifecycle.State.RESUMED)) {
            try { mapView.onResume() } catch (_: Exception) {}
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            try {
                val currentState = lifecycleOwner.lifecycle.currentState
                if (currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    mapView.onPause()
                }
                if (currentState.isAtLeast(Lifecycle.State.STARTED)) {
                    mapView.onStop()
                }
                mapView.onDestroy()
            } catch (e: Exception) {
                Log.e("NeshanMap", "Error disposing MapView", e)
            }
        }
    }

    LaunchedEffect(trackingList, styleLoaded, mapLibreMap) {
        if (styleLoaded && mapLibreMap != null) {
            try {
                updateVisitorMarkers(map = mapLibreMap, trackingList = trackingList)
            } catch (e: Exception) {
                Log.e("NeshanMap", "Error updating markers", e)
            }
        }
    }

    LaunchedEffect(selectedVisitorId, trackingList, styleLoaded, mapLibreMap) {
        if (!styleLoaded || mapLibreMap == null) return@LaunchedEffect

        val selectedVisitor = trackingList.find { it.visitorId == selectedVisitorId } ?: return@LaunchedEffect
        val lat = selectedVisitor.latitude
        val lng = selectedVisitor.longitude

        if (lat != null && lng != null) {
            try {
                val target = LatLng(lat, lng)
                mapLibreMap?.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(target, 15.0),
                    800
                )
            } catch (e: Exception) {
                Log.e("NeshanMap", "Camera move error", e)
            }
        }
    }
}

private fun createNeshanMapView(
    context: Context,
    styleUrl: String,
    onMapReady: (MapLibreMap) -> Unit,
    onStyleLoaded: () -> Unit,
    onVisitorClick: (String) -> Unit,
    onError: (String) -> Unit
): MapView {
    try {
        MapLibre.getInstance(context.applicationContext)
    } catch (e: Exception) {
        Log.e("NeshanMap", "MapLibre.getInstance failed", e)
    }

    val mapView = MapView(context)
    mapView.onCreate(null)

    mapView.addOnDidFailLoadingMapListener { message ->
        Log.e("NeshanMap", "Map loading failed: $message")
        // اگر استایل به دلیل کلید نامعتبر لود نشود، اینجا صدا زده می‌شود
        onError("عدم دسترسی به سرور نقشه (بررسی کلید یا اتصال اینترنت)")
    }

    mapView.getMapAsync { map ->
        onMapReady(map)

        map.addOnMapClickListener { latLng ->
            try {
                val screenPoint: PointF = map.projection.toScreenLocation(latLng)
                val features = map.queryRenderedFeatures(screenPoint, VISITOR_LAYER_ID)
                val clickedFeature = features.firstOrNull()

                if (clickedFeature != null) {
                    val visitorId = clickedFeature.getStringProperty("visitorId")
                    if (!visitorId.isNullOrBlank()) {
                        onVisitorClick(visitorId)
                        true
                    } else false
                } else false
            } catch (e: Exception) {
                Log.e("NeshanMap", "Marker click error", e)
                false
            }
        }

        try {
            map.setStyle(Style.Builder().fromUri(styleUrl)) { style ->
                try {
                    addVisitorLayer(style)
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(36.324, 59.564))
                        .zoom(12.0)
                        .build()
                    onStyleLoaded()
                } catch (e: Exception) {
                    Log.e("NeshanMap", "Error applying layers to style", e)
                    onError("خطا در بارگذاری لایه‌های نقشه")
                }
            }
        } catch (e: Exception) {
            Log.e("NeshanMap", "setStyle failed", e)
            onError("خطا در تنظیم استایل نقشه")
        }
    }

    return mapView
}

private fun addVisitorLayer(style: Style) {
    if (style.getSource(VISITOR_SOURCE_ID) != null) return

    val source = GeoJsonSource(
        VISITOR_SOURCE_ID,
        FeatureCollection.fromFeatures(emptyArray<Feature>())
    )
    style.addSource(source)

    val circleLayer = CircleLayer(
        VISITOR_LAYER_ID,
        VISITOR_SOURCE_ID
    ).withProperties(
        PropertyFactory.circleRadius(10f),
        PropertyFactory.circleColor(Expression.get("markerColor")),
        PropertyFactory.circleStrokeColor("#FFFFFF"),
        PropertyFactory.circleStrokeWidth(2.5f),
        PropertyFactory.circleOpacity(1f)
    )

    style.addLayer(circleLayer)
}

private fun updateVisitorMarkers(
    map: MapLibreMap?,
    trackingList: List<LatestTrackingDto>
) {
    val style = map?.style ?: return
    if (!style.isFullyLoaded) return

    val source = style.getSourceAs<GeoJsonSource>(VISITOR_SOURCE_ID) ?: return

    val calendar = Calendar.getInstance()
    val currentMinuteOfDay = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)

    val validPoints = trackingList.filter { it.latitude != null && it.longitude != null }

    val features = validPoints.map { item ->
        val diff = currentMinuteOfDay - item.trackingTimeMinute
        val online = diff in 0..ONLINE_THRESHOLD_MINUTES

        val markerColor = if (online) "#00A86B" else "#808080"

        val point = Point.fromLngLat(item.longitude!!, item.latitude!!)

        Feature.fromGeometry(point).apply {
            addStringProperty("visitorId", item.visitorId)
            addStringProperty("visitorName", item.visitorName)
            addStringProperty("markerColor", markerColor)
            addBooleanProperty("online", online)
            addNumberProperty("trackingTimeMinute", item.trackingTimeMinute)
            addStringProperty("trackingTime", item.trackingTime)
        }
    }

    source.setGeoJson(FeatureCollection.fromFeatures(features.toTypedArray()))
}
