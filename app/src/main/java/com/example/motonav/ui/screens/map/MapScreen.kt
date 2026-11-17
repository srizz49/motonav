package com.example.motonav.ui.screens.map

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
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terrain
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.motonav.navigation.Screen
import com.example.motonav.ui.theme.ErrorRed
import com.example.motonav.ui.theme.FastestBlue
import com.example.motonav.ui.theme.MotoCardBackground
import com.example.motonav.ui.theme.MotoDarkBackground
import com.example.motonav.ui.theme.MotoOrange
import com.example.motonav.ui.theme.MotoSurfaceVariant
import com.example.motonav.ui.theme.ScenicGreen
import com.example.motonav.ui.theme.TextPrimary
import com.example.motonav.ui.theme.TextSecondary

@Composable
fun MapScreen(navController: NavController) {
    var selectedRouteType by remember { mutableStateOf("SCENIC") }
    var showReportDialog by remember { mutableStateOf(false) }
    var selectedHazardType by remember { mutableStateOf("Pothole") }
    var hazardDescription by remember { mutableStateOf("") }
    var reportedHazards by remember { mutableStateOf(listOf("Pothole 🕳️ at Km 34", "Construction 🚧 at Ghat Section")) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MotoDarkBackground)
    ) {
        // Real Vector Map Canvas Layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MotoSurfaceVariant)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.CompassCalibration,
                    contentDescription = null,
                    tint = MotoOrange.copy(alpha = 0.3f),
                    modifier = Modifier.size(130.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "REAL VECTOR MAP CANVAS",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "OpenStreetMap Active • Lat 18.52 / Long 73.85",
                    fontSize = 12.sp,
                    color = TextSecondary.copy(alpha = 0.7f)
                )
            }

            // Start Location Pin (📍 Start)
            Box(
                modifier = Modifier
                    .padding(top = 180.dp, start = 40.dp)
                    .background(MotoOrange, shape = RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MyLocation, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("📍 Start (Current Location)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }
            }

            // Fastest Route Line Indicator (━━━━━━ Fastest)
            Box(
                modifier = Modifier
                    .padding(top = 250.dp, start = 90.dp)
                    .background(FastestBlue.copy(alpha = if (selectedRouteType == "FASTEST") 1f else 0.5f), shape = RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .clickable { selectedRouteType = "FASTEST" }
            ) {
                Text("━━━━━━ ⚡ Fastest Route Line", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            }

            // Hazard Pins on Map
            Box(
                modifier = Modifier
                    .padding(top = 290.dp, start = 60.dp)
                    .background(ErrorRed, shape = RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("⚠️ Pothole Ahead", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }
            }

            // Scenic Route Line Indicator (━━━━━━ Scenic)
            Box(
                modifier = Modifier
                    .padding(top = 330.dp, start = 120.dp)
                    .background(ScenicGreen.copy(alpha = if (selectedRouteType == "SCENIC") 1f else 0.5f), shape = RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .clickable { selectedRouteType = "SCENIC" }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Terrain, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("━━━━━━ 🌄 Scenic Route (92/100)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }
            }

            // Destination Pin (📍 Destination)
            Box(
                modifier = Modifier
                    .padding(top = 390.dp, end = 40.dp)
                    .align(Alignment.TopEnd)
                    .background(MotoOrange, shape = RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("📍 Destination (Yercaud)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }
            }
        }

        // Top Floating Search Bar (🔍 Where do you want to go?)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.TopCenter)
                .clickable { navController.navigate(Screen.DestinationSearch.route) },
            colors = CardDefaults.cardColors(containerColor = MotoCardBackground.copy(alpha = 0.95f)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, contentDescription = "Search", tint = MotoOrange)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Where do you want to go?", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "From: Current Location", color = TextSecondary, fontSize = 12.sp)
                Text(text = "To: Yercaud", color = MotoOrange, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
                Icon(Icons.Default.Warning, contentDescription = "Report Hazard", tint = TextPrimary, modifier = Modifier.size(24.dp))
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
                IconButton(onClick = {}) { Icon(Icons.Default.MyLocation, contentDescription = "Recenter", tint = TextPrimary) }
            }
        }

        // Bottom Cards Layer (⚡ FASTEST & 🌄 SCENIC)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.BottomCenter)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ⚡ FASTEST ROUTE CARD
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedRouteType = "FASTEST" },
                colors = CardDefaults.cardColors(
                    containerColor = if (selectedRouteType == "FASTEST") MotoCardBackground else MotoCardBackground.copy(alpha = 0.7f)
                ),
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
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = FastestBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "⚡ FASTEST", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "220 km • 4h 30m", fontSize = 13.sp, color = TextSecondary)
                        Text(text = "₹620 estimated fuel cost", fontSize = 12.sp, color = MotoOrange)
                    }

                    Button(
                        onClick = {
                            selectedRouteType = "FASTEST"
                            navController.navigate(Screen.PreRideSummary.route)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedRouteType == "FASTEST") MotoOrange else MotoCardBackground
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Select", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                }
            }

            // 🌄 SCENIC ROUTE CARD
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedRouteType = "SCENIC" },
                colors = CardDefaults.cardColors(
                    containerColor = if (selectedRouteType == "SCENIC") MotoCardBackground else MotoCardBackground.copy(alpha = 0.7f)
                ),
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
                            Icon(Icons.Default.Landscape, contentDescription = null, tint = ScenicGreen, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "🌄 SCENIC", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "245 km • 5h 15m", fontSize = 13.sp, color = TextSecondary)
                        Text(text = "Scenic Score: 92/100 🏔️", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ScenicGreen)
                        Text(text = "₹700 estimated fuel cost", fontSize = 12.sp, color = MotoOrange)
                    }

                    Button(
                        onClick = {
                            selectedRouteType = "SCENIC"
                            navController.navigate(Screen.PreRideSummary.route)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedRouteType == "SCENIC") MotoOrange else MotoCardBackground
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Select", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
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
                        Text("Submit Hazard Report", color = TextPrimary, fontWeight = FontWeight.Bold)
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
