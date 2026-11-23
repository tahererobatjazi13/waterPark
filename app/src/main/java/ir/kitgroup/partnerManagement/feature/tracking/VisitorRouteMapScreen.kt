/*
package ir.kitgroup.partnerManagement.feature.tracking

import android.util.Pair
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.kitgroup.partnerManagement.core.network.model.LocationPointDto
import ir.kitgroup.partnerManagement.core.ui.components.CustomHeader
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory.*
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

private const val STYLE_URL = "https://static.neshan.org/sdk/maplibre/styles/light.json"

@Composable
fun VisitorRouteMapScreen(
    visitorId: String,
    from: Long,
    to: Long,
    onBack: () -> Unit,
    viewModel: VisitorRouteViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(visitorId, from, to) { viewModel.load(visitorId, from, to) }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            CustomHeader(title = "مسیر ویزیتور", showBackButton = true, onBackClick = onBack)
            Box(Modifier.fillMaxSize()) {
                RouteMapLibre(state.points, state.route, Modifier.fillMaxSize())
                when {
                    state.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    state.error != null -> Text(
                        state.error.orEmpty(), color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center).padding(16.dp)
                    )
                    state.points.isEmpty() -> Text(
                        "در این بازه نقطه‌ای ثبت نشده است",
                        modifier = Modifier.align(Alignment.Center).padding(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RouteMapLibre(
    points: List<LocationPointDto>,
    route: List<Pair<Double, Double>>,
    modifier: Modifier
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val mapView = remember { MapLibre.getInstance(context); MapView(context).apply { onCreate(null) } }

    DisposableEffect(owner, mapView) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(obs)
        // اگر Lifecycle قبلاً شروع شده، رویدادهای گذشته دوباره پخش می‌شوند
        onDispose {
            owner.lifecycle.removeObserver(obs)
            mapView.onPause(); mapView.onStop(); mapView.onDestroy()
        }
    }

    AndroidView(modifier = modifier, factory = { mapView }, update = { mv ->
        mv.getMapAsync { map ->
            map.setStyle(Style.Builder().fromUri(STYLE_URL)) { style ->
                listOf("route-line", "route-pts", "route-ends").forEach {
                    style.removeLayer(it); style.removeSource(it)
                }
                if (points.isEmpty()) {
                    map.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(35.6892, 51.3890), 10.0))
                    return@setStyle
                }
                val linePts = (if (route.size > 1) route else points.map { it.lat to it.lng })
                    .map { Point.fromLngLat(it.second, it.first) }
                style.addSource(GeoJsonSource("route-line", Feature.fromGeometry(LineString.fromLngLats(linePts))))
                style.addLayer(LineLayer("route-line", "route-line").withProperties(
                    lineColor("#1565C0"), lineWidth(5f), lineCap("round"), lineJoin("round")
                ))
                style.addSource(GeoJsonSource("route-pts", FeatureCollection.fromFeatures(
                    points.map { Feature.fromGeometry(Point.fromLngLat(it.lng, it.lat)) })))
                style.addLayer(CircleLayer("route-pts", "route-pts").withProperties(
                    circleRadius(4f), circleColor("#FFFFFF"),
                    circleStrokeColor("#1565C0"), circleStrokeWidth(2f)
                ))
                fun end(p: LocationPointDto, color: String) = Feature.fromGeometry(Point.fromLngLat(p.lng, p.lat))
                    .also { it.addStringProperty("c", color) }
                style.addSource(GeoJsonSource("route-ends", FeatureCollection.fromFeatures(listOf(
                    end(points.first(), "#2E7D32"), end(points.last(), "#C62828")))))
                style.addLayer(CircleLayer("route-ends", "route-ends").withProperties(
                    circleRadius(9f), circleColor(org.maplibre.android.style.expressions.Expression.get("c")),
                    circleStrokeColor("#FFFFFF"), circleStrokeWidth(3f)
                ))
                if (points.size > 1) {
                    val b = LatLngBounds.Builder()
                    linePts.forEach { b.include(LatLng(it.latitude(), it.longitude())) }
                    map.moveCamera(CameraUpdateFactory.newLatLngBounds(b.build(), 100))
                } else map.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(points[0].lat, points[0].lng), 15.0))
            }
        }
    })
}
*/
