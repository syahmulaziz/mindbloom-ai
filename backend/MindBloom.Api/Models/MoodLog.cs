
using System;
using System.ComponentModel.DataAnnotations;

namespace MindBloom.Api.Models;

// Author: Syahmul
// Purpose: Represents a user's daily mood and wellness record.
// Future integration: Entity Framework Core / MySQL.

public class MoodLog
{
    // Primary key: unique identifier for each mood record
    public int Id { get; set; }

    // Identifies which user owns this mood record
    public int UserId { get; set; }

    // Purpose: Navigation property to the owner of this mood record.
    [System.Text.Json.Serialization.JsonIgnore]
    public User User { get; set; } = null!;

    // The user's selected mood (e.g. Happy, Sad, Calm)
    [Required]
    [MaxLength(30)]
    public string Mood { get; set; } = string.Empty;

    // Stress level from 1 (low) to 10 (high)
    [Range(1, 10)]
    public int StressLevel { get; set; }

    // Energy level from 1 (low) to 10 (high)
    [Range(1, 10)]
    public int EnergyLevel { get; set; }

    // Optional notes describing the user's day
    [MaxLength(1000)]
    public string? Notes { get; set; }

    // When the mood was recorded, stored in UTC
    public DateTime LoggedAt { get; set; } = DateTime.UtcNow;

    // When the record was created in the system, stored in UTC
    public DateTime CreatedAt { get; set; } = DateTime.UtcNow;
}
