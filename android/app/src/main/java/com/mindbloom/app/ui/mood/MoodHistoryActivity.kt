package com.mindbloom.app.ui.mood

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.mindbloom.app.R
import com.mindbloom.app.data.repository.MoodRepository
import com.mindbloom.app.data.session.SessionManager
import com.mindbloom.app.databinding.ActivityMoodHistoryBinding
import com.mindbloom.app.ui.auth.LoginActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import android.widget.Toast
import java.io.IOException

/**
 * Author: Syahmul
 * Purpose: Display the authenticated user's mood history.
 */
class MoodHistoryActivity : AppCompatActivity() {
    // Generated from activity_mood_history.xml.
    private lateinit var binding: ActivityMoodHistoryBinding

    // Repository handles authenticated MoodLog requests.
    private lateinit var moodRepository: MoodRepository

    // Manages encrypted JWT storage.
    private lateinit var sessionManager: SessionManager

    // Prevent overlapping DELETE requests.
    private var isDeleting = false

    // Adapter notifies the Activity when Edit is tapped.
    // Handle Edit and Delete actions from RecyclerView.
    private val moodAdapter = MoodAdapter(
        onEditClick = { moodLog ->
            openEditMood(moodLog.id)
        },

        onDeleteClick = { moodLog ->
            confirmDeleteMood(moodLog.id)
        }
    )

    // Purpose: Refresh Mood History after creating a record.
    private val createMoodLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->

        // Refresh only when the new mood was saved successfully.
        if (result.resultCode == RESULT_OK) {
            loadMoodHistory()
        }
    }

    // Refresh Mood History after a successful edit.
    private val editMoodLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->

        if (result.resultCode == RESULT_OK) {
            loadMoodHistory()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Initialize ViewBinding.
        binding = ActivityMoodHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        /*
            STEP 2: Initialize repository and session manager.

            Wny use applicationContext?
            Because authenticated Retrofit client needs Android Context to access the encrypted session storage.
            Using applicationContext avoids retaining a reference to an Activity inside a long-lived networking singleton.
         */
        moodRepository = MoodRepository(applicationContext)
        sessionManager = SessionManager(applicationContext)

        /*
            STEP 3: Configure RecyclerView.

            Why use LinearLayoutManager?
            RecyclerView needs a LayoutManager to determine how items should be positioned.
            LinearLayoutManager displays the MoodLogs vertically, one after another.
         */
        binding.recyclerMoods.layoutManager = LinearLayoutManager(this)
        binding.recyclerMoods.adapter = moodAdapter

        // STEP 4: Configure Refresh button.
        binding.btnRefreshMoods.setOnClickListener {
            loadMoodHistory()
        }

        // Open the Create Mood screen, WAIT for the result, and refresh the list
        binding.btnAddMood.setOnClickListener {
            val intent = Intent(
                this,
                CreateMoodActivity::class.java
            )

            createMoodLauncher.launch(intent)
        }

        // STEP 5: Load records when screen opens.
        loadMoodHistory()
    }

    /**
     * Retrieve mood history from ASP.NET Core.
     */
    private fun loadMoodHistory() {


        // Ensure a locally stored token exists.
        // The backend remains responsible for JWT validation.
        if (!sessionManager.hasSession()) {
            redirectToLogin()
            return
        }

        // Display loading state.
        setLoading(true)

        lifecycleScope.launch {
            try {
                // STEP 1: Call authenticated GET /api/moods.
                val moodLogs = moodRepository.getMoods()

                // STEP 2: Update RecyclerView.
                moodAdapter.updateMoods(moodLogs)

                // STEP 3: Handle empty mood history.
                if (moodLogs.isEmpty()) {
                    showStatus(getString(R.string.mood_empty))
                } else {
                    hideStatus()
                }

            } catch (e: CancellationException) {
                // Preserve coroutine cancellation.
                throw e

            } catch (e: HttpException) {

                when (e.code()) {
                    401 -> {
                        // Expired or invalid JWT.
                        sessionManager.clearSession()
                        redirectToLogin()
                    }

                    else -> {
                        showStatus(getString(R.string.mood_error))
                    }
                }

            } catch (e: Exception) {

                // Network failure or unexpected error.
                // Do not clear the session for network failures.
                android.util.Log.e(
                    "MindBloom",
                    "Unable to load mood history",
                    e
                )

                showStatus(getString(R.string.mood_error))

            } finally {
                setLoading(false)
            }
        }
    }

    /**
     * Show or hide the loading indicator.
     */
    private fun setLoading(loading: Boolean) {
        binding.progressMoods.visibility =
            if (loading) View.VISIBLE else View.GONE

        binding.btnRefreshMoods.isEnabled = !loading
    }

    /**
     * Display an empty-state or error message.
     */
    private fun showStatus(message: String) {
        binding.tvMoodStatus.visibility = View.VISIBLE
        binding.tvMoodStatus.text = message
    }

    /**
     * Hide the status message.
     */
    private fun hideStatus() {
        binding.tvMoodStatus.visibility = View.GONE
    }

    /**
     * Return to login when the session is missing or invalid.
     */
    private fun redirectToLogin() {
        val intent = Intent(this, LoginActivity::class.java)

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }

    /**
     * Open the Edit Mood screen using the selected record ID.
     */
    private fun openEditMood(moodId: Int) {
        val intent = Intent(this, EditMoodActivity::class.java)

        intent.putExtra(EditMoodActivity.EXTRA_MOOD_ID, moodId)

        editMoodLauncher.launch(intent)
    }


    /**
     * Purpose: Ask for confirmation before deleting a MoodLog.
     */
    private fun confirmDeleteMood(moodId: Int) {
        // Prevent opening another confirmation while deleting.
        if (isDeleting) return

        AlertDialog.Builder(this)
            .setTitle(R.string.mood_delete_title)
            .setMessage(R.string.mood_delete_message)

            // Cancel closes the dialog without modifying data.
            .setNegativeButton(R.string.mood_delete_cancel) { dialog, _ ->
                dialog.dismiss()
            }

            // Confirm starts the authenticated DELETE request.
            .setPositiveButton(R.string.mood_delete_confirm) { _, _ ->
                deleteMoodEntry(moodId)
            }

            .show()
    }


    /**
     * Purpose: Delete a MoodLog owned by the authenticated user.
     */
    private fun deleteMoodEntry(moodId: Int) {
        // STEP 1: Prevent duplicate requests.
        if (isDeleting) return

        // STEP 2: Check for a locally stored session.
        if (!sessionManager.hasSession()) {
            redirectToLogin()
            return
        }

        // STEP 3: Mark deletion as in progress.
        isDeleting = true
        binding.btnRefreshMoods.isEnabled = false
        binding.btnAddMood.isEnabled = false

        lifecycleScope.launch {
            try {
                // STEP 4: Call authenticated DELETE /api/moods/{id}.
                // AuthInterceptor automatically attaches the JWT.
                val deleted = moodRepository.deleteMood(moodId)

                if (deleted) {
                    // STEP 5: Refresh RecyclerView from the backend.
                    loadMoodHistory()

                    Toast.makeText(
                        this@MoodHistoryActivity,
                        R.string.mood_delete_success,
                        Toast.LENGTH_SHORT
                    ).show()

                } else {
                    showStatus(getString(R.string.mood_delete_failed))
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: HttpException) {
                when (e.code()) {
                    401 -> {
                        // Invalid or expired JWT.
                        sessionManager.clearSession()
                        redirectToLogin()
                    }

                    404 -> {
                        showStatus(getString(R.string.mood_delete_not_found))
                    }

                    else -> {
                        showStatus(getString(R.string.mood_delete_failed))
                    }
                }

            } catch (e: IOException) {
                // Connection failures are ambiguous: the server might
                // have deleted the record before the response was lost.
                showStatus(
                    getString(R.string.mood_delete_network_error)
                )

            } catch (e: Exception) {
                android.util.Log.e(
                    "MindBloom",
                    "Unexpected error deleting MoodLog",
                    e
                )

                showStatus(getString(R.string.mood_delete_failed))

            } finally {
                // STEP 6: Restore controls.
                isDeleting = false
                binding.btnRefreshMoods.isEnabled = true
                binding.btnAddMood.isEnabled = true
            }
        }
    }
}
