-- ============================================
-- Migration: V4__ADD_PASSWORD.sql
-- Agrega la columna password (hash bcrypt) para autenticación JWT
-- ============================================

ALTER TABLE users ADD COLUMN IF NOT EXISTS password VARCHAR(100);

-- Backfill de usuarios existentes con password de prueba "admin123" (hash bcrypt)
UPDATE users SET password = '$2b$10$xwEiWZGzCvqDIbsgf3Q7hOWFIDkzXfc5kInEHcawnS8TIFFx09s7m'
WHERE password IS NULL;

ALTER TABLE users ALTER COLUMN password SET NOT NULL;
