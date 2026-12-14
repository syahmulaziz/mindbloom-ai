package com.mindbloom.app.data.remote

import com.mindbloom.app.BuildConfig
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Author: Syahmul
 * Purpose: Configure a reusable Retrofit HTTP client.
 * Object RetrofitClient creates a Kotlin singleton.
 * This means we have one shared Retrofit configuration rather than creating a new client for every request.
 */
object RetrofitClient {

    // Create Retrofit once and reuse it.
    private val retrofit: Retrofit by lazy {

        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    // Expose the API interface to repositories.
    // by lazy delays initialization until the property is first accessed.
    val apiService: ApiService by lazy {
        retrofit.create(ApiService::class.java)
    }
}
