package com.mindbloom.app.data.remote.interceptor

import com.mindbloom.app.data.session.SessionManager
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Author: Syahmul
 * Purpose: Attach the stored JWT to protected API requests.
 *
 * Security:
 * - Never logs JWTs.
 * - Does not trust user IDs supplied by the client.
 */
class AuthInterceptor(
    private val sessionManager: SessionManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {

        // Retrieve the encrypted JWT from session storage.
        val token = sessionManager.getToken()

        // Build the outgoing HTTP request.
        val requestBuilder = chain.request().newBuilder()

        // Attach Authorization only when a token exists.
        if (!token.isNullOrBlank()) {
            requestBuilder.header(
                "Authorization",
                "Bearer $token"
            )
        }

        // Continue the HTTP request.
        return chain.proceed(requestBuilder.build())
    }
}
