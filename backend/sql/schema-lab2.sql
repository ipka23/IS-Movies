BEGIN;

CREATE TABLE IF NOT EXISTS app_account (
    login VARCHAR(100) PRIMARY KEY,
    role TEXT NOT NULL CHECK (role IN ('USER', 'ADMIN')),
    salt TEXT NOT NULL,
    hash TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS import_history (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    login VARCHAR(100) NOT NULL REFERENCES app_account (login),
    status TEXT NOT NULL CHECK (status IN ('RUNNING', 'SUCCESS', 'FAILED')),
    added INTEGER
);

ALTER TABLE movie ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 1;

CREATE OR REPLACE FUNCTION award_long_movies(p_min_length INTEGER, p_oscars INTEGER)
RETURNS INTEGER AS $$
DECLARE
    updated_count INTEGER;
BEGIN
    UPDATE movie
    SET oscars_count = oscars_count + p_oscars, version = version + 1
    WHERE length > p_min_length;
    GET DIAGNOSTICS updated_count = ROW_COUNT;
    RETURN updated_count;
END;
$$ LANGUAGE plpgsql;

COMMIT;
