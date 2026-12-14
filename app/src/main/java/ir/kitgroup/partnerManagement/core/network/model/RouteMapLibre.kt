
package ir.kitgroup.partnerManagement.core.network.model

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.kitgroup.partnerManagement.core.ui.util.NESHAN_STYLE_URL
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

@Composable
fun RouteMapLibre(
    route: List<Pair<Double, Double>>,
    stops: List<Pair<Double, Double>>,
    modifier: Modifier,
    previewOnly: Boolean = false
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current

    val mapView = remember(context) {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).apply {
            onCreate(null)
        }
    }

    var mapLibreMap by remember {
        mutableStateOf<org.maplibre.android.maps.MapLibreMap?>(null)
    }

    DisposableEffect(owner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }

        owner.lifecycle.addObserver(observer)

        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            mapView.onStart()
        }

        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            mapView.onResume()
        }

        onDispose {
            owner.lifecycle.removeObserver(observer)

            try {
                mapView.onPause()
                mapView.onStop()
                mapView.onDestroy()
            } catch (e: Exception) {
                android.util.Log.e("RouteMapLibre", "MapView dispose error", e)
            }

            mapLibreMap = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { mapView }
    )

    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            map.setStyle(
                Style.Builder().fromUri(NESHAN_STYLE_URL)
            ) {
                mapLibreMap = map
            }
        }
    }

    LaunchedEffect(mapLibreMap, route, stops, previewOnly) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect

        drawRouteOnMap(
            map = map,
            style = style,
            route = route,
            stops = stops,
            previewOnly = previewOnly
        )
    }
}

private fun drawRouteOnMap(
    map: org.maplibre.android.maps.MapLibreMap,
    style: Style,
    route: List<Pair<Double, Double>>,
    stops: List<Pair<Double, Double>>,
    previewOnly: Boolean
) {
    // حذف لایه‌ها و منابع قبلی
    listOf(
        "route-line-layer",
        "route-stops-layer"
    ).forEach {
        if (style.getLayer(it) != null) {
            style.removeLayer(it)
        }
    }

    listOf(
        "route-line-source",
        "route-stops-source"
    ).forEach {
        if (style.getSource(it) != null) {
            style.removeSource(it)
        }
    }

    // حذف مختصات نامعتبر
    val validStops = stops.filter { (lat, lng) ->
        lat in -90.0..90.0 && lng in -180.0..180.0
    }

    val validRoute = route.filter { (lat, lng) ->
        lat in -90.0..90.0 && lng in -180.0..180.0
    }

    // ساخت مارکرها
    val stopFeatures = validStops.mapIndexed { index, point ->
        Feature.fromGeometry(
            Point.fromLngLat(point.second, point.first)
        ).also {
            it.addNumberProperty("index", index)
        }
    }

    style.addSource(
        GeoJsonSource(
            "route-stops-source",
            FeatureCollection.fromFeatures(stopFeatures)
        )
    )

    style.addLayer(
        CircleLayer(
            "route-stops-layer",
            "route-stops-source"
        ).withProperties(
            circleRadius(if (previewOnly) 10f else 7f),
            circleColor("#E53935"),
            circleStrokeColor("#FFFFFF"),
            circleStrokeWidth(2.5f)
        )
    )

    // رسم مسیر
    if (validRoute.size >= 2) {
        val linePoints = validRoute.map {
            Point.fromLngLat(it.second, it.first)
        }

        style.addSource(
            GeoJsonSource(
                "route-line-source",
                Feature.fromGeometry(
                    LineString.fromLngLats(linePoints)
                )
            )
        )

        style.addLayer(
            LineLayer(
                "route-line-layer",
                "route-line-source"
            ).withProperties(
                lineColor("#1565C0"),
                lineWidth(5f),
                lineCap("round"),
                lineJoin("round")
            )
        )
    }

    // تنظیم دوربین روی نقاط
    val cameraPoints = (validRoute + validStops).distinct()

    if (cameraPoints.size == 1) {
        val point = cameraPoints.first()

        val cameraUpdate = CameraUpdateFactory.newLatLngZoom(
            LatLng(point.first, point.second),
            if (previewOnly) 15.5 else 15.0
        )

        if (previewOnly) {
            map.moveCamera(cameraUpdate)
        } else {
            map.animateCamera(cameraUpdate)
        }
    } else if (cameraPoints.size > 1) {
        val boundsBuilder = LatLngBounds.Builder()

        cameraPoints.forEach { point ->
            boundsBuilder.include(
                LatLng(point.first, point.second)
            )
        }

        val cameraUpdate = CameraUpdateFactory.newLatLngBounds(
            boundsBuilder.build(),
            if (previewOnly) 60 else 100
        )

        if (previewOnly) {
            map.moveCamera(cameraUpdate)
        } else {
            map.animateCamera(cameraUpdate)
        }
    }

    // قفل کردن حرکات نقشه در حالت پیش‌نمایش
    map.uiSettings.apply {
        isScrollGesturesEnabled = !previewOnly
        isZoomGesturesEnabled = !previewOnly
        isRotateGesturesEnabled = !previewOnly
        isTiltGesturesEnabled = !previewOnly
        isDoubleTapGesturesEnabled = !previewOnly
        isQuickZoomGesturesEnabled = !previewOnly
    }
}
