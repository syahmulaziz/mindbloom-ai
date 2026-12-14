using System.ComponentModel.DataAnnotations;

namespace MindBloom.Api.DTOs;

// Author: Syahmul
// Purpose: Validate incoming user registration data.

public class RegisterRequest
{
    [Required]
    [MaxLength(100)]
    public string DisplayName { get; set; } = string.Empty;

    [Required]
    [EmailAddress]
    [MaxLength(255)]
    public string Email { get; set; } = string.Empty;

    //For dev purposes, we can set a minimum length of 5 characters for the password. In production, consider increasing this to 8 or more characters for better security.
    [Required]
    [MinLength(5)] 
    [MaxLength(128)]
    public string Password { get; set; } = string.Empty;
}
