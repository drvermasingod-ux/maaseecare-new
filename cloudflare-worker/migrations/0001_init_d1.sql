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

CREATE TABLE IF NOT EXISTS reviews (
  id TEXT PRIMARY KEY,
  owner_uid TEXT NOT NULL,
  display_name TEXT NOT NULL,
  district TEXT NOT NULL,
  state TEXT NOT NULL,
  journey TEXT NOT NULL DEFAULT 'PREGNANT',
  rating INTEGER NOT NULL,
  problem_faced TEXT NOT NULL DEFAULT '',
  expected_what TEXT NOT NULL DEFAULT '',
  what_to_fix_next TEXT NOT NULL DEFAULT '',
  what_worked_well TEXT NOT NULL DEFAULT '',
  what_to_improve TEXT NOT NULL DEFAULT '',
  how_it_helped TEXT NOT NULL DEFAULT '',
  message TEXT NOT NULL DEFAULT '',
  photo_object_key TEXT NOT NULL DEFAULT '',
  photo_mime TEXT NOT NULL DEFAULT '',
  photo_data_url TEXT NOT NULL DEFAULT '',
  consent_public INTEGER NOT NULL DEFAULT 1,
  status TEXT NOT NULL DEFAULT 'PUBLISHED',
  featured INTEGER NOT NULL DEFAULT 0,
  admin_reply TEXT NOT NULL DEFAULT '',
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_reviews_status_created ON reviews (status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_reviews_owner ON reviews (owner_uid, created_at DESC);

