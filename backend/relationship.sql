START TRANSACTION;
ALTER TABLE `MoodLogs` ADD CONSTRAINT `FK_MoodLogs_Users_UserId` FOREIGN KEY (`UserId`) REFERENCES `Users` (`Id`) ON DELETE RESTRICT;

INSERT INTO `__EFMigrationsHistory` (`MigrationId`, `ProductVersion`)
VALUES ('20261212154826_AddUserMoodLogRelationship', '9.0.11');

COMMIT;

