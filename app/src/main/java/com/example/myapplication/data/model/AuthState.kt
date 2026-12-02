package com.example.myapplication.data.model

sealed class AuthState {
    object LoggedOut : AuthState()
    object Loading : AuthState()
    data class LoggedIn(val user: UserProfile) : AuthState()
    data class Error(val message: String) : AuthState()
}
