using Microsoft.AspNetCore.Identity;
using MindBloom.Api.Services;
using Microsoft.EntityFrameworkCore;
using MindBloom.Api.Data;
using MindBloom.Api.DTOs;
using MindBloom.Api.Models;
using System.ComponentModel.DataAnnotations;
using Microsoft.AspNetCore.Authentication.JwtBearer;
using Microsoft.IdentityModel.Tokens;
using System.Text;
using System.Security.Claims;

// Author: Syahmul
// Project: MindBloom AI
// Purpose: Configure ASP.NET Core and MySQL integration.

var builder = WebApplication.CreateBuilder(args);

// Author: Syahmul
// Register ASP.NET Core's password hashing service.
// AddScoped() means the dependency is created within a scope, normally one HTTP request.
builder.Services.AddScoped<
    IPasswordHasher<User>,
    PasswordHasher<User>
>();

// Author: Syahmul
// Register JWT token generation service.
//This allows ASP.NET Core to inject JwtTokenService into our login endpoint.
builder.Services.AddScoped<JwtTokenService>();


// Author: [Your Name]
// Purpose: Configure JWT Bearer authentication and token validation.

// Retrieve JWT settings from configuration and User Secrets.
string jwtKeyBase64 = builder.Configuration["Jwt:Key"]
    ?? throw new InvalidOperationException(
        "JWT signing key is missing."
    );

string jwtIssuer = builder.Configuration["Jwt:Issuer"]
    ?? throw new InvalidOperationException(
        "JWT issuer is missing."
    );

string jwtAudience = builder.Configuration["Jwt:Audience"]
    ?? throw new InvalidOperationException(
        "JWT audience is missing."
    );

// Decode the same Base64 key used by JwtTokenService.
byte[] jwtKeyBytes = Convert.FromBase64String(jwtKeyBase64);

if (jwtKeyBytes.Length < 32)
{
    throw new InvalidOperationException(
        "JWT signing key must contain at least 32 bytes."
    );
}

// Register JWT authentication.
builder.Services
    .AddAuthentication(JwtBearerDefaults.AuthenticationScheme)
    .AddJwtBearer(options =>
    {
        // Require HTTPS when retrieving metadata from a remote
        // authority. Our current local setup uses a signing key
        // directly and does not contact an external authority.
        options.RequireHttpsMetadata = true;

        // Preserve JWT claim names such as "sub".
        options.MapInboundClaims = false;

        options.TokenValidationParameters = new TokenValidationParameters
        {
            // Verify that the token was issued by MindBloom.
            ValidateIssuer = true,
            ValidIssuer = jwtIssuer,

            // Verify the intended audience.
            ValidateAudience = true,
            ValidAudience = jwtAudience,

            // Verify that the token has not expired.
            ValidateLifetime = true,

            // Verify the JWT signature.
            ValidateIssuerSigningKey = true,
            IssuerSigningKey = new SymmetricSecurityKey(jwtKeyBytes),

            // Reject unsigned tokens.
            RequireSignedTokens = true,

            // Reject tokens without an expiration.
            RequireExpirationTime = true,

            // No additional clock tolerance for our tests.
            ClockSkew = TimeSpan.Zero,

            // Use the subject claim as the user identifier.
            NameClaimType = "sub"
        };
    });

// Register authorization services.
builder.Services.AddAuthorization();


// Register the database connection.
// This is dependency injection.
var connectionString = builder.Configuration
    .GetConnectionString("MindBloomDatabase")
    ?? throw new InvalidOperationException(
        "MindBloom database connection string is missing."
    );

// Configure EF Core to use MySQL.
builder.Services.AddDbContext<MindBloomDbContext>(options =>
    options.UseMySql(
        connectionString,
        ServerVersion.AutoDetect(connectionString) //connects to MySQL to identify its version, so MySQL must be running and the credentials must be valid when EF Core configures the provider.
    )
);

var app = builder.Build();

// Author: Syahmul
// Purpose: Enable JWT authentication and authorization.
app.UseAuthentication();
app.UseAuthorization();

// Existing homepage endpoint.
app.MapGet("/", () =>
{
    return "Welcome to MindBloom AI!";
});

// Existing health endpoint.
app.MapGet("/api/health", () =>
{
    return new
    {
        status = "healthy",
        application = "MindBloom AI",
        version = "1.0"
    };
});


// Author: Syahmul
// Purpose: Create a new mood log in MySQL.
//
// TEMPORARY DEVELOPMENT ENDPOINT:
// Authentication has not been implemented yet.
// UserId = 1 is a placeholder, not a verified user identity.
// Do not expose this endpoint publicly.

app.MapPost("/api/moods", async (
    CreateMoodLogRequest request,
    MindBloomDbContext db,  //ASP.NET Core automatically supplies the configured database context.
    ClaimsPrincipal principal) =>   //ClaimsPrincipal represents the authenticated user. ASP.NET Core supplies it automatically after validating the JWT.
{
    // Purpose: Extract the authenticated user ID from the validated JWT.
    // Retrieve the subject claim from the JWT.
    string? userIdClaim = principal.FindFirst("sub")?.Value;

    // Ensure the claim contains a valid positive integer.
    // out int userId Attempts to convert a string into an integer.
    if (!int.TryParse(userIdClaim, out int userId) || userId <= 0)
    {
        return Results.Unauthorized();
    }
    // Validate incoming data using DataAnnotations.
    var validationContext = new ValidationContext(request);
    var validationResults = new List<ValidationResult>();

    bool isValid = Validator.TryValidateObject(
        request,
        validationContext,
        validationResults,
        validateAllProperties: true
    );

    if (!isValid)
    {
        return Results.ValidationProblem(
            validationResults
                .SelectMany(result =>
                    result.MemberNames.Select(member =>
                        new { member, message = result.ErrorMessage ?? "Invalid value" }
                    )
                )
                .GroupBy(item => item.member)
                .ToDictionary(
                    group => group.Key,
                    group => group.Select(item => item.message).ToArray()
                )
        );
    }

    // Convert the DTO into a database entity.
    var moodLog = new MoodLog
    {
        UserId = userId, // Use the authenticated user's ID, not a hardcoded value.
        Mood = request.Mood,
        StressLevel = request.StressLevel,
        EnergyLevel = request.EnergyLevel,
        Notes = request.Notes,
        LoggedAt = DateTime.UtcNow,
        CreatedAt = DateTime.UtcNow
    };

    // Equivalent to adding an entity to a JPA persistence context.
    db.MoodLogs.Add(moodLog);

    // Execute INSERT and save the record to MySQL.
    await db.SaveChangesAsync();

    // Return HTTP 201 Created.
    return Results.Created(
        $"/api/moods/{moodLog.Id}",
        moodLog
    );
})
.RequireAuthorization(); //This endpoint requires a valid JWT Bearer token to access.


//
// Author: Syahmul
// Purpose: Retrieve mood history for the authenticated user.
// Security: Requires JWT and filters records by token subject.
//

app.MapGet("/api/moods", async (
    MindBloomDbContext db,
    ClaimsPrincipal principal) =>
{
    // STEP 1: Extract user ID from the validated JWT.
    string? userIdClaim = principal.FindFirst("sub")?.Value;

    // STEP 2: Validate the user ID.
    if (!int.TryParse(userIdClaim, out int userId) || userId <= 0)
    {
        return Results.Unauthorized();
    }

    // STEP 3: Retrieve only the authenticated user's records.
    var moodLogs = await db.MoodLogs
        .AsNoTracking()
        .Where(m => m.UserId == userId)
        .OrderByDescending(m => m.LoggedAt)
        .ToListAsync();

    // STEP 4: Return HTTP 200 with the user's records.
    return Results.Ok(moodLogs);
})
.RequireAuthorization();



//
// Author: Syahmul
// Purpose: Retrieve a specific mood record belonging to the
// authenticated user.
//

app.MapGet("/api/moods/{id:int}", async (
    int id,
    MindBloomDbContext db,
    ClaimsPrincipal principal) =>
{
    // STEP 1: Extract the authenticated user's ID.
    string? userIdClaim = principal.FindFirst("sub")?.Value;

    if (!int.TryParse(userIdClaim, out int userId) || userId <= 0)
    {
        return Results.Unauthorized();
    }

    // STEP 2: Find the record by both ID and owner.
    var moodLog = await db.MoodLogs
        .AsNoTracking()
        .FirstOrDefaultAsync(m =>
            m.Id == id && m.UserId == userId
        );

    // STEP 3: Return 404 if not found or not owned.
    if (moodLog == null)
    {
        return Results.NotFound(new
        {
            message = "Mood record not found."
        });
    }

    // STEP 4: Return the matching record.
    return Results.Ok(moodLog);
})
.RequireAuthorization();


//
// Author: syahmul
// Purpose: Update a mood record belonging to the authenticated user.
// Security: Requires JWT and verifies record ownership.
//

app.MapPut("/api/moods/{id:int}", async (
    int id,
    UpdateMoodLogRequest request,
    MindBloomDbContext db,
    ClaimsPrincipal principal) =>
{
    // STEP 1: Retrieve the authenticated user's ID.
    string? userIdClaim = principal.FindFirst("sub")?.Value;

    if (!int.TryParse(userIdClaim, out int userId) || userId <= 0)
    {
        return Results.Unauthorized();
    }

    // STEP 2: Validate incoming mood data.
    var validationResults = new List<ValidationResult>();

    bool isValid = Validator.TryValidateObject(
        request,
        new ValidationContext(request),
        validationResults,
        validateAllProperties: true
    );

    if (!isValid || string.IsNullOrWhiteSpace(request.Mood))
    {
        return Results.BadRequest(new
        {
            message = "Invalid mood data.",
            errors = validationResults.Select(r => r.ErrorMessage)
        });
    }

    // STEP 3: Retrieve the record using BOTH ID and owner.
    var moodLog = await db.MoodLogs
        .FirstOrDefaultAsync(m =>
            m.Id == id && m.UserId == userId
        );

    // STEP 4: Return 404 if the record does not exist
    // or belongs to another user.
    if (moodLog == null)
    {
        return Results.NotFound(new
        {
            message = "Mood record not found."
        });
    }

    // STEP 5: Update the tracked entity.
    moodLog.Mood = request.Mood;
    moodLog.StressLevel = request.StressLevel;
    moodLog.EnergyLevel = request.EnergyLevel;
    moodLog.Notes = request.Notes;

    // STEP 6: Save changes to MySQL.
    await db.SaveChangesAsync();

    // STEP 7: Return the updated record.
    return Results.Ok(moodLog);
})
.RequireAuthorization();


//
// Author: Syahmul
// Purpose: Delete a mood record belonging to the authenticated user.
// Security: Requires JWT and verifies record ownership.
//

app.MapDelete("/api/moods/{id:int}", async (
    int id,
    MindBloomDbContext db,
    ClaimsPrincipal principal) =>
{
    // STEP 1: Retrieve authenticated user ID.
    string? userIdClaim = principal.FindFirst("sub")?.Value;

    if (!int.TryParse(userIdClaim, out int userId) || userId <= 0)
    {
        return Results.Unauthorized();
    }

    // STEP 2: Retrieve the record using BOTH ID and owner.
    var moodLog = await db.MoodLogs
        .FirstOrDefaultAsync(m =>
            m.Id == id && m.UserId == userId
        );

    // STEP 3: Return 404 if the record is missing
    // or belongs to another user.
    if (moodLog == null)
    {
        return Results.NotFound(new
        {
            message = "Mood record not found."
        });
    }

    // STEP 4: Mark the record for deletion.
    db.MoodLogs.Remove(moodLog);

    // STEP 5: Execute DELETE in MySQL.
    await db.SaveChangesAsync();

    // STEP 6: Return HTTP 204 No Content.
    return Results.NoContent();
})
.RequireAuthorization();

// Author: Syahmul
// Purpose: Register a new MindBloom user securely.

app.MapPost("/api/auth/register", async (
    RegisterRequest request,
    MindBloomDbContext db,
    IPasswordHasher<User> passwordHasher) =>
{
    // STEP 1: Validate the incoming request.
    var validationResults = new List<ValidationResult>();

    bool isValid = Validator.TryValidateObject(
        request,
        new ValidationContext(request),
        validationResults,
        validateAllProperties: true
    );

    if (!isValid ||
        string.IsNullOrWhiteSpace(request.DisplayName) ||
        string.IsNullOrWhiteSpace(request.Email) ||
        string.IsNullOrWhiteSpace(request.Password))
    {
        return Results.BadRequest(new
        {
            message = "Invalid registration data.",
            errors = validationResults.Select(r => r.ErrorMessage)
        });
    }

    // STEP 2: Normalize the email address.
    string normalizedEmail = request.Email.Trim().ToLowerInvariant();

    // STEP 3: Check whether the email already exists.
    // AnyAsync() check provides a friendly error for ordinary duplicate requests
    bool emailExists = await db.Users
        .AnyAsync(u => u.Email == normalizedEmail);

    if (emailExists)
    {
        return Results.Conflict(new
        {
            message = "An account with this email already exists."
        });
    }

    // STEP 4: Create the user object.
    var user = new User
    {
        DisplayName = request.DisplayName.Trim(),
        Email = normalizedEmail,
        CreatedAt = DateTime.UtcNow
    };

    // STEP 5: Hash the password before saving.
    user.PasswordHash = passwordHasher.HashPassword(
        user,
        request.Password
    );

    // STEP 6: Save the user in MySQL.
    db.Users.Add(user);
    await db.SaveChangesAsync();

    // STEP 7: Return safe user information.
    // Never return PasswordHash or the original password.
    return Results.Created(
        $"/api/users/{user.Id}",
        new
        {
            user.Id,
            user.DisplayName,
            user.Email,
            user.CreatedAt
        }
    );
});


// Author: Syahmul
// Purpose: Authenticate a user and issue a signed JWT.

app.MapPost("/api/auth/login", async (
    LoginRequest request,
    MindBloomDbContext db,
    IPasswordHasher<User> passwordHasher,
    JwtTokenService jwtService) =>
{
    // STEP 1: Validate request data.
    var validationResults = new List<ValidationResult>();

    bool isValid = Validator.TryValidateObject(
        request,
        new ValidationContext(request),
        validationResults,
        validateAllProperties: true
    );

    if (!isValid ||
        string.IsNullOrWhiteSpace(request.Email) ||
        string.IsNullOrWhiteSpace(request.Password))
    {
        return Results.BadRequest(new
        {
            message = "Invalid login request."
        });
    }

    // STEP 2: Normalize email.
    string normalizedEmail = request.Email.Trim().ToLowerInvariant();

    // STEP 3: Find the user.
    var user = await db.Users
        .FirstOrDefaultAsync(u => u.Email == normalizedEmail);

    if (user == null)
    {
        return Results.Unauthorized();
    }

    // STEP 4: Verify password against the stored hash.
    var verificationResult = passwordHasher.VerifyHashedPassword(
        user,
        user.PasswordHash,
        request.Password
    );

    if (verificationResult == PasswordVerificationResult.Failed)
    {
        return Results.Unauthorized();
    }

    // STEP 5: Generate the JWT.
    string token = jwtService.GenerateToken(user);

    // STEP 6: Return the access token and safe user details.
    return Results.Ok(new
    {
        accessToken = token,
        tokenType = "Bearer",
        expiresIn = 3600,
        user = new
        {
            user.Id,
            user.DisplayName,
            user.Email
        }
    });
});


// Author: Syahmul
// Purpose: Return the authenticated user's profile.
// Security: Requires a valid JWT Bearer token.

app.MapGet("/api/auth/me", async (
    ClaimsPrincipal principal,  // ASP.NET Core automatically supplies the authenticated user's claims.
    MindBloomDbContext db) =>
{
    // STEP 1: Extract user ID from the validated JWT.
    string? userIdClaim = principal.FindFirst("sub")?.Value;

    // STEP 2: Validate the claim.
    if (!int.TryParse(userIdClaim, out int userId))
    {
        return Results.Unauthorized();
    }

    // STEP 3: Retrieve the user from MySQL.
    var user = await db.Users
        .AsNoTracking()
        .FirstOrDefaultAsync(u => u.Id == userId);

    // STEP 4: Reject tokens referencing nonexistent users.
    if (user == null)
    {
        return Results.Unauthorized();
    }

    // STEP 5: Return safe user information.
    return Results.Ok(new
    {
        user.Id,
        user.DisplayName,
        user.Email,
        user.CreatedAt
    });
})
.RequireAuthorization();    //Only authenticated requests may access this endpoint.


app.Run();