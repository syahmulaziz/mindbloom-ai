package com.mindbloom.app.data.repository

import android.content.Context
import com.mindbloom.app.data.remote.AuthenticatedRetrofitClient
import com.mindbloom.app.data.remote.ApiService
import com.mindbloom.app.data.remote.dto.*

/**
 * Author: Syahmul
 * Purpose: Coordinate authenticated MoodLog CRUD operations.
 *
 * Why does MoodRepository need Context?
 * Because the authenticated Retrofit client needs access to SessionManager, which uses Android's application-private storage.
 */
class MoodRepository(
    context: Context,
    private val apiService: ApiService = AuthenticatedRetrofitClient.getApiService(context)
) {

    // Retrieve the authenticated user's mood history.
    suspend fun getMoods(): List<MoodLogResponse> {
        return apiService.getMoods()
    }

    // Retrieve a specific mood record.
    suspend fun getMoodById(id: Int): MoodLogResponse {
        return apiService.getMoodById(id)
    }

    // Create a new mood record.
    suspend fun createMood(
        mood: String,
        stressLevel: Int,
        energyLevel: Int,
        notes: String?
    ): MoodLogResponse {

        val request = CreateMoodLogRequest(
            mood = mood,
            stressLevel = stressLevel,
            energyLevel = energyLevel,
            notes = notes
        )

        return apiService.createMood(request)
    }

    // Update an existing mood record.
    suspend fun updateMood(
        id: Int,
        mood: String,
        stressLevel: Int,
        energyLevel: Int,
        notes: String?
    ): MoodLogResponse {

        val request = UpdateMoodLogRequest(
            mood = mood,
            stressLevel = stressLevel,
            energyLevel = energyLevel,
            notes = notes
        )

        return apiService.updateMood(id, request)
    }

    /**
     * Purpose: Delete a MoodLog and preserve HTTP error details.
     */
    suspend fun deleteMood(id: Int): Boolean {
        val response = apiService.deleteMood(id)

        // Successful responses include HTTP 204 No Content.
        if (response.isSuccessful) {
            return true
        }

        // Convert unsuccessful HTTP responses into exceptions.
        // This allows the Activity to distinguish 401, 404, etc.
        throw retrofit2.HttpException(response)
    }

}
