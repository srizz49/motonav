package com.example.motonav.ui.screens.route

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.core.content.ContextCompat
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.motonav.data.model.NavigationCoordinate
import com.example.motonav.data.model.OsmSearchLocation
import com.example.motonav.data.model.RouteSelection
import com.example.motonav.data.model.ScenicRouteResult
import com.example.motonav.di.AppModule
import com.example.motonav.navigation.Screen
import com.example.motonav.ui.theme.CardBorderColor
import com.example.motonav.ui.theme.MotoBlueAccent
import com.example.motonav.ui.theme.MotoBorder
import com.example.motonav.ui.theme.MotoCardBackground
import com.example.motonav.ui.theme.MotoDarkBackground
import com.example.motonav.ui.theme.MotoDarkBlueSurface
import com.example.motonav.ui.theme.MotoDarkGreyElevated
import com.example.motonav.ui.theme.MotoLightGreyBright
import com.example.motonav.ui.theme.MotoLightGreyGlow
import com.example.motonav.ui.theme.MotoOnAccent
import com.example.motonav.ui.theme.MotoSurfaceVariant
import com.example.motonav.ui.theme.ScenicGreen
import com.example.motonav.ui.theme.TextPrimary
import com.example.motonav.ui.theme.TextSecondary
import com.example.motonav.ui.theme.motoLightGlow
import com.example.motonav.viewmodel.MapViewModel
import com.example.motonav.viewmodel.ScenicRouteViewModel

private val ScenicTeal: Color get() = MotoLightGreyGlow
private val ScenicGold: Color get() = MotoLightGreyBright
private val ScenicCardBg: Color get() = MotoSurfaceVariant

@Composable
fun ScenicRouteScreen(
    navController: NavController,
    scenicViewModel: ScenicRouteViewModel = AppModule.scenicRouteViewModel,
    mapViewModel: MapViewModel = AppModule.provideMapViewModel()
) {
    val context = LocalContext.current
    val state by scenicViewModel.uiState.collectAsState()
    val mapState by mapViewModel.uiState.collectAsState()
    var searchInput by remember { mutableStateOf("") }

    // Runtime Location Permission Launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fine = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fine || coarse) {
            mapViewModel.onLocationPermissionGranted(context)
            mapViewModel.refreshLocation()
        } else {
            mapViewModel.onLocationPermissionDenied()
        }
    }

    // Initialize GPS tracking on screen launch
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
            mapViewModel.refreshLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Debug logging for live GPS updates
    LaunchedEffect(mapState.hasRealLocation, mapState.currentPosition) {
        if (mapState.hasRealLocation) {
            Log.d(
                "MotoNav.ScenicGPS",
                "GPS LOCATION RECEIVED: Lat=${mapState.currentPosition.latitude}, Lng=${mapState.currentPosition.longitude}, hasFix=true"
            )
        } else {
            Log.d("MotoNav.ScenicGPS", "GPS LOCATION SEARCHING: waiting for FusedLocationProvider fix...")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MotoDarkBackground)
            .verticalScroll(rememberScrollState())
    ) {
        // ---- HEADER ----
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.navigateUp() }) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = ScenicTeal,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "SCENIC ROUTE AI",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        letterSpacing = 1.sp
                    )
                }
                Text(
                    "Find a better ride, not just the fastest road.",
                    fontSize = 12.sp,
                    color = ScenicTeal
                )
            }
        }

        // ---- CURRENT LOCATION & SEARCH INPUT CARD ----
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MotoBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // 1. Current Location Status & Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = if (mapState.hasRealLocation) ScenicGreen else ScenicGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                "📍 Current Location",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            val locText = when {
                                !mapState.isLocationPermissionGranted -> "Location permission required"
                                !mapState.isLocationServicesEnabled -> "Location services (GPS) disabled"
                                mapState.hasRealLocation -> "Live GPS: %.4f, %.4f".format(mapState.currentPosition.latitude, mapState.currentPosition.longitude)
                                else -> "Acquiring live device GPS..."
                            }
                            Text(
                                locText,
                                fontSize = 11.sp,
                                color = if (mapState.hasRealLocation) ScenicGreen else ScenicGold
                            )
                        }
                    }

                    // Action buttons for location states
                    when {
                        !mapState.isLocationPermissionGranted -> {
                            Button(
                                onClick = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ScenicTeal),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("GRANT PERMISSION", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MotoOnAccent)
                            }
                        }
                        !mapState.isLocationServicesEnabled -> {
                            Button(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                                    context.startActivity(intent)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ScenicGold),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("ENABLE GPS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                        }
                        !mapState.hasRealLocation -> {
                            OutlinedButton(
                                onClick = {
                                    mapViewModel.initLocation(context)
                                    mapViewModel.refreshLocation()
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ScenicTeal),
                                border = BorderStroke(1.dp, ScenicTeal),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("RETRY GPS", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2. Destination Search Input
                Text("Destination", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = searchInput,
                    onValueChange = {
                        searchInput = it
                        mapViewModel.onSearchQueryChanged(it)
                        mapViewModel.performSearch(it)
                    },
                    placeholder = { Text("Search destination (e.g. Mahabalipuram, Yercaud)...", color = TextSecondary, fontSize = 13.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MotoDarkBlueSurface,
                        unfocusedContainerColor = MotoDarkBlueSurface,
                        focusedBorderColor = ScenicTeal,
                        unfocusedBorderColor = MotoBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        IconButton(onClick = { mapViewModel.performSearch(searchInput) }) {
                            Icon(Icons.Default.Search, contentDescription = "Search", tint = ScenicTeal)
                        }
                    }
                )

                // 3. Search Results Dropdown List
                if (mapState.searchResults.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MotoDarkGreyElevated),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MotoBorder)
                    ) {
                        Column {
                            mapState.searchResults.take(4).forEach { result ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            mapViewModel.selectSearchResult(result)
                                            searchInput = result.display_name.split(",").firstOrNull() ?: result.display_name
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = ScenicTeal, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        result.display_name,
                                        fontSize = 12.sp,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (mapState.destinationName.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Selected Destination: ${mapState.destinationName}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ScenicTeal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 4. Calculate Scenic Routes Action Button
                Button(
                    onClick = {
                        val dest = mapState.destinationPosition
                        if (dest != null) {
                            scenicViewModel.calculateScenicRoute(
                                origin = mapState.currentPosition,
                                destination = dest,
                                destinationName = mapState.destinationName.ifBlank { searchInput }
                            )
                        } else if (searchInput.isNotBlank()) {
                            mapViewModel.performSearch(searchInput)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ScenicTeal),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !state.isLoading
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(color = MotoOnAccent, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MotoOnAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("CALCULATE SCENIC ROUTES", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MotoOnAccent)
                    }
                }
            }
        }

        // ---- LOADING STATE ----
        AnimatedVisibility(visible = state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = ScenicTeal,
                        modifier = Modifier.size(48.dp),
                        strokeWidth = 3.dp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Analyzing real road alternatives via OSRM...",
                        fontSize = 14.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "Evaluating curves, rural roads & scenic scores",
                        fontSize = 11.sp,
                        color = TextSecondary.copy(alpha = 0.6f)
                    )
                }
            }
        }

        // ---- ERROR STATE ----
        state.error?.let { err ->
            if (!state.isLoading) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1010)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF3D1515))
                ) {
                    Text(
                        text = "ℹ️ $err",
                        color = Color(0xFFFC8181),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // ---- ROUTE RESULTS ----
        val comparison = state.comparison
        if (comparison != null && !state.isLoading) {

            Spacer(modifier = Modifier.height(8.dp))

            // === FASTEST ROUTE CARD ===
            RouteCard(
                label = "FASTEST ROUTE",
                labelColor = MotoBlueAccent,
                labelIcon = Icons.Default.Bolt,
                result = comparison.fastestRoute,
                isSelected = state.selectedRoute == RouteSelection.FASTEST,
                isScenic = false,
                onClick = { scenicViewModel.selectRoute(RouteSelection.FASTEST) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // === SCENIC ROUTE AI CARD ===
            if (comparison.scenicRoute != null) {
                ScenicRouteCard(
                    result = comparison.scenicRoute,
                    isSelected = state.selectedRoute == RouteSelection.SCENIC,
                    fastestKm = comparison.fastestRoute.distanceKm,
                    onClick = { scenicViewModel.selectRoute(RouteSelection.SCENIC) }
                )
            } else {
                // No scenic alternative — inform user gracefully
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = ScenicCardBg),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Color(0xFF1A3A4A))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = ScenicTeal,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "SCENIC ROUTE AI",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ScenicTeal,
                                letterSpacing = 1.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Only one route alternative was returned by OSRM for this destination. Scenic analysis is applied to the primary route.",
                            fontSize = 13.sp,
                            color = TextSecondary,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Scenic Score: ${comparison.fastestRoute.scenicScore}/100",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ---- FUEL ESTIMATE BUTTON ----
            OutlinedButton(
                onClick = { navController.navigate(Screen.FuelCalculator.route) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ScenicGreen),
                border = BorderStroke(1.dp, ScenicGreen.copy(alpha = 0.5f))
            ) {
                Icon(Icons.Default.LocalGasStation, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                val distKm = when (state.selectedRoute) {
                    RouteSelection.FASTEST -> comparison.fastestRoute.distanceKm
                    RouteSelection.SCENIC -> comparison.scenicRoute?.distanceKm ?: comparison.fastestRoute.distanceKm
                }
                Text(
                    "Calculate Fuel Cost for ${distKm} km",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ---- MAP PREVIEW AND LIVE TURN-BY-TURN NAVIGATION BUTTONS ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Button 1: View Map Preview
                OutlinedButton(
                    onClick = {
                        val mapVm = AppModule.provideMapViewModel()
                        val selectedPolyline = scenicViewModel.getSelectedPolyline()
                        val selectedDist = scenicViewModel.getSelectedDistanceKm()
                        val selectedDur = scenicViewModel.getSelectedDurationMins()

                        if (selectedPolyline.isNotEmpty()) {
                            mapVm.applyExternalRoute(
                                polyline = selectedPolyline,
                                distanceKm = selectedDist,
                                durationMins = selectedDur,
                                destinationName = comparison.destinationName
                            )
                            mapVm.selectRouteMode(state.selectedRoute)
                        }
                        navController.navigate(Screen.Map.route)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ScenicTeal),
                    border = BorderStroke(1.dp, ScenicTeal)
                ) {
                    Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("View Map", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                // Button 2: Start Turn-by-Turn Navigation
                Button(
                    onClick = {
                        val selectedPolyline = scenicViewModel.getSelectedPolyline()
                        val selectedDist = scenicViewModel.getSelectedDistanceKm()
                        val selectedDur = scenicViewModel.getSelectedDurationMins()
                        val navVm = AppModule.provideNavigationViewModel()
                        val startPos = mapState.currentPosition
                        val destPos = mapState.destinationPosition ?: comparison.fastestRoute.polyline.lastOrNull() ?: NavigationCoordinate(0.0, 0.0)

                        navVm.startNavigation(
                            start = startPos,
                            destination = destPos,
                            destName = comparison.destinationName,
                            initialPolyline = selectedPolyline,
                            initialDistanceKm = selectedDist,
                            initialDurationMins = selectedDur,
                            routeSelectionMode = state.selectedRoute
                        )
                        navVm.initTracking(context)

                        navController.navigate(Screen.ActiveNavigation.route)
                    },
                    modifier = Modifier
                        .weight(1.3f)
                        .height(52.dp)
                        .motoLightGlow(RoundedCornerShape(14.dp)),
                    colors = ButtonDefaults.buttonColors(containerColor = ScenicTeal),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Navigation, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    val label = when (state.selectedRoute) {
                        RouteSelection.FASTEST -> "Start Nav"
                        RouteSelection.SCENIC -> "Start Scenic Nav"
                    }
                    Text(label, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
private fun RouteCard(
    label: String,
    labelColor: Color,
    labelIcon: ImageVector,
    result: ScenicRouteResult,
    isSelected: Boolean,
    isScenic: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) labelColor else MotoBorder
    val hrs = result.durationMins / 60
    val mins = result.durationMins % 60
    val durationText = if (hrs > 0) "${hrs}h ${mins}m" else "${mins} min"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MotoSurfaceVariant else MotoCardBackground
        ),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = labelIcon,
                        contentDescription = null,
                        tint = labelColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = labelColor,
                        letterSpacing = 1.sp
                    )
                }

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(labelColor.copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "SELECTED",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = labelColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "${result.distanceKm} km",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Travel distance",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = durationText,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = labelColor
                    )
                    Text(
                        text = "Estimated time",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ScenicRouteCard(
    result: ScenicRouteResult,
    isSelected: Boolean,
    fastestKm: Double,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) ScenicTeal else MotoBorder
    val hrs = result.durationMins / 60
    val mins = result.durationMins % 60
    val durationText = if (hrs > 0) "${hrs}h ${mins}m" else "${mins} min"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) ScenicCardBg else MotoCardBackground
        ),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header: Title + Scenic Score Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = ScenicTeal,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SCENIC ROUTE AI ★",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ScenicTeal,
                        letterSpacing = 1.sp
                    )
                }

                // Scenic Score Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(ScenicTeal.copy(alpha = 0.28f), MotoSurfaceVariant.copy(alpha = 0.7f))
                            )
                        )
                        .border(1.dp, ScenicTeal, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Scenic Score: ",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                        Text(
                            text = "${result.scenicScore}/100",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ScenicTeal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Metrics: Distance, Duration, Detour %
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "${result.distanceKm} km",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    val detourKm = result.distanceKm - fastestKm
                    val detourText = if (detourKm > 0) "+%.1f km (+%.0f%%)".format(detourKm, result.detourPercent) else "Direct path"
                    Text(
                        text = detourText,
                        fontSize = 11.sp,
                        color = if (result.detourPercent <= 20) ScenicTeal else ScenicGold
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = durationText,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = ScenicTeal
                    )
                    Text(
                        text = "Estimated time",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // AI "Why This Route?" Reasons
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF091726))
                    .padding(12.dp)
            ) {
                Column {
                    Text(
                        text = "Why Scenic Route AI selected this route:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = ScenicTeal
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    result.scenicReasons.forEach { reason ->
                        Text(
                            text = "• $reason",
                            fontSize = 11.5.sp,
                            color = TextPrimary,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}
