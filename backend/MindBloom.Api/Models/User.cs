using System;
using System.ComponentModel.DataAnnotations;

namespace MindBloom.Api.Models;

// Author: Syahmul
// Purpose: Represents a registered MindBloom user.
// Security: Store password hashes, never plaintext passwords.

public class User
{
    // Primary key
    public int Id { get; set; }

    // User's display name
    [Required]
    [MaxLength(100)]
    public string DisplayName { get; set; } = string.Empty;

    // Email address used for login
    [Required]
    [EmailAddress]
    [MaxLength(255)]
    public string Email { get; set; } = string.Empty;

    // Secure password hash, not the original password
    [Required]
    public string PasswordHash { get; set; } = string.Empty;

    // Account creation timestamp in UTC
    public DateTime CreatedAt { get; set; } = DateTime.UtcNow;

    // Purpose: Navigation property for a user's mood history.
    // One user can own multiple mood records.
    public ICollection<MoodLog> MoodLogs { get; set; }
        = new List<MoodLog>();
}
