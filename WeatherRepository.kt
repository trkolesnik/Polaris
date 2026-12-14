package com.example.data.repository

import com.example.data.model.WeatherInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class WeatherRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    suspend fun fetchWeather(city: String): WeatherInfo = withContext(Dispatchers.IO) {
        val cleanCity = city.trim()
        try {
            val lat: Double
            val lon: Double
            val resolvedName: String
            if (cleanCity.isEmpty()) {
                // Пустое поле города: определяем место по IP (на ТВ-приставках обычно нет GPS)
                val json = executeGet("https://ipwho.is/?lang=ru")?.let { JSONObject(it) }
                if (json == null || !json.optBoolean("success")) return@withContext WeatherInfo()
                lat = json.getDouble("latitude")
                lon = json.getDouble("longitude")
                resolvedName = json.optString("city")
            } else {
                val encoded = URLEncoder.encode(cleanCity, "UTF-8")
                val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=ru&format=json"
                val first = executeGet(geoUrl)?.let { JSONObject(it).optJSONArray("results")?.optJSONObject(0) }
                    ?: return@withContext WeatherInfo(cityName = cleanCity)
                lat = first.getDouble("latitude")
                lon = first.getDouble("longitude")
                resolvedName = first.optString("name", cleanCity)
            }

            val forecastUrl =
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&timezone=auto"
            val forecastJson = executeGet(forecastUrl) ?: return@withContext WeatherInfo(cityName = resolvedName)
            val current = JSONObject(forecastJson).optJSONObject("current")
                ?: return@withContext WeatherInfo(cityName = resolvedName)

            val temp = current.getDouble("temperature_2m").roundToInt()
            val code = current.optInt("weather_code", 0)
            WeatherInfo(
                temperatureCelsius = temp,
                cityName = resolvedName,
                conditionText = weatherCodeToRussian(code),
                weatherCode = code,
                isLive = true
            )
        } catch (_: Exception) {
            WeatherInfo(cityName = cleanCity, isLive = false)
        }
    }

    private fun executeGet(url: String): String? {
        val request = Request.Builder().url(url).get().build()
        return client.newCall(request).execute().use { response ->
            if (response.isSuccessful) response.body?.string() else null
        }
    }

    private fun weatherCodeToRussian(code: Int): String = when (code) {
        0 -> "Ясно"
        1, 2, 3 -> "Переменная облачность"
        45, 48 -> "Туман"
        51, 53, 55, 61, 63, 65 -> "Дождь"
        71, 73, 75, 77 -> "Снег"
        80, 81, 82 -> "Ливень"
        95, 96, 99 -> "Гроза"
        else -> "Облачно"
    }
}
