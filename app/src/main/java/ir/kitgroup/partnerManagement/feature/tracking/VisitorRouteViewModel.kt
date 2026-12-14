package ir.kitgroup.partnerManagement.feature.tracking

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.kitgroup.partnerManagement.core.database.dao.AppConfigDao
import ir.kitgroup.partnerManagement.core.network.apiService.NeshanApiService
import ir.kitgroup.partnerManagement.core.network.model.TrackingDto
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
    val waypoints: List<Pair<Double, Double>> = emptyList(), // نقاط توقف/ثبت شده
    val route: List<Pair<Double, Double>> = emptyList()      // خط مسیر رسیو شده از نشان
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
            _uiState.update { it.copy(loading = true, error = null) }

            // استخراج تاریخ میلادی YYYY-MM-DD از روی fromTimestamp
            val dateString = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(fromTimestamp))

            // 1. دریافت نقاط از وب‌سرویس خودتان
            val trackingResult = trackingRepository.fetchTrackingByDate(
                visitorId = visitorId,
                date = dateString
            )

            trackingResult.onSuccess { rawList ->
                // پالایش نقاط معتبر و مرتب‌سازی بر اساس زمان
                val validTrackings = filterAndSortTrackings(rawList, fromTimestamp, toTimestamp, dateString)

                if (validTrackings.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            loading = false,
                            error = "هیچ نقطه ترددی در این بازه زمانی ثبت نشده است.",
                            waypoints = emptyList(),
                            route = emptyList()
                        )
                    }
                    return@onSuccess
                }

                val stopPoints = validTrackings.map { it.latitude!! to it.longitude!! }

                // اگر فقط ۱ نقطه ثبت شده بود
                if (stopPoints.size < 2) {
                    _uiState.update {
                        it.copy(
                            loading = false,
                            waypoints = stopPoints,
                            route = stopPoints, // فقط همان نقطه روی نقشه نشان داده شود
                            error = null
                        )
                    }
                    return@onSuccess
                }

                // 2. درخواست مسیریابی از وب‌سرویس نشان
                requestNeshanRouting(stopPoints, travelType)

            }.onFailure { ex ->
                _uiState.update {
                    it.copy(
                        loading = false,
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

            // فیلتر کردن بر اساس ساعت (در صورتی که trackingTime به فرمت HH:mm یا HH:mm:ss باشد)
            val timePart = dto.trackingTime.take(5)
            try {
                val pointDate = parser.parse("$dateStr $timePart")
                val pointTime = pointDate?.time ?: 0L
                pointTime in fromTime..toTime
            } catch (_: Exception) {
                true // در صورت عدم تطابق فرمت زمان، نقطه حفظ می‌شود
            }
        }.sortedBy { it.trackingTime }
    }

    private suspend fun requestNeshanRouting(
        points: List<Pair<Double, Double>>,
        travelType: String
    ) {
        val origin = "${points.first().first},${points.first().second}"
        val destination = "${points.last().first},${points.last().second}"

        // نقاط میانی (سرویس نشان حداکثر چند نقطه میانی مشخص را می‌پذیرد)
        val middlePoints = if (points.size > 2) {
            val inner = points.subList(1, points.size - 1)
            // در صورتی که تعداد نقاط زیاد باشد، نمونه‌برداری می‌کنیم (حداکثر 15 نقطه میانی)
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
        val apiKey = appConfig?.neshanApiKey.orEmpty()

        if (apiKey.isBlank()) {
            // اگر کلید API نشان نبود، خط مستقیم رسم می‌کنیم تا فورس ندهد
            _uiState.update {
                it.copy(
                    loading = false,
                    waypoints = points,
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
                // اگر وب‌سرویس نشان پاسخ نداد، به جای کرش، نقاط خام متصل می‌شوند
                _uiState.update {
                    it.copy(
                        loading = false,
                        waypoints = points,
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
                        waypoints = points,
                        route = if (decoded.size >= 2) decoded else points,
                        error = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        loading = false,
                        waypoints = points,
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
                    waypoints = points,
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
