package com.mindbloom.app.ui.auth

import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.mindbloom.app.R
import com.mindbloom.app.data.repository.AuthRepository
import com.mindbloom.app.databinding.ActivityLoginBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import com.mindbloom.app.data.session.SessionManager
import android.content.Intent
import com.mindbloom.app.ui.dashboard.DashboardActivity

/**
 * Author: Syahmul
 * Purpose: Authenticate users through ASP.NET Core.
 */
class LoginActivity : AppCompatActivity() {
    // Generated ViewBinding class for activity_login.xml.
    private lateinit var binding: ActivityLoginBinding

    // Repository responsible for authentication requests.
    private val authRepository = AuthRepository()

    // Temporary in-memory JWT for this workshop.
    // Persistent session management comes in Stage 4C.4.
    private var accessToken: String? = null
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(applicationContext)

        binding.btnLogin.setOnClickListener {
            loginUser()
        }

        binding.btnLoginBack.setOnClickListener {
            finish()
        }
    }

    /**
     * Purpose: Authenticate the user and retrieve their profile.
     */
    private fun loginUser() {

        val email = binding.etLoginEmail.text.toString().trim()

        // Do not trim passwords; spaces may be intentional.
        val password = binding.etLoginPassword.text.toString()

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches() ||
            password.isBlank()
        ) {
            showStatus(getString(R.string.login_invalid_input))
            return
        }

        setLoading(true)

        lifecycleScope.launch {
            try {
                // STEP 1: Authenticate.
                val loginResponse = authRepository.login(
                    email = email,
                    password = password
                )

                // STEP 2: Verify the JWT using the protected endpoint.
                val profile = authRepository.getProfile(
                    loginResponse.accessToken
                )

                // STEP 3: Persist the verified token.
                sessionManager.saveToken(loginResponse.accessToken)

                // STEP 4: Clear the password field.
                binding.etLoginPassword.text?.clear()

                // STEP 5: Navigate to authenticated dashboard.
                val intent = Intent(
                    this@LoginActivity,
                    DashboardActivity::class.java
                )

                intent.flags =
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK

                startActivity(intent)
                finish()

            } catch (e: CancellationException) {
                throw e

            } catch (e: HttpException) {

                when (e.code()) {
                    401 -> showStatus(
                        getString(R.string.login_invalid_credentials)
                    )
                    else -> showStatus(
                        getString(R.string.login_failed)
                    )
                }

            } catch (e: Exception) {

                Log.e("MindBloom", "Login failed", e)

                showStatus(getString(R.string.login_failed))

            } finally {
                setLoading(false)
            }
        }
    }

    /**
     * Display login feedback.
     */
    private fun showStatus(message: String) {
        binding.tvLoginStatus.visibility = View.VISIBLE
        binding.tvLoginStatus.text = message
    }

    /**
     * Show loading state and prevent duplicate requests.
     */
    private fun setLoading(loading: Boolean) {
        binding.progressLogin.visibility =
            if (loading) View.VISIBLE else View.GONE

        binding.btnLogin.isEnabled = !loading
    }
}
