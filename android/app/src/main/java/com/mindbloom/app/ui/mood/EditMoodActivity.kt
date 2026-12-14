package com.mindbloom.app.ui.mood

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.SeekBar
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.mindbloom.app.R
import com.mindbloom.app.data.remote.dto.MoodLogResponse
import com.mindbloom.app.data.repository.MoodRepository
import com.mindbloom.app.data.session.SessionManager
import com.mindbloom.app.databinding.ActivityEditMoodBinding
import com.mindbloom.app.ui.auth.LoginActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

/**
 * Author: Syahmul
 * Purpose: Edit an existing MoodLog using authenticated REST APIs.
 */
class EditMoodActivity : AppCompatActivity() {
    private lateinit var binding: ActivityEditMoodBinding
    private lateinit var moodRepository: MoodRepository
    private lateinit var sessionManager: SessionManager

    private var moodId: Int = -1
    private var recordLoaded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityEditMoodBinding.inflate(layoutInflater)
        setContentView(binding.root)

        moodRepository = MoodRepository(applicationContext)
        sessionManager = SessionManager(applicationContext)

        // Obtain only the record ID from navigation.
        // Never trust an Intent-supplied UserId.
        moodId = intent.getIntExtra(EXTRA_MOOD_ID, -1)

        binding.btnSaveChanges.isEnabled = false

        binding.btnCancelEdit.setOnClickListener {
            finish()
        }

        setupSeekBars()

        // Save changes when the user taps the button.
        binding.btnSaveChanges.setOnClickListener {
            saveChanges()
        }

        if (moodId <= 0) {
            showStatus(getString(R.string.mood_edit_not_found))
            return
        }

        loadMood()
    }



    /**
     * Purpose: Diagnose why EditMoodActivity is not
     * displaying the original MoodLog values.
     */
    private fun loadMood() {

        recordLoaded = false
        setLoading(true)

        android.util.Log.d(
            "MindBloomEdit",
            "STEP 1 - Received MoodLog ID: $moodId"
        )

        lifecycleScope.launch {
            try {
                android.util.Log.d(
                    "MindBloomEdit",
                    "STEP 2 - Calling GET /api/moods/$moodId"
                )

                // Retrieve the original record from ASP.NET Core.
                val moodLog = moodRepository.getMoodById(moodId)

                android.util.Log.d(
                    "MindBloomEdit",
                    "STEP 3 - API returned: " +
                            "ID=${moodLog.id}, " +
                            "Mood=${moodLog.mood}, " +
                            "Stress=${moodLog.stressLevel}, " +
                            "Energy=${moodLog.energyLevel}"
                )

                // Populate the UI.
                recordLoaded = populateForm(moodLog)

                android.util.Log.d(
                    "MindBloomEdit",
                    "STEP 4 - Form populated: $recordLoaded"
                )

                android.util.Log.d(
                    "MindBloomEdit",
                    "STEP 5 - UI values: " +
                            "Mood=${binding.spinnerEditMood.selectedItem}, " +
                            "Stress=${binding.seekEditStress.progress}, " +
                            "Energy=${binding.seekEditEnergy.progress}"
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: HttpException) {
                android.util.Log.e(
                    "MindBloomEdit",
                    "HTTP ERROR: ${e.code()}"
                )
                handleHttpError(e)

            } catch (e: Exception) {
                android.util.Log.e(
                    "MindBloomEdit",
                    "ERROR: ${e.javaClass.simpleName}",
                    e
                )
                showStatus(getString(R.string.mood_error))

            } finally {
                setLoading(false)
            }
        }
    }



    /**
     * Author: [Your Name]
     * Purpose: Populate the Edit form with existing MoodLog values.
     *
     * Returns true when the record was populated successfully.
     */
    private fun populateForm(moodLog: MoodLogResponse): Boolean {

        // STEP 1: Retrieve the available mood options.
        val moodOptions = resources.getStringArray(R.array.mood_options)

        // STEP 2: Find the matching mood.
        val moodIndex = moodOptions.indexOfFirst {
            it.equals(moodLog.mood, ignoreCase = true)
        }

        // Do not silently replace an unknown mood with the first option.
        if (moodIndex < 0) {
            showStatus(getString(R.string.mood_edit_failed))
            return false
        }

        // STEP 3: Populate the mood Spinner.
        binding.spinnerEditMood.setSelection(moodIndex)

        // STEP 4: Populate stress and energy.
        binding.seekEditStress.progress = moodLog.stressLevel
        binding.seekEditEnergy.progress = moodLog.energyLevel

        // STEP 5: Populate the original reflection.
        binding.etEditNotes.setText(moodLog.notes.orEmpty())

        // STEP 6: Update the displayed slider values.
        updateSeekBarLabels()

        return true
    }



    /**
     * Configure stress and energy sliders.
     */
    private fun setupSeekBars() {

        val listener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(
                seekBar: SeekBar?,
                progress: Int,
                fromUser: Boolean
            ) {
                updateSeekBarLabels()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}

            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }

        binding.seekEditStress.setOnSeekBarChangeListener(listener)
        binding.seekEditEnergy.setOnSeekBarChangeListener(listener)

        updateSeekBarLabels()
    }

    /**
     * Display the selected slider values.
     */
    private fun updateSeekBarLabels() {
        binding.tvEditStressValue.text = getString(
            R.string.mood_stress,
            binding.seekEditStress.progress
        )

        binding.tvEditEnergyValue.text = getString(
            R.string.mood_energy,
            binding.seekEditEnergy.progress
        )
    }

    /**
     * Save the updated record.
     */
    private fun saveChanges() {
        if (!recordLoaded) return

        if (!sessionManager.hasSession()) {
            redirectToLogin()
            return
        }

        val mood = binding.spinnerEditMood.selectedItem.toString()
        val stress = binding.seekEditStress.progress
        val energy = binding.seekEditEnergy.progress
        val notes = binding.etEditNotes.text.toString()
            .trim()
            .ifBlank { null }

        if (stress !in 1..10 || energy !in 1..10) {
            showStatus(getString(R.string.mood_invalid_values))
            return
        }

        setLoading(true)

        lifecycleScope.launch {
            try {
                // AuthInterceptor automatically attaches the JWT.
                moodRepository.updateMood(
                    id = moodId,
                    mood = mood,
                    stressLevel = stress,
                    energyLevel = energy,
                    notes = notes
                )

                // Notify MoodHistoryActivity to refresh.
                setResult(RESULT_OK)
                finish()

            } catch (e: CancellationException) {
                throw e

            } catch (e: HttpException) {
                handleHttpError(e)

            } catch (e: IOException) {
                showStatus(getString(R.string.mood_edit_failed))

            } catch (e: Exception) {
                showStatus(getString(R.string.mood_edit_failed))

            } finally {
                setLoading(false)
            }
        }
    }

    /**
     * Handle HTTP errors from the backend.
     */
    private fun handleHttpError(e: HttpException) {
        when (e.code()) {
            401 -> {
                sessionManager.clearSession()
                redirectToLogin()
            }

            404 -> showStatus(getString(R.string.mood_edit_not_found))

            else -> showStatus(getString(R.string.mood_edit_failed))
        }
    }

    /**
     * Show or hide the loading indicator.
     */
    private fun setLoading(loading: Boolean) {
        binding.progressEditMood.visibility =
            if (loading) View.VISIBLE else View.GONE

        binding.btnSaveChanges.isEnabled = !loading && recordLoaded
    }

    /**
     * Display an error message.
     */
    private fun showStatus(message: String) {
        binding.tvEditStatus.visibility = View.VISIBLE
        binding.tvEditStatus.text = message
    }

    /**
     * Redirect to login after authentication failure.
     */
    private fun redirectToLogin() {
        val intent = Intent(this, LoginActivity::class.java)

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }

    companion object {
        const val EXTRA_MOOD_ID = "extra_mood_id"
    }
}
