package com.mindbloom.app.data.remote.dto

/**
 * Author: Syahmul
 * Purpose: Represent the JSON returned by /api/health.
 */
data class HealthResponse(
    val status: String,
    val application: String,
    val version: String
)
