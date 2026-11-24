package com.example.motonav.data.remote

import com.example.motonav.config.MapConfig
import com.example.motonav.data.model.OsmSearchLocation
import com.example.motonav.data.model.OsrmRouteResponse
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

interface NominatimSearchApi {
    @GET("search")
    suspend fun searchPlaces(
        @Query("q") query: String,
        @Query("format") format: String = "json",
        @Query("addressdetails") addressDetails: Int = 1,
        @Query("limit") limit: Int = 5,
        @Header("User-Agent") userAgent: String = MapConfig.USER_AGENT
    ): Response<List<OsmSearchLocation>>

    @GET("reverse")
    suspend fun reverseGeocode(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("format") format: String = "json",
        @Query("addressdetails") addressDetails: Int = 1,
        @Header("User-Agent") userAgent: String = MapConfig.USER_AGENT
    ): Response<OsmSearchLocation>

    companion object {
        val instance: NominatimSearchApi by lazy {
            Retrofit.Builder()
                .baseUrl(MapConfig.NOMINATIM_BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(NominatimSearchApi::class.java)
        }
    }
}

interface OsrmRoutingApi {
    @GET("route/v1/driving/{coordinates}")
    suspend fun calculateRoute(
        @Path("coordinates", encoded = true) coordinates: String,
        @Query("overview") overview: String = "full",
        @Query("geometries") geometries: String = "geojson",
        @Query("steps") steps: Boolean = true,
        @Query("alternatives") alternatives: Boolean = false,
        @Header("User-Agent") userAgent: String = MapConfig.USER_AGENT
    ): Response<OsrmRouteResponse>

    companion object {
        val instance: OsrmRoutingApi by lazy {
            Retrofit.Builder()
                .baseUrl(MapConfig.OSRM_BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(OsrmRoutingApi::class.java)
        }
    }
}
