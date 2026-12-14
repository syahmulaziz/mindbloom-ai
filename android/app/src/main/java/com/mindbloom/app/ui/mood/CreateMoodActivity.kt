package com.mindbloom.app.ui.mood

import android.os.Bundle
import android.widget.SeekBar
import androidx.appcompat.app.AppCompatActivity
import com.mindbloom.app.R
import com.mindbloom.app.databinding.ActivityCreateMoodBinding
import android.content.Intent
import android.view.View
import androidx.lifecycle.lifecycleScope
import com.mindbloom.app.data.repository.MoodRepository
import com.mindbloom.app.data.session.SessionManager
import com.mindbloom.app.ui.auth.LoginActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

/**
 * Author: Syahmul
 * Purpose: Allow users to enter their daily mood information.
 *
 * Stage 4D.3A:
 * UI implementation only.
 */
class CreateMoodActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCreateMoodBinding

    // Repository handles authenticated MoodLog API requests.
    private lateinit var moodRepository: MoodRepository

    // Manages the encrypted JWT session.
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityCreateMoodBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize authenticated networking and session storage.
        moodRepository = MoodRepository(applicationContext)
        sessionManager = SessionManager(applicationContext)

        // Display initial SeekBar values.
        updateStressValue(binding.seekStress.progress)
        updateEnergyValue(binding.seekEnergy.progress)

        // Listen for stress changes.
        binding.seekStress.setOnSeekBarChangeListener(
            createSeekBarListener { value ->
                updateStressValue(value)
            }
        )

        // Listen for energy changes.
        binding.seekEnergy.setOnSeekBarChangeListener(
            createSeekBarListener { value ->
                updateEnergyValue(value)
            }
        )

        // Save the mood record when the user taps the button.
        binding.btnSaveMood.setOnClickListener {
            saveMoodEntry()
        }
    }

    /**
     * Update the stress value displayed on screen.
     */
    private fun updateStressValue(value: Int) {
        binding.tvStressValue.text = getString(
            R.string.mood_value_format,
            value
        )
    }

    /**
     * Update the energy value displayed on screen.
     */
    private fun updateEnergyValue(value: Int) {
        binding.tvEnergyValue.text = getString(
            R.string.mood_value_format,
            value
        )
    }

    /**
     * Reusable listener for both SeekBars.
     */
    private fun createSeekBarListener(
        onProgressChanged: (Int) -> Unit
    ): SeekBar.OnSeekBarChangeListener {

        return object : SeekBar.OnSeekBarChangeListener {

            override fun onProgressChanged(
                seekBar: SeekBar?,
                progress: Int,
                fromUser: Boolean
            ) {
                onProgressChanged(progress)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                // No action required.
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                // No action required.
            }
        }
    }


    /**
     * Purpose: Save a new mood record through ASP.NET Core.
     */
    private fun saveMoodEntry() {

        // STEP 1: Read the form values through ViewBinding.
        val mood = binding.spinnerMood.selectedItem.toString()
        val stressLevel = binding.seekStress.progress
        val energyLevel = binding.seekEnergy.progress

        val notes = binding.etMoodNotes.text.toString()
            .trim()
            .ifBlank { null }

        // STEP 2: Validate stress and energy.
        if (stressLevel !in 1..10 || energyLevel !in 1..10) {
            showSaveStatus(getString(R.string.mood_invalid_values))
            return
        }

        // STEP 3: Check for a locally stored JWT.
        if (!sessionManager.hasSession()) {
            redirectToLogin()
            return
        }

        // STEP 4: Show loading state.
        setSaving(true)

        // STEP 5: Send the request asynchronously.
        lifecycleScope.launch {
            try {
                // POST /api/moods
                // AuthInterceptor automatically attaches the JWT.
                val savedMood = moodRepository.createMood(
                    mood = mood,
                    stressLevel = stressLevel,
                    energyLevel = energyLevel,
                    notes = notes
                )

                // A successful Retrofit response means the server
                // returned a valid MoodLogResponse.
                android.util.Log.d(
                    "MindBloom",
                    "Mood entry created with ID: ${savedMood.id}"
                )

                // Tell the previous Activity that a new record exists.
                setResult(RESULT_OK)

                // Return to Mood History.
                finish()

            } catch (e: CancellationException) {
                throw e

            } catch (e: HttpException) {
                when (e.code()) {
                    400 -> showSaveStatus(
                        getString(R.string.mood_invalid_values)
                    )

                    401 -> {
                        // Invalid or expired JWT.
                        sessionManager.clearSession()
                        redirectToLogin()
                    }

                    else -> showSaveStatus(
                        getString(R.string.mood_save_server_error)
                    )
                }

            } catch (e: IOException) {
                // Network failure. The server might have saved the
                // record before the connection was interrupted.
                // Avoid automatically retrying POST requests.
                showSaveStatus(
                    getString(R.string.mood_save_failed)
                )

            } catch (e: Exception) {
                android.util.Log.e(
                    "MindBloom",
                    "Unexpected error while saving mood",
                    e
                )

                showSaveStatus(
                    getString(R.string.mood_save_failed)
                )

            } finally {
                setSaving(false)
            }
        }
    }


    /**
     * Show a message beneath the Save button.
     */
    private fun showSaveStatus(message: String) {
        binding.tvSaveStatus.visibility = View.VISIBLE
        binding.tvSaveStatus.text = message
    }

    /**
     * Enable or disable the Save button while saving.
     */
    private fun setSaving(saving: Boolean) {
        binding.progressSaveMood.visibility =
            if (saving) View.VISIBLE else View.GONE

        binding.btnSaveMood.isEnabled = !saving
    }

    /**
     * Redirect to login when the session is invalid.
     */
    private fun redirectToLogin() {
        val intent = Intent(this, LoginActivity::class.java)

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }

}
