package com.example.motonav.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.motonav.di.AppModule
import com.example.motonav.ui.screens.auth.LoginScreen
import com.example.motonav.ui.screens.auth.SignUpScreen
import com.example.motonav.ui.screens.bike.AddEditBikeScreen
import com.example.motonav.ui.screens.bike.BikeGarageScreen
import com.example.motonav.ui.screens.explore.ExploreScreen
import com.example.motonav.ui.screens.fuel.FuelCalculatorScreen
import com.example.motonav.ui.screens.fuel.FuelCostResultsScreen
import com.example.motonav.ui.screens.fuel.FuelStationsScreen
import com.example.motonav.ui.screens.home.HomeScreen
import com.example.motonav.ui.screens.map.MapScreen
import com.example.motonav.ui.screens.navigation.ActiveNavigationScreen
import com.example.motonav.ui.screens.navigation.NavigationDetailsScreen
import com.example.motonav.ui.screens.onboarding.OnboardingScreen
import com.example.motonav.ui.screens.permissions.PermissionsScreen
import com.example.motonav.ui.screens.profile.RiderProfileScreen
import com.example.motonav.ui.screens.rides.MyRidesScreen
import com.example.motonav.ui.screens.route.FastestRouteDetailsScreen
import com.example.motonav.ui.screens.route.LocationSelectionScreen
import com.example.motonav.ui.screens.route.PreRideSummaryScreen
import com.example.motonav.ui.screens.route.RouteComparisonScreen
import com.example.motonav.ui.screens.route.RouteStopsScreen
import com.example.motonav.ui.screens.route.ScenicRouteScreen
import com.example.motonav.ui.screens.saved.SavedPlacesScreen
import com.example.motonav.ui.screens.search.DestinationSearchScreen
import com.example.motonav.ui.screens.settings.SettingsScreen
import com.example.motonav.ui.screens.splash.SplashScreen
import com.example.motonav.ui.screens.weather.WeatherScreen
import com.example.motonav.ui.screens.welcome.WelcomeScreen
import com.example.motonav.ui.theme.MotoDarkBackground

@Composable
fun AppNavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Splash.route
) {
    val authViewModel = AppModule.provideAuthViewModel()
    val homeViewModel = AppModule.provideHomeViewModel()
    val routeViewModel = AppModule.provideRouteViewModel()
    val navigationViewModel = AppModule.provideNavigationViewModel()
    val fuelViewModel = AppModule.provideFuelViewModel()
    val exploreViewModel = AppModule.provideExploreViewModel()
    val ridesViewModel = AppModule.provideRidesViewModel()
    val profileViewModel = AppModule.provideProfileViewModel()
    val weatherViewModel = AppModule.provideWeatherViewModel()
    val mapViewModel = AppModule.provideMapViewModel()
    val aiCopilotViewModel = AppModule.provideAiCopilotViewModel()
    val scenicRouteViewModel = AppModule.scenicRouteViewModel

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MotoDarkBackground)
    ) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing)) +
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        initialOffset = { offset -> offset / 10 }
                    )
            },
            exitTransition = {
                fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing))
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing)) +
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        initialOffset = { offset -> offset / 10 }
                    )
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing))
            }
        ) {
            // 1. Splash
            composable(Screen.Splash.route) {
                SplashScreen(navController = navController)
            }

            // 2. Welcome
            composable(Screen.Welcome.route) {
                WelcomeScreen(navController = navController)
            }

            // 3. Onboarding
            composable(Screen.Onboarding.route) {
                OnboardingScreen(navController = navController)
            }

            // 4. SignUp
            composable(Screen.SignUp.route) {
                SignUpScreen(navController = navController, viewModel = authViewModel)
            }

            // 5. Login
            composable(Screen.Login.route) {
                LoginScreen(navController = navController, viewModel = authViewModel)
            }

            // 6. Permissions
            composable(Screen.Permissions.route) {
                PermissionsScreen(navController = navController)
            }

            // 7. Home
            composable(Screen.Home.route) {
                HomeScreen(
                    navController = navController,
                    viewModel = homeViewModel,
                    weatherViewModel = weatherViewModel
                )
            }

            // 8. Map
            composable(Screen.Map.route) {
                MapScreen(navController = navController, mapViewModel = mapViewModel)
            }

            // 9. Destination Search
            composable(Screen.DestinationSearch.route) {
                DestinationSearchScreen(navController = navController, mapViewModel = mapViewModel)
            }

            // 10. Location Selection
            composable(Screen.LocationSelection.route) {
                LocationSelectionScreen(navController = navController, viewModel = routeViewModel)
            }

            // 11. Route Comparison
            composable(Screen.RouteComparison.route) {
                RouteComparisonScreen(navController = navController, viewModel = routeViewModel)
            }

            // 12. Fastest Route Details
            composable(Screen.FastestRouteDetails.route) {
                FastestRouteDetailsScreen(navController = navController, viewModel = routeViewModel)
            }

            // 13. Route Stops
            composable(Screen.RouteStops.route) {
                RouteStopsScreen(navController = navController, viewModel = routeViewModel)
            }

            // 14. Pre Ride Summary
            composable(Screen.PreRideSummary.route) {
                PreRideSummaryScreen(navController = navController, viewModel = routeViewModel)
            }

            // 15. Active Navigation
            composable(Screen.ActiveNavigation.route) {
                ActiveNavigationScreen(navController = navController, viewModel = navigationViewModel)
            }

            // 16. Navigation Details
            composable(Screen.NavigationDetails.route) {
                NavigationDetailsScreen(navController = navController)
            }

            // 17. Fuel Stations
            composable(Screen.FuelStations.route) {
                FuelStationsScreen(navController = navController, viewModel = fuelViewModel)
            }

            // 18. Fuel Calculator
            composable(Screen.FuelCalculator.route) {
                FuelCalculatorScreen(navController = navController, viewModel = fuelViewModel)
            }

            // 19. Fuel Cost Results
            composable(Screen.FuelCostResults.route) {
                FuelCostResultsScreen(navController = navController, viewModel = fuelViewModel)
            }

            // 20. Bike Garage
            composable(Screen.BikeGarage.route) {
                BikeGarageScreen(navController = navController, viewModel = profileViewModel)
            }

            // 20b. Add / Edit Bike
            composable(Screen.AddEditBike.route) {
                AddEditBikeScreen(navController = navController, viewModel = profileViewModel)
            }

            // 21. Explore
            composable(Screen.Explore.route) {
                ExploreScreen(navController = navController, viewModel = exploreViewModel)
            }

            // 22. Saved Places
            composable(Screen.SavedPlaces.route) {
                SavedPlacesScreen(navController = navController, viewModel = exploreViewModel)
            }

            // 23. My Rides
            composable(Screen.MyRides.route) {
                MyRidesScreen(navController = navController, viewModel = ridesViewModel)
            }

            // 24. Rider Profile
            composable(Screen.RiderProfile.route) {
                RiderProfileScreen(
                    navController = navController,
                    profileViewModel = profileViewModel,
                    authViewModel = authViewModel
                )
            }

            // 25. Weather (10-Day Forecast)
            composable(Screen.Weather.route) {
                WeatherScreen(navController = navController, viewModel = weatherViewModel)
            }

            // 26. Settings
            composable(Screen.Settings.route) {
                SettingsScreen(navController = navController, authViewModel = authViewModel)
            }

            // 27. AI Copilot
            composable(Screen.AiCopilot.route) {
                com.example.motonav.ui.screens.copilot.AiCopilotScreen(
                    navController = navController,
                    viewModel = aiCopilotViewModel
                )
            }

            // 28. Scenic Route AI
            composable(Screen.ScenicRoute.route) {
                ScenicRouteScreen(
                    navController = navController,
                    scenicViewModel = scenicRouteViewModel
                )
            }
        }

        BottomNavigationBar(
            navController = navController,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
