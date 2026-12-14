package com.mindbloom.app.data.remote.dto

/**
 * Author: Syahmul
 * Purpose: Registration data sent to ASP.NET Core.
 */
data class RegisterRequest(
    val displayName: String,
    val email: String,
    val password: String
)