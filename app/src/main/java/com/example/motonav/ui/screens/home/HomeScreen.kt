package com.example.motonav.ui.screens.home

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.motonav.R
import com.example.motonav.di.AppModule
import com.example.motonav.navigation.Screen
import com.example.motonav.viewmodel.HomeViewModel
import com.example.motonav.viewmodel.WeatherViewModel

@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel,
    weatherViewModel: WeatherViewModel = AppModule.weatherViewModel
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        weatherViewModel.initLocation(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B12)) // Deep night background matching reference
            .verticalScroll(rememberScrollState())
    ) {
        // 1. HERO HEADER WITH MOUNTAIN SCENERY, MOTONAV BRAND & NOTIFICATION / PROFILE SHORTCUTS
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(252.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_full_header),
                contentDescription = "Plan Smarter. Ride Better.",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillWidth
            )

            // Top-right notification bell click target
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 8.dp, end = 58.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        navController.navigate(Screen.Weather.route)
                    }
            )

            // Top-right profile avatar click target
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 8.dp, end = 12.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        navController.navigate(Screen.RiderProfile.route)
                    }
            )
        }

        // 2. PILL SEARCH BAR WITH BLUE NAVIGATION ARROW BUTTON
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .height(48.dp)
                .clickable {
                    navController.navigate(Screen.DestinationSearch.route)
                },
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF20B1322),
            border = BorderStroke(1.dp, Color(0xFF1E3554))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier.size(19.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = "Search for destination...",
                    color = Color(0xFF94A3B8),
                    fontSize = 13.5.sp,
                    modifier = Modifier.weight(1f)
                )

                // Glowing blue circular action button
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF2563EB), Color(0xFF38BDF8))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Navigate",
                        tint = Color.White,
                        modifier = Modifier
                            .size(16.dp)
                            .rotate(-30f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 2B. PRIMARY FEATURE CARD: SCENIC ROUTE AI
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clickable { navController.navigate(Screen.ScenicRoute.route) },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0C1D2E)),
            border = BorderStroke(1.dp, Color(0xFF0EA5E9))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF0C1D2E), Color(0xFF081524), Color(0xFF05101A))
                        )
                    )
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0EA5E9).copy(alpha = 0.2f))
                                    .border(1.dp, Color(0xFF0EA5E9), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color(0xFF0EA5E9),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "SCENIC ROUTE AI",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                letterSpacing = 1.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF0EA5E9).copy(alpha = 0.25f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "MAIN FEATURE",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0EA5E9)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Discover beautiful motorcycle routes with curves & natural scenery",
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8),
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("🌲 Nature", fontSize = 11.sp, color = Color(0xFFCBD5E1))
                            Text("•", fontSize = 11.sp, color = Color(0xFF64748B))
                            Text("🏍️ Bends", fontSize = 11.sp, color = Color(0xFFCBD5E1))
                            Text("•", fontSize = 11.sp, color = Color(0xFF64748B))
                            Text("⛰️ Hills", fontSize = 11.sp, color = Color(0xFFCBD5E1))
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "EXPLORE",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 3. 4-PILLAR FEATURE CARDS (2x2 Grid: Fastest Route, Fuel System AI, Chat Bot, My Trips)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 1: Fastest Route & Fuel System AI
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Card 1: Fastest Route
                Image(
                    painter = painterResource(id = R.drawable.img_card_fastest_route),
                    contentDescription = "Fastest Route",
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, Color(0xFF182842), RoundedCornerShape(18.dp))
                        .clickable { navController.navigate(Screen.RouteComparison.route) },
                    contentScale = ContentScale.FillWidth
                )

                // Card 2: Fuel System AI
                Image(
                    painter = painterResource(id = R.drawable.img_card_fuel_ai),
                    contentDescription = "Fuel System AI",
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, Color(0xFF182842), RoundedCornerShape(18.dp))
                        .clickable { navController.navigate(Screen.FuelCalculator.route) },
                    contentScale = ContentScale.FillWidth
                )
            }

            // Row 2: Chat Bot & My Trips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Card 3: Chat Bot
                Image(
                    painter = painterResource(id = R.drawable.img_card_chatbot),
                    contentDescription = "Chat Bot",
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, Color(0xFF182842), RoundedCornerShape(18.dp))
                        .clickable { navController.navigate(Screen.AiCopilot.route) },
                    contentScale = ContentScale.FillWidth
                )

                // Card 4: My Trips
                Image(
                    painter = painterResource(id = R.drawable.img_card_my_trips),
                    contentDescription = "My Trips",
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, Color(0xFF182842), RoundedCornerShape(18.dp))
                        .clickable { navController.navigate(Screen.MyRides.route) },
                    contentScale = ContentScale.FillWidth
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 4. QUICK ACCESS SECTION HEADER & 4 ROUNDED ACTION BUTTONS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                tint = Color(0xFF38BDF8),
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Quick Access",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "See all →",
                fontSize = 12.sp,
                color = Color(0xFF94A3B8),
                modifier = Modifier.clickable { navController.navigate(Screen.Explore.route) }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            // Button 1: Fuel Prices
            QuickAccessButton(
                icon = Icons.Default.LocalGasStation,
                iconTint = Color(0xFF38BDF8),
                label = "Fuel Prices",
                gradient = listOf(Color(0xFF14243A), Color(0xFF0B1422)),
                borderColor = Color(0xFF1D324E),
                onClick = { navController.navigate(Screen.FuelStations.route) }
            )

            // Button 2: My Garage
            QuickAccessButton(
                icon = Icons.Default.TwoWheeler,
                iconTint = Color(0xFF38BDF8),
                label = "My Garage",
                gradient = listOf(Color(0xFF14243A), Color(0xFF0B1422)),
                borderColor = Color(0xFF1D324E),
                onClick = { navController.navigate(Screen.BikeGarage.route) }
            )

            // Button 3: Trip Stats
            QuickAccessButton(
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                iconTint = Color(0xFF10B981),
                label = "Trip Stats",
                gradient = listOf(Color(0xFF102822), Color(0xFF0B1422)),
                borderColor = Color(0xFF17382B),
                onClick = { navController.navigate(Screen.MyRides.route) }
            )

            // Button 4: Settings
            QuickAccessButton(
                icon = Icons.Default.Settings,
                iconTint = Color(0xFF38BDF8),
                label = "Settings",
                gradient = listOf(Color(0xFF14243A), Color(0xFF0B1422)),
                borderColor = Color(0xFF1D324E),
                onClick = { navController.navigate(Screen.Settings.route) }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 5. BOTTOM ADVENTURE CALL-TO-ACTION CARD
        Image(
            painter = painterResource(id = R.drawable.img_card_adventure),
            contentDescription = "Your Next Adventure Awaits... Let Moto Nav guide you!",
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, Color(0xFF182842), RoundedCornerShape(20.dp))
                .clickable { navController.navigate(Screen.Map.route) },
            contentScale = ContentScale.FillWidth
        )

        Spacer(modifier = Modifier.height(130.dp)) // Extended space so content scrolls completely above floating bottom dock
    }
}

@Composable
private fun QuickAccessButton(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    gradient: List<Color>,
    borderColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
        ) { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(gradient))
                .border(1.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF94A3B8)
        )
    }
}

@Preview
@Composable
fun HomeScreenPreview() {
    val context = LocalContext.current
    AppModule.init(context.applicationContext)
    val navController = rememberNavController()
    HomeScreen(
        navController = navController,
        viewModel = AppModule.provideHomeViewModel()
    )
}
