package ir.kitgroup.partnerManagement.feature.neshan

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.ui.util.NESHAN_STYLE_URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.Point
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import androidx.compose.runtime.key
import ir.kitgroup.partnerManagement.core.ui.util.NeshanMapNetwork

/**
 * صفحه نمایش یک موقعیت ثبت‌شده؛ کاربر فقط نقطه را می‌بیند و امکان انتخاب/جابجایی آن را ندارد.
 */
@Composable
fun NeshanLocationScreen(
    lat: Double,
    lng: Double,
    onBack: () -> Unit,
    viewModel: NeshanPickerViewModel = hiltViewModel()
) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        val neshanMapKey by viewModel.neshanMapKey.collectAsState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.label_current_location_map),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp, end = 16.dp)
                )
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.Close, contentDescription = "بستن")
                }
            }

            if (isValidCoordinate(lat, lng)) {
                key(neshanMapKey) {
                    NeshanMapView(
                        latitude = lat,
                        longitude = lng,
                        mode = NeshanMapMode.SHOW_POINT,
                        neshanMapKey = neshanMapKey,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("مختصات این موقعیت معتبر نیست.")
                }
            }
        }
    }
}

/**
 * دیالوگ انتخاب موقعیت؛ نقشه با جابه‌جایی کاربر حرکت می‌کند و مختصات مرکز نقشه انتخاب می‌شود.
 */


@Composable
fun NeshanLocationPickerDialog(
    initialLatitude: Double?,
    initialLongitude: Double?,
    onDismiss: () -> Unit,
    onConfirm: (latitude: Double, longitude: Double) -> Unit,
    viewModel: NeshanPickerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val fallbackLocation by viewModel.defaultCenterLocation.collectAsState()
    val neshanMapKey by viewModel.neshanMapKey.collectAsState()

    val initialPoint = remember(initialLatitude, initialLongitude) {
        if (initialLatitude != null && initialLongitude != null &&
            isValidCoordinate(initialLatitude, initialLongitude)
        ) LatLng(initialLatitude, initialLongitude) else null
    }

    // مرکز شروع: اگر مختصات اولیه نبود، مختصات سنتر از دیتابیس خوانده می‌شود
    var cameraPoint by remember(initialPoint, fallbackLocation) {
        mutableStateOf(initialPoint ?: fallbackLocation)
    }

    var selectedLatitude by remember(initialPoint, fallbackLocation) {
        mutableDoubleStateOf(initialPoint?.latitude ?: fallbackLocation.latitude)
    }
    var selectedLongitude by remember(initialPoint, fallbackLocation) {
        mutableDoubleStateOf(initialPoint?.longitude ?: fallbackLocation.longitude)
    }

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var mapReady by remember { mutableStateOf(false) }
    var isLocating by remember { mutableStateOf(initialPoint == null) }
    var locationError by remember { mutableStateOf(false) }
    var locationRequestId by remember { mutableIntStateOf(0) }

    var hasLocationPermission by remember {
        mutableStateOf(hasAnyLocationPermission(context))
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission =
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (!hasLocationPermission) {
            isLocating = false
            locationError = true
        }
    }

    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission && initialPoint == null) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(hasLocationPermission, initialPoint, locationRequestId) {
        if (initialPoint != null && locationRequestId == 0) return@LaunchedEffect

        if (!hasLocationPermission) {
            isLocating = false
            locationError = true
            return@LaunchedEffect
        }

        isLocating = true
        locationError = false
        val cancellationTokenSource = CancellationTokenSource()

        try {
            var location: Location? = try {
                fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    cancellationTokenSource.token
                ).awaitResult {
                    cancellationTokenSource.cancel()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("NeshanPicker", "Get current location failed", e)
                null
            }

            if (location == null) {
                location = try {
                    fusedLocationClient.lastLocation.awaitResult()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("NeshanPicker", "Get last location failed", e)
                    null
                }

                val isFresh = location != null &&
                        System.currentTimeMillis() - location.time in 0..120_000
                if (!isFresh) location = null
            }

            if (location != null && isValidCoordinate(location.latitude, location.longitude)) {
                val point = LatLng(location.latitude, location.longitude)
                cameraPoint = point
                selectedLatitude = point.latitude
                selectedLongitude = point.longitude
                locationError = false

                mapLibreMap?.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(point, 17.0)
                )
            } else {
                locationError = true
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("NeshanPicker", "Unable to get location", e)
            locationError = true
        } finally {
            cancellationTokenSource.cancel()
            isLocating = false
        }
    }

    fun requestCurrentLocation() {
        if (hasAnyLocationPermission(context)) {
            hasLocationPermission = true
            locationRequestId++
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.label_location_map),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 16.dp)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "بستن")
                }
            }

            AnimatedVisibility(
                visible = isLocating,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                    Text("در حال دریافت موقعیت مکانی...")
                }
            }

            if (locationError && !isLocating) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "موقعیت مکانی دریافت نشد.",
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = { requestCurrentLocation() }) {
                        Text("تلاش مجدد")
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                key(neshanMapKey) {

                NeshanMapView(
                    latitude = cameraPoint.latitude,
                    longitude = cameraPoint.longitude,
                    mode = NeshanMapMode.PICK_LOCATION,
                    neshanMapKey = neshanMapKey,
                    modifier = Modifier.fillMaxSize(),
                    onMapReady = { map ->
                        mapLibreMap = map
                        mapReady = true
                    },
                    onCenterChanged = { center ->
                        selectedLatitude = center.latitude
                        selectedLongitude = center.longitude
                    }
                )
                }
                Text(
                    text = "📍",
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.align(Alignment.Center)
                )

                FilledIconButton(
                    onClick = { requestCurrentLocation() },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = 12.dp)
                        .size(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "موقعیت فعلی من",
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "نقشه را جابه‌جا کنید تا نشانگر روی محل موردنظر قرار بگیرد.",
                    style = MaterialTheme.typography.labelSmall
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "عرض: ${String.format(Locale.US, "%.5f", selectedLatitude)}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "طول: ${String.format(Locale.US, "%.5f", selectedLongitude)}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onConfirm(selectedLatitude, selectedLongitude) },
                    enabled = mapReady && !isLocating &&
                            isValidCoordinate(selectedLatitude, selectedLongitude),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("تأیید موقعیت")
                }
            }
        }
    }
}


private enum class NeshanMapMode {
    SHOW_POINT,
    PICK_LOCATION
}

/**
 * هسته مشترک نقشه برای هر دو صفحه.
 * SHOW_POINT: نمایش نقطه ثابت روی مختصات داده‌شده.
 * PICK_LOCATION: اعلام مختصات مرکز نقشه هنگام توقف حرکت دوربین.
 */
@Composable
private fun NeshanMapView(
    latitude: Double,
    longitude: Double,
    mode: NeshanMapMode,
    neshanMapKey: String = "",
    modifier: Modifier = Modifier,
    onMapReady: (MapLibreMap) -> Unit = {},
    onCenterChanged: (LatLng) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    if (neshanMapKey.isBlank()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }
    val styleUrl = remember(neshanMapKey) {
        if (neshanMapKey.isNotBlank()) {
            "$NESHAN_STYLE_URL?key=$neshanMapKey"
        } else {
            NESHAN_STYLE_URL
        }
    }

    val mapView = remember(context, styleUrl) {

        NeshanMapNetwork.configure(
            context = context,
            apiKey = neshanMapKey
        )

        MapView(context).apply {
            onCreate(Bundle())
        }
    }

    var mapLibreMap by remember(mapView) { mutableStateOf<MapLibreMap?>(null) }
    var styleLoaded by remember(mapView) { mutableStateOf(false) }

    DisposableEffect(mapView, lifecycleOwner) {

        val lifecycle = lifecycleOwner.lifecycle

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }

        lifecycle.addObserver(observer)

        // اعمال وضعیت فعلی Lifecycle؛ چون ممکن است رویدادهای اولیه قبلاً اجرا شده باشند.
        when {
            lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) -> {
                mapView.onStart()
                mapView.onResume()
            }

            lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) -> {
                mapView.onStart()
            }
        }

        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = {
            mapView.apply {
                getMapAsync { map ->
                    mapLibreMap = map
                    Log.d("NeshanMap", "Starting map style loading")
                    Log.d("NeshanMap", "Style URL: $NESHAN_STYLE_URL")

                    map.setStyle(
                        Style.Builder().fromUri(styleUrl)
                    ) { style ->

                        Log.d("NeshanMap", "Map style loaded successfully")

                        map.cameraPosition = CameraPosition.Builder()
                            .target(LatLng(latitude, longitude))
                            .zoom(if (mode == NeshanMapMode.PICK_LOCATION) 16.0 else 15.0)
                            .build()

                        if (mode == NeshanMapMode.SHOW_POINT) {
                            addLocationPoint(style, latitude, longitude)
                        } else {
                            map.addOnCameraIdleListener {
                                map.cameraPosition.target?.let(onCenterChanged)
                            }
                        }

                        styleLoaded = true
                        onMapReady(map)
                    }
                }
            }
        }
    )

    // در حالت انتخاب ممکن است GPS بعد از آماده‌شدن نقشه برگردد؛ دوربین را به آن منتقل کن.
    LaunchedEffect(latitude, longitude, mode, styleLoaded) {
        if (mode == NeshanMapMode.PICK_LOCATION && styleLoaded) {
            mapLibreMap?.animateCamera(
                CameraUpdateFactory.newLatLngZoom(LatLng(latitude, longitude), 17.0)
            )
        }
    }
}

private fun addLocationPoint(style: Style, latitude: Double, longitude: Double) {
    val sourceId = "location-point-source"
    val layerId = "location-point-layer"

    style.addSource(
        GeoJsonSource(
            sourceId,
            Feature.fromGeometry(Point.fromLngLat(longitude, latitude))
        )
    )
    style.addLayer(
        CircleLayer(layerId, sourceId).withProperties(
            circleRadius(10f),
            circleColor("#D32F2F"),
            circleStrokeColor("#FFFFFF"),
            circleStrokeWidth(2f)
        )
    )
}

private fun isValidCoordinate(latitude: Double, longitude: Double): Boolean =
    latitude in -90.0..90.0 && longitude in -180.0..180.0 &&
            latitude != 0.0 && longitude != 0.0

private fun hasAnyLocationPermission(context: android.content.Context): Boolean {
    val fineGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fineGranted || coarseGranted
}

private suspend fun <T> Task<T>.awaitResult(
    onCancellation: () -> Unit = {}
): T = suspendCancellableCoroutine { continuation ->
    continuation.invokeOnCancellation { onCancellation() }

    addOnSuccessListener { result ->
        if (continuation.isActive) {
            continuation.resume(result) { _ -> onCancellation() }
        }
    }
    addOnFailureListener { exception ->
        if (continuation.isActive) continuation.resumeWithException(exception)
    }
    addOnCanceledListener {
        if (continuation.isActive) continuation.cancel()
    }
}
