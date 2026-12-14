using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace MindBloom.Api.Migrations
{
    /// <inheritdoc />
    public partial class AddUserMoodLogRelationship : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddForeignKey(
                name: "FK_MoodLogs_Users_UserId",
                table: "MoodLogs",
                column: "UserId",
                principalTable: "Users",
                principalColumn: "Id",
                onDelete: ReferentialAction.Restrict);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropForeignKey(
                name: "FK_MoodLogs_Users_UserId",
                table: "MoodLogs");
        }
    }
}
