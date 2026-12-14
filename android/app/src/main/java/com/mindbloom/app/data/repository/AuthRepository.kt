package com.mindbloom.app.data.repository

import com.mindbloom.app.data.remote.ApiService
import com.mindbloom.app.data.remote.RetrofitClient
import com.mindbloom.app.data.remote.dto.*

/**
 * Author: Syahmul
 * Purpose: Coordinate authentication API operations.
 */
class AuthRepository(
    private val apiService: ApiService = RetrofitClient.apiService
) {

    // Register a new user.
    suspend fun register(
        displayName: String,
        email: String,
        password: String
    ): RegisterResponse {

        val request = RegisterRequest(
            displayName = displayName,
            email = email,
            password = password
        )

        return apiService.register(request)
    }

    // Authenticate a user.
    suspend fun login(
        email: String,
        password: String
    ): LoginResponse {

        val request = LoginRequest(
            email = email,
            password = password
        )

        return apiService.login(request)
    }

    // Retrieve the authenticated user's profile.
    suspend fun getProfile(
        accessToken: String
    ): UserProfileResponse {

        return apiService.getProfile(
            authorization = "Bearer $accessToken"
        )
    }
}
