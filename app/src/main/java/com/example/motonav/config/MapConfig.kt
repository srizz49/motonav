package com.example.motonav.config

import android.content.Context
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.MapTileIndex

/**
 * Centralized OpenStreetMap and routing configuration for MotoNav.
 * Adheres strictly to OSM tile usage policies and Nominatim/OSRM requirements.
 */
object MapConfig {
    const val USER_AGENT = "MotoNav/1.0"
    const val OSM_TILE_BASE_URL = "https://tile.openstreetmap.org/"
    const val OSM_ATTRIBUTION = "© OpenStreetMap contributors"

    const val NOMINATIM_BASE_URL = "https://nominatim.openstreetmap.org/"
    const val OSRM_BASE_URL = "https://router.project-osrm.org/"

    const val DEFAULT_NAVIGATION_ZOOM = 16.5
    const val DEFAULT_OVERVIEW_ZOOM = 13.0
    const val DEFAULT_ROUTE_PADDING = 120

    /**
     * Official OpenStreetMap standard tile source:
     * https://tile.openstreetmap.org/{z}/{x}/{y}.png
     */
    val OSM_STANDARD_TILE_SOURCE = object : XYTileSource(
        "OpenStreetMap",
        1,
        19,
        256,
        ".png",
        arrayOf(OSM_TILE_BASE_URL),
        OSM_ATTRIBUTION
    ) {
        override fun getTileURLString(pMapTileIndex: Long): String {
            val z = MapTileIndex.getZoom(pMapTileIndex)
            val x = MapTileIndex.getX(pMapTileIndex)
            val y = MapTileIndex.getY(pMapTileIndex)
            return "$OSM_TILE_BASE_URL$z/$x/$y.png"
        }
    }

    /**
     * Initializes osmdroid configuration with required User-Agent and app cache.
     */
    fun initialize(context: Context) {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences("osmdroid_prefs", Context.MODE_PRIVATE)
        Configuration.getInstance().load(appCtx, prefs)
        Configuration.getInstance().userAgentValue = USER_AGENT
    }
}
