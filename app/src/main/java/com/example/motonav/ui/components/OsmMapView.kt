package com.example.motonav.ui.components

import android.graphics.Color
import android.graphics.Paint
import android.preference.PreferenceManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.motonav.BuildConfig
import com.example.motonav.data.model.NavigationCoordinate
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

/**
 * Real Stadia Maps (Alidade Smooth) raster tile renderer configured for Moto Nav.
 * Appends STADIA_MAPS_API_KEY from BuildConfig to every tile request.
 */
@Composable
fun OsmMapView(
    modifier: Modifier = Modifier,
    currentLocation: NavigationCoordinate? = null,
    destination: NavigationCoordinate? = null,
    routePoints: List<NavigationCoordinate> = emptyList(),
    followCurrentLocation: Boolean = false,
    onMapReady: (MapView) -> Unit = {}
) {
    var mapView by remember { mutableStateOf<MapView?>(null) }

    val stadiaApiKey = BuildConfig.STADIA_MAPS_API_KEY
    val stadiaTileSource = remember {
        object : XYTileSource(
            "StadiaAlidadeSmooth",
            2,
            20,
            256,
            ".png",
            arrayOf("https://tiles.stadiamaps.com/tiles/alidade_smooth/"),
            "© Stadia Maps © OpenMapTiles © OpenStreetMap contributors"
        ) {
            override fun getTileURLString(pMapTileIndex: Long): String {
                val z = MapTileIndex.getZoom(pMapTileIndex)
                val x = MapTileIndex.getX(pMapTileIndex)
                val y = MapTileIndex.getY(pMapTileIndex)
                return "https://tiles.stadiamaps.com/tiles/alidade_smooth/$z/$x/$y.png?api_key=$stadiaApiKey"
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            Configuration.getInstance().load(
                context.applicationContext,
                PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
            )
            Configuration.getInstance().userAgentValue = "MotoNav-Android/1.0"

            MapView(context).apply {
                setTileSource(stadiaTileSource)
                setMultiTouchControls(true)
                setBuiltInZoomControls(false)
                isTilesScaledToDpi = true
                controller.setZoom(13.0)
                controller.setCenter(GeoPoint(18.5204, 73.8567)) // Western Ghats / Pune Region

                // Add Stadia Maps & OpenStreetMap Copyright Overlay
                val copyrightOverlay = CopyrightOverlay(context).apply {
                    setTextSize(10)
                }
                overlays.add(copyrightOverlay)

                mapView = this
                onMapReady(this)
            }
        },
        update = { map ->
            // Remove only route and marker overlays, leaving base Stadia tiles and copyright intact.
            map.overlays.removeAll { it is Polyline || it is Marker }

            if (routePoints.size >= 2) {
                val routeLine = Polyline(map).apply {
                    setPoints(routePoints.map { GeoPoint(it.latitude, it.longitude) })
                    outlinePaint.color = Color.rgb(108, 60, 235)
                    outlinePaint.strokeWidth = 12f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    outlinePaint.strokeJoin = Paint.Join.ROUND
                    title = "Moto Nav route"
                }
                map.overlays.add(routeLine)
            }

            destination?.let { coordinate ->
                map.overlays.add(
                    Marker(map).apply {
                        position = GeoPoint(coordinate.latitude, coordinate.longitude)
                        title = "Destination"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                )
            }

            currentLocation?.let { coordinate ->
                map.overlays.add(
                    Marker(map).apply {
                        position = GeoPoint(coordinate.latitude, coordinate.longitude)
                        title = "Your current location"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                )
                if (followCurrentLocation) {
                    map.controller.animateTo(GeoPoint(coordinate.latitude, coordinate.longitude))
                    if (map.zoomLevelDouble < 15.0) map.controller.setZoom(15.0)
                }
            }
            map.invalidate()
        }
    )

    DisposableEffect(mapView) {
        mapView?.onResume()
        onDispose {
            mapView?.onPause()
        }
    }
}
