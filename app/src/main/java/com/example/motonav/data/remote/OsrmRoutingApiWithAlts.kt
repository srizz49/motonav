package com.example.motonav.data.remote

import com.example.motonav.config.MapConfig
import com.example.motonav.data.model.OsrmRouteResponse
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * OSRM Routing API with alternative routes support for Scenic Route AI.
 * Identical base URL to existing OsrmRoutingApi — separate interface for alternatives=true.
 */
interface OsrmRoutingApiWithAltsService {

    @GET("route/v1/driving/{coordinates}")
    suspend fun calculateRouteWithAlts(
        @Path("coordinates", encoded = true) coordinates: String,
        @Query("overview") overview: String = "full",
        @Query("geometries") geometries: String = "geojson",
        @Query("steps") steps: Boolean = true,
        @Query("alternatives") alternatives: Boolean = true,
        @Header("User-Agent") userAgent: String = MapConfig.USER_AGENT
    ): Response<OsrmRouteResponse>
}

/**
 * Singleton for the OSRM routing API with alternatives.
 */
object OsrmRoutingApiWithAlts {
    val instance: OsrmRoutingApiWithAltsService by lazy {
        Retrofit.Builder()
            .baseUrl(MapConfig.OSRM_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OsrmRoutingApiWithAltsService::class.java)
    }
}
