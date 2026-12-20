-- Migration: Removing Google's OAuth2 related columns
-- Version: 21
-- Description: Schema to remove the unused columns related to Google's OAuth2 from users table.

ALTER TABLE users
    DROP COLUMN google_access_token,
    DROP COLUMN google_refresh_token,
    DROP COLUMN google_token_expiry;
