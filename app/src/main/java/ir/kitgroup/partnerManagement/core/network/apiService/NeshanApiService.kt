package ir.kitgroup.partnerManagement.core.network.apiService

import ir.kitgroup.partnerManagement.core.network.model.NeshanAddressResponse
import ir.kitgroup.partnerManagement.core.network.model.NeshanDirectionResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface NeshanApiService {

    @GET("v4/direction")
    suspend fun getDirection(
        @Query("type")
        type: String,
        @Header("Api-Key")
        apiKey: String,
        @Query("origin")
        origin: String,
        @Query("destination")
        destination: String,
        @Query("waypoints")
        waypoints: String? = null,
        @Query("avoidTrafficZone")
        avoidTrafficZone: Boolean = false,
        @Query("avoidOddEvenZone")
        avoidOddEvenZone: Boolean = false,
        @Query("alternative")
        alternative: Boolean = false
    ): Response<NeshanDirectionResponse>


    @GET("v5/reverse")
    suspend fun reverseGeocoding(
        @Header("Api-Key") apiKey: String,
        @Query("lat") latitude: Double,
        @Query("lng") longitude: Double
    ): NeshanAddressResponse
}