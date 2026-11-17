package com.example.motonav.data.remote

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
        @Query("limit") limit: Int = 8,
        @Header("User-Agent") userAgent: String = "MotoNav-AndroidApp/1.0"
    ): Response<List<OsmSearchLocation>>

    companion object {
        val instance: NominatimSearchApi by lazy {
            Retrofit.Builder()
                .baseUrl("https://nominatim.openstreetmap.org/")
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
        @Query("alternatives") alternatives: Boolean = true
    ): Response<OsrmRouteResponse>

    companion object {
        val instance: OsrmRoutingApi by lazy {
            Retrofit.Builder()
                .baseUrl("https://router.project-osrm.org/")
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(OsrmRoutingApi::class.java)
        }
    }
}
