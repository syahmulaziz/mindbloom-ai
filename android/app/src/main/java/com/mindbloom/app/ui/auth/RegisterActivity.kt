package com.mindbloom.app.ui.auth

import android.os.Bundle
import android.util.Patterns
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.mindbloom.app.R
import com.mindbloom.app.data.repository.AuthRepository
import com.mindbloom.app.databinding.ActivityRegisterBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException

/**
 * Author: Syahmul
 * Purpose: Register a new user through ASP.NET Core.
 */
class RegisterActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterBinding

    // Repository handles communication with the backend.
    private val authRepository = AuthRepository()
    private val _minPasswordLength: Int = 5 //PROD should set to 12

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnRegister.setOnClickListener {
            registerUser()
        }

        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    /**
     * Purpose: Validate the form and register the user.
     */
    private fun registerUser() {
        val displayName = binding.etDisplayName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()

        // Do not trim passwords; spaces may be intentional.
        val password = binding.etPassword.text.toString()

        // Basic client-side validation.
        if (displayName.isBlank() ||
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() ||
            password.length < _minPasswordLength
        ) {
            showStatus(
                getString(R.string.register_invalid_input)
            )
            return
        }

        setLoading(true)

        lifecycleScope.launch {
            try {
                // Call the registration endpoint.
                val response = authRepository.register(
                    displayName = displayName,
                    email = email,
                    password = password
                )

                // Clear the password field after success.
                binding.etPassword.text?.clear()

                showStatus(
                    getString(R.string.register_success) +
                            " " + response.displayName
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: HttpException) {

                // Handle known HTTP errors.
                when (e.code()) {
                    409 -> showStatus(
                        getString(R.string.register_duplicate)
                    )
                    else -> showStatus(
                        getString(R.string.register_failed)
                    )
                }

            } catch (e: Exception) {

                // Network or unexpected failure.
                android.util.Log.e(
                    "MindBloom",
                    "Registration failed",
                    e
                )

                showStatus(
                    getString(R.string.register_failed)
                )

            } finally {
                setLoading(false)
            }
        }
    }

    /**
     * Show registration feedback.
     */
    private fun showStatus(message: String) {
        binding.tvRegisterStatus.visibility = View.VISIBLE
        binding.tvRegisterStatus.text = message
    }

    /**
     * Enable or disable controls during registration.
     */
    private fun setLoading(loading: Boolean) {
        binding.progressRegister.visibility =
            if (loading) View.VISIBLE else View.GONE

        binding.btnRegister.isEnabled = !loading
    }
}
