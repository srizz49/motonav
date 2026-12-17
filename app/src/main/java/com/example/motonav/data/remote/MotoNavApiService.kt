package com.example.motonav.data.remote

import com.example.motonav.data.model.Bike
import com.example.motonav.data.model.NavigationCoordinate
import com.example.motonav.data.model.RideHistory
import com.example.motonav.data.model.RouteFeatures
import com.example.motonav.data.model.User
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface MotoNavApiService {

    @POST("api/auth/login.php")
    suspend fun login(@Body body: Map<String, String>): Response<ApiResponse<User>>

    @POST("api/auth/register.php")
    suspend fun register(@Body body: Map<String, String>): Response<ApiResponse<User>>

    @POST("api/auth/validate.php")
    suspend fun validateSession(@Body body: Map<String, String>): Response<ApiResponse<User>>

    @POST("api/auth/logout.php")
    suspend fun logout(@Body body: Map<String, String>): Response<ApiResponse<Unit>>

    @GET("api/profile/get.php")
    suspend fun getProfile(@Query("user_id") userId: String): Response<ApiResponse<User>>

    @POST("api/profile/update.php")
    suspend fun updateProfile(@Body body: Map<String, String>): Response<ApiResponse<Unit>>

    @GET("api/bikes/index.php")
    suspend fun getBikes(@Query("user_id") userId: String): Response<ApiResponse<List<Bike>>>

    @POST("api/bikes/index.php")
    suspend fun addBike(
        @Query("user_id") userId: String,
        @Body bike: Bike
    ): Response<ApiResponse<Bike>>

    @DELETE("api/bikes/index.php")
    suspend fun deleteBike(
        @Query("user_id") userId: String,
        @Query("id") bikeId: String
    ): Response<ApiResponse<Unit>>

    @GET("api/routes/index.php")
    suspend fun getRoutes(): Response<ApiResponse<RouteResponse>>

    @GET("api/rides/index.php")
    suspend fun getRideHistory(@Query("user_id") userId: String): Response<ApiResponse<List<RideHistory>>>

    @POST("api/rides/index.php")
    suspend fun recordRide(
        @Query("user_id") userId: String,
        @Body ride: Map<String, @JvmSuppressWildcards Any>
    ): Response<ApiResponse<RideHistory>>

    @GET("api/fuel/stations.php")
    suspend fun getFuelData(): Response<ApiResponse<FuelResponse>>

    @POST("api/routes/scenic-compare")
    suspend fun compareScenicRoutes(
        @Body request: ScenicCompareRequest
    ): Response<ApiResponse<ScenicCompareDataDto>>

    @POST("api/copilot/chat")
    suspend fun chatWithCopilot(
        @Body request: CopilotChatRequest
    ): Response<ApiResponse<CopilotChatDataDto>>
}

data class CopilotChatRequest(
    val prompt: String,
    val bikeContext: String = "",
    val weatherContext: String = "",
    val locationContext: String = "",
    val mileageKmpl: Double = 35.0,
    val tankLitres: Double = 15.0,
    val petrolPrice: Double = 104.5,
    val ridesCount: Int = 0,
    val totalDistanceKm: Double = 0.0
)

data class CopilotChatDataDto(
    val reply: String = "",
    val engine: String = "motonav-custom-ai-v1"
)

data class ScenicCompareRequest(
    val originLat: Double,
    val originLon: Double,
    val destLat: Double,
    val destLon: Double,
    val destinationName: String
)

data class ScenicBreakdownDto(
    val factor: String = "",
    val weightPercent: Int = 0,
    val score: Int = 0,
    val detail: String = ""
)

data class BackendScenicRouteDto(
    val routeIndex: Int = 0,
    val polyline: List<NavigationCoordinate> = emptyList(),
    val distanceKm: Double = 0.0,
    val durationMins: Int = 1,
    val scenicScore: Int = 0,
    val curveDensityScore: Float = 0f,
    val elevationVariationScore: Float = 0f,
    val naturalAreaScore: Float = 0f,
    val urbanDensityScore: Float = 0f,
    val roadTypeScore: Float = 0f,
    val efficiencyScore: Float = 0f,
    val detourPercent: Double = 0.0,
    val scenicReasons: List<String> = emptyList(),
    val breakdown: List<ScenicBreakdownDto> = emptyList(),
    val envDataAvailable: Boolean = false,
    val greenerySource: String = "",
    val routeFeatures: RouteFeatures = RouteFeatures(0, 0f, 0f, 0f, 0, 0f, 0.0, 0)
)

data class ScenicCompareDataDto(
    val destinationName: String = "Destination",
    val fastestRoute: BackendScenicRouteDto,
    val scenicRoute: BackendScenicRouteDto? = null,
    val scoringEngineVersion: String = ""
)
