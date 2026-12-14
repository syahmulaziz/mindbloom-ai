package com.mindbloom.app.data.remote.dto

/**
 * Author: Syahmul
 * Purpose: Login credentials sent to ASP.NET Core.
 */
data class LoginRequest(
    val email: String,
    val password: String
)