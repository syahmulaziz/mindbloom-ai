package com.mindbloom.app.data.remote.dto

/**
 * Author: Syahmul
 * Purpose: Safe user information returned after registration.
 */
data class RegisterResponse(
    val id: Int,
    val displayName: String,
    val email: String,
    val createdAt: String
)
