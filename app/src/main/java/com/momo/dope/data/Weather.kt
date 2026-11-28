package com.momo.dope.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL

/** Last weather-model reading. Wind direction is meteorological: the direction the wind blows FROM, degrees true. */
@Serializable
data class WeatherReading(
    val timestampMs: Long,
    val lat: Double,
    val lon: Double,
    val tempF: Double,
    val humidityPct: Double,
    val pressureInHg: Double,
    val windMph: Double,
    val windFromDeg: Double,
    val source: String = "open-meteo",
)

/** Open-Meteo: free, no key, hourly model data. Good for temperature and humidity; a reference only for wind. */
object WeatherService {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetch(lat: Double, lon: Double): WeatherReading = withContext(Dispatchers.IO) {
        val url = URL(
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,relative_humidity_2m,surface_pressure,wind_speed_10m,wind_direction_10m" +
                "&temperature_unit=fahrenheit&wind_speed_unit=mph&timezone=auto"
        )
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 6000
        conn.readTimeout = 6000
        try {
            val body = conn.inputStream.bufferedReader().readText()
            val cur = json.parseToJsonElement(body).jsonObject["current"]!!.jsonObject
            fun d(k: String) = cur[k]!!.jsonPrimitive.double
            WeatherReading(
                timestampMs = System.currentTimeMillis(),
                lat = lat, lon = lon,
                tempF = d("temperature_2m"),
                humidityPct = d("relative_humidity_2m"),
                pressureInHg = d("surface_pressure") / 33.86388666667,
                windMph = d("wind_speed_10m"),
                windFromDeg = d("wind_direction_10m"),
            )
        } finally {
            conn.disconnect()
        }
    }
}
