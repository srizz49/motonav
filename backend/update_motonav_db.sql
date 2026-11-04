-- ==========================================================
-- MOTONAV DATABASE UPDATE & AUTH REPAIR SCRIPT
-- Database: motonav_db
-- ==========================================================

USE `motonav_db`;

-- 1. Ensure `token` and `token_expiry` columns exist in `users`
ALTER TABLE `users`
    ADD COLUMN IF NOT EXISTS `token` VARCHAR(255) NULL AFTER `bio`,
    ADD COLUMN IF NOT EXISTS `token_expiry` DATETIME NULL AFTER `token`;

-- Add index on token for fast session validation
SET @dbname = DATABASE();
SET @tablename = "users";
SET @keyname = "idx_users_token";
SET @preparedStatement = (SELECT IF(
    (
        SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
        WHERE TABLE_SCHEMA = @dbname
        AND TABLE_NAME = @tablename
        AND INDEX_NAME = @keyname
    ) > 0,
    "SELECT 1",
    CONCAT("ALTER TABLE ", @tablename, " ADD INDEX ", @keyname, " (token);")
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 2. Clean out hardcoded fake/dummy users ("Alex Rider", "user_1")
DELETE FROM `users` WHERE `id` = 'user_1' OR `email` = 'alex@motonav.com';

-- 3. Verify users table structure
DESCRIBE `users`;
SELECT id, name, email, LEFT(password_hash, 15) as hash_preview, token, created_at FROM `users`;

