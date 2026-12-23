-- ============================================================
-- Immigration Automation - Database Schema (PostgreSQL)
-- V10: Party portal links that expire and can be revoked or replaced.
--      - access_token held the working link in readable form and never expired.
--        It is dropped, not migrated: any link issued before V10 stops being valid.
--      - only a SHA-256 hash of the token is stored, so the database cannot
--        be used to recover a working link.
-- ============================================================

ALTER TABLE immiauto_db.party_profiles
    DROP COLUMN access_token;

ALTER TABLE immiauto_db.party_profiles
    ADD COLUMN access_token_hash VARCHAR(255);

ALTER TABLE immiauto_db.party_profiles
    ADD COLUMN token_expires_at TIMESTAMP WITH TIME ZONE;

ALTER TABLE immiauto_db.party_profiles
    ADD COLUMN token_revoked_at TIMESTAMP WITH TIME ZONE;

CREATE UNIQUE INDEX uq_party_profiles_access_token_hash
    ON immiauto_db.party_profiles (access_token_hash);
