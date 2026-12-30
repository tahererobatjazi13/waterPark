package ir.kitgroup.partnerManagement.core.repository

import ir.kitgroup.partnerManagement.core.network.NetworkResult
import ir.kitgroup.partnerManagement.core.network.apiService.NeshanApiService
import ir.kitgroup.partnerManagement.core.network.model.NeshanAddressResponse
import ir.kitgroup.partnerManagement.feature.meeting.trip.model.NeshanTripPoint
import javax.inject.Inject

class NeshanRepository @Inject constructor(
    private val api: NeshanApiService
) {
    suspend fun getAddress(
        apiKey: String,
        latitude: Double,
        longitude: Double
    ): Result<NeshanAddressResponse> {

        return try {
            require(latitude in -90.0..90.0)
            require(longitude in -180.0..180.0)
            require(latitude != 0.0 || longitude != 0.0)

            val response = api.reverseGeocoding(
                apiKey = apiKey,
                latitude = latitude,
                longitude = longitude
            )

            if (response.status == "OK" &&
                !response.formattedAddress.isNullOrBlank()
            ) {
                Result.success(response)
            } else {
                Result.failure(
                    Exception("آدرس این موقعیت توسط نشان پیدا نشد")
                )
            }

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getOptimizedTrip(
        apiKey: String,
        waypoints: String
    ): NetworkResult<List<NeshanTripPoint>> {
        return try {
            val response = api.optimizeTrip(
                apiKey = apiKey,
                waypoints = waypoints
            )
            if (response.isSuccessful && response.body() != null) {
                NetworkResult.Success(response.body()!!.points)
            } else {
                // اصلاح خطای نوع آرگومان: ارسال رشته‌ی متن خطا به جای شیء ApiException
                NetworkResult.Error("خطا در بهینه‌سازی مسیر با سرویس نشان")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.localizedMessage ?: "خطای ناشناخته در ارتباط با سرور")
        }
    }
}