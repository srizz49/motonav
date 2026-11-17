package com.example.motonav.data.model

data class WeatherData(
    val locationName: String = "Current Location",
    val latitude: Double = 18.5204,
    val longitude: Double = 73.8567,
    val currentTempC: Double = 28.5,
    val feelsLikeTempC: Double = 29.0,
    val condition: String = "Partly Cloudy",
    val weatherCode: Int = 2,
    val rainProbabilityPercent: Int = 15,
    val windSpeedKmh: Double = 14.5,
    val humidityPercent: Int = 65,
    val uvIndex: Double = 5.2,
    val isRaining: Boolean = false,
    val lastUpdatedText: String = "Just now",
    val dailyForecast: List<DailyForecast> = emptyList(),
    val riderAlerts: List<String> = emptyList()
)

data class DailyForecast(
    val dayName: String,
    val dateDisplay: String,
    val maxTempC: Int,
    val minTempC: Int,
    val condition: String,
    val weatherCode: Int,
    val rainProbabilityPercent: Int,
    val windSpeedKmh: Int
)

data class OpenMeteoResponse(
    val latitude: Double,
    val longitude: Double,
    val current_weather: CurrentWeatherDto?,
    val daily: DailyDto?
)

data class CurrentWeatherDto(
    val temperature: Double,
    val windspeed: Double,
    val weathercode: Int,
    val is_day: Int,
    val time: String
)

data class DailyDto(
    val time: List<String>,
    val weathercode: List<Int>,
    val temperature_2m_max: List<Double>,
    val temperature_2m_min: List<Double>,
    val precipitation_probability_max: List<Int>?,
    val windspeed_10m_max: List<Double>?
)
