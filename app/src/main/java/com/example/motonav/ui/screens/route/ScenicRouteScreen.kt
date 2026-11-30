package com.example.motonav.ui.screens.route

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.motonav.data.model.RouteSelection
import com.example.motonav.data.model.ScenicRouteResult
import com.example.motonav.di.AppModule
import com.example.motonav.navigation.Screen
import com.example.motonav.ui.theme.MotoBlueAccent
import com.example.motonav.ui.theme.MotoBorder
import com.example.motonav.ui.theme.MotoCardBackground
import com.example.motonav.ui.theme.MotoDarkBackground
import com.example.motonav.ui.theme.MotoDarkBlueSurface
import com.example.motonav.ui.theme.MotoDarkGreyElevated
import com.example.motonav.ui.theme.ScenicGreen
import com.example.motonav.ui.theme.TextPrimary
import com.example.motonav.ui.theme.TextSecondary
import com.example.motonav.viewmodel.ScenicRouteViewModel

// Scenic-specific accent
private val ScenicTeal = Color(0xFF0EA5E9)
private val ScenicGold = Color(0xFFF59E0B)
private val ScenicCardBg = Color(0xFF0F2032)

@Composable
fun ScenicRouteScreen(
    navController: NavController,
    scenicViewModel: ScenicRouteViewModel
) {
    val state by scenicViewModel.uiState.collectAsState()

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
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Scenic Route AI",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                if (state.destinationName.isNotBlank()) {
                    Text(
                        "→ ${state.destinationName}",
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // ---- LOADING STATE ----
        AnimatedVisibility(visible = state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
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
                        "Analyzing route alternatives...",
                        fontSize = 14.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "Calculating scenic scores via OSRM",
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
                            "Only one route alternative was returned by OSRM for this destination. Scenic analysis is applied to the fastest route.",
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

            // ---- START NAVIGATION BUTTON ----
            Button(
                onClick = {
                    // Push the selected polyline into MapViewModel then navigate to map
                    val mapVm = AppModule.mapViewModel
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
                    }
                    navController.navigate(Screen.Map.route)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MotoBlueAccent),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Navigation, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                val label = when (state.selectedRoute) {
                    RouteSelection.FASTEST -> "Start Fastest Route"
                    RouteSelection.SCENIC -> "Start Scenic Route"
                }
                Text(label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }

            Spacer(modifier = Modifier.height(80.dp))
        }

        // ---- EMPTY / NO DESTINATION STATE ----
        if (comparison == null && !state.isLoading && state.error == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Park,
                        contentDescription = null,
                        tint = ScenicTeal.copy(alpha = 0.4f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("No route calculated yet", fontSize = 15.sp, color = TextSecondary)
                    Text("Search a destination on the Map first", fontSize = 12.sp, color = TextSecondary.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(20.dp))
                    OutlinedButton(
                        onClick = { navController.navigate(Screen.Map.route) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ScenicTeal),
                        border = BorderStroke(1.dp, ScenicTeal.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Go to Map")
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteCard(
    label: String,
    labelColor: Color,
    labelIcon: androidx.compose.ui.graphics.vector.ImageVector,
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
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MotoCardBackground else MotoDarkBackground
        ),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(labelIcon, contentDescription = null, tint = labelColor, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = labelColor, letterSpacing = 1.sp)
                }
                if (isSelected) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = labelColor, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                RouteStatItem("Distance", "${result.distanceKm} km", labelColor)
                RouteStatItem("Est. Time", durationText, labelColor)
                if (isScenic) {
                    RouteStatItem("Scenic", "${result.scenicScore}/100", ScenicGold)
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
    val borderColor = if (isSelected) ScenicTeal else Color(0xFF1A3A4A)
    val hrs = result.durationMins / 60
    val mins = result.durationMins % 60
    val durationText = if (hrs > 0) "${hrs}h ${mins}m" else "${mins} min"

    // Score bar color
    val scoreColor = when {
        result.scenicScore >= 70 -> ScenicGreen
        result.scenicScore >= 45 -> ScenicGold
        else -> Color(0xFFEF4444)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = ScenicCardBg),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {

            // Header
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
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "SCENIC ROUTE AI",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = ScenicTeal,
                        letterSpacing = 1.sp
                    )
                }
                if (isSelected) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = ScenicTeal, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Scenic Score Badge
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Score ring
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0A1A28))
                        .border(3.dp, scoreColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "${result.scenicScore}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scoreColor
                        )
                        Text("/100", fontSize = 9.sp, color = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text("Scenic Score", fontSize = 11.sp, color = TextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        RouteStatItem("Distance", "${result.distanceKm} km", TextPrimary)
                        RouteStatItem("ETA", durationText, TextPrimary)
                    }
                    if (result.detourPercent > 0.5) {
                        Text(
                            "+${result.detourPercent}% vs fastest",
                            fontSize = 10.sp,
                            color = TextSecondary.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // "Why this route?" section
            if (result.scenicReasons.isNotEmpty()) {
                Text(
                    "Why this route?",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ScenicTeal
                )
                Spacer(modifier = Modifier.height(6.dp))
                result.scenicReasons.take(5).forEach { reason ->
                    Text(
                        "  $reason",
                        fontSize = 12.sp,
                        color = TextPrimary.copy(alpha = 0.85f),
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun RouteStatItem(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 10.sp, color = TextSecondary)
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}
