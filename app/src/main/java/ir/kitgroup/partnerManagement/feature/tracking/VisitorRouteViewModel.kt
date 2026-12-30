package ir.kitgroup.partnerManagement.feature.tracking

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.kitgroup.partnerManagement.core.database.dao.AppConfigDao
import ir.kitgroup.partnerManagement.core.network.apiService.NeshanApiService
import ir.kitgroup.partnerManagement.core.network.model.TrackingDto
import ir.kitgroup.partnerManagement.feature.tracking.model.RouteWaypoint
import ir.kitgroup.partnerManagement.feature.tracking.repository.TrackingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class VisitorRouteUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val isEmpty: Boolean = false,
    val waypoints: List<RouteWaypoint> = emptyList(),
    val route: List<Pair<Double, Double>> = emptyList()
)

@HiltViewModel
class VisitorRouteViewModel @Inject constructor(
    private val trackingRepository: TrackingRepository,
    private val neshanApi: NeshanApiService,
    private val appConfigDao: AppConfigDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(VisitorRouteUiState())
    val uiState: StateFlow<VisitorRouteUiState> = _uiState.asStateFlow()

    fun loadVisitorRoute(
        visitorId: String,
        fromTimestamp: Long,
        toTimestamp: Long,
        travelType: String
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    loading = true,
                    isEmpty = false,
                    error = null,
                    waypoints = emptyList(),
                    route = emptyList()
                )
            }

            // استخراج تاریخ میلادی YYYY-MM-DD از روی fromTimestamp
            val dateString = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(fromTimestamp))

            // 1. دریافت نقاط از وب‌سرویس سرور
            val trackingResult = trackingRepository.fetchTrackingByDate(
                visitorId = visitorId,
                date = dateString
            )

            trackingResult.onSuccess { rawList ->
                // در صورتی که data: [] باشد یا سرور لیستی برنگرداند
                if (rawList.isNullOrEmpty()) {
                    _uiState.update {
                        it.copy(
                            loading = false,
                            isEmpty = true,
                            error = null,
                            waypoints = emptyList(),
                            route = emptyList()
                        )
                    }
                    return@onSuccess
                }

                // پالایش نقاط معتبر و مرتب‌سازی بر اساس زمان
                val validTrackings = filterAndSortTrackings(rawList, fromTimestamp, toTimestamp, dateString)

                if (validTrackings.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            loading = false,
                            isEmpty = true,
                            error = null,
                            waypoints = emptyList(),
                            route = emptyList()
                        )
                    }
                    return@onSuccess
                }

                // ساخت مدل نقاط همراه با ساعت
                val waypointsWithTime = validTrackings.map {
                    RouteWaypoint(
                        lat = it.latitude!!,
                        lng = it.longitude!!,
                        time = it.trackingTime.take(5) // ساعت مثل "09:40"
                    )
                }

                // استخراج مختصات برای مسیریابی نشان
                val stopPoints = waypointsWithTime.map { it.lat to it.lng }

                // اگر فقط ۱ نقطه ثبت شده بود
                if (stopPoints.size < 2) {
                    _uiState.update {
                        it.copy(
                            loading = false,
                            isEmpty = false,
                            waypoints = waypointsWithTime,
                            route = stopPoints, // فقط همان نقطه روی نقشه نشان داده شود
                            error = null
                        )
                    }
                    return@onSuccess
                }

                // 2. درخواست مسیریابی جاده‌ای از وب‌سرویس نشان
                requestNeshanRouting(
                    points = stopPoints,
                    travelType = travelType,
                    waypointsWithTime = waypointsWithTime
                )

            }.onFailure { ex ->
                _uiState.update {
                    it.copy(
                        loading = false,
                        isEmpty = false,
                        error = ex.localizedMessage ?: "خطا در دریافت اطلاعات تردد ویزیتور"
                    )
                }
            }
        }
    }

    private fun filterAndSortTrackings(
        rawList: List<TrackingDto>,
        fromTime: Long,
        toTime: Long,
        dateStr: String
    ): List<TrackingDto> {
        val parser = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

        return rawList.filter { dto ->
            val hasCoordinates = dto.latitude != null && dto.longitude != null &&
                    dto.latitude != 0.0 && dto.longitude != 0.0

            if (!hasCoordinates) return@filter false

            val timePart = dto.trackingTime.take(5)
            try {
                val pointDate = parser.parse("$dateStr $timePart")
                val pointTime = pointDate?.time ?: 0L
                pointTime in fromTime..toTime
            } catch (_: Exception) {
                true
            }
        }.sortedBy { it.trackingTime }
    }

    private suspend fun requestNeshanRouting(
        points: List<Pair<Double, Double>>,
        travelType: String,
        waypointsWithTime: List<RouteWaypoint>
    ) {
        val origin = "${points.first().first},${points.first().second}"
        val destination = "${points.last().first},${points.last().second}"

        val middlePoints = if (points.size > 2) {
            val inner = points.subList(1, points.size - 1)
            val step = maxOf(1, inner.size / 15)
            inner.filterIndexed { index, _ -> index % step == 0 }
        } else {
            emptyList()
        }

        val waypointsParam = if (middlePoints.isNotEmpty()) {
            middlePoints.joinToString("|") { "${it.first},${it.second}" }
        } else null

        // دریافت کلید API از دیتابیس
        val appConfig = appConfigDao.getConfig()
        val apiKey = appConfig?.neshanApiKey ?: appConfig?.neshanMobileMapKey.orEmpty()

        if (apiKey.isBlank()) {
            _uiState.update {
                it.copy(
                    loading = false,
                    waypoints = waypointsWithTime,
                    route = points,
                    error = "کلید API سرویس نشان در تنظیمات موجود نیست."
                )
            }
            return
        }

        try {
            val response = neshanApi.getDirection(
                apiKey = apiKey,
                type = travelType,
                origin = origin,
                destination = destination,
                waypoints = waypointsParam,
                avoidTrafficZone = false,
                avoidOddEvenZone = false,
                alternative = false
            )

            if (!response.isSuccessful || response.body() == null) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        waypoints = waypointsWithTime,
                        route = points,
                        error = "امکان ساخت مسیر بهینه جاده‌ای وجود نداشت؛ مسیر مستقیم رسم شد."
                    )
                }
                return
            }

            val routeItem = response.body()?.routes?.firstOrNull()
            val encodedPolyline = routeItem?.overviewPolyline?.encodedPolyline

            if (!encodedPolyline.isNullOrBlank()) {
                val decoded = decodePolyline(encodedPolyline)

                _uiState.update {
                    it.copy(
                        loading = false,
                        waypoints = waypointsWithTime,
                        route = if (decoded.size >= 2) decoded else points,
                        error = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        loading = false,
                        waypoints = waypointsWithTime,
                        route = points,
                        error = null
                    )
                }
            }

        } catch (e: Exception) {
            Log.e("NeshanRouting", "Routing network error", e)
            _uiState.update {
                it.copy(
                    loading = false,
                    waypoints = waypointsWithTime,
                    route = points,
                    error = "خطا در برقراری ارتباط با سرویس نشان"
                )
            }
        }
    }

    private fun decodePolyline(encoded: String): List<Pair<Double, Double>> {
        val poly = ArrayList<Pair<Double, Double>>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0

        try {
            while (index < len) {
                var b: Int
                var shift = 0
                var result = 0
                do {
                    b = encoded[index++].code - 63
                    result = result or (b and 0x1f shl shift)
                    shift += 5
                } while (b >= 0x20)
                val dlat = if (result and 1 != 0) (result shr 1).inv() else result shr 1
                lat += dlat

                shift = 0
                result = 0
                do {
                    b = encoded[index++].code - 63
                    result = result or (b and 0x1f shl shift)
                    shift += 5
                } while (b >= 0x20)
                val dlng = if (result and 1 != 0) (result shr 1).inv() else result shr 1
                lng += dlng

                val pLat = lat / 1E5
                val pLng = lng / 1E5
                poly.add(Pair(pLat, pLng))
            }
        } catch (e: Exception) {
            Log.e("PolylineDecoder", "Error decoding polyline: $encoded", e)
        }
        return poly
    }
}
