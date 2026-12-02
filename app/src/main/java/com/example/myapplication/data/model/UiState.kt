package com.example.myapplication.data.model

sealed class UiState<out T> {
    object Idle : UiState<Nothing>()
    object Loading : UiState<Nothing>()
    data class Success<out T>(val data: T, val isCache: Boolean = false, val message: String? = null) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()
}
