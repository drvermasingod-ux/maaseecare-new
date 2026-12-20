-- Maa See Care — Cloudflare D1 (SQLite) Database Schema
-- Replaces Firestore completely. Run via:
--   npx wrangler d1 migrations apply maaseecare-db --remote
-- OR paste directly into Cloudflare Dashboard -> Storage & Databases -> D1 -> Console

CREATE TABLE IF NOT EXISTS app_kv (
  namespace TEXT NOT NULL,
  key TEXT NOT NULL,
  value TEXT NOT NULL,
  expires_at INTEGER,
  updated_at INTEGER NOT NULL,
  PRIMARY KEY (namespace, key)
);

CREATE INDEX IF NOT EXISTS idx_app_kv_expires ON app_kv (expires_at);

CREATE TABLE IF NOT EXISTS r2_files (
  id TEXT PRIMARY KEY,
  owner_uid TEXT NOT NULL,
  object_key TEXT NOT NULL UNIQUE,
  filename TEXT NOT NULL,
  content_type TEXT NOT NULL,
  size_bytes INTEGER NOT NULL,
  category TEXT NOT NULL DEFAULT 'MEDICAL_REPORT',
  created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_r2_files_owner ON r2_files (owner_uid, created_at DESC);

CREATE TABLE IF NOT EXISTS apk_releases (
  id TEXT PRIMARY KEY,
  version_name TEXT NOT NULL,
  object_key TEXT NOT NULL,
  size_bytes INTEGER NOT NULL,
  sha256_hex TEXT NOT NULL,
  uploaded_by TEXT NOT NULL,
  created_at TEXT NOT NULL
);
