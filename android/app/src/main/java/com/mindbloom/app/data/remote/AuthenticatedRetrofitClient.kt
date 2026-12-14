package com.mindbloom.app.data.remote

import android.content.Context
import com.mindbloom.app.BuildConfig
import com.mindbloom.app.data.remote.interceptor.AuthInterceptor
import com.mindbloom.app.data.session.SessionManager
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Author: Syahmul
 * Purpose: Provide an authenticated Retrofit client.
 */
object AuthenticatedRetrofitClient {

    @Volatile
    private var apiServiceInstance: ApiService? = null

    /**
     * Return a shared API service with JWT support.
     *
     * Why use applicationContext?
     * Activities have lifecycles. They can be destroyed and recreated.
     * We don't want a long-lived Retrofit singleton retaining a reference to an Activity.
     * Using applicationContext avoids that particular memory-leak risk.
     */
    fun getApiService(context: Context): ApiService {

        return apiServiceInstance ?: synchronized(this) {

            apiServiceInstance ?: createApiService(
                context.applicationContext
            ).also {
                apiServiceInstance = it
            }
        }
    }

    /**
     * Configure OkHttp and Retrofit.
     */
    private fun createApiService(context: Context): ApiService {

        val sessionManager = SessionManager(context)

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        return retrofit.create(ApiService::class.java)
    }
}
