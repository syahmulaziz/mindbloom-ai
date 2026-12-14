package com.mindbloom.app.data.remote.dto

/**
 * Author: Syahmul
 * Purpose: Authentication response containing JWT and user details.
 */
data class LoginResponse(
    val accessToken: String,
    val tokenType: String,
    val expiresIn: Int,
    val user: AuthUser
)

/**
 * Represents the authenticated user's public profile.
 */
data class AuthUser(
    val id: Int,
    val displayName: String,
    val email: String
)
