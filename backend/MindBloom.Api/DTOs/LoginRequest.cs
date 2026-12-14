
using System.ComponentModel.DataAnnotations;

namespace MindBloom.Api.DTOs;

// Author: Syahmul
// Purpose: Receive and validate user login credentials.

public class LoginRequest
{
    [Required]
    [EmailAddress]
    public string Email { get; set; } = string.Empty;

    [Required]
    public string Password { get; set; } = string.Empty;
}
