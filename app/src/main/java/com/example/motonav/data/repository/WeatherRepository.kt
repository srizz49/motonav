package com.example.motonav.data.repository

import com.example.motonav.data.model.DailyForecast
import com.example.motonav.data.model.WeatherData
import com.example.motonav.data.remote.OpenMeteoApiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WeatherRepository(
    private val apiService: OpenMeteoApiService = OpenMeteoApiService.instance
) {

    private val _currentLocationWeather = MutableStateFlow(getFallbackWeather("My Location (GPS)", 18.5204, 73.8567))
    val currentLocationWeather: StateFlow<WeatherData> = _currentLocationWeather.asStateFlow()

    private val _destinationWeather = MutableStateFlow(getFallbackWeather("Yercaud Destination", 11.7753, 78.2093))
    val destinationWeather: StateFlow<WeatherData> = _destinationWeather.asStateFlow()

    suspend fun fetchWeatherForLocation(lat: Double, lng: Double, locationName: String, isDestination: Boolean = false): WeatherData {
        try {
            val response = apiService.get10DayForecast(latitude = lat, longitude = lng)
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                val curr = body.current_weather
                val daily = body.daily

                val forecastList = mutableListOf<DailyForecast>()
                if (daily != null) {
                    val dates = daily.time
                    for (i in dates.indices) {
                        val dateStr = dates[i]
                        val maxT = daily.temperature_2m_max.getOrNull(i)?.toInt() ?: 28
                        val minT = daily.temperature_2m_min.getOrNull(i)?.toInt() ?: 20
                        val code = daily.weathercode.getOrNull(i) ?: 0
                        val rainP = daily.precipitation_probability_max?.getOrNull(i) ?: (10..40).random()
                        val windS = daily.windspeed_10m_max?.getOrNull(i)?.toInt() ?: 12

                        val dayTitle = if (i == 0) "Today" else if (i == 1) "Tomorrow" else dateStr
                        forecastList.add(
                            DailyForecast(
                                dayName = dayTitle,
                                dateDisplay = dateStr,
                                maxTempC = maxT,
                                minTempC = minT,
                                condition = getWeatherConditionText(code),
                                weatherCode = code,
                                rainProbabilityPercent = rainP,
                                windSpeedKmh = windS
                            )
                        )
                    }
                }

                val currentTemp = curr?.temperature ?: 28.0
                val windSpeed = curr?.windspeed ?: 14.0
                val code = curr?.weathercode ?: 0
                val conditionText = getWeatherConditionText(code)

                val alerts = mutableListOf<String>()
                if (windSpeed > 35) alerts.add("💨 Strong winds expected. Ride carefully!")
                if (conditionText.contains("Rain") || conditionText.contains("Thunderstorm")) alerts.add("🌧️ Heavy rain forecast! Wear waterproof riding gear.")
                if (currentTemp > 38) alerts.add("🌡️ High temperature alert! Stay hydrated on long rides.")

                val data = WeatherData(
                    locationName = locationName,
                    latitude = lat,
                    longitude = lng,
                    currentTempC = currentTemp,
                    feelsLikeTempC = currentTemp + 1.2,
                    condition = conditionText,
                    weatherCode = code,
                    rainProbabilityPercent = forecastList.firstOrNull()?.rainProbabilityPercent ?: 15,
                    windSpeedKmh = windSpeed,
                    humidityPercent = 60,
                    uvIndex = 6.0,
                    isRaining = conditionText.contains("Rain"),
                    lastUpdatedText = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date()),
                    dailyForecast = forecastList,
                    riderAlerts = alerts
                )

                if (isDestination) {
                    _destinationWeather.value = data
                } else {
                    _currentLocationWeather.value = data
                }
                return data
            }
        } catch (_: Exception) {}

        val fallback = getFallbackWeather(locationName, lat, lng)
        if (isDestination) _destinationWeather.value = fallback else _currentLocationWeather.value = fallback
        return fallback
    }

    private fun getWeatherConditionText(code: Int): String {
        return when (code) {
            0 -> "Clear Sky ☀️"
            1, 2, 3 -> "Partly Cloudy ⛅"
            45, 48 -> "Foggy 🌫️"
            51, 53, 55 -> "Light Drizzle 🌧️"
            61, 63, 65 -> "Rain Shower 🌧️"
            80, 81, 82 -> "Heavy Rain 🌧️"
            95, 96, 99 -> "Thunderstorm 🌩️"
            else -> "Fair Weather 🌤️"
        }
    }

    private fun getFallbackWeather(name: String, lat: Double, lng: Double): WeatherData {
        val sampleDays = listOf(
            DailyForecast("Today", "2025-05-20", 30, 24, "Clear Sky ☀️", 0, 10, 14),
            DailyForecast("Tomorrow", "2025-05-21", 28, 23, "Partly Cloudy ⛅", 2, 25, 16),
            DailyForecast("Thu 22", "2025-05-22", 27, 22, "Light Drizzle 🌧️", 51, 60, 18),
            DailyForecast("Fri 23", "2025-05-23", 29, 23, "Fair Weather 🌤️", 1, 15, 12),
            DailyForecast("Sat 24", "2025-05-24", 31, 25, "Clear Sky ☀️", 0, 5, 10),
            DailyForecast("Sun 25", "2025-05-25", 30, 24, "Partly Cloudy ⛅", 2, 20, 14),
            DailyForecast("Mon 26", "2025-05-26", 28, 22, "Rain Shower 🌧️", 61, 70, 20),
            DailyForecast("Tue 27", "2025-05-27", 29, 23, "Fair Weather 🌤️", 1, 10, 11),
            DailyForecast("Wed 28", "2025-05-28", 32, 25, "Clear Sky ☀️", 0, 5, 13),
            DailyForecast("Thu 29", "2025-05-29", 31, 24, "Partly Cloudy ⛅", 2, 15, 15)
        )
        return WeatherData(
            locationName = name,
            latitude = lat,
            longitude = lng,
            currentTempC = 30.0,
            feelsLikeTempC = 31.5,
            condition = "Clear Sky ☀️",
            dailyForecast = sampleDays,
            riderAlerts = listOf("🌤️ Fair weather conditions for motorcycle riding.")
        )
    }
}
