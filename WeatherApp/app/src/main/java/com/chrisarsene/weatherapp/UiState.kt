package com.chrisarsene.weatherapp

sealed class UiState {
    object Idle : UiState()
    object Loading : UiState()
    data class Success(val data: WeatherDisplay) : UiState()
    data class Error(val message: String) : UiState()
}
