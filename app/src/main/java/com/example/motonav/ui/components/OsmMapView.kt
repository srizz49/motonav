package com.example.motonav.ui.components

import android.graphics.Color
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.motonav.config.MapConfig
import com.example.motonav.data.model.NavigationCoordinate
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

/**
 * Standard OpenStreetMap Raster Tile Renderer for Moto Nav.
 * Uses official tile server: https://tile.openstreetmap.org/{z}/{x}/{y}.png
 * with proper User-Agent and attribution.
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

    AndroidView(
        modifier = modifier,
        factory = { context ->
            MapConfig.initialize(context)

            MapView(context).apply {
                setTileSource(MapConfig.OSM_STANDARD_TILE_SOURCE)
                setMultiTouchControls(true)
                zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)
                isTilesScaledToDpi = true
                controller.setZoom(MapConfig.DEFAULT_OVERVIEW_ZOOM)

                overlays.add(CopyrightOverlay(context).apply {
                    setTextSize(10)
                })

                mapView = this
                onMapReady(this)
            }
        },
        update = { map ->
            map.overlays.removeAll { it is Polyline || it is Marker }

            // Draw route polyline if points are available
            if (routePoints.size >= 2) {
                val routeLine = Polyline(map).apply {
                    setPoints(routePoints.map { GeoPoint(it.latitude, it.longitude) })
                    outlinePaint.color = Color.rgb(255, 106, 0) // MotoOrange
                    outlinePaint.strokeWidth = 14f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    outlinePaint.strokeJoin = Paint.Join.ROUND
                    title = "Moto Nav Route"
                }
                map.overlays.add(routeLine)
            }

            // Destination marker
            destination?.let { coordinate ->
                map.overlays.add(
                    Marker(map).apply {
                        position = GeoPoint(coordinate.latitude, coordinate.longitude)
                        title = "Destination"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                )
            }

            // Current location marker
            currentLocation?.let { coordinate ->
                if (coordinate.latitude != 0.0 || coordinate.longitude != 0.0) {
                    map.overlays.add(
                        Marker(map).apply {
                            position = GeoPoint(coordinate.latitude, coordinate.longitude)
                            title = "My Current Location"
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        }
                    )
                    if (followCurrentLocation) {
                        map.controller.animateTo(GeoPoint(coordinate.latitude, coordinate.longitude))
                        if (map.zoomLevelDouble < MapConfig.DEFAULT_NAVIGATION_ZOOM) {
                            map.controller.setZoom(MapConfig.DEFAULT_NAVIGATION_ZOOM)
                        }
                    }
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
