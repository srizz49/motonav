package com.example.motonav.ui.screens.map

import android.preference.PreferenceManager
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CompassCalibration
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import com.example.motonav.navigation.Screen
import com.example.motonav.ui.theme.BorderColor
import com.example.motonav.ui.theme.ErrorRed
import com.example.motonav.ui.theme.FastestBlue
import com.example.motonav.ui.theme.MotoCardBackground
import com.example.motonav.ui.theme.MotoDarkBackground
import com.example.motonav.ui.theme.MotoOrange
import com.example.motonav.ui.theme.TextPrimary
import com.example.motonav.ui.theme.TextSecondary
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView

@Composable
fun MapScreen(navController: NavController) {
    val context = LocalContext.current
    var selectedRouteType by remember { mutableStateOf("FASTEST") }
    var showReportDialog by remember { mutableStateOf(false) }
    var selectedHazardType by remember { mutableStateOf("Pothole") }
    var hazardDescription by remember { mutableStateOf("") }
    var reportedHazards by remember { mutableStateOf(listOf("Pothole 🕳️ at Km 34")) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MotoDarkBackground)
    ) {
        // Real OpenStreetMap Canvas Layer
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                Configuration.getInstance().load(ctx, PreferenceManager.getDefaultSharedPreferences(ctx))
                Configuration.getInstance().userAgentValue = "MotoNav-AndroidApp/1.0"

                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    controller.setZoom(13.0)
                    controller.setCenter(GeoPoint(18.5204, 73.8567)) // Pune / Western Ghats
                }
            }
        )

        // Top Floating Search Bar (🔍 Search destination)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.TopCenter)
                .clickable { navController.navigate(Screen.DestinationSearch.route) },
            colors = CardDefaults.cardColors(containerColor = MotoCardBackground.copy(alpha = 0.95f)),
            border = BorderStroke(1.dp, BorderColor),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, contentDescription = "Search", tint = MotoOrange)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Search destination on OpenStreetMap...", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "From: Current Location (GPS)", color = TextSecondary, fontSize = 12.sp)
                Text(text = "To: Yercaud Hill Station", color = MotoOrange, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Map Control Buttons & Report Hazard Button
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

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MotoCardBackground, shape = CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = {}) { Icon(Icons.Default.Add, contentDescription = "Zoom In", tint = TextPrimary) }
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MotoCardBackground, shape = CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = {}) { Icon(Icons.Default.Remove, contentDescription = "Zoom Out", tint = TextPrimary) }
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MotoOrange, shape = CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = {}) { Icon(Icons.Default.MyLocation, contentDescription = "Recenter", tint = Color.White) }
            }
        }

        // Bottom Cards Layer (⚡ FASTEST ROUTE & NAVIGATION)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.BottomCenter)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ⚡ FASTEST OSRM ROUTE CARD
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedRouteType = "FASTEST" },
                colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
                border = BorderStroke(1.dp, BorderColor),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .padding(14.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = MotoOrange, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "⚡ FASTEST ROUTE (OSRM)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "42 km • 58 mins", fontSize = 13.sp, color = TextSecondary)
                        Text(text = "₹110 estimated fuel cost", fontSize = 12.sp, color = MotoOrange, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = {
                            selectedRouteType = "FASTEST"
                            navController.navigate(Screen.ActiveNavigation.route)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MotoOrange),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Start", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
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
                        Text("Current GPS Lat: 18.5204 / Long: 73.8567", fontSize = 12.sp, color = TextSecondary)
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
                            reportedHazards = reportedHazards + "$selectedHazardType ⚠️: ${hazardDescription.ifBlank { "Reported" }}"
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
