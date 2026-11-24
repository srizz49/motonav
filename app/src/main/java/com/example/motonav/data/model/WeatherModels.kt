package com.example.motonav.data.model

data class WeatherData(
    val locationName: String = "Locating GPS...",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val currentTempC: Double = 0.0,
    val feelsLikeTempC: Double = 0.0,
    val condition: String = "Checking...",
    val weatherCode: Int = 0,
    val rainProbabilityPercent: Int = 0,
    val precipitationMm: Double = 0.0,
    val windSpeedKmh: Double = 0.0,
    val humidityPercent: Int = 0,
    val uvIndex: Double = 0.0,
    val isRaining: Boolean = false,
    val lastUpdatedText: String = "",
    val dailyForecast: List<DailyForecast> = emptyList(),
    val riderAlerts: List<String> = emptyList(),
    val isLive: Boolean = false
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
    val current: CurrentDto? = null,
    val current_weather: CurrentWeatherDto? = null,
    val daily: DailyDto? = null
)

data class CurrentDto(
    val time: String? = null,
    val temperature_2m: Double? = null,
    val relative_humidity_2m: Int? = null,
    val apparent_temperature: Double? = null,
    val precipitation: Double? = null,
    val weather_code: Int? = null,
    val wind_speed_10m: Double? = null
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
    val weather_code: List<Int>? = null,
    val weathercode: List<Int>? = null,
    val temperature_2m_max: List<Double> = emptyList(),
    val temperature_2m_min: List<Double> = emptyList(),
    val precipitation_probability_max: List<Int>? = null,
    val wind_speed_10m_max: List<Double>? = null,
    val windspeed_10m_max: List<Double>? = null
)
