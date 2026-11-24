package com.example.motonav.data.repository

import android.util.Log
import com.example.motonav.data.model.DailyForecast
import com.example.motonav.data.model.WeatherData
import com.example.motonav.data.remote.NominatimSearchApi
import com.example.motonav.data.remote.OpenMeteoApiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WeatherRepository(
    private val apiService: OpenMeteoApiService = OpenMeteoApiService.instance,
    private val nominatimApi: NominatimSearchApi = NominatimSearchApi.instance
) {

    private val _currentLocationWeather = MutableStateFlow(WeatherData(locationName = "Locating GPS..."))
    val currentLocationWeather: StateFlow<WeatherData> = _currentLocationWeather.asStateFlow()

    private val _destinationWeather = MutableStateFlow(WeatherData(locationName = "No Destination Set"))
    val destinationWeather: StateFlow<WeatherData> = _destinationWeather.asStateFlow()

    suspend fun fetchWeatherForLocation(
        lat: Double,
        lng: Double,
        locationName: String? = null,
        isDestination: Boolean = false
    ): WeatherData {
        if (lat == 0.0 && lng == 0.0) {
            val empty = WeatherData(locationName = "Waiting for live GPS fix...", condition = "Waiting for GPS...")
            if (isDestination) _destinationWeather.value = empty else _currentLocationWeather.value = empty
            return empty
        }

        var resolvedName = locationName?.trim() ?: ""

        // Reverse geocode to get real city / locality name if not already provided
        if (resolvedName.isBlank() || resolvedName.startsWith("My Location") || resolvedName.startsWith("Current Location") || resolvedName.startsWith("Locating") || resolvedName.startsWith("Waiting")) {
            try {
                val revRes = nominatimApi.reverseGeocode(lat = lat, lon = lng)
                if (revRes.isSuccessful && revRes.body() != null) {
                    val body = revRes.body()!!
                    val addr = body.address
                    val city = addr?.get("city") ?: addr?.get("town") ?: addr?.get("village") ?: addr?.get("county") ?: addr?.get("state_district") ?: addr?.get("state")
                    val area = addr?.get("neighbourhood") ?: addr?.get("suburb") ?: addr?.get("road")
                    resolvedName = if (!area.isNullOrBlank() && !city.isNullOrBlank() && area != city) {
                        "$area, $city"
                    } else if (!city.isNullOrBlank()) {
                        city
                    } else {
                        body.display_name.split(",").take(2).joinToString(", ").trim()
                    }
                    Log.d("WeatherRepo", "Reverse geocoded live GPS ($lat, $lng) to '$resolvedName'")
                }
            } catch (e: Exception) {
                Log.w("WeatherRepo", "Reverse geocode error: ${e.message}")
            }
        }

        if (resolvedName.isBlank()) {
            resolvedName = "GPS (%.4f, %.4f)".format(lat, lng)
        }

        try {
            val response = apiService.get10DayForecast(latitude = lat, longitude = lng)
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                val curr = body.current
                val currWeather = body.current_weather
                val daily = body.daily

                val forecastList = mutableListOf<DailyForecast>()
                if (daily != null) {
                    val dates = daily.time
                    val weatherCodes = daily.weather_code ?: daily.weathercode ?: emptyList()
                    val windSpeeds = daily.wind_speed_10m_max ?: daily.windspeed_10m_max ?: emptyList()

                    for (i in dates.indices) {
                        val dateStr = dates[i]
                        val maxT = daily.temperature_2m_max.getOrNull(i)?.toInt() ?: 30
                        val minT = daily.temperature_2m_min.getOrNull(i)?.toInt() ?: 23
                        val code = weatherCodes.getOrNull(i) ?: 0
                        val rainP = daily.precipitation_probability_max?.getOrNull(i) ?: 0
                        val windS = windSpeeds.getOrNull(i)?.toInt() ?: 12

                        val dayTitle = when (i) {
                            0 -> "Today"
                            1 -> "Tomorrow"
                            else -> try {
                                val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateStr)
                                SimpleDateFormat("EEE d", Locale.getDefault()).format(parsed ?: Date())
                            } catch (_: Exception) {
                                dateStr
                            }
                        }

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

                val currentTemp = curr?.temperature_2m ?: currWeather?.temperature ?: 28.0
                val feelsLike = curr?.apparent_temperature ?: currentTemp
                val humidity = curr?.relative_humidity_2m ?: 60
                val windSpeed = curr?.wind_speed_10m ?: currWeather?.windspeed ?: 10.0
                val code = curr?.weather_code ?: currWeather?.weathercode ?: 0
                val precipitation = curr?.precipitation ?: 0.0
                val conditionText = getWeatherConditionText(code)
                val isRaining = precipitation > 0.05 || code in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82, 95, 96, 99)
                val todayRainProbability = forecastList.firstOrNull()?.rainProbabilityPercent ?: 0

                val alerts = mutableListOf<String>()
                if (windSpeed > 35) {
                    alerts.add("💨 Strong wind alert (%.1f km/h)! Reduce speed on open roads and bridges.".format(windSpeed))
                }
                if (isRaining) {
                    alerts.add("🌧️ Raining now! Wet roads alert: increase braking distance and equip rain gear.")
                } else if (todayRainProbability > 60) {
                    alerts.add("🌦️ High chance of rain today ($todayRainProbability%). Rain gear recommended.")
                }
                if (currentTemp > 38) {
                    alerts.add("🌡️ High temperature alert (%.1f°C)! Stay hydrated and rest during long rides.".format(currentTemp))
                }
                if (alerts.isEmpty()) {
                    alerts.add("🏍️ Fair conditions for motorcycle riding! Safe travels.")
                }

                val data = WeatherData(
                    locationName = resolvedName,
                    latitude = lat,
                    longitude = lng,
                    currentTempC = currentTemp,
                    feelsLikeTempC = feelsLike,
                    condition = conditionText,
                    weatherCode = code,
                    rainProbabilityPercent = todayRainProbability,
                    precipitationMm = precipitation,
                    windSpeedKmh = windSpeed,
                    humidityPercent = humidity,
                    uvIndex = 5.0,
                    isRaining = isRaining,
                    lastUpdatedText = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date()),
                    dailyForecast = forecastList,
                    riderAlerts = alerts,
                    isLive = true
                )

                if (isDestination) {
                    _destinationWeather.value = data
                } else {
                    _currentLocationWeather.value = data
                }
                return data
            }
        } catch (e: Exception) {
            Log.e("WeatherRepo", "Open-Meteo error for ($lat, $lng): ${e.message}")
        }

        val fallback = WeatherData(
            locationName = resolvedName,
            latitude = lat,
            longitude = lng,
            currentTempC = 28.0,
            feelsLikeTempC = 29.0,
            condition = "Fair Weather 🌤️",
            isLive = false
        )
        if (isDestination) _destinationWeather.value = fallback else _currentLocationWeather.value = fallback
        return fallback
    }

    private fun getWeatherConditionText(code: Int): String {
        return when (code) {
            0 -> "Clear Sky ☀️"
            1, 2, 3 -> "Partly Cloudy ⛅"
            45, 48 -> "Foggy 🌫️"
            51, 53, 55 -> "Light Drizzle 🌧️"
            61, 63, 65 -> "Rain 🌧️"
            80, 81, 82 -> "Rain Showers 🌧️"
            95, 96, 99 -> "Thunderstorm 🌩️"
            else -> "Fair Weather 🌤️"
        }
    }
}
