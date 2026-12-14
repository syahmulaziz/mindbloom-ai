
using System.IdentityModel.Tokens.Jwt;
using System.Security.Claims;
using System.Security.Cryptography;
using Microsoft.IdentityModel.Tokens;
using MindBloom.Api.Models;

namespace MindBloom.Api.Services;

// Author: Syahmul
// Purpose: Generate signed JWT access tokens for authenticated users.

public class JwtTokenService
{
    private readonly IConfiguration _configuration;

    public JwtTokenService(IConfiguration configuration)
    {
        _configuration = configuration;
    }

    public string GenerateToken(User user)
    {
        // STEP 1: Retrieve the secret signing key.
        string keyBase64 = _configuration["Jwt:Key"]
            ?? throw new InvalidOperationException(
                "JWT signing key is missing."
            );

        byte[] keyBytes = Convert.FromBase64String(keyBase64);

        if (keyBytes.Length < 32)
        {
            throw new InvalidOperationException(
                "JWT signing key must contain at least 32 bytes."
            );
        }

        // STEP 2: Read JWT configuration.
        string issuer = _configuration["Jwt:Issuer"]
            ?? throw new InvalidOperationException("JWT issuer is missing.");

        string audience = _configuration["Jwt:Audience"]
            ?? throw new InvalidOperationException("JWT audience is missing.");

        int expiryMinutes = _configuration.GetValue<int>(
            "Jwt:ExpiryMinutes", 60
        );

        if (expiryMinutes < 1 || expiryMinutes > 1440)
        {
            throw new InvalidOperationException(
                "JWT expiry must be between 1 and 1440 minutes."
            );
        }

        // STEP 3: Create identity claims.
        var claims = new List<Claim>
        {
            new Claim(JwtRegisteredClaimNames.Sub, user.Id.ToString()),
            new Claim(JwtRegisteredClaimNames.Email, user.Email),
            new Claim(JwtRegisteredClaimNames.Jti,
                Guid.NewGuid().ToString())
        };

        // STEP 4: Create signing credentials.
        var securityKey = new SymmetricSecurityKey(keyBytes);

        // SigningCredentials specifies how the token is signed.
        var credentials = new SigningCredentials(
            securityKey,
            SecurityAlgorithms.HmacSha256
        );

        // STEP 5: Create the JWT.
        var token = new JwtSecurityToken(
            issuer: issuer,
            audience: audience,
            claims: claims,
            notBefore: DateTime.UtcNow,
            expires: DateTime.UtcNow.AddMinutes(expiryMinutes),
            signingCredentials: credentials
        );

        // STEP 6: Serialize the token.
        return new JwtSecurityTokenHandler().WriteToken(token);
    }
}
