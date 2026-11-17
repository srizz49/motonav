package com.example.motonav.ui.screens.weather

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.motonav.ui.theme.BorderColor
import com.example.motonav.ui.theme.MotoCardBackground
import com.example.motonav.ui.theme.MotoDarkBackground
import com.example.motonav.ui.theme.MotoOrange
import com.example.motonav.ui.theme.MotoSurfaceVariant
import com.example.motonav.ui.theme.TextPrimary
import com.example.motonav.ui.theme.TextSecondary
import com.example.motonav.viewmodel.WeatherViewModel

@Composable
fun WeatherScreen(
    navController: NavController,
    viewModel: WeatherViewModel
) {
    val state by viewModel.uiState.collectAsState()
    val activeWeather = if (state.activeTab == "MY_LOCATION") state.myLocationWeather else state.destinationWeather

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MotoDarkBackground)
            .padding(16.dp)
    ) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { navController.navigateUp() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "10-Day Weather Forecast", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            }

            IconButton(onClick = { viewModel.refreshWeather() }) {
                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MotoOrange)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = MotoOrange)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Tab Selector (My Location vs Destination)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MotoSurfaceVariant, shape = RoundedCornerShape(12.dp))
                .padding(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(
                        color = if (state.activeTab == "MY_LOCATION") MotoOrange else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { viewModel.selectTab("MY_LOCATION") }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "📍 My Location",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.activeTab == "MY_LOCATION") Color.White else TextSecondary
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(
                        color = if (state.activeTab == "DESTINATION") MotoOrange else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { viewModel.selectTab("DESTINATION") }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "🏁 Destination",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.activeTab == "DESTINATION") Color.White else TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Current Weather Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
                    border = BorderStroke(1.dp, BorderColor),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MotoOrange, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = activeWeather.locationName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            }
                            Text(text = "Updated: ${activeWeather.lastUpdatedText}", fontSize = 11.sp, color = TextSecondary)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${activeWeather.currentTempC.toInt()}°C",
                                    fontSize = 42.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(text = activeWeather.condition, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MotoOrange)
                                Text(text = "Feels like ${activeWeather.feelsLikeTempC.toInt()}°C", fontSize = 12.sp, color = TextSecondary)
                            }

                            Icon(
                                imageVector = Icons.Default.WbSunny,
                                contentDescription = "Weather Icon",
                                tint = MotoOrange,
                                modifier = Modifier.size(64.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.WaterDrop, contentDescription = null, tint = MotoOrange, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Rain: ${activeWeather.rainProbabilityPercent}%", fontSize = 13.sp, color = TextPrimary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Air, contentDescription = null, tint = MotoOrange, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Wind: ${activeWeather.windSpeedKmh.toInt()} km/h", fontSize = 13.sp, color = TextPrimary)
                            }
                            Text(text = "Humidity: ${activeWeather.humidityPercent}%", fontSize = 13.sp, color = TextPrimary)
                        }
                    }
                }
            }

            // Rider Weather Alert Banners
            if (activeWeather.riderAlerts.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeWeather.riderAlerts.forEach { alert ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MotoSurfaceVariant, shape = RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Text(text = alert, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MotoOrange)
                            }
                        }
                    }
                }
            }

            // 10-Day Forecast Section Header
            item {
                Text(text = "10-Day Outlook", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            }

            // Daily Forecast Items
            items(activeWeather.dailyForecast) { day ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
                    border = BorderStroke(1.dp, BorderColor),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .padding(14.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.width(100.dp)) {
                            Text(text = day.dayName, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text(text = day.condition, fontSize = 11.sp, color = TextSecondary)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "🌧️ ${day.rainProbabilityPercent}%", fontSize = 12.sp, color = TextSecondary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(text = "💨 ${day.windSpeedKmh}km/h", fontSize = 12.sp, color = TextSecondary)
                        }

                        Text(
                            text = "${day.maxTempC}° / ${day.minTempC}°C",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MotoOrange
                        )
                    }
                }
            }
        }
    }
}
