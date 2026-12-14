package com.mindbloom.app.data.remote.dto

/**
 * Author: Syahmul
 * Purpose: Create a new mood record.
 *
 * UserId is intentionally excluded.
 * ASP.NET Core determines ownership from the JWT.
 */
data class CreateMoodLogRequest(
    val mood: String,
    val stressLevel: Int,
    val energyLevel: Int,
    val notes: String?
)
