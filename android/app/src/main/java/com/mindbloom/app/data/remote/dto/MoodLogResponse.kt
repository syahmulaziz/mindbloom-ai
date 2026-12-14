package com.mindbloom.app.data.remote.dto

/**
 * Author: Syahmul
 * Purpose: Represent a MoodLog returned by ASP.NET Core.
 */
data class MoodLogResponse(
    val id: Int,
    val userId: Int,
    val mood: String,
    val stressLevel: Int,
    val energyLevel: Int,
    val notes: String?,
    val loggedAt: String,
    val createdAt: String
)

/*
    The timestamp fields are strings for now because ASP.NET Core returns ISO-formatted date/time values.
    Later, we can parse them into date/time objects for formatting and sorting.
 */