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
 * Reuses overlay objects across recompositions to keep scrolling and GPS updates smooth.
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
    val routeOverlay = remember { mutableStateOf<Polyline?>(null) }
    val destMarker = remember { mutableStateOf<Marker?>(null) }
    val userMarker = remember { mutableStateOf<Marker?>(null) }

    val lastRoute = remember { mutableStateOf<List<NavigationCoordinate>>(emptyList()) }
    val lastDest = remember { mutableStateOf<NavigationCoordinate?>(null) }
    val lastCurrent = remember { mutableStateOf<NavigationCoordinate?>(null) }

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

                val line = Polyline(this).apply {
                    outlinePaint.color = Color.rgb(255, 106, 0)
                    outlinePaint.strokeWidth = 14f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    outlinePaint.strokeJoin = Paint.Join.ROUND
                    title = "Moto Nav Route"
                }
                routeOverlay.value = line
                overlays.add(line)

                val dMarker = Marker(this).apply {
                    title = "Destination"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    isEnabled = false
                }
                destMarker.value = dMarker
                overlays.add(dMarker)

                val uMarker = Marker(this).apply {
                    title = "My Current Location"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    isEnabled = false
                }
                userMarker.value = uMarker
                overlays.add(uMarker)

                mapView = this
                onMapReady(this)
            }
        },
        update = { map ->
            var changed = false

            if (lastRoute.value !== routePoints) {
                lastRoute.value = routePoints
                routeOverlay.value?.let { line ->
                    if (routePoints.size >= 2) {
                        line.setPoints(routePoints.map { GeoPoint(it.latitude, it.longitude) })
                        line.isVisible = true
                    } else {
                        line.setPoints(emptyList())
                        line.isVisible = false
                    }
                }
                changed = true
            }

            if (lastDest.value != destination) {
                lastDest.value = destination
                destMarker.value?.let { marker ->
                    if (destination != null) {
                        marker.position = GeoPoint(destination.latitude, destination.longitude)
                        marker.isEnabled = true
                    } else {
                        marker.isEnabled = false
                    }
                }
                changed = true
            }

            if (lastCurrent.value != currentLocation) {
                lastCurrent.value = currentLocation
                userMarker.value?.let { marker ->
                    if (currentLocation != null && (currentLocation.latitude != 0.0 || currentLocation.longitude != 0.0)) {
                        val pt = GeoPoint(currentLocation.latitude, currentLocation.longitude)
                        marker.position = pt
                        marker.isEnabled = true
                        if (followCurrentLocation) {
                            map.controller.animateTo(pt)
                            if (map.zoomLevelDouble < MapConfig.DEFAULT_NAVIGATION_ZOOM) {
                                map.controller.setZoom(MapConfig.DEFAULT_NAVIGATION_ZOOM)
                            }
                        }
                    } else {
                        marker.isEnabled = false
                    }
                }
                changed = true
            }

            if (changed) {
                map.invalidate()
            }
        }
    )

    DisposableEffect(mapView) {
        mapView?.onResume()
        onDispose {
            mapView?.onPause()
        }
    }
}
