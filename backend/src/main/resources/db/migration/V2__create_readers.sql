-- Readers: people with an account (RN01-RN04)
CREATE TABLE readers (
    id            uuid         PRIMARY KEY,
    name          varchar(100) NOT NULL,
    email         varchar(254) NOT NULL,
    password_hash varchar(72)  NOT NULL,
    created_at    timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT uk_readers_email UNIQUE (email),
    -- The application normalizes the email; the database refuses anything that slipped through
    CONSTRAINT ck_readers_email_normalized CHECK (email = lower(btrim(email)))
);
