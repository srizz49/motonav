package com.example.motonav.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String = "", val icon: ImageVector? = null) {
    object Splash : Screen("splash")
    object Welcome : Screen("welcome")
    object Onboarding : Screen("onboarding")
    object SignUp : Screen("signup")
    object Login : Screen("login")
    object Permissions : Screen("permissions")

    // Bottom bar screens matching reference UI
    object Home : Screen("home", "Home", Icons.Default.Home)
    object Explore : Screen("explore", "Search", Icons.Default.Search)
    object MyRides : Screen("my_rides", "Riders", Icons.Default.Groups)
    object Map : Screen("map", "Navigate", Icons.Default.Navigation)
    object RiderProfile : Screen("rider_profile", "Profile", Icons.Default.Person)

    // Maps & Routes
    object DestinationSearch : Screen("destination_search")
    object LocationSelection : Screen("location_selection")
    object RouteComparison : Screen("route_comparison")
    object FastestRouteDetails : Screen("fastest_route_details")
    object RouteStops : Screen("route_stops")
    object PreRideSummary : Screen("pre_ride_summary")

    // Active Navigation
    object ActiveNavigation : Screen("active_navigation")
    object NavigationDetails : Screen("navigation_details")

    // Fuel, Bike & Weather
    object FuelStations : Screen("fuel_stations")
    object FuelCalculator : Screen("fuel_calculator")
    object FuelCostResults : Screen("fuel_cost_results")
    object BikeGarage : Screen("bike_garage")
    object Weather : Screen("weather")

    object SavedPlaces : Screen("saved_places")
    object Settings : Screen("settings")
    object AiCopilot : Screen("ai_copilot")

    companion object {
        val bottomNavItems = listOf(
            Home,
            Explore,
            MyRides,
            Map,
            RiderProfile
        )
    }
}
