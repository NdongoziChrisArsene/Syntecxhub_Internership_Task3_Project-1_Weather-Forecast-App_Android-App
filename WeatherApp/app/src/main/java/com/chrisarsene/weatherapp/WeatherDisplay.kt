package com.chrisarsene.weatherapp

data class WeatherDisplay(
    val city: String,
    val country: String,
    val temperature: String,
    val feelsLike: String,
    val description: String,
    val humidity: String,
    val windSpeed: String,
    val visibility: String,
    val pressure: String,
    val iconUrl: String,
    val sunrise: String,
    val sunset: String
)
