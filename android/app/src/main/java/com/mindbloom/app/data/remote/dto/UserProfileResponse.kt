package com.mindbloom.app.data.remote.dto

/**
 * Author: Syahmul
 * Purpose: User profile returned by authenticated /api/auth/me.
 */
data class UserProfileResponse(
    val id: Int,
    val displayName: String,
    val email: String,
    val createdAt: String
)
