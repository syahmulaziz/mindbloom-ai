package com.mindbloom.app.ui.mood

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mindbloom.app.R
import com.mindbloom.app.data.remote.dto.MoodLogResponse
import com.mindbloom.app.databinding.ItemMoodLogBinding

/**
 * Author: Syahmul
 * Purpose: Display MoodLog records inside RecyclerView.
 */

class MoodAdapter(
    private var moodLogs: List<MoodLogResponse> = emptyList(),

    // Notify the Activity when Edit is tapped.
    private val onEditClick: (MoodLogResponse) -> Unit = {},

    // Notify the Activity when Delete is tapped.
    private val onDeleteClick: (MoodLogResponse) -> Unit = {}
) : RecyclerView.Adapter<MoodAdapter.MoodViewHolder>() {

    /**
     * ViewHolder stores the ViewBinding for one row.
     */
    class MoodViewHolder(
        val binding: ItemMoodLogBinding
    ) : RecyclerView.ViewHolder(binding.root)

    /**
     * Create a new row when RecyclerView needs one.
     */
    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): MoodViewHolder {

        val binding = ItemMoodLogBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return MoodViewHolder(binding)
    }

    /**
     * Bind MoodLog data to an existing row. Populates the row with MoodLog data
     */
    override fun onBindViewHolder(
        holder: MoodViewHolder,
        position: Int
    ) {
        val moodLog = moodLogs[position]    // retrieves the MoodLog at the current list position.
        val binding = holder.binding
        val context = binding.root.context

        // Display the selected mood.
        binding.tvMoodName.text = moodLog.mood

        // Display stress and energy levels.
        binding.tvStress.text = context.getString(
            R.string.mood_stress,
            moodLog.stressLevel
        )

        binding.tvEnergy.text = context.getString(
            R.string.mood_energy,
            moodLog.energyLevel
        )

        // Display optional reflection.
        binding.tvNotes.text =
            moodLog.notes?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.mood_no_notes)

        // Display the raw timestamp for now.
        // We'll format it in a later workshop.
        binding.tvLoggedAt.text = moodLog.loggedAt

        // Notify the Activity when Edit is tapped.
        // The adapter tells the Activity which record was selected.
        binding.btnEditMood.setOnClickListener {
            onEditClick(moodLog)
        }

        // Purpose: Notify MoodHistoryActivity when Delete is tapped.
        binding.btnDeleteMood.setOnClickListener {
            onDeleteClick(moodLog)
        }
    }

    /**
     * Number of records displayed by RecyclerView.
     */
    override fun getItemCount(): Int {
        return moodLogs.size
    }

    /**
     * Replace the displayed records.
     */
    fun updateMoods(newMoodLogs: List<MoodLogResponse>) {
        moodLogs = newMoodLogs
        notifyDataSetChanged()  // tells RecyclerView to refresh the list
    }
}
