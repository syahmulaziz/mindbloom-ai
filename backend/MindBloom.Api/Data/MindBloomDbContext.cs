
using Microsoft.EntityFrameworkCore;
using MindBloom.Api.Models;

namespace MindBloom.Api.Data;

// Author: Syahmul
// Purpose: Manage database access using Entity Framework Core.

public class MindBloomDbContext : DbContext 
{
    // Constructor: receives configuration from ASP.NET Core
    public MindBloomDbContext(DbContextOptions<MindBloomDbContext> options) : base(options){}

    // Represents the MoodLogs table in MySQL
    public DbSet<MoodLog> MoodLogs { get; set; } = null!;

    // Represents registered application users.
    public DbSet<User> Users { get; set; } = null!;

    // Configure the database model
    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        //Configure how entities map to database tables and columns
        base.OnModelCreating(modelBuilder);

        modelBuilder.Entity<MoodLog>(entity =>
        {
            // Explicit table name
            entity.ToTable("MoodLogs");

            // Primary key
            entity.HasKey(m => m.Id);

            // MySQL-generated identity
            entity.Property(m => m.Id)
                  .ValueGeneratedOnAdd();

            // Required mood field
            entity.Property(m => m.Mood)
                  .IsRequired()
                  .HasMaxLength(30);

            // Optional notes
            entity.Property(m => m.Notes)
                  .HasMaxLength(1000);

            // Index for retrieving a user's mood history
            entity.HasIndex(m => new { m.UserId, m.LoggedAt });

            // Purpose: Configure one-to-many relationship between Users and MoodLogs.
            // Each MoodLog belongs to one User.
            entity.HasOne(m => m.User)

                // Each User can have multiple MoodLogs.
                .WithMany(u => u.MoodLogs)

                // MoodLog.UserId is the foreign key.
                .HasForeignKey(m => m.UserId)

                // UserId must reference an existing User.
                .IsRequired()

                // Prevent accidental deletion of a user's mood history.
                .OnDelete(DeleteBehavior.Restrict);

        });


        // Author: Syahmul
        // Purpose: Configure Users table and unique email constraint.

        modelBuilder.Entity<User>(entity =>
        {
            // Explicit MySQL table name
            entity.ToTable("Users");

            // Primary key
            entity.HasKey(u => u.Id);

            // Automatically generated ID
            entity.Property(u => u.Id)
                .ValueGeneratedOnAdd();

            // Required display name
            entity.Property(u => u.DisplayName)
                .IsRequired()
                .HasMaxLength(100);

            // Required email
            entity.Property(u => u.Email)
                .IsRequired()
                .HasMaxLength(255);

            // Prevent duplicate emails
            entity.HasIndex(u => u.Email)
                .IsUnique();

            // Required password hash
            entity.Property(u => u.PasswordHash)
                .IsRequired();
        });

    }
}
