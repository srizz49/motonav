package com.example.motonav.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String = "", val icon: ImageVector? = null) {
    object Splash : Screen("splash")
    object Welcome : Screen("welcome")
    object Onboarding : Screen("onboarding")
    object SignUp : Screen("signup")
    object Login : Screen("login")
    object Permissions : Screen("permissions")

    // Dedicated high-performance rider navigation tabs
    object Home : Screen("home", "Home", Icons.Default.Home)
    object Map : Screen("map", "Map", Icons.Default.Map)
    object Explore : Screen("explore", "Routes", Icons.AutoMirrored.Filled.AltRoute)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
    object FuelCalculator : Screen("fuel_calculator", "Fuel AI", Icons.Default.LocalGasStation)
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
    object FuelCostResults : Screen("fuel_cost_results")
    object BikeGarage : Screen("bike_garage")
    object AddEditBike : Screen("add_edit_bike")
    object Weather : Screen("weather")
    object MyRides : Screen("my_rides")

    object SavedPlaces : Screen("saved_places")
    object AiCopilot : Screen("ai_copilot")
    object ScenicRoute : Screen("scenic_route")

    companion object {
        val bottomNavItems = listOf(
            Home,
            Map,
            Explore,
            Settings
        )
    }
}
