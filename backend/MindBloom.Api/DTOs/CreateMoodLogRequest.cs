using System.ComponentModel.DataAnnotations;

namespace MindBloom.Api.DTOs;

// Author: Syahmul
// Purpose: Validate incoming requests for creating mood logs.

public class CreateMoodLogRequest
{
    [Required]
    [MaxLength(30)]
    public string Mood { get; set; } = string.Empty;

    [Range(1, 10)]
    public int StressLevel { get; set; }

    [Range(1, 10)]
    public int EnergyLevel { get; set; }

    [MaxLength(1000)]
    public string? Notes { get; set; }
}
