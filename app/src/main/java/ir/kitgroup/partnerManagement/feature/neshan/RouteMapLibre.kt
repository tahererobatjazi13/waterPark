package ir.kitgroup.partnerManagement.feature.neshan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.kitgroup.partnerManagement.core.ui.util.NESHAN_STYLE_URL
import ir.kitgroup.partnerManagement.feature.tracking.model.RouteWaypoint
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory.*
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

@Composable
fun RouteMapLibre(
    route: List<Pair<Double, Double>>,
    stops: List<RouteWaypoint>,
    modifier: Modifier,
    previewOnly: Boolean = false,
    showStopNumbers: Boolean = false,
    onStopClick: (RouteWaypoint, PointF) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current

    val currentStops by rememberUpdatedState(stops)
    val currentOnStopClick by rememberUpdatedState(onStopClick)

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
            mapLibreMap = null
            // اجرایonDestroy در پس‌زمینه یا به تعویق انداختن آن برای جلوگیری از فریز شدن انیمیشن خروج
            try {
                mapView.onPause()
                mapView.onStop()
                // ارسالonDestroy به سیکل بعدی لوپر یا اجرای سریع بدون بلاک کردن ترد اصلی
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    try {
                        mapView.onDestroy()
                    } catch (_: Exception) {}
                }
            } catch (e: Exception) {
                android.util.Log.e("RouteMapLibre", "MapView dispose error", e)
            }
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

            map.addOnMapClickListener { latLng ->
                if (previewOnly) return@addOnMapClickListener false

                val pointF: PointF = map.projection.toScreenLocation(latLng)
                val touchPadding = 48f
                val touchRect = RectF(
                    pointF.x - touchPadding,
                    pointF.y - touchPadding,
                    pointF.x + touchPadding,
                    pointF.y + touchPadding
                )

                val features = map.queryRenderedFeatures(touchRect, "route-stops-layer")
                if (features.isNotEmpty()) {
                    val clickedFeature = features.first()

                    val time = clickedFeature.getStringProperty("time")
                    val lat = clickedFeature.getNumberProperty("lat")?.toDouble()
                    val lng = clickedFeature.getNumberProperty("lng")?.toDouble()

                    if (time != null && lat != null && lng != null) {
                        currentOnStopClick(
                            RouteWaypoint(lat = lat, lng = lng, time = time),
                            pointF
                        )
                        return@addOnMapClickListener true
                    }

                    val index = clickedFeature.getNumberProperty("index")?.toInt()
                    if (index != null && index in currentStops.indices) {
                        currentOnStopClick(currentStops[index], pointF)
                        return@addOnMapClickListener true
                    }
                }
                false
            }
        }
    }

    LaunchedEffect(mapLibreMap, route, stops, previewOnly, showStopNumbers) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect

        drawRouteOnMap(
            map = map,
            style = style,
            context = context,
            route = route,
            stops = stops,
            previewOnly = previewOnly,
            showStopNumbers = showStopNumbers
        )
    }
}

private fun drawRouteOnMap(
    map: org.maplibre.android.maps.MapLibreMap,
    style: Style,
    context: Context,
    route: List<Pair<Double, Double>>,
    stops: List<RouteWaypoint>,
    previewOnly: Boolean,
    showStopNumbers: Boolean = false
) {
    // ۱. حذف لایه‌ها و سورس‌های قبلی
    listOf(
        "route-line-layer",
        "route-stops-number-layer",
        "route-stops-layer"
    ).forEach { layerId ->
        if (style.getLayer(layerId) != null) {
            style.removeLayer(layerId)
        }
    }

    listOf(
        "route-line-source",
        "route-stops-source"
    ).forEach { sourceId ->
        if (style.getSource(sourceId) != null) {
            style.removeSource(sourceId)
        }
    }

    // ۲. فیلتر کردن مختصات معتبر
    val validStops = stops.filter { point ->
        point.lat in -90.0..90.0 && point.lng in -180.0..180.0
    }

    val validRoute = route.filter { (lat, lng) ->
        lat in -90.0..90.0 && lng in -180.0..180.0
    }

    // ۳. رسم خط مسیر (لایه زیرین)
    if (validRoute.size >= 2) {
        val linePoints = validRoute.map {
            Point.fromLngLat(it.second, it.first)
        }

        style.addSource(
            GeoJsonSource(
                "route-line-source",
                Feature.fromGeometry(LineString.fromLngLats(linePoints))
            )
        )

        style.addLayer(
            LineLayer("route-line-layer", "route-line-source").withProperties(
                lineColor("#1565C0"),
                lineWidth(4.5f),
                lineCap("round"),
                lineJoin("round")
            )
        )
    }

    // ۴. ساخت فیچرهای ایستگاه‌ها به همراه برچسب شماره
    val stopFeatures = validStops.mapIndexed { index, point ->
        val waypointType = when {
            index == 0 -> "start"
            index == validStops.lastIndex -> "end"
            else -> "middle"
        }

        Feature.fromGeometry(
            Point.fromLngLat(point.lng, point.lat)
        ).also { feature ->
            feature.addNumberProperty("index", index)
            feature.addStringProperty("label", (index + 1).toString())
            feature.addStringProperty("numberIcon", "stop-number-${index + 1}")
            feature.addStringProperty("time", point.time)
            feature.addNumberProperty("lat", point.lat)
            feature.addNumberProperty("lng", point.lng)
            feature.addStringProperty("type", waypointType)
        }
    }

    style.addSource(
        GeoJsonSource(
            "route-stops-source",
            FeatureCollection.fromFeatures(stopFeatures)
        )
    )

    // ۵. دایره مارکرها
    style.addLayer(
        CircleLayer(
            "route-stops-layer",
            "route-stops-source"
        ).withProperties(
            circleRadius(if (previewOnly) 11f else if (showStopNumbers) 13f else 9f),
            circleColor(
                Expression.match(
                    Expression.get("type"),
                    Expression.literal("start"),
                    Expression.color(Color.parseColor("#2E7D32")), // سبز (۱)
                    Expression.literal("end"),
                    Expression.color(Color.parseColor("#C62828")), // قرمز (آخرین ایستگاه)
                    Expression.color(Color.parseColor("#1565C0"))   // آبی (ایستگاه‌های میانی)
                )
            ),
            circleStrokeColor("#FFFFFF"),
            circleStrokeWidth(2f)
        )
    )

    // ۶. لایه نمایش اعداد: به‌جای textField (که به glyphs استایل نیاز دارد و در استایل نشان رندر نمی‌شود)
    //    عدد را با Canvas روی Bitmap می‌کشیم و به‌صورت آیکون در استایل ثبت می‌کنیم.
    if (showStopNumbers) {
        validStops.indices.forEach { index ->
            val iconId = "stop-number-${index + 1}"
            if (style.getImage(iconId) == null) {
                style.addImage(iconId, createStopNumberIcon(context, index + 1))
            }
        }

        style.addLayer(
            SymbolLayer(
                "route-stops-number-layer",
                "route-stops-source"
            ).withProperties(
                iconImage(Expression.get("numberIcon")),
                iconSize(1f),
                iconAnchor("center"),
                iconIgnorePlacement(true),
                iconAllowOverlap(true)
            )
        )
    }

    // ۷. تنظیم دوربین و کادربندی
    val stopCoordinates = validStops.map { it.lat to it.lng }
    val cameraPoints = (validRoute + stopCoordinates).distinct()

    if (cameraPoints.size == 1) {
        val point = cameraPoints.first()
        val cameraUpdate = CameraUpdateFactory.newLatLngZoom(
            LatLng(point.first, point.second),
            if (previewOnly) 15.5 else 15.0
        )
        if (previewOnly) map.moveCamera(cameraUpdate) else map.animateCamera(cameraUpdate)
    } else if (cameraPoints.size > 1) {
        val boundsBuilder = LatLngBounds.Builder()
        cameraPoints.forEach { point ->
            boundsBuilder.include(LatLng(point.first, point.second))
        }
        val cameraUpdate = CameraUpdateFactory.newLatLngBounds(
            boundsBuilder.build(),
            if (previewOnly) 60 else 110
        )
        if (previewOnly) map.moveCamera(cameraUpdate) else map.animateCamera(cameraUpdate)
    }

    map.uiSettings.apply {
        isScrollGesturesEnabled = !previewOnly
        isZoomGesturesEnabled = !previewOnly
        isRotateGesturesEnabled = !previewOnly
        isTiltGesturesEnabled = !previewOnly
        isDoubleTapGesturesEnabled = !previewOnly
        isQuickZoomGesturesEnabled = !previewOnly
    }
}


// ساخت آیکون عددی برای مارکر ایستگاه (بدون نیاز به glyphs استایل)
private fun createStopNumberIcon(context: Context, number: Int): Bitmap {
    val density = context.resources.displayMetrics.density
    val sizePx = (22f * density).toInt().coerceAtLeast(32)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = sizePx * 0.55f
    }

    val text = number.toString()
    val textBounds = android.graphics.Rect()
    paint.getTextBounds(text, 0, text.length, textBounds)
    val x = sizePx / 2f
    val y = sizePx / 2f - (textBounds.top + textBounds.bottom) / 2f

    canvas.drawText(text, x, y, paint)
    return bitmap
}
