-- ============================================================
-- Todo App Database Schema (PostgreSQL)
-- ============================================================
-- Run this once against your PostgreSQL database, e.g.:
--   psql -U postgres -d todoapp -f schema.sql
-- ============================================================

-- Create database (run separately, outside a transaction, if it doesn't exist yet)
-- CREATE DATABASE todoapp;

DROP TABLE IF EXISTS todos;

CREATE TABLE todos (
    id             BIGSERIAL PRIMARY KEY,
    title          VARCHAR(255)  NOT NULL,
    description    TEXT          NOT NULL,
    completed      BOOLEAN       NOT NULL DEFAULT FALSE,
    created_date   TIMESTAMP     NOT NULL DEFAULT NOW(),
    updated_date   TIMESTAMP     NOT NULL DEFAULT NOW()
);

-- Speeds up case-insensitive title search
CREATE INDEX idx_todos_title ON todos (LOWER(title));

-- Speeds up filtering/sorting by completion + date
CREATE INDEX idx_todos_completed ON todos (completed);
CREATE INDEX idx_todos_created_date ON todos (created_date DESC);

-- Sample seed data (optional - comment out if not wanted)
INSERT INTO todos (title, description, completed) VALUES
  ('Set up project', 'Initialize backend and frontend folders', TRUE),
  ('Design database schema', 'Create the todos table in PostgreSQL', TRUE),
  ('Build REST API', 'Implement CRUD endpoints using the custom ORM', FALSE),
  ('Build Angular UI', 'Create the dashboard with table, search, edit mode', FALSE);
