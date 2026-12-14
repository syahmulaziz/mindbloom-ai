
package com.mindbloom.app

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.mindbloom.app.data.repository.HealthRepository
import com.mindbloom.app.databinding.ActivityMainBinding
import kotlinx.coroutines.launch
import android.content.Intent
import com.mindbloom.app.ui.auth.RegisterActivity
import com.mindbloom.app.ui.auth.LoginActivity
import com.mindbloom.app.data.session.SessionManager
import com.mindbloom.app.ui.dashboard.DashboardActivity

/**
 * Author: Syahmul
 * Purpose: Test Android-to-ASP.NET Core communication.
 */
class MainActivity : AppCompatActivity() {
    // ViewBinding for activity_main.xml
    private lateinit var binding: ActivityMainBinding

    // Repository responsible for backend health requests
    private val healthRepository = HealthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Purpose: Restore a previously saved session.
        // Retrieve the encrypted JWT from local storage.
        val sessionManager = SessionManager(applicationContext)

        // Check whether a decryptable token exists.
        if (sessionManager.hasSession()) {

            // Open the authenticated dashboard.
            val intent = Intent(
                this,
                DashboardActivity::class.java
            )

            intent.flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK

            startActivity(intent)
            finish()

            // Stop initializing the welcome screen.
            return
        }

        // Inflate the layout using ViewBinding.
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Call the backend when the button is clicked.
        binding.btnGetStarted.setOnClickListener {
            checkBackendConnection()
        }

        // Open the registration screen.
        binding.btnOpenRegistration.setOnClickListener {
            val intent = Intent(
                this,
                RegisterActivity::class.java
            )
            startActivity(intent)
        }

        // Open the MindBloom login screen.
        binding.btnOpenLogin.setOnClickListener {
            startActivity(
                android.content.Intent(
                    this,
                    LoginActivity::class.java
                )
            )
        }
    }

    /**
     * Purpose: Call the backend without blocking the UI thread.
     */
    private fun checkBackendConnection() {

        // Show loading status.
        binding.tvBackendStatus.visibility = View.VISIBLE
        binding.tvBackendStatus.text = getString(
            R.string.backend_checking
        )

        // Prevent repeated requests while one is running.
        binding.btnGetStarted.isEnabled = false

        /*
            Launch a lifecycle-aware coroutine.
            When the Activity is destroyed, its lifecycle scope is cancelled, helping prevent work from continuing unnecessarily.
            The coroutine can suspend while Retrofit performs the network request, allowing the UI to remain responsive.
         */
        lifecycleScope.launch {
            try {
                // Retrofit performs the HTTP request asynchronously.
                val response = healthRepository.getHealth()

                // Display backend information.
                binding.tvBackendStatus.text = getString(
                    R.string.backend_details,
                    response.status,
                    response.application,
                    response.version
                )

            } catch (e: Exception) {

                // Display a user-friendly error.
                binding.tvBackendStatus.text = getString(
                    R.string.backend_failed
                )

                // Log technical details for debugging.
                android.util.Log.e(
                    "MindBloom",
                    "Backend connection failed",
                    e
                )

            } finally {

                // Allow the user to retry.
                binding.btnGetStarted.isEnabled = true
            }
        }
    }
}
