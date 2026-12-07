package com.example.motonav.ui.screens.route

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.motonav.di.AppModule
import com.example.motonav.navigation.Screen
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.MotoCardBackground
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.MotoDarkBackground
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.MotoOrange
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.TextPrimary
import com.example.motonav.ui.theme.*
import com.example.motonav.ui.theme.TextSecondary
import com.example.motonav.viewmodel.RouteViewModel

@Composable
fun PreRideSummaryScreen(
    navController: NavController,
    viewModel: RouteViewModel
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val activeRoute = state.currentRoute
    val aiCopilotViewModel = remember { AppModule.aiCopilotViewModel }
    val aiState by aiCopilotViewModel.uiState.collectAsState()

    LaunchedEffect(activeRoute) {
        val dist = activeRoute?.distanceKm ?: 0.0
        val mins = activeRoute?.durationMinutes ?: 0
        val dest = activeRoute?.destinationName ?: state.selectedDestination
        if (dist > 0) {
            aiCopilotViewModel.initVoice(context)
            aiCopilotViewModel.generateRouteBriefing(
                distanceKm = dist,
                durationMins = mins,
                destinationName = dest
            )
        }
    }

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
            Text(text = "Pre-Ride Summary", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ROUTE OVERVIEW",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MotoOrange
                    )
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MotoOrange)
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = activeRoute?.title ?: "Route to ${state.selectedDestination}",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Place, contentDescription = null, tint = MotoOrange)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(text = "From: Current Location (GPS)", fontSize = 14.sp, color = TextPrimary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Place, contentDescription = null, tint = MotoOrange)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(text = "To: ${activeRoute?.destinationName ?: state.selectedDestination}", fontSize = 14.sp, color = TextPrimary)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(text = "Ride Metrics", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = MotoOrange)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Duration", fontSize = 12.sp, color = TextSecondary)
                    val mins = activeRoute?.durationMinutes ?: 0
                    val hrs = mins / 60
                    val rem = mins % 60
                    Text(
                        text = if (hrs > 0) "${hrs}h ${rem}m" else "${rem} min",
                        fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary
                    )
                }
            }

            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Icon(Icons.Default.TwoWheeler, contentDescription = null, tint = MotoOrange)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Distance", fontSize = 12.sp, color = TextSecondary)
                    Text(text = "${activeRoute?.distanceKm ?: 0.0} km", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }
            }

            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Icon(Icons.Default.LocalGasStation, contentDescription = null, tint = MotoOrange)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Est. Fuel", fontSize = 12.sp, color = TextSecondary)
                    val distKm = activeRoute?.distanceKm ?: 0.0
                    val litres = if (distKm > 0) "%.1f L".format(distKm / 30.0) else "--"
                    Text(text = litres, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // AI Route Safety & Riding Advisory Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
            shape = RoundedCornerShape(18.dp)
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
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "AI RIDER BRIEFING & SAFETY",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MotoOrange
                        )
                    }
                    if (aiState.routeBriefing.isNotBlank()) {
                        IconButton(onClick = { aiCopilotViewModel.speakBriefing() }) {
                            Icon(
                                Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Voice Readout",
                                tint = MotoOrange
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (aiState.isLoadingBriefing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = MotoOrange,
                            strokeWidth = 2.dp,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                        Text(
                            text = "Analyzing weather, highway conditions & rider tips...",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                    }
                } else if (aiState.routeBriefing.isNotBlank()) {
                    Text(
                        text = aiState.routeBriefing,
                        fontSize = 14.sp,
                        color = TextPrimary,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { navController.navigate(Screen.AiCopilot.route) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A2E39)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MotoOrange,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(
                            text = "Ask AI Copilot About This Route",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = { navController.navigate(Screen.ActiveNavigation.route) },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .motoLightGlow(RoundedCornerShape(14.dp)),
            colors = ButtonDefaults.buttonColors(containerColor = MotoOrange),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.Navigation, contentDescription = null, tint = MotoOnAccent)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Start Active Navigation", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MotoOnAccent)
        }
    }
}
