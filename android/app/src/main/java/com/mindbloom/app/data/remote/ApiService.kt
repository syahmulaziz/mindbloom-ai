
package com.mindbloom.app.data.remote

import com.mindbloom.app.data.remote.dto.*
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

import retrofit2.http.DELETE
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Author: Syahmul
 * Purpose: Define REST endpoints for MindBloom.
 */
interface ApiService {

    // Existing health endpoint.
    @GET("api/health")
    suspend fun getHealth(): HealthResponse

    // Register a new user.
    @POST("api/auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): RegisterResponse

    // Authenticate user and receive JWT.
    @POST("api/auth/login")
    suspend fun login(
        @Body request: LoginRequest //@Body uses Gson to serialize the Kotlin object into JSON.
    ): LoginResponse

    // Retrieve the authenticated user's profile.
    @GET("api/auth/me")
    suspend fun getProfile(
        @Header("Authorization") authorization: String  //@Header allows the caller to supply the bearer authroization token
    ): UserProfileResponse

    // Retrieve mood history for the authenticated user.
    @GET("api/moods")
    suspend fun getMoods(): List<MoodLogResponse>

    // Retrieve one mood record.
    @GET("api/moods/{id}")
    suspend fun getMoodById(
        @Path("id") id: Int
    ): MoodLogResponse

    // Create a mood record.
    @POST("api/moods")
    suspend fun createMood(
        @Body request: CreateMoodLogRequest
    ): MoodLogResponse

    // Update an existing mood record.
    @PUT("api/moods/{id}")
    suspend fun updateMood(
        @Path("id") id: Int,
        @Body request: UpdateMoodLogRequest
    ): MoodLogResponse

    /*
        Delete a mood record.

        Why Response<Unit> for DELETE?
        ASP.NET Core DELETE endpoint returns: 204 No Content
        That means there is no JSON response body.

        Unit is Kotlin's equivalent of a function returning no meaningful value.
        Using Response<Unit> also lets us inspect the HTTP status when needed.
     */
    @DELETE("api/moods/{id}")
    suspend fun deleteMood(
        @Path("id") id: Int
    ): retrofit2.Response<Unit>

}
