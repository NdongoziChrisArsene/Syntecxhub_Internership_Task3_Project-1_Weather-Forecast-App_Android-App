package com.chrisarsene.weatherapp

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import retrofit2.HttpException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class WeatherRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("weather_cache", Context.MODE_PRIVATE)
    private val gson = Gson()

    suspend fun fetchWeather(city: String, apiKey: String): Result<WeatherDisplay> {
        return try {
            val response = RetrofitClient.api.getCurrentWeather(city, apiKey)
            val display = mapToDisplay(response)
            saveToCache(city, display)
            Result.success(display)
        } catch (e: HttpException) {
            when (e.code()) {
                404 -> Result.failure(Exception("City \"$city\" not found"))
                401 -> Result.failure(Exception("Invalid API key"))
                429 -> Result.failure(Exception("Too many requests, try again later"))
                else -> Result.failure(Exception("Server error (${e.code()})"))
            }
        } catch (e: Exception) {
            val cached = loadFromCache(city)
            if (cached != null) {
                Result.success(cached)
            } else {
                Result.failure(Exception("No internet connection"))
            }
        }
    }

    fun loadLastCity(): String? = prefs.getString("last_city", null)

    private fun saveToCache(city: String, data: WeatherDisplay) {
        prefs.edit()
            .putString("cache_$city", gson.toJson(data))
            .putString("last_city", city)
            .apply()
    }

    private fun loadFromCache(city: String): WeatherDisplay? {
        val json = prefs.getString("cache_$city", null) ?: return null
        return gson.fromJson(json, WeatherDisplay::class.java)
    }

    private fun mapToDisplay(r: WeatherResponse): WeatherDisplay {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        return WeatherDisplay(
            city = r.name,
            country = r.sys.country,
            temperature = "${r.main.temp.roundToInt()}°C",
            feelsLike = "Feels like ${r.main.feelsLike.roundToInt()}°C",
            description = r.weather.firstOrNull()?.description?.replaceFirstChar { it.uppercase() } ?: "",
            humidity = "${r.main.humidity}%",
            windSpeed = "${r.wind.speed} m/s",
            visibility = "${r.visibility / 1000} km",
            pressure = "${r.main.pressure} hPa",
            iconUrl = "https://openweathermap.org/img/wn/${r.weather.firstOrNull()?.icon ?: "01d"}@2x.png",
            sunrise = fmt.format(Date(r.sys.sunrise * 1000)),
            sunset = fmt.format(Date(r.sys.sunset * 1000))
        )
    }
}
