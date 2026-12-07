package com.example.motonav.ui.screens.home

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
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.motonav.ui.theme.CardBorderColor
import com.example.motonav.ui.theme.MotoCardBackground
import com.example.motonav.ui.theme.MotoDarkBackground
import com.example.motonav.ui.theme.MotoDarkGreyElevated
import com.example.motonav.ui.theme.MotoLightGreyBright
import com.example.motonav.ui.theme.MotoLightGreyGlow
import com.example.motonav.ui.theme.MotoOnAccent
import com.example.motonav.ui.theme.MotoSurfaceVariant
import com.example.motonav.ui.theme.MotoThemeState
import com.example.motonav.ui.theme.TextPrimary
import com.example.motonav.ui.theme.TextSecondary
import com.example.motonav.ui.theme.motoLightGlow
import com.example.motonav.viewmodel.HomeViewModel
import com.example.motonav.viewmodel.WeatherViewModel
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel,
    weatherViewModel: WeatherViewModel = AppModule.weatherViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = MotoThemeState.isDarkMode

    LaunchedEffect(Unit) {
        weatherViewModel.initLocation(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MotoDarkBackground)
            .verticalScroll(rememberScrollState())
    ) {
        // 1. HERO HEADER WITH DARK/LIGHT TOGGLE & NOTIFICATION / PROFILE SHORTCUTS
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

            // Monochrome fade overlay into current theme canvas
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                MotoDarkBackground.copy(alpha = 0.85f),
                                MotoDarkBackground
                            )
                        )
                    )
            )

            // Quick Dark / Light mode pill toggle (top-right, left of bell)
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 12.dp, end = 110.dp)
                    .motoLightGlow(RoundedCornerShape(20.dp), elevation = 8.dp)
                    .clickable {
                        val next = !isDark
                        MotoThemeState.isDarkMode = next
                        scope.launch {
                            AppModule.dataStoreManagerInstance.setDarkMode(next)
                        }
                    },
                shape = RoundedCornerShape(20.dp),
                color = MotoCardBackground.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, CardBorderColor)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isDark) Icons.Default.DarkMode else Icons.Default.LightMode,
                        contentDescription = "Toggle Theme",
                        tint = MotoLightGreyGlow,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isDark) "Dark" else "Light",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }
            }

            // Top-right notification bell click target
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 8.dp, end = 62.dp)
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MotoCardBackground.copy(alpha = 0.85f))
                    .border(1.dp, CardBorderColor, CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        navController.navigate(Screen.Weather.route)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = "Weather & Alerts",
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Top-right profile avatar click target
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 8.dp, end = 12.dp)
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MotoCardBackground.copy(alpha = 0.85f))
                    .border(1.dp, CardBorderColor, CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        navController.navigate(Screen.RiderProfile.route)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Rider Profile",
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // 2. PILL SEARCH BAR WITH GLOWING LIGHT GREY ACTION BUTTON
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .height(48.dp)
                .motoLightGlow(RoundedCornerShape(24.dp), elevation = 10.dp)
                .clickable {
                    navController.navigate(Screen.DestinationSearch.route)
                },
            shape = RoundedCornerShape(24.dp),
            color = MotoCardBackground,
            border = BorderStroke(1.dp, CardBorderColor)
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
                    tint = TextSecondary,
                    modifier = Modifier.size(19.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = "Search for destination...",
                    color = TextSecondary,
                    fontSize = 13.5.sp,
                    modifier = Modifier.weight(1f)
                )

                // Glowing Light Grey circular action button
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .motoLightGlow(CircleShape, elevation = 10.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(MotoLightGreyGlow, MotoLightGreyBright)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Navigate",
                        tint = MotoOnAccent,
                        modifier = Modifier
                            .size(16.dp)
                            .rotate(-30f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2B. PRIMARY FEATURE CARD: SCENIC ROUTE AI (Dark Grey + Glowing Light Grey)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .motoLightGlow(RoundedCornerShape(20.dp), elevation = 14.dp)
                .clickable { navController.navigate(Screen.ScenicRoute.route) },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MotoCardBackground),
            border = BorderStroke(1.2.dp, CardBorderColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(MotoSurfaceVariant, MotoCardBackground)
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
                                    .motoLightGlow(CircleShape, elevation = 8.dp)
                                    .clip(CircleShape)
                                    .background(MotoLightGreyGlow.copy(alpha = 0.16f))
                                    .border(1.dp, MotoLightGreyGlow, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MotoLightGreyGlow,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "SCENIC ROUTE AI",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary,
                                letterSpacing = 1.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MotoLightGreyGlow.copy(alpha = 0.18f))
                                .border(0.8.dp, CardBorderColor, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "MAIN FEATURE",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MotoLightGreyGlow
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Discover beautiful motorcycle routes with curves & natural scenery",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Nature", fontSize = 11.sp, color = TextPrimary.copy(alpha = 0.85f))
                            Text("•", fontSize = 11.sp, color = TextSecondary)
                            Text("Bends", fontSize = 11.sp, color = TextPrimary.copy(alpha = 0.85f))
                            Text("•", fontSize = 11.sp, color = TextSecondary)
                            Text("Hills", fontSize = 11.sp, color = TextPrimary.copy(alpha = 0.85f))
                        }

                        Box(
                            modifier = Modifier
                                .motoLightGlow(RoundedCornerShape(20.dp), elevation = 10.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(MotoLightGreyGlow, MotoLightGreyBright)
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "EXPLORE",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MotoOnAccent
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = MotoOnAccent,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3. 4-PILLAR FEATURE CARDS
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_card_fastest_route),
                    contentDescription = "Fastest Route",
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, CardBorderColor, RoundedCornerShape(18.dp))
                        .clickable { navController.navigate(Screen.RouteComparison.route) },
                    contentScale = ContentScale.FillWidth
                )

                Image(
                    painter = painterResource(id = R.drawable.img_card_fuel_ai),
                    contentDescription = "Fuel System AI",
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, CardBorderColor, RoundedCornerShape(18.dp))
                        .clickable { navController.navigate(Screen.FuelCalculator.route) },
                    contentScale = ContentScale.FillWidth
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_card_chatbot),
                    contentDescription = "Chat Bot",
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, CardBorderColor, RoundedCornerShape(18.dp))
                        .clickable { navController.navigate(Screen.AiCopilot.route) },
                    contentScale = ContentScale.FillWidth
                )

                Image(
                    painter = painterResource(id = R.drawable.img_card_my_trips),
                    contentDescription = "My Trips",
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, CardBorderColor, RoundedCornerShape(18.dp))
                        .clickable { navController.navigate(Screen.MyRides.route) },
                    contentScale = ContentScale.FillWidth
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 4. QUICK ACCESS SECTION
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                tint = MotoLightGreyGlow,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Quick Access",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "See all →",
                fontSize = 12.sp,
                color = TextSecondary,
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
            QuickAccessButton(
                icon = Icons.Default.LocalGasStation,
                iconTint = MotoLightGreyGlow,
                label = "Fuel Prices",
                gradient = listOf(MotoDarkGreyElevated, MotoCardBackground),
                borderColor = CardBorderColor,
                onClick = { navController.navigate(Screen.FuelStations.route) }
            )

            QuickAccessButton(
                icon = Icons.Default.TwoWheeler,
                iconTint = MotoLightGreyGlow,
                label = "My Garage",
                gradient = listOf(MotoDarkGreyElevated, MotoCardBackground),
                borderColor = CardBorderColor,
                onClick = { navController.navigate(Screen.BikeGarage.route) }
            )

            QuickAccessButton(
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                iconTint = MotoLightGreyGlow,
                label = "Trip Stats",
                gradient = listOf(MotoDarkGreyElevated, MotoCardBackground),
                borderColor = CardBorderColor,
                onClick = { navController.navigate(Screen.MyRides.route) }
            )

            QuickAccessButton(
                icon = Icons.Default.Settings,
                iconTint = MotoLightGreyGlow,
                label = "Settings",
                gradient = listOf(MotoDarkGreyElevated, MotoCardBackground),
                borderColor = CardBorderColor,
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
                .border(1.dp, CardBorderColor, RoundedCornerShape(20.dp))
                .clickable { navController.navigate(Screen.Map.route) },
            contentScale = ContentScale.FillWidth
        )

        Spacer(modifier = Modifier.height(130.dp))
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
                .motoLightGlow(CircleShape, elevation = 8.dp)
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
            color = TextSecondary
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
