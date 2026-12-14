package com.mindbloom.app.ui.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.mindbloom.app.R
import com.mindbloom.app.data.repository.AuthRepository
import com.mindbloom.app.data.session.SessionManager
import com.mindbloom.app.databinding.ActivityDashboardBinding
import com.mindbloom.app.ui.auth.LoginActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import com.mindbloom.app.ui.mood.MoodHistoryActivity

/**
 * Author: Syahmul
 * Purpose: Display authenticated user information.
 */
class DashboardActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDashboardBinding
    private lateinit var sessionManager: SessionManager
    private val authRepository = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(applicationContext)

        binding.btnLogout.setOnClickListener {
            logout()
        }

        // Purpose: Navigate to the authenticated Mood History screen.
        binding.btnMoodHistory.setOnClickListener {
            val intent = Intent(
                this,
                MoodHistoryActivity::class.java
            )

            startActivity(intent)
        }

        loadProfile()
    }

    /**
     * Load the authenticated user's profile.
     */
    private fun loadProfile() {
        val token = sessionManager.getToken()

        if (token.isNullOrBlank()) {
            returnToLogin()
            return
        }

        binding.progressDashboard.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                val profile = authRepository.getProfile(token)

                binding.tvWelcome.text = getString(
                    R.string.dashboard_welcome,
                    profile.displayName
                )

                binding.tvEmail.text = getString(
                    R.string.dashboard_email,
                    profile.email
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: HttpException) {
                if (e.code() == 401) {
                    // Invalid or expired JWT.
                    sessionManager.clearSession()
                    returnToLogin()
                } else {
                    binding.tvWelcome.text = getString(
                        R.string.dashboard_load_failed
                    )
                }

            } catch (e: Exception) {
                // Do not log or display the JWT.
                binding.tvWelcome.text = getString(
                    R.string.dashboard_load_failed
                )

            } finally {
                binding.progressDashboard.visibility = View.GONE
            }
        }
    }

    /**
     * Log out locally by clearing the stored JWT.
     */
    private fun logout() {
        sessionManager.clearSession()
        returnToLogin()
    }

    /**
     * Navigate to login and clear the previous Activity stack.
     * Without clearing the stack, a user might press Back after logging out and return to a previously opened authenticated screen.
     */
    private fun returnToLogin() {
        val intent = Intent(this, LoginActivity::class.java)

        // clear the previous Activity stack before opening LoginActivity.
        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }
}
