-- Maa See Care Error Intelligence isolated D1 schema.
-- Apply only after staging review; this file does not mutate production by itself.
CREATE TABLE IF NOT EXISTS error_incidents (
  id TEXT PRIMARY KEY,
  fingerprint TEXT NOT NULL UNIQUE,
  module TEXT NOT NULL,
  error_code TEXT NOT NULL,
  message TEXT NOT NULL,
  severity TEXT NOT NULL DEFAULT 'MEDIUM',
  status TEXT NOT NULL DEFAULT 'NEW',
  first_seen_at TEXT NOT NULL,
  last_seen_at TEXT NOT NULL,
  occurrence_count INTEGER NOT NULL DEFAULT 1,
  affected_client_count INTEGER NOT NULL DEFAULT 1,
  app_version TEXT NOT NULL DEFAULT 'unknown',
  build_number TEXT NOT NULL DEFAULT 'unknown',
  sample_stack TEXT NOT NULL DEFAULT '',
  last_client_id TEXT NOT NULL,
  last_client_email_masked TEXT,
  root_cause TEXT,
  suggested_fix TEXT,
  source_file TEXT,
  source_line INTEGER,
  diagnosis_confidence REAL,
  diagnosis_provider TEXT,
  diagnosed_at TEXT
);
CREATE INDEX IF NOT EXISTS idx_error_incidents_status_last_seen ON error_incidents(status, last_seen_at DESC);
CREATE INDEX IF NOT EXISTS idx_error_incidents_module_severity ON error_incidents(module, severity);
CREATE TABLE IF NOT EXISTS error_event_occurrences (
  id TEXT PRIMARY KEY,
  incident_id TEXT NOT NULL REFERENCES error_incidents(id) ON DELETE CASCADE,
  client_id TEXT NOT NULL,
  app_version TEXT NOT NULL,
  build_number TEXT NOT NULL,
  occurred_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_error_occurrences_incident_time ON error_event_occurrences(incident_id, occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_error_occurrences_client ON error_event_occurrences(client_id);
CREATE TABLE IF NOT EXISTS error_fix_proposals (
  id TEXT PRIMARY KEY,
  incident_id TEXT NOT NULL REFERENCES error_incidents(id) ON DELETE CASCADE,
  version INTEGER NOT NULL,
  summary TEXT NOT NULL,
  proposed_change TEXT NOT NULL,
  impact_json TEXT NOT NULL,
  proposal_hash TEXT NOT NULL,
  status TEXT NOT NULL,
  created_by TEXT NOT NULL,
  created_at TEXT NOT NULL,
  decided_by TEXT,
  decision_reason TEXT,
  decided_at TEXT
);
CREATE INDEX IF NOT EXISTS idx_error_proposals_incident_created ON error_fix_proposals(incident_id, created_at DESC);
CREATE TABLE IF NOT EXISTS error_intelligence_audit (
  id TEXT PRIMARY KEY,
  entity_type TEXT NOT NULL,
  entity_id TEXT NOT NULL,
  action TEXT NOT NULL,
  actor_id TEXT NOT NULL,
  actor_email TEXT NOT NULL,
  detail_json TEXT NOT NULL,
  created_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_error_intelligence_audit_entity ON error_intelligence_audit(entity_type, entity_id, created_at DESC);

CREATE TABLE IF NOT EXISTS error_intelligence_notifications (
  id TEXT PRIMARY KEY,
  incident_id TEXT NOT NULL UNIQUE REFERENCES error_incidents(id) ON DELETE CASCADE,
  title TEXT NOT NULL,
  message TEXT NOT NULL,
  email_status TEXT NOT NULL DEFAULT 'PENDING',
  email_provider TEXT,
  created_at TEXT NOT NULL,
  email_sent_at TEXT,
  read_at TEXT
);
CREATE INDEX IF NOT EXISTS idx_error_notifications_created ON error_intelligence_notifications(created_at DESC);

CREATE TABLE IF NOT EXISTS error_diagnostics_consents (
  client_id TEXT PRIMARY KEY,
  enabled INTEGER NOT NULL DEFAULT 0 CHECK (enabled IN (0, 1)),
  updated_at TEXT NOT NULL
);


-- Admin-controlled global switch for app-side diagnostic intake (enabled by default).
CREATE TABLE IF NOT EXISTS error_intelligence_settings (
  setting_key TEXT PRIMARY KEY,
  setting_value TEXT NOT NULL,
  updated_at TEXT NOT NULL,
  updated_by TEXT NOT NULL DEFAULT 'SYSTEM'
);
INSERT OR IGNORE INTO error_intelligence_settings (setting_key, setting_value, updated_at, updated_by)
VALUES ('capture_enabled', '1', datetime('now'), 'SYSTEM');
