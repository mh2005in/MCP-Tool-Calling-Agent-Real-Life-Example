-- ============================================================
-- Immigration Automation - Database Schema (PostgreSQL)
-- V11: One client portal link per case, with the same lifecycle as party links (V10).
--      Replaces the public checklist address that needed only a case id.
-- ============================================================

ALTER TABLE immiauto_db.immigration_cases
    ADD COLUMN client_link_token_hash VARCHAR(255);

ALTER TABLE immiauto_db.immigration_cases
    ADD COLUMN client_link_expires_at TIMESTAMP WITH TIME ZONE;

ALTER TABLE immiauto_db.immigration_cases
    ADD COLUMN client_link_revoked_at TIMESTAMP WITH TIME ZONE;

CREATE UNIQUE INDEX uq_immigration_cases_client_link_token_hash
    ON immiauto_db.immigration_cases (client_link_token_hash);
