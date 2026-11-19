package com.example.motonav.ui.screens.map

import android.preference.PreferenceManager
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.motonav.data.model.NavigationCoordinate
import com.example.motonav.navigation.Screen
import com.example.motonav.ui.theme.BorderColor
import com.example.motonav.ui.theme.ErrorRed
import com.example.motonav.ui.theme.MotoCardBackground
import com.example.motonav.ui.theme.MotoDarkBackground
import com.example.motonav.ui.theme.MotoOrange
import com.example.motonav.ui.theme.ScenicGreen
import com.example.motonav.ui.theme.TextPrimary
import com.example.motonav.ui.theme.TextSecondary
import com.example.motonav.viewmodel.MapViewModel
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

@Composable
fun MapScreen(
    navController: NavController,
    mapViewModel: MapViewModel = viewModel()
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val state by mapViewModel.uiState.collectAsState()
    var showReportDialog by remember { mutableStateOf(false) }
    var selectedHazardType by remember { mutableStateOf("Pothole") }
    var hazardDescription by remember { mutableStateOf("") }
    var mapViewInstance by remember { mutableStateOf<MapView?>(null) }

    val triggerSearch = {
        keyboardController?.hide()
        mapViewModel.performSearch(state.searchQuery)
    }

    LaunchedEffect(Unit) {
        Log.d("MotoNav", "MotoNav Map initialized")
        mapViewModel.initLocation(context)
        mapViewModel.calculateRealRoute()
    }

    val esriStreetTileSource = remember {
        object : XYTileSource(
            "EsriWorldStreetMap",
            1,
            19,
            256,
            ".png",
            arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/"),
            "© Esri © OpenStreetMap contributors"
        ) {
            override fun getTileURLString(pMapTileIndex: Long): String {
                val z = MapTileIndex.getZoom(pMapTileIndex)
                val x = MapTileIndex.getX(pMapTileIndex)
                val y = MapTileIndex.getY(pMapTileIndex)
                return "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/$z/$y/$x"
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MotoDarkBackground)
    ) {
        // Real Esri World Street Map Canvas
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                Configuration.getInstance().load(ctx, PreferenceManager.getDefaultSharedPreferences(ctx))
                Configuration.getInstance().userAgentValue = "MotoNav-AndroidApp/1.0"

                MapView(ctx).apply {
                    setTileSource(esriStreetTileSource)
                    setMultiTouchControls(true)
                    setBuiltInZoomControls(false)
                    isTilesScaledToDpi = true
                    controller.setZoom(13.0)
                    controller.setCenter(GeoPoint(state.currentPosition.latitude, state.currentPosition.longitude))
                    overlays.add(CopyrightOverlay(ctx))
                    mapViewInstance = this
                    Log.d("MotoNav", "MotoNav Map style loaded")
                }
            },
            update = { map ->
                map.overlays.removeAll { it is Polyline || it is Marker }

                // Draw OSRM Polyline Route & Fit Camera Bounds
                if (state.routePolyline.size >= 2) {
                    val points = state.routePolyline.map { GeoPoint(it.latitude, it.longitude) }
                    val line = Polyline(map).apply {
                        setPoints(points)
                        outlinePaint.color = android.graphics.Color.rgb(108, 60, 235)
                        outlinePaint.strokeWidth = 14f
                    }
                    map.overlays.add(line)
                    Log.d("MotoNav", "MotoNav Route layer added: ${points.size} points")

                    try {
                        val bbox = BoundingBox.fromGeoPoints(points)
                        map.post { map.zoomToBoundingBox(bbox, true, 80) }
                    } catch (_: Exception) {}
                }

                // Add Current Location Marker
                map.overlays.add(Marker(map).apply {
                    position = GeoPoint(state.currentPosition.latitude, state.currentPosition.longitude)
                    title = "Current Location (GPS)"
                })

                // Add Destination Marker
                state.destinationPosition?.let { dest ->
                    map.overlays.add(Marker(map).apply {
                        position = GeoPoint(dest.latitude, dest.longitude)
                        title = state.destinationName
                    })
                }

                // Add Hazard & Point Markers
                state.markers.forEach { m ->
                    map.overlays.add(Marker(map).apply {
                        position = GeoPoint(m.latitude, m.longitude)
                        title = m.title
                        snippet = m.snippet
                    })
                }

                map.invalidate()
            }
        )

        // Top Floating Search Bar (Nominatim Real Search)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.TopCenter)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MotoCardBackground.copy(alpha = 0.95f)),
                border = BorderStroke(1.dp, BorderColor),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = { mapViewModel.onSearchQueryChanged(it) },
                        placeholder = { Text("Search destination, city, landmark...", color = TextSecondary) },
                        leadingIcon = {
                            IconButton(onClick = { triggerSearch() }) {
                                Icon(Icons.Default.Search, contentDescription = "Search", tint = MotoOrange)
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { triggerSearch() }),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Search Results Dropdown
            if (state.searchResults.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
                    border = BorderStroke(1.dp, BorderColor),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    LazyColumn(modifier = Modifier.height(180.dp)) {
                        items(state.searchResults) { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        mapViewModel.selectSearchResult(item)
                                        val lat = item.lat.toDoubleOrNull()
                                        val lng = item.lon.toDoubleOrNull()
                                        if (lat != null && lng != null) {
                                            mapViewInstance?.controller?.animateTo(GeoPoint(lat, lng))
                                            mapViewInstance?.controller?.setZoom(15.0)
                                            mapViewModel.calculateRealRoute(NavigationCoordinate(lat, lng))
                                        }
                                    }
                                    .padding(12.dp)
                            ) {
                                Text(text = item.display_name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Map Control Buttons (Zoom In +, Zoom Out -, Recenter, Hazard Report)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(ErrorRed, shape = CircleShape)
                    .clip(CircleShape)
                    .clickable { showReportDialog = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Warning, contentDescription = "Report Hazard", tint = Color.White, modifier = Modifier.size(24.dp))
            }

            // Zoom In (+) Button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MotoCardBackground, shape = CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = {
                    mapViewInstance?.controller?.zoomIn()
                    Log.d("MotoNav", "MotoNav Zoom In")
                }) {
                    Icon(Icons.Default.Add, contentDescription = "Zoom In", tint = TextPrimary)
                }
            }

            // Zoom Out (-) Button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MotoCardBackground, shape = CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = {
                    mapViewInstance?.controller?.zoomOut()
                    Log.d("MotoNav", "MotoNav Zoom Out")
                }) {
                    Icon(Icons.Default.Remove, contentDescription = "Zoom Out", tint = TextPrimary)
                }
            }

            // Recenter My Location Button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MotoOrange, shape = CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = {
                    mapViewModel.initLocation(context)
                    mapViewInstance?.controller?.animateTo(GeoPoint(state.currentPosition.latitude, state.currentPosition.longitude))
                    mapViewInstance?.controller?.setZoom(16.0)
                    Log.d("MotoNav", "MotoNav Camera moved to current location")
                }) {
                    Icon(Icons.Default.MyLocation, contentDescription = "Recenter", tint = Color.White)
                }
            }
        }

        // Bottom Route Selection Panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.BottomCenter)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
                border = BorderStroke(1.5.dp, BorderColor),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // FASTEST ROUTE ROW
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { mapViewModel.selectRouteType("FASTEST") }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = MotoOrange, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(text = "⚡ FASTEST", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text(text = "${state.fastestDistanceKm} km • ${state.fastestDurationMins} min", fontSize = 13.sp, color = TextSecondary)
                            }
                        }
                        if (state.selectedRouteType == "FASTEST") {
                            Text(text = "SELECTED", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MotoOrange)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // SCENIC ROUTE ROW
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { mapViewModel.selectRouteType("SCENIC") }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Landscape, contentDescription = null, tint = ScenicGreen, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(text = "🌄 SCENIC", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text(text = "${state.scenicDistanceKm} km • ${state.scenicDurationMins} min • Score: ${state.scenicScore}/100", fontSize = 13.sp, color = TextSecondary)
                            }
                        }
                        if (state.selectedRouteType == "SCENIC") {
                            Text(text = "SELECTED", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ScenicGreen)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // RECOMMENDED ROW
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MotoOrange.copy(alpha = 0.1f), shape = RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MotoOrange, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "🧠 RECOMMENDED: Scenic Route for Riding Enjoyment", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MotoOrange)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // FUEL CALCULATOR SUMMARY ROW
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Fuel Req: ${state.fuelRequiredLitres} L (${state.bikeMileageKmpl.toInt()} km/L)", fontSize = 12.sp, color = TextSecondary)
                        Text(text = "Est. Cost: ₹${state.fuelCostInr.toInt()}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MotoOrange)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { navController.navigate(Screen.ActiveNavigation.route) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MotoOrange),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start Live Navigation", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        // Report Road Hazard Dialog
        if (showReportDialog) {
            AlertDialog(
                onDismissRequest = { showReportDialog = false },
                title = { Text("Report Road Hazard ⚠️", color = TextPrimary, fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("Current GPS Lat: ${state.currentPosition.latitude} / Long: ${state.currentPosition.longitude}", fontSize = 12.sp, color = TextSecondary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Select Hazard Type:", fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(6.dp))

                        val types = listOf("Pothole", "Accident", "Road Block", "Construction", "Dangerous Road")
                        types.forEach { type ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedHazardType = type }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (selectedHazardType == type) "🔘 $type" else "⚪ $type",
                                    color = if (selectedHazardType == type) MotoOrange else TextPrimary,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = hazardDescription,
                            onValueChange = { hazardDescription = it },
                            label = { Text("Optional Notes for Riders", color = TextSecondary) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showReportDialog = false
                            hazardDescription = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                    ) {
                        Text("Submit Hazard Report", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showReportDialog = false }) {
                        Text("Cancel", color = TextSecondary)
                    }
                },
                containerColor = MotoCardBackground
            )
        }
    }
}
