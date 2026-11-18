package com.example.motonav.ui.components

import android.graphics.Paint
import android.preference.PreferenceManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.motonav.data.model.NavigationCoordinate
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

/**
 * Real OpenStreetMap tile view shared by the map and active-navigation screens.
 * Route coordinates and GPS positions are supplied by NavigationViewModel.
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
            Configuration.getInstance().load(
                context.applicationContext,
                PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
            )
            // The public OSM tile service requires an identifiable application User-Agent.
            Configuration.getInstance().userAgentValue = "MotoNav-Android/1.0"

            MapView(context).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                setBuiltInZoomControls(false)
                isTilesScaledToDpi = true
                controller.setZoom(5.5)
                // This is only a neutral India overview, not a fabricated user location.
                controller.setCenter(GeoPoint(20.5937, 78.9629))
                mapView = this
                onMapReady(this)
            }
        },
        update = { map ->
            // Remove only this component's route/marker overlays, leaving the base map intact.
            map.overlays.removeAll { it is Polyline || it is Marker }

            if (routePoints.size >= 2) {
                val routeLine = Polyline(map).apply {
                    setPoints(routePoints.map { GeoPoint(it.latitude, it.longitude) })
                    outlinePaint.color = android.graphics.Color.rgb(108, 60, 235)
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
