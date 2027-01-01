-- Add the Admin-controlled Error Intelligence capture switch.
CREATE TABLE IF NOT EXISTS error_intelligence_settings (
  setting_key TEXT PRIMARY KEY,
  setting_value TEXT NOT NULL,
  updated_at TEXT NOT NULL,
  updated_by TEXT NOT NULL DEFAULT 'SYSTEM'
);
INSERT OR IGNORE INTO error_intelligence_settings (setting_key, setting_value, updated_at, updated_by)
VALUES ('capture_enabled', '1', datetime('now'), 'SYSTEM');
