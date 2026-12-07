package com.example.motonav.ui.screens.fuel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.motonav.navigation.Screen
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.BorderColor
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.CardBorderColor
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.ErrorRed
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.MotoCardBackground
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.MotoDarkBackground
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.MotoDarkBlueSurface
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.MotoOrange
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.MotoSurfaceVariant
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.TextPrimary
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.TextSecondary
import com.example.motonav.viewmodel.FuelViewModel

@Composable
fun FuelCostResultsScreen(
    navController: NavController,
    viewModel: FuelViewModel
) {
    val state by viewModel.uiState.collectAsState()
    val est = state.estimate

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MotoDarkBackground)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.navigateUp() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Fuel Cost Summary", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Big summary card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, CardBorderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "ESTIMATED ONE-WAY COST", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CurrencyRupee, contentDescription = null, tint = MotoOrange, modifier = Modifier.height(36.dp))
                    Text(
                        text = String.format("%.1f", est?.oneWayCostInr ?: 0.0),
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        color = MotoOrange
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ResultBox("Round Trip Cost", "₹${String.format("%.1f", est?.roundTripCostInr ?: 0.0)}")
                    ResultBox("Fuel Required", "${String.format("%.1f", est?.fuelRequiredLitres ?: 0.0)} L")
                    ResultBox("Price / Litre", "₹${est?.pricePerLitreInr ?: 102.5}")
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // SMART AI RANGE & PIT-STOP ANALYSIS CARD
        state.smartRange?.let { smart ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, CardBorderColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MotoOrange,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Text(
                                text = "SMART AI RANGE & PIT-STOP",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MotoOrange
                            )
                        }
                        Text(
                            text = smart.aiEfficiencyRating,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "Safe Reachable Range", fontSize = 12.sp, color = TextSecondary)
                            Text(
                                text = "${smart.predictedSafeRangeKm} km",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MotoOrange
                            )
                            Text(text = "excludes 1.5L reserve buffer", fontSize = 10.sp, color = TextSecondary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = "Current Usable Fuel", fontSize = 12.sp, color = TextSecondary)
                            Text(
                                text = "${smart.currentFuelLitres} L",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(text = "${smart.fuelLevelPercent}% of ${state.selectedBike?.fuelTankCapacityLitres ?: 15.0}L tank", fontSize = 10.sp, color = TextSecondary)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Drag Penalty Breakdown Tags
                    Text(text = "Real-World Efficiency Telemetry", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = MotoSurfaceVariant),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CardBorderColor)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Air, contentDescription = null, tint = MotoOrange, modifier = Modifier.padding(end = 4.dp).size(14.dp))
                                    Text("Wind Drag", fontSize = 10.sp, color = TextSecondary)
                                }
                                Text("-${smart.headwindImpactPercent}%", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (smart.headwindImpactPercent > 8) ErrorRed else TextPrimary)
                            }
                        }

                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = MotoSurfaceVariant),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CardBorderColor)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Speed, contentDescription = null, tint = MotoOrange, modifier = Modifier.padding(end = 4.dp).size(14.dp))
                                    Text("Speed Aero", fontSize = 10.sp, color = TextSecondary)
                                }
                                Text("-${smart.speedDragImpactPercent}%", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (smart.speedDragImpactPercent > 15) ErrorRed else TextPrimary)
                            }
                        }

                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = MotoSurfaceVariant),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CardBorderColor)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.LocalGasStation, contentDescription = null, tint = MotoOrange, modifier = Modifier.padding(end = 4.dp).size(14.dp))
                                    Text("Adjusted", fontSize = 10.sp, color = TextSecondary)
                                }
                                Text("${smart.adjustedMileageKmpl} km/l", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MotoOrange)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Pit-stop Recommendation or Safe Status
                    if (smart.requiresFuelStop) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MotoDarkBlueSurface),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = ErrorRed, modifier = Modifier.padding(end = 6.dp))
                                    Text(
                                        text = "RECOMMENDED PIT-STOP",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ErrorRed
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Plan fuel stop around km ${smart.recommendedPitStopKm?.toInt()} before entering reserve buffer.",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ErrorRed
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // Actionable AI Advice
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MotoSurfaceVariant),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CardBorderColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MotoOrange, modifier = Modifier.padding(end = 8.dp, top = 2.dp))
                            Text(
                                text = smart.aiRiderAdvice,
                                fontSize = 12.sp,
                                color = TextPrimary,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { navController.navigate(Screen.FuelStations.route) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MotoCardBackground),
                        border = BorderStroke(1.dp, CardBorderColor),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.LocalGasStation, contentDescription = null, tint = MotoOrange, modifier = Modifier.padding(end = 6.dp))
                        Text(text = "View Fuel Stations Along Highway", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(text = "Trip Fuel Estimate", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, CardBorderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "Standard Road Route", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(text = "Practical road navigation", fontSize = 12.sp, color = TextSecondary)
                }
                Text(text = "₹${state.fastestRouteCostInr}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MotoOrange)
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = { navController.navigate(Screen.Map.route) },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .motoLightGlow(RoundedCornerShape(14.dp)),
            colors = ButtonDefaults.buttonColors(containerColor = MotoOrange),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.Navigation, contentDescription = null, tint = MotoOnAccent)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Open Map & Start Navigation", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MotoOnAccent)
        }
    }
}

@Composable
private fun ResultBox(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, fontSize = 11.sp, color = TextSecondary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
    }
}
