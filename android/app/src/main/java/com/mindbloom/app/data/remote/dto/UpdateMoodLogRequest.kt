package com.mindbloom.app.data.remote.dto

/**
 * Author: Syahmul
 * Purpose: Update an existing mood record.
 */
data class UpdateMoodLogRequest(
    val mood: String,
    val stressLevel: Int,
    val energyLevel: Int,
    val notes: String?
)
