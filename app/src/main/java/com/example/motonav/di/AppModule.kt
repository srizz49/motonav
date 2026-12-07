package com.example.motonav.di

import android.content.Context
import com.example.motonav.data.local.DataStoreManager
import com.example.motonav.data.repository.AuthRepository
import com.example.motonav.data.repository.ExploreRepository
import com.example.motonav.data.repository.FuelRepository
import com.example.motonav.data.repository.ProfileRepository
import com.example.motonav.data.repository.RidesRepository
import com.example.motonav.data.repository.RouteRepository
import com.example.motonav.data.repository.ScenicRouteRepository
import com.example.motonav.data.repository.WeatherRepository
import com.example.motonav.viewmodel.AuthViewModel
import com.example.motonav.viewmodel.ExploreViewModel
import com.example.motonav.viewmodel.FuelViewModel
import com.example.motonav.viewmodel.HomeViewModel
import com.example.motonav.viewmodel.MapViewModel
import com.example.motonav.viewmodel.NavigationViewModel
import com.example.motonav.viewmodel.ProfileViewModel
import com.example.motonav.viewmodel.RidesViewModel
import com.example.motonav.viewmodel.RouteViewModel
import com.example.motonav.viewmodel.ScenicRouteViewModel
import com.example.motonav.viewmodel.WeatherViewModel

object AppModule {

    private var dataStoreManager: DataStoreManager? = null

    fun init(context: Context) {
        if (dataStoreManager == null) {
            dataStoreManager = DataStoreManager(context.applicationContext)
        }
    }

    private fun getDataStoreManager(): DataStoreManager {
        return dataStoreManager ?: error("AppModule not initialized. Call AppModule.init(context) first.")
    }

    val authRepository by lazy { AuthRepository(getDataStoreManager()) }
    val routeRepository by lazy { RouteRepository() }
    val dataStoreManagerInstance get() = getDataStoreManager()
    val fuelRepository by lazy { FuelRepository(getDataStoreManager()) }
    val fuelViewModel by lazy { FuelViewModel(fuelRepository, routeRepository, weatherRepository) }
    val exploreRepository by lazy { ExploreRepository(getDataStoreManager()) }
    val ridesRepository by lazy { RidesRepository(getDataStoreManager()) }
    val profileRepository by lazy { ProfileRepository(getDataStoreManager()) }
    val profileViewModel by lazy { ProfileViewModel(profileRepository) }
    val weatherRepository by lazy { WeatherRepository() }
    val weatherViewModel by lazy { WeatherViewModel(weatherRepository) }
    val mapViewModel by lazy { MapViewModel() }
    val navigationViewModel by lazy { NavigationViewModel() }
    val aiCopilotRepository by lazy { com.example.motonav.data.repository.AiCopilotRepository() }
    val aiCopilotViewModel by lazy { com.example.motonav.viewmodel.AiCopilotViewModel(aiCopilotRepository, weatherRepository) }
    val scenicRouteRepository by lazy { ScenicRouteRepository() }
    val scenicRouteViewModel by lazy { ScenicRouteViewModel(scenicRouteRepository) }

    fun provideAuthViewModel(): AuthViewModel = AuthViewModel(authRepository)
    fun provideHomeViewModel(): HomeViewModel = HomeViewModel(routeRepository, exploreRepository)
    fun provideRouteViewModel(): RouteViewModel = RouteViewModel(routeRepository)
    fun provideNavigationViewModel(): NavigationViewModel = navigationViewModel
    fun provideFuelViewModel(): FuelViewModel = fuelViewModel
    fun provideExploreViewModel(): ExploreViewModel = ExploreViewModel(exploreRepository)
    fun provideRidesViewModel(): RidesViewModel = RidesViewModel(ridesRepository)
    fun provideProfileViewModel(): ProfileViewModel = profileViewModel
    fun provideWeatherViewModel(): WeatherViewModel = weatherViewModel
    fun provideMapViewModel(): MapViewModel = mapViewModel
    fun provideAiCopilotViewModel(): com.example.motonav.viewmodel.AiCopilotViewModel = aiCopilotViewModel
}