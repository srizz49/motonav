package com.example.motonav.ui.screens.map

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.example.motonav.config.MapConfig
import com.example.motonav.data.model.RouteSelection
import com.example.motonav.di.AppModule
import com.example.motonav.navigation.Screen
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.CautionYellow
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.ErrorRed
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.MotoBlueAccent
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.MotoBorder
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.MotoCardBackground
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.MotoDarkBackground
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.MotoDarkBlueSurface
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.MotoSurfaceVariant
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.TextPrimary
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.TextSecondary
import com.example.motonav.viewmodel.MapViewModel
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

@Composable
fun MapScreen(
    navController: NavController,
    mapViewModel: MapViewModel
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val state by mapViewModel.uiState.collectAsState()
    val aiCopilotViewModel = remember { com.example.motonav.di.AppModule.aiCopilotViewModel }
    val aiState by aiCopilotViewModel.uiState.collectAsState()
    var mapViewInstance by remember { mutableStateOf<MapView?>(null) }
    var hasCenteredOnUserLocation by remember { mutableStateOf(false) }

    LaunchedEffect(state.destinationPosition, state.distanceKm) {
        if (state.destinationPosition != null && state.distanceKm > 0) {
            aiCopilotViewModel.initVoice(context)
            aiCopilotViewModel.generateRouteBriefing(
                distanceKm = state.distanceKm,
                durationMins = state.durationMins,
                destinationName = state.destinationName
            )
        }
    }

    // Location permission request launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            mapViewModel.onLocationPermissionGranted(context)
        } else {
            mapViewModel.onLocationPermissionDenied()
        }
    }

    // Check & request location permission and services on launch
    LaunchedEffect(Unit) {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        mapViewModel.checkLocationServices(context)

        if (fineGranted || coarseGranted) {
            mapViewModel.initLocation(context)
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Automatically center map on user's real location once first GPS fix arrives
    LaunchedEffect(state.hasRealLocation, state.currentPosition, mapViewInstance) {
        val map = mapViewInstance
        if (map != null && state.hasRealLocation && !hasCenteredOnUserLocation) {
            if (state.currentPosition.latitude != 0.0 || state.currentPosition.longitude != 0.0) {
                hasCenteredOnUserLocation = true
                map.controller.animateTo(
                    GeoPoint(state.currentPosition.latitude, state.currentPosition.longitude)
                )
                map.controller.setZoom(MapConfig.DEFAULT_NAVIGATION_ZOOM)
                Log.d("MotoNav", "Map centered on user real GPS: ${state.currentPosition.latitude}, ${state.currentPosition.longitude}")
            }
        }
    }

    val triggerSearch = {
        keyboardController?.hide()
        mapViewModel.performSearch(state.searchQuery)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MotoDarkBackground)
    ) {
        // Real OpenStreetMap Tile Canvas
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapConfig.initialize(ctx)

                MapView(ctx).apply {
                    setTileSource(MapConfig.OSM_STANDARD_TILE_SOURCE)
                    setMultiTouchControls(true)
                    isTilesScaledToDpi = true

                    // Initial camera center: center on device position if already resolved
                    if (state.hasRealLocation && (state.currentPosition.latitude != 0.0 || state.currentPosition.longitude != 0.0)) {
                        controller.setCenter(
                            GeoPoint(state.currentPosition.latitude, state.currentPosition.longitude)
                        )
                        controller.setZoom(MapConfig.DEFAULT_NAVIGATION_ZOOM)
                        hasCenteredOnUserLocation = true
                    } else {
                        // Overview zoom until real GPS fix arrives
                        controller.setZoom(MapConfig.DEFAULT_OVERVIEW_ZOOM)
                    }

                    // Mandatory OpenStreetMap Attribution Overlay
                    overlays.add(CopyrightOverlay(ctx).apply {
                        setTextSize(10)
                    })

                    mapViewInstance = this
                }
            },
            update = { map ->
                // Clean existing dynamic markers & route lines
                map.overlays.removeAll { it is Polyline || it is Marker }

                // 1. Draw Real OSRM Road Routes (Selected + Alternative)
                val unselectedPolyline = if (state.selectedRouteMode == RouteSelection.SCENIC) {
                    state.fastestPolyline
                } else {
                    state.scenicPolyline
                }

                // Draw unselected alternative route first (translucent gray/blue)
                if (unselectedPolyline.size >= 2) {
                    val altPoints = unselectedPolyline.map { GeoPoint(it.latitude, it.longitude) }
                    val altLine = Polyline(map).apply {
                        setPoints(altPoints)
                        outlinePaint.color = AndroidColor.argb(120, 100, 116, 139)
                        outlinePaint.strokeWidth = 9f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                        title = "Alternative Route"
                    }
                    map.overlays.add(altLine)
                }

                // Draw selected active route on top (vibrant highlight)
                if (state.routePolyline.size >= 2) {
                    val points = state.routePolyline.map { GeoPoint(it.latitude, it.longitude) }
                    val isScenicSelected = state.selectedRouteMode == RouteSelection.SCENIC
                    val routeLine = Polyline(map).apply {
                        setPoints(points)
                        outlinePaint.color = if (isScenicSelected) AndroidColor.rgb(14, 165, 233) else AndroidColor.rgb(59, 130, 246)
                        outlinePaint.strokeWidth = 14f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                        title = if (isScenicSelected) "Scenic Route AI" else "Fastest Route"
                    }
                    map.overlays.add(routeLine)

                    // Zoom to show complete route
                    try {
                        val bbox = BoundingBox.fromGeoPoints(points)
                        map.post {
                            try {
                                map.zoomToBoundingBox(bbox, true, MapConfig.DEFAULT_ROUTE_PADDING)
                            } catch (_: Exception) {}
                        }
                    } catch (e: Exception) {
                        Log.e("MotoNav", "BoundingBox error: ${e.message}")
                    }
                }

                // 2. Current Location Marker (Only when real device GPS location is available)
                if (state.hasRealLocation && (state.currentPosition.latitude != 0.0 || state.currentPosition.longitude != 0.0)) {
                    val userMarker = Marker(map).apply {
                        position = GeoPoint(state.currentPosition.latitude, state.currentPosition.longitude)
                        title = "My Current Location"
                        snippet = "GPS: %.4f, %.4f".format(state.currentPosition.latitude, state.currentPosition.longitude)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    map.overlays.add(userMarker)
                }

                // 3. Destination Marker
                state.destinationPosition?.let { dest ->
                    val destMarker = Marker(map).apply {
                        position = GeoPoint(dest.latitude, dest.longitude)
                        title = state.destinationName.take(50).ifBlank { "Destination" }
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    map.overlays.add(destMarker)
                }

                map.invalidate()
            }
        )

        // Top Search Bar and Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Home Button: returns cleanly to Home Screen
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(MotoCardBackground, shape = CircleShape)
                        .clip(CircleShape)
                        .clickable {
                            if (!navController.popBackStack(Screen.Home.route, inclusive = false)) {
                                navController.navigate(Screen.Home.route) {
                                    launchSingleTop = true
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Home,
                        contentDescription = "Return Home",
                        tint = MotoBlueAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Search Input Field
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MotoCardBackground.copy(alpha = 0.95f)),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MotoBorder)
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = { mapViewModel.onSearchQueryChanged(it) },
                        placeholder = { Text("Search destination...", color = TextSecondary, fontSize = 14.sp) },
                        leadingIcon = {
                            IconButton(onClick = { triggerSearch() }) {
                                Icon(Icons.Default.Search, contentDescription = "Search", tint = MotoBlueAccent, modifier = Modifier.size(20.dp))
                            }
                        },
                        trailingIcon = {
                            if (state.isSearching) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MotoBlueAccent, strokeWidth = 2.dp)
                            } else if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { mapViewModel.clearDestination() }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { triggerSearch() }),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true
                    )
                }
            }

            // Real GPS Status Badge
            if (state.hasRealLocation) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .background(MotoCardBackground.copy(alpha = 0.92f), shape = RoundedCornerShape(20.dp))
                        .border(1.dp, MotoBorder, RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = MotoBlueAccent, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "GPS: %.4f, %.4f".format(state.currentPosition.latitude, state.currentPosition.longitude),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary
                    )
                }
            }

            // Location Services Disabled Banner
            if (!state.isLocationServicesEnabled) {
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CautionYellow.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.LocationOff, contentDescription = null, tint = CautionYellow, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Location Services Disabled",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Enable location services on your device to use your current position.",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                try {
                                    context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                } catch (e: Exception) {
                                    Log.e("MotoNav", "Cannot open location settings: ${e.message}")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MotoBlueAccent),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Enable", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MotoOnAccent)
                        }
                    }
                }
            }

            // Location Permission Denied Banner
            if (!state.isLocationPermissionGranted) {
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.LocationOff, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Location Permission Required",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "MotoNav requires location permission to show your current position.",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MotoBlueAccent),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Settings", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MotoOnAccent)
                        }
                    }
                }
            }

            // Search Results Dropdown List
            if (state.searchResults.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MotoBorder)
                ) {
                    LazyColumn(modifier = Modifier.height(210.dp)) {
                        items(state.searchResults) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        mapViewModel.selectSearchResult(item)
                                        keyboardController?.hide()
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MotoBlueAccent, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.display_name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Generic Error Banner
            if (state.errorMessage != null && state.isLocationPermissionGranted && state.isLocationServicesEnabled) {
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MotoBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.errorMessage ?: "",
                            fontSize = 12.sp,
                            color = ErrorRed,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Floating Map Controls (Zoom In, Zoom Out, Real Current Location FAB, AI Copilot)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Zoom In
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MotoCardBackground, shape = CircleShape)
                    .border(1.dp, MotoBorder, CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = { mapViewInstance?.controller?.zoomIn() }) {
                    Icon(Icons.Default.Add, contentDescription = "Zoom In", tint = TextPrimary, modifier = Modifier.size(20.dp))
                }
            }

            // Zoom Out
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MotoCardBackground, shape = CircleShape)
                    .border(1.dp, MotoBorder, CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = { mapViewInstance?.controller?.zoomOut() }) {
                    Icon(Icons.Default.Remove, contentDescription = "Zoom Out", tint = TextPrimary, modifier = Modifier.size(20.dp))
                }
            }

            // Real Current Location Button (Centers camera on latest GPS fix without locking)
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .motoLightGlow(CircleShape)
                    .background(MotoBlueAccent, shape = CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = {
                    mapViewModel.checkLocationServices(context)
                    mapViewModel.refreshLocation()
                    if (state.hasRealLocation && (state.currentPosition.latitude != 0.0 || state.currentPosition.longitude != 0.0)) {
                        mapViewInstance?.controller?.animateTo(
                            GeoPoint(state.currentPosition.latitude, state.currentPosition.longitude)
                        )
                        mapViewInstance?.controller?.setZoom(MapConfig.DEFAULT_NAVIGATION_ZOOM)
                    } else {
                        mapViewModel.initLocation(context)
                    }
                }) {
                    Icon(Icons.Default.MyLocation, contentDescription = "Current Location", tint = MotoOnAccent, modifier = Modifier.size(22.dp))
                }
            }

            // AI Copilot Button
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(MotoCardBackground, shape = CircleShape)
                    .border(1.dp, MotoBorder, CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = { navController.navigate(Screen.AiCopilot.route) }) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = "AI Copilot",
                        tint = MotoBlueAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Bottom Route Information Panel (Distance & ETA from OSRM)
        if (state.destinationPosition != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .align(Alignment.BottomCenter)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MotoBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "To: ${state.destinationName.take(60)}",
                                    fontSize = 13.sp,
                                    color = TextSecondary,
                                    maxLines = 2
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                if (state.isLoadingRoute) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MotoBlueAccent, strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Calculating real road route via OSRM...", fontSize = 13.sp, color = TextSecondary)
                                    }
                                } else if (state.distanceKm > 0) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                        Column {
                                            Text(
                                                text = "${state.distanceKm} km",
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextPrimary
                                            )
                                            Text(text = "Distance", fontSize = 11.sp, color = TextSecondary)
                                        }
                                        Column {
                                            val hrs = state.durationMins / 60
                                            val mins = state.durationMins % 60
                                            val timeStr = if (hrs > 0) "${hrs}h ${mins}m" else "$mins min"
                                            Text(
                                                text = timeStr,
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MotoBlueAccent
                                            )
                                            Text(text = "ETA", fontSize = 11.sp, color = TextSecondary)
                                        }
                                    }
                                }
                            }
                        }

                        // Smart Fuel & Range Estimation for route
                        if (state.distanceKm > 0 && !state.isLoadingRoute) {
                            val fuelLitres = state.distanceKm / 28.0
                            val fuelCost = fuelLitres * 104.5
                            Spacer(modifier = Modifier.height(8.dp))
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { navController.navigate(Screen.FuelCalculator.route) },
                                colors = CardDefaults.cardColors(containerColor = MotoDarkBlueSurface),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MotoBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.LocalGasStation, contentDescription = null, tint = MotoBlueAccent, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Column {
                                            Text(
                                                text = "AI Trip Fuel: ${"%.1f".format(fuelLitres)} L (₹${"%.0f".format(fuelCost)})",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = "Real OSRM route: ${state.distanceKm} km • Tap for Pit-Stop AI ➔",
                                                fontSize = 10.sp,
                                                color = MotoBlueAccent
                                            )
                                        }
                                    }
                                    Text(
                                        text = "AI Range",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MotoBlueAccent
                                    )
                                }
                            }
                        }

                        // AI Pre-Ride Safety Briefing Card
                        if (state.distanceKm > 0 && !state.isLoadingRoute) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MotoDarkBlueSurface),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MotoBorder)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = MotoBlueAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "AI RIDER BRIEFING",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MotoBlueAccent
                                            )
                                        }
                                        if (aiState.routeBriefing.isNotBlank()) {
                                            IconButton(
                                                onClick = { aiCopilotViewModel.speakBriefing() },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = "Speak Briefing",
                                                    tint = MotoBlueAccent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    if (aiState.isLoadingBriefing) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(12.dp),
                                                color = MotoBlueAccent,
                                                strokeWidth = 1.5.dp
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Analyzing route safety and weather conditions...",
                                                fontSize = 11.sp,
                                                color = TextSecondary
                                            )
                                        }
                                    } else if (aiState.routeBriefing.isNotBlank()) {
                                        Text(
                                            text = aiState.routeBriefing,
                                            fontSize = 12.sp,
                                            color = TextPrimary,
                                            lineHeight = 16.sp,
                                            maxLines = 4
                                        )
                                    }
                                }
                            }
                        }

                        // SCENIC ROUTE AI BUTTON
                        if (state.distanceKm > 0 && !state.isLoadingRoute) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val dest = state.destinationPosition
                                        if (dest != null) {
                                            val scenicVm = AppModule.scenicRouteViewModel
                                            scenicVm.calculateScenicRoute(
                                                origin = state.currentPosition,
                                                destination = dest,
                                                destinationName = state.destinationName.ifBlank { "Destination" }
                                            )
                                            navController.navigate(Screen.ScenicRoute.route)
                                        }
                                    },
                                colors = CardDefaults.cardColors(containerColor = MotoSurfaceVariant),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CardBorderColor)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MotoLightGreyGlow,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "SCENIC ROUTE AI",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MotoLightGreyGlow,
                                                letterSpacing = 1.sp
                                            )
                                            Text(
                                                text = "Compare curve density, rural roads & scenic score ➔",
                                                fontSize = 11.sp,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MotoLightGreyGlow.copy(alpha = 0.16f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "ANALYZE",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MotoLightGreyGlow
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = {
                                val dest = state.destinationPosition
                                if (dest != null) {
                                    val navViewModel = com.example.motonav.di.AppModule.provideNavigationViewModel()
                                    navViewModel.startNavigation(
                                        start = state.currentPosition,
                                        destination = dest,
                                        destName = state.destinationName.ifBlank { "Destination" },
                                        initialPolyline = state.routePolyline,
                                        initialDistanceKm = state.distanceKm,
                                        initialDurationMins = state.durationMins
                                    )
                                    navController.navigate(Screen.ActiveNavigation.route)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .motoLightGlow(RoundedCornerShape(14.dp)),
                            colors = ButtonDefaults.buttonColors(containerColor = MotoBlueAccent),
                            shape = RoundedCornerShape(14.dp),
                            enabled = state.distanceKm > 0 && !state.isLoadingRoute
                        ) {
                            Icon(Icons.Default.Navigation, contentDescription = null, tint = MotoOnAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Start Navigation", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MotoOnAccent)
                        }
                    }
                }
            }
        } else if (!state.hasRealLocation) {
            // Waiting for GPS Fix Indicator
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .align(Alignment.BottomCenter),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MotoBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MotoBlueAccent, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Acquiring GPS current location...", fontSize = 13.sp, color = TextSecondary)
                    }
                }
            }
        }
    }

    DisposableEffect(mapViewInstance) {
        mapViewInstance?.onResume()
        onDispose {
            mapViewInstance?.onPause()
        }
    }
}
