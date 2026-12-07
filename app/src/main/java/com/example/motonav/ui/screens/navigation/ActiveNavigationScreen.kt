package com.example.motonav.ui.screens.navigation

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Straight
import androidx.compose.material.icons.filled.TurnLeft
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.TurnSlightLeft
import androidx.compose.material.icons.filled.TurnSlightRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import com.example.motonav.config.MapConfig
import com.example.motonav.data.model.RouteSelection
import com.example.motonav.di.AppModule
import com.example.motonav.navigation.Screen
import com.example.motonav.ui.theme.ErrorRed
import com.example.motonav.ui.theme.MotoBlueAccent
import com.example.motonav.ui.theme.MotoCardBackground
import com.example.motonav.ui.theme.MotoDarkBackground
import com.example.motonav.ui.theme.TextPrimary
import com.example.motonav.ui.theme.TextSecondary
import com.example.motonav.viewmodel.NavigationViewModel
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

// Google Navigation Green
private val NavGreen = Color(0xFF0F5A34)
private val NavGreenDark = Color(0xFF093820)
private val NavAccentGreen = Color(0xFF00E676)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveNavigationScreen(
    navController: NavController,
    viewModel: NavigationViewModel
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var mapViewInstance by remember { mutableStateOf<MapView?>(null) }
    var showTurnsSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val navigationPuck = remember { createNavigationPuckDrawable(context) }
    val destinationPin = remember { createDestinationPinDrawable(context) }

    LaunchedEffect(Unit) {
        // Sync destination from MapViewModel if not yet initialized
        if (state.destinationPosition.latitude == 0.0) {
            val mapState = AppModule.provideMapViewModel().uiState.value
            if (mapState.destinationPosition != null) {
                viewModel.startNavigation(
                    start = mapState.currentPosition,
                    destination = mapState.destinationPosition,
                    destName = mapState.destinationName,
                    initialPolyline = mapState.routePolyline,
                    initialDistanceKm = mapState.distanceKm,
                    initialDurationMins = mapState.durationMins
                )
            }
        }
        viewModel.initTracking(context)
    }

    // Auto-follow current location when camera is locked
    LaunchedEffect(state.currentPosition, state.isCameraLocked, mapViewInstance) {
        val map = mapViewInstance
        if (map != null && state.isCameraLocked) {
            if (state.currentPosition.latitude != 0.0 || state.currentPosition.longitude != 0.0) {
                map.controller.setCenter(
                    GeoPoint(state.currentPosition.latitude, state.currentPosition.longitude)
                )
                if (map.zoomLevelDouble < 17.0) {
                    map.controller.setZoom(17.8)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MotoDarkBackground)
    ) {
        // Real-Time OpenStreetMap Turn-by-Turn Navigation Canvas
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapConfig.initialize(ctx)

                MapView(ctx).apply {
                    setTileSource(MapConfig.OSM_STANDARD_TILE_SOURCE)
                    setMultiTouchControls(true)
                    isTilesScaledToDpi = true
                    controller.setZoom(17.8)

                    // If user manually touches/drags map, unlock camera follow
                    setOnTouchListener { _, event ->
                        if (event.action == MotionEvent.ACTION_MOVE) {
                            if (state.isCameraLocked) {
                                viewModel.setCameraLocked(false)
                            }
                        }
                        false
                    }

                    if (state.currentPosition.latitude != 0.0 || state.currentPosition.longitude != 0.0) {
                        controller.setCenter(
                            GeoPoint(state.currentPosition.latitude, state.currentPosition.longitude)
                        )
                    }

                    overlays.add(CopyrightOverlay(ctx).apply {
                        setTextSize(9)
                    })

                    mapViewInstance = this
                }
            },
            update = { map ->
                map.overlays.removeAll { it is Polyline || it is Marker }

                // Map Orientation: Heading Up vs North Up
                if (!state.isNorthUp && state.currentBearing != 0f) {
                    map.mapOrientation = -state.currentBearing
                } else {
                    map.mapOrientation = 0f
                }

                // Draw Real Road Route Polyline (prominent blue navigation line)
                if (state.routePolyline.size >= 2) {
                    val points = state.routePolyline.map { GeoPoint(it.latitude, it.longitude) }
                    val routeLine = Polyline(map).apply {
                        setPoints(points)
                        outlinePaint.color = AndroidColor.rgb(26, 115, 232) // Google Blue
                        outlinePaint.strokeWidth = 18f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                        title = "Navigation Route"
                    }
                    map.overlays.add(routeLine)
                }

                // Destination Marker
                if (state.destinationPosition.latitude != 0.0 || state.destinationPosition.longitude != 0.0) {
                    val destMarker = Marker(map).apply {
                        position = GeoPoint(state.destinationPosition.latitude, state.destinationPosition.longitude)
                        title = state.destinationName.ifBlank { "Destination" }
                        icon = destinationPin
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    map.overlays.add(destMarker)
                }

                // Directional Navigation Puck / Arrow at Current Position
                if (state.currentPosition.latitude != 0.0 || state.currentPosition.longitude != 0.0) {
                    val userPuck = Marker(map).apply {
                        position = GeoPoint(state.currentPosition.latitude, state.currentPosition.longitude)
                        title = "Your Location"
                        icon = navigationPuck
                        rotation = state.currentBearing
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    }
                    map.overlays.add(userPuck)

                    // Follow camera
                    if (state.isCameraLocked) {
                        map.controller.setCenter(
                            GeoPoint(state.currentPosition.latitude, state.currentPosition.longitude)
                        )
                    }
                }

                map.invalidate()
            }
        )

        // Top Google Maps Style Turn-by-Turn Guidance Banner
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .align(Alignment.TopCenter),
            colors = CardDefaults.cardColors(containerColor = NavGreen),
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (state.routeSelectionMode == RouteSelection.SCENIC) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Text(
                            text = "🏍️ SCENIC ROUTE AI NAV",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NavAccentGreen,
                            letterSpacing = 1.sp
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Turn Maneuver Icon
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(NavGreenDark, shape = RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = getManeuverIcon(state.currentManeuverModifier, state.currentManeuverType),
                            contentDescription = state.nextInstruction,
                            tint = NavAccentGreen,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.distanceToNextTurnText.ifBlank { "${state.distanceToNextTurnMeters} m" },
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = state.nextInstruction,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.95f),
                            maxLines = 2,
                            lineHeight = 19.sp
                        )
                    }

                    // Voice Mute Button inside Banner
                    IconButton(onClick = { viewModel.toggleMute() }) {
                        Icon(
                            imageVector = if (state.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (state.isMuted) "Unmute" else "Mute",
                            tint = Color.White
                        )
                    }
                }

                // Secondary preview for upcoming turn (Google Maps style)
                if (state.secondaryInstruction.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NavGreenDark.copy(alpha = 0.6f), shape = RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Then: ${state.secondaryInstruction}",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Side Control Floating Buttons
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Zoom In Button
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MotoCardBackground, shape = CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = {
                    mapViewInstance?.controller?.zoomIn()
                }) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Zoom In",
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Zoom Out Button
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MotoCardBackground, shape = CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = {
                    mapViewInstance?.controller?.zoomOut()
                }) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Zoom Out",
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Compass Orientation Toggle (Heading Up vs North Up)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MotoCardBackground, shape = CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = { viewModel.toggleNorthUp() }) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = "Compass",
                        tint = if (state.isNorthUp) TextSecondary else MotoBlueAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // View Turns List Sheet Button
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MotoCardBackground, shape = CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = { showTurnsSheet = true }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.List,
                        contentDescription = "Directions List",
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Re-center Button (Appears only when user panned away)
            AnimatedVisibility(
                visible = !state.isCameraLocked,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(MotoBlueAccent, shape = CircleShape)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(onClick = {
                        viewModel.setCameraLocked(true)
                        mapViewInstance?.let { map ->
                            map.controller.setCenter(
                                GeoPoint(state.currentPosition.latitude, state.currentPosition.longitude)
                            )
                            map.controller.setZoom(17.8)
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "Recenter",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        // Floating Speedometer Widget (Bottom Left)
        Box(
            modifier = Modifier
                .padding(start = 14.dp, bottom = 96.dp)
                .align(Alignment.BottomStart)
                .background(MotoCardBackground.copy(alpha = 0.95f), shape = RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${state.currentSpeedKmh}",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary
                    )
                    Text(
                        text = "KM/H",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MotoBlueAccent
                    )
                }
            }
        }

        // Bottom Navigation Bar with ETA, Distance, and End Button
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .align(Alignment.BottomCenter),
            colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${state.remainingMinutes} min",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MotoBlueAccent
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "(${state.remainingDistanceKm} km)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (state.etaString.isNotBlank()) "ETA ${state.etaString}" else "Destination: ${state.destinationName.take(30)}",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }

                // Red Close / End Navigation Button
                Button(
                    onClick = {
                        viewModel.stopNavigation()
                        navController.navigate(Screen.Map.route) {
                            popUpTo(Screen.Map.route) { inclusive = false }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "End Route",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Exit",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }

    // Modal Bottom Sheet showing All Turn-by-Turn Steps (Google Maps style)
    if (showTurnsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTurnsSheet = false },
            sheetState = sheetState,
            containerColor = MotoDarkBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Turn-by-Turn Directions",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "${state.remainingDistanceKm} km • ${state.remainingMinutes} min remaining",
                    fontSize = 13.sp,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier.height(350.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(state.steps) { index, step ->
                        val isCurrent = index == state.currentStepIndex
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCurrent) NavGreen else MotoCardBackground
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = getManeuverIcon(step.modifier, step.maneuverType),
                                    contentDescription = null,
                                    tint = if (isCurrent) Color.White else MotoBlueAccent,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = step.instruction,
                                        fontSize = 14.sp,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isCurrent) Color.White else TextPrimary
                                    )
                                    Text(
                                        text = "${step.distanceMeters} m",
                                        fontSize = 12.sp,
                                        color = if (isCurrent) Color.White.copy(alpha = 0.8f) else TextSecondary
                                    )
                                }
                            }
                        }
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

private fun getManeuverIcon(modifier: String, type: String): ImageVector {
    return when (type) {
        "arrive" -> Icons.Default.CheckCircle
        "uturn" -> Icons.Default.TurnLeft
        else -> when (modifier) {
            "left", "sharp left" -> Icons.Default.TurnLeft
            "right", "sharp right" -> Icons.Default.TurnRight
            "slight left" -> Icons.Default.TurnSlightLeft
            "slight right" -> Icons.Default.TurnSlightRight
            "uturn" -> Icons.Default.TurnLeft
            else -> Icons.Default.Straight
        }
    }
}

/**
 * Creates a crisp directional navigation puck arrow drawable.
 */
private fun createNavigationPuckDrawable(context: Context): Drawable {
    val size = 96
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // Outer white circle halo
    paint.color = AndroidColor.WHITE
    paint.style = Paint.Style.FILL
    canvas.drawCircle(size / 2f, size / 2f, 44f, paint)

    // Inner Google blue circle
    paint.color = AndroidColor.rgb(26, 115, 232)
    canvas.drawCircle(size / 2f, size / 2f, 36f, paint)

    // Directional white arrowhead pointing forward (up)
    val path = Path()
    path.moveTo(size / 2f, 22f) // Top tip
    path.lineTo(size / 2f + 18f, 62f) // Right base
    path.lineTo(size / 2f, 50f) // Center indent
    path.lineTo(size / 2f - 18f, 62f) // Left base
    path.close()

    paint.color = AndroidColor.WHITE
    canvas.drawPath(path, paint)

    return BitmapDrawable(context.resources, bitmap)
}

/**
 * Creates a crisp destination pin drawable.
 */
private fun createDestinationPinDrawable(context: Context): Drawable {
    val size = 72
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // Outer white halo
    paint.color = AndroidColor.WHITE
    paint.style = Paint.Style.FILL
    canvas.drawCircle(size / 2f, size / 2f, 32f, paint)

    // Red circle
    paint.color = AndroidColor.rgb(217, 48, 37)
    canvas.drawCircle(size / 2f, size / 2f, 26f, paint)

    // Inner white dot
    paint.color = AndroidColor.WHITE
    canvas.drawCircle(size / 2f, size / 2f, 9f, paint)

    return BitmapDrawable(context.resources, bitmap)
}
