package com.mindbloom.app.data.repository

import com.mindbloom.app.data.remote.ApiService
import com.mindbloom.app.data.remote.RetrofitClient
import com.mindbloom.app.data.remote.dto.HealthResponse

/**
 * Author: Syahmul
 * Purpose: Provide backend health information to the UI layer.
 *
 * Why not call Retrofit directly from MainActivity?
 *
 * We want a clean separation:
 * - Activity: Handles UI interactions.
 * - Repository: Handles data operations.
 * - ApiService: Defines HTTP requests.
 * - DTO: Represents data exchanged with the backend.
 *
 * This also makes testing easier because we can provide a different ApiService implementation when testing the repository.
 */
class HealthRepository(
    private val apiService: ApiService = RetrofitClient.apiService
) {

    // Retrieve backend health information.
    suspend fun getHealth(): HealthResponse {
        return apiService.getHealth()
    }
}
