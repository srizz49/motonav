package com.example.motonav.ui.screens.fuel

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.motonav.navigation.Screen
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
fun FuelCalculatorScreen(
    navController: NavController,
    viewModel: FuelViewModel
) {
    val state by viewModel.uiState.collectAsState()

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
            Text(text = "Fuel & Trip Calculator", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        }

        Spacer(modifier = Modifier.height(16.dp))

        state.errorMessage?.let { err ->
            Text(text = err, color = ErrorRed, fontSize = 14.sp, modifier = Modifier.padding(bottom = 12.dp))
        }

        // Selected Motorcycle Card
        Text(text = "Select Motorcycle", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { navController.navigate(Screen.BikeGarage.route) },
            colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, CardBorderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.TwoWheeler, contentDescription = null, tint = MotoOrange)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.selectedBike?.let { "${it.make} ${it.model}" } ?: "No bike in Garage — Tap to add",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = state.selectedBike?.let {
                            "Mileage: ${it.mileageKmpl} km/L • Tank: ${it.fuelTankCapacityLitres} L • ${it.engineCc} cc"
                        } ?: "Fuel Efficiency: ${state.mileageInput} km/l",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
                Text(text = if (state.availableBikes.isEmpty()) "Add ➔" else "Garage ➔", fontSize = 12.sp, color = MotoOrange)
            }
        }

        if (state.availableBikes.size > 1) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.availableBikes.take(3).forEach { bike ->
                    val isSelected = state.selectedBike?.id == bike.id
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.selectBike(bike) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MotoOrange.copy(alpha = 0.2f) else MotoCardBackground
                        ),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isSelected) MotoOrange else CardBorderColor)
                    ) {
                        Text(
                            text = bike.model,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MotoOrange else TextSecondary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Distance Input
        OutlinedTextField(
            value = state.distanceInput,
            onValueChange = { viewModel.onDistanceChanged(it) },
            label = { Text("Trip Distance (km)", color = TextSecondary) },
            leadingIcon = { Icon(Icons.Default.Navigation, contentDescription = null, tint = MotoOrange) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MotoCardBackground,
                unfocusedContainerColor = MotoCardBackground,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Mileage Input
        OutlinedTextField(
            value = state.mileageInput,
            onValueChange = { viewModel.onMileageChanged(it) },
            label = { Text("Bike Mileage (km/l)", color = TextSecondary) },
            leadingIcon = { Icon(Icons.Default.Speed, contentDescription = null, tint = MotoOrange) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MotoCardBackground,
                unfocusedContainerColor = MotoCardBackground,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Petrol Price Input
        OutlinedTextField(
            value = state.priceInput,
            onValueChange = { viewModel.onPriceChanged(it) },
            label = { Text("Petrol Price (INR / Litre)", color = TextSecondary) },
            leadingIcon = { Icon(Icons.Default.CurrencyRupee, contentDescription = null, tint = MotoOrange) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MotoCardBackground,
                unfocusedContainerColor = MotoCardBackground,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // SMART AI RANGE PREDICTOR & REAL-WORLD FACTORS CARD
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, CardBorderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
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
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MotoOrange
                        )
                    }
                    Text(
                        text = state.aiEfficiencyRating,
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Current Fuel Tank Level Slider
                val currentLiters = ((state.selectedBike?.fuelTankCapacityLitres ?: 15.0) * state.fuelTankPercent / 100f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Current Tank Level", fontSize = 12.sp, color = TextSecondary)
                    Text(
                        text = "${state.fuelTankPercent.toInt()}% (${"%.1f".format(currentLiters)} L)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MotoOrange
                    )
                }
                Slider(
                    value = state.fuelTankPercent,
                    onValueChange = { viewModel.onFuelTankPercentChanged(it) },
                    valueRange = 10f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = MotoOrange,
                        activeTrackColor = MotoOrange,
                        inactiveTrackColor = MotoSurfaceVariant
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Cruising Speed Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Planned Cruise Speed", fontSize = 12.sp, color = TextSecondary)
                    Text(
                        text = "${state.cruiseSpeedKmh.toInt()} km/h",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                Slider(
                    value = state.cruiseSpeedKmh,
                    onValueChange = { viewModel.onCruiseSpeedChanged(it) },
                    valueRange = 40f..120f,
                    colors = SliderDefaults.colors(
                        thumbColor = MotoOrange,
                        activeTrackColor = MotoOrange,
                        inactiveTrackColor = MotoSurfaceVariant
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Environmental & Bike Telemetry Badges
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
                                Text("Live Wind", fontSize = 10.sp, color = TextSecondary)
                            }
                            Text("${state.liveHeadwindKmh.toInt()} km/h", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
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
                                Icon(Icons.Default.TwoWheeler, contentDescription = null, tint = MotoOrange, modifier = Modifier.padding(end = 4.dp).size(14.dp))
                                Text("Engine CC", fontSize = 10.sp, color = TextSecondary)
                            }
                            Text("${state.selectedBike?.engineCc ?: 350} cc", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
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
                                Text("Effective", fontSize = 10.sp, color = TextSecondary)
                            }
                            Text("${state.smartRange?.adjustedMileageKmpl ?: state.mileageInput} km/l", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MotoOrange)
                        }
                    }
                }

                state.smartRange?.let { smart ->
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = "Safe Reachable Range", fontSize = 11.sp, color = TextSecondary)
                            Text(
                                text = "${smart.predictedSafeRangeKm} km",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MotoOrange
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = "Total Tank Max", fontSize = 11.sp, color = TextSecondary)
                            Text(
                                text = "${smart.maxTheoreticalRangeKm} km",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                    }

                    if (smart.requiresFuelStop) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MotoDarkBlueSurface),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = ErrorRed, modifier = Modifier.padding(end = 8.dp))
                                Text(
                                    text = "Trip exceeds safe fuel! Refuel by km ${smart.recommendedPitStopKm?.toInt() ?: "halfway"}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ErrorRed
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = {
                viewModel.calculateFuel()
                navController.navigate(Screen.FuelCostResults.route)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .motoLightGlow(RoundedCornerShape(14.dp)),
            colors = ButtonDefaults.buttonColors(containerColor = MotoOrange),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.LocalGasStation, contentDescription = null, tint = MotoOnAccent)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Calculate Fuel Expense", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MotoOnAccent)
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = { navController.navigate(Screen.FuelStations.route) },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MotoCardBackground),
            border = BorderStroke(1.dp, CardBorderColor),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(text = "Find Fuel Stations Nearby", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        }
    }
}
