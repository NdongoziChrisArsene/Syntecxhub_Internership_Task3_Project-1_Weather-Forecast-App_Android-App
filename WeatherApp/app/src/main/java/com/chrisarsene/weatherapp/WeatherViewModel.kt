package com.chrisarsene.weatherapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class WeatherViewModel(private val repo: WeatherRepository) : ViewModel() {

    private val _state = MutableStateFlow<UiState>(UiState.Idle)
    val state: StateFlow<UiState> = _state

    private val apiKey = BuildConfig.WEATHER_API_KEY

    fun search(city: String) {
        if (city.isBlank()) return

        viewModelScope.launch {
            _state.value = UiState.Loading
            val result = repo.fetchWeather(city.trim(), apiKey)
            _state.value = if (result.isSuccess) {
                UiState.Success(result.getOrThrow())
            } else {
                UiState.Error(result.exceptionOrNull()?.message ?: "Something went wrong")
            }
        }
    }

    fun loadLastCity() = repo.loadLastCity()
}