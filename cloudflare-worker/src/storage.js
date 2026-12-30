import { recordServerDiagnostic } from "./errorIntelligence.js";
/**
 * Maa See Care — Cloudflare D1 (SQLite) & R2 (Object Storage) Adapter
 *
 * Replaces Firestore completely with durable Cloudflare-native storage:
 * - D1 (`env.DB`): Stores ALL auth, payments, vouchers, Refer & Earn, family circle,
 *   analytics, free trial, admin staff, security logs, and R2 file metadata.
 * - R2 (`env.R2_BUCKET`): Stores medical reports/PDF/images (strictly per-UID isolated
 *   with DPDP deletion) AND the latest signed Android APK (`/download/maaseecare.apk`).
 */

const D1_INIT_STATEMENTS = [
  `CREATE TABLE IF NOT EXISTS app_kv (
    namespace TEXT NOT NULL,
    key TEXT NOT NULL,
    value TEXT NOT NULL,
    expires_at INTEGER,
    updated_at INTEGER NOT NULL,
    PRIMARY KEY (namespace, key)
  )`,
  `CREATE INDEX IF NOT EXISTS idx_app_kv_expires ON app_kv (expires_at)`,
  `CREATE TABLE IF NOT EXISTS r2_files (
    id TEXT PRIMARY KEY,
    owner_uid TEXT NOT NULL,
    object_key TEXT NOT NULL UNIQUE,
    filename TEXT NOT NULL,
    content_type TEXT NOT NULL,
    size_bytes INTEGER NOT NULL,
    category TEXT NOT NULL DEFAULT 'MEDICAL_REPORT',
    created_at TEXT NOT NULL
  )`,
  `CREATE INDEX IF NOT EXISTS idx_r2_files_owner ON r2_files (owner_uid, created_at DESC)`,
  `CREATE TABLE IF NOT EXISTS apk_releases (
    id TEXT PRIMARY KEY,
    version_name TEXT NOT NULL,
    object_key TEXT NOT NULL,
    size_bytes INTEGER NOT NULL,
    sha256_hex TEXT NOT NULL,
    uploaded_by TEXT NOT NULL,
    created_at TEXT NOT NULL
  )`,
  `CREATE TABLE IF NOT EXISTS apk_download_events (
    id TEXT PRIMARY KEY,
    version_name TEXT NOT NULL DEFAULT '',
    object_key TEXT NOT NULL,
    source TEXT NOT NULL DEFAULT 'apk',
    downloaded_at TEXT NOT NULL
  )`,
];

// Upgrade existing APK analytics tables without resetting historical events.
async function ensureDownloadSourceColumn(db) {
  try {
    await db.prepare("ALTER TABLE apk_download_events ADD COLUMN source TEXT NOT NULL DEFAULT 'apk'").run();
  } catch (error) {
    if (!String(error?.message || error).toLowerCase().includes("duplicate column")) throw error;
  }
}

let d1SchemaReadyRef = new WeakSet();

export async function ensureD1Schema(db) {
  if (!db || d1SchemaReadyRef.has(db)) return;
  for (const sql of D1_INIT_STATEMENTS) {
    await db.prepare(sql).run();
  }
  await ensureDownloadSourceColumn(db);
  d1SchemaReadyRef.add(db);
}

/**
 * KV-compatible adapter backed by Cloudflare D1 (SQLite).
 * Keeps 100% compatibility with all existing auth, payment, referEarn, family & admin modules.
 */
export function createD1KvAdapter(db, namespace = "default") {
  return {
    async get(key) {
      await ensureD1Schema(db);
      const row = await db
        .prepare("SELECT value, expires_at FROM app_kv WHERE namespace = ? AND key = ?")
        .bind(namespace, String(key))
        .first();
      if (!row) return null;
      if (row.expires_at && Number(row.expires_at) <= Date.now()) {
        await db
          .prepare("DELETE FROM app_kv WHERE namespace = ? AND key = ?")
          .bind(namespace, String(key))
          .run();
        return null;
      }
      return row.value;
    },
    async put(key, value, opts = {}) {
      await ensureD1Schema(db);
      const nowMs = Date.now();
      const expiresAt = opts?.expirationTtl
        ? nowMs + Number(opts.expirationTtl) * 1000
        : null;
      await db
        .prepare(
          `INSERT INTO app_kv (namespace, key, value, expires_at, updated_at)
           VALUES (?, ?, ?, ?, ?)
           ON CONFLICT(namespace, key) DO UPDATE SET
             value = excluded.value,
             expires_at = excluded.expires_at,
             updated_at = excluded.updated_at`
        )
        .bind(namespace, String(key), String(value), expiresAt, nowMs)
        .run();
    },
    async delete(key) {
      await ensureD1Schema(db);
      await db
        .prepare("DELETE FROM app_kv WHERE namespace = ? AND key = ?")
        .bind(namespace, String(key))
        .run();
    },
    async list({ prefix = "", limit = 100 } = {}) {
      await ensureD1Schema(db);
      const safeLimit = Math.max(1, Math.min(1000, Number(limit || 100)));
      const nowMs = Date.now();
      const res = await db
        .prepare(
          `SELECT key FROM app_kv
           WHERE namespace = ? AND key LIKE ? AND (expires_at IS NULL OR expires_at > ?)
           ORDER BY key ASC LIMIT ?`
        )
        .bind(namespace, `${prefix}%`, nowMs, safeLimit)
        .all();
      const keys = (res?.results || []).map((r) => ({ name: r.key }));
      return { keys, list_complete: keys.length < safeLimit };
    },
  };
}

export function createResilientKvAdapter(kvStore, d1Store) {
  const kv = kvStore || null;
  const d1 = d1Store || null;
  return {
    async get(key) {
      if (d1) {
        try {
          const v = await d1.get(key);
          if (v !== null && v !== undefined) return v;
        } catch (e) {
          console.warn("d1 get failed:", e && e.message);
        }
      }
      if (kv) {
        try {
          return await kv.get(key);
        } catch (e) {
          console.warn("kv get failed:", e && e.message);
          return null;
        }
      }
      return null;
    },
    async put(key, value, opts = {}) {
      if (kv) {
        try {
          await kv.put(key, value, opts);
          return;
        } catch (e) {
          console.warn("kv put failed, falling back to d1:", e && e.message);
        }
      }
      if (d1) {
        await d1.put(key, value, opts);
        return;
      }
      throw new Error("No storage backend available.");
    },
    async delete(key) {
      if (kv) {
        try { await kv.delete(key); } catch (e) { console.warn("kv delete failed:", e && e.message); }
      }
      if (d1) {
        try { await d1.delete(key); } catch (e) { console.warn("d1 delete failed:", e && e.message); }
      }
    },
    async list(opts = {}) {
      if (d1) {
        try {
          const r = await d1.list(opts);
          if (r && Array.isArray(r.keys) && r.keys.length > 0) return r;
        } catch (e) {
          console.warn("d1 list failed:", e && e.message);
        }
      }
      if (kv) {
        try { return await kv.list(opts); } catch (e) { console.warn("kv list failed:", e && e.message); }
      }
      return { keys: [], list_complete: true };
    },
  };
}

export function getStorageMode(env) {
  if (env?.DB) return "D1";
  if (env?.AUTH_KV || env?.PAYMENTS_KV) return "KV";
  return "EPHEMERAL_MEMORY";
}

const ALLOWED_REPORT_TYPES = new Set([
  "application/pdf",
  "image/jpeg",
  "image/jpg",
  "image/png",
  "image/webp",
]);

const MAX_REPORT_BYTES = 10 * 1024 * 1024; // 10 MB
const MAX_APK_BYTES = 120 * 1024 * 1024; // 120 MB

function sanitizeFilename(raw, fallback = "file") {
  const cleaned = String(raw || "")
    .trim()
    .replace(/[^a-zA-Z0-9._-]/g, "_")
    .replace(/_+/g, "_")
    .slice(0, 80);
  return cleaned || fallback;
}

async function sha256HexBytes(buffer) {
  const digest = await crypto.subtle.digest("SHA-256", buffer);
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

async function saveFileMeta(env, helpers, meta) {
  if (env?.DB) {
    await ensureD1Schema(env.DB);
    await env.DB.prepare(
      `INSERT INTO r2_files (id, owner_uid, object_key, filename, content_type, size_bytes, category, created_at)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?)`
    )
      .bind(
        meta.id,
        meta.ownerUid,
        meta.objectKey,
        meta.filename,
        meta.contentType,
        meta.sizeBytes,
        meta.category || "MEDICAL_REPORT",
        meta.createdAt
      )
      .run();
    return;
  }
  const store = helpers.getPaymentsStore(env);
  await store.put(`r2_meta:${meta.id}`, JSON.stringify(meta));
  const rawList = await store.get(`r2_owner_list:${meta.ownerUid}`);
  const list = rawList ? JSON.parse(rawList) : [];
  await store.put(
    `r2_owner_list:${meta.ownerUid}`,
    JSON.stringify([meta.id, ...list.filter((id) => id !== meta.id)].slice(0, 200))
  );
}

async function removeLegacyFileMeta(store, meta) {
  if (!store || !meta?.id || !meta?.ownerUid) return;
  await store.delete(`r2_meta:${meta.id}`);
  const rawList = await store.get(`r2_owner_list:${meta.ownerUid}`);
  const list = rawList ? JSON.parse(rawList) : [];
  await store.put(
    `r2_owner_list:${meta.ownerUid}`,
    JSON.stringify(list.filter((id) => id !== meta.id))
  );
}

async function getFileMeta(env, helpers, fileId) {
  const store = helpers.getPaymentsStore(env);
  if (env?.DB) {
    await ensureD1Schema(env.DB);
    const row = await env.DB.prepare(
      "SELECT id, owner_uid, object_key, filename, content_type, size_bytes, category, created_at FROM r2_files WHERE id = ?"
    )
      .bind(fileId)
      .first();
    if (row) {
      return {
        id: row.id,
        ownerUid: row.owner_uid,
        objectKey: row.object_key,
        filename: row.filename,
        contentType: row.content_type,
        sizeBytes: Number(row.size_bytes || 0),
        category: row.category,
        createdAt: row.created_at,
      };
    }

    // One-time lazy migration keeps reports uploaded before D1 was bound accessible.
    const legacyRaw = await store.get(`r2_meta:${fileId}`);
    if (!legacyRaw) return null;
    const legacyMeta = JSON.parse(legacyRaw);
    await saveFileMeta(env, helpers, legacyMeta);
    await removeLegacyFileMeta(store, legacyMeta);
    return legacyMeta;
  }
  const raw = await store.get(`r2_meta:${fileId}`);
  return raw ? JSON.parse(raw) : null;
}

async function listFileMetasForOwner(env, helpers, ownerUid) {
  const store = helpers.getPaymentsStore(env);
  if (env?.DB) {
    await ensureD1Schema(env.DB);
    const res = await env.DB.prepare(
      "SELECT id, owner_uid, object_key, filename, content_type, size_bytes, category, created_at FROM r2_files WHERE owner_uid = ? ORDER BY created_at DESC LIMIT 100"
    )
      .bind(ownerUid)
      .all();
    const items = (res?.results || []).map((row) => ({
      id: row.id,
      ownerUid: row.owner_uid,
      objectKey: row.object_key,
      filename: row.filename,
      contentType: row.content_type,
      sizeBytes: Number(row.size_bytes || 0),
      category: row.category,
      createdAt: row.created_at,
    }));

    // Merge and lazily migrate any pre-existing KV metadata not yet in D1.
    const rawList = await store.get(`r2_owner_list:${ownerUid}`);
    const legacyIds = rawList ? JSON.parse(rawList) : [];
    for (const id of legacyIds.slice(0, 100)) {
      if (items.some((item) => item.id === id)) continue;
      const legacy = await getFileMeta(env, helpers, id);
      if (legacy && legacy.ownerUid === ownerUid) items.push(legacy);
    }
    return items.sort((a, b) => String(b.createdAt).localeCompare(String(a.createdAt))).slice(0, 100);
  }

  const rawList = await store.get(`r2_owner_list:${ownerUid}`);
  const ids = rawList ? JSON.parse(rawList) : [];
  const items = [];
  for (const id of ids.slice(0, 100)) {
    const m = await getFileMeta(env, helpers, id);
    if (m) items.push(m);
  }
  return items;
}

async function deleteFileMeta(env, helpers, meta) {
  const store = helpers.getPaymentsStore(env);
  if (env?.DB) {
    await ensureD1Schema(env.DB);
    await env.DB.prepare("DELETE FROM r2_files WHERE id = ?").bind(meta.id).run();
    await removeLegacyFileMeta(store, meta);
    return;
  }
  await removeLegacyFileMeta(store, meta);
}

/**
 * Handles R2 storage routes:
 * - POST   /api/storage/upload        (authenticated client uploads medical report/image/PDF)
 * - GET    /api/storage/files         (authenticated client lists ONLY own files)
 * - GET    /api/storage/file/:id      (strict owner check before streaming R2 bytes)
 * - DELETE /api/storage/file/:id      (DPDP Right to Erasure: deletes from R2 + D1)
 * - POST   /api/admin/apk/upload      (admin uploads signed APK binary to R2)
 * - GET    /download/maaseecare.apk   (public download gated by Admin APK Live / Coming Soon toggle)
 */
export async function handleStorageRoutes(request, url, env, helpers) {
  const path = url.pathname;
  const { jsonResponse, htmlResponse, parseAndValidateBearerToken, getEffectiveApkConfig, verifyAdminSession } = helpers;

  // 1. Public APK download from R2 (gated by Admin Website Live / Coming Soon toggle)
  if (request.method === "GET" && path === "/download/maaseecare.apk") {
    const apkCfg = getEffectiveApkConfig ? await getEffectiveApkConfig(env, helpers) : {};
    const apkAccess = apkCfg?.apkAccess || {};
    const downloadEnabled =
      apkAccess.apkDownloadEnabled !== false &&
      apkCfg?.apkDownloadEnabled !== false &&
      apkCfg?.websiteMode !== "COMING_SOON" &&
      apkAccess.accessMode !== "MAINTENANCE_LOCK";
    const comingSoonMsg =
      apkAccess.comingSoonMessage ||
      apkCfg?.comingSoonMessage ||
      "Our official Android APK update is coming soon. Please check back shortly.";
    if (!downloadEnabled) {
      const escapedMsg = String(comingSoonMsg)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;");
      const bodyHtml = `<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"/>
        <title>Maa See Care — Coming Soon</title></head>
        <body style="font-family:sans-serif;text-align:center;padding:48px;background:#F6F2FF;color:#1D1842">
        <h1>Maa See Care App — Coming Soon</h1>
        <p>${escapedMsg}</p>
        </body></html>`;
      if (htmlResponse) {
        return htmlResponse(bodyHtml, 503);
      }
      return new Response(bodyHtml, {
        status: 503,
        headers: {
          "Content-Type": "text/html; charset=utf-8",
          "X-Content-Type-Options": "nosniff",
          "Cache-Control": "no-store",
        },
      });
    }
    if (!env?.R2_BUCKET) {
      return jsonResponse({ ok: false, error: "R2_BUCKET is not bound yet. Please bind R2 in Cloudflare Wrangler settings." }, 503);
    }
    const obj = await env.R2_BUCKET.get("apk/maaseecare-latest.apk");
    if (!obj) {
      return jsonResponse({ ok: false, error: "APK has not been uploaded to R2 yet. Upload via Admin Portal or Wrangler." }, 404);
    }
    const version = obj.customMetadata?.versionName || "latest";
    // Count successful download responses when the APK object is available.
    // This records a request/stream start, not proof that the entire transfer completed.
    if (env?.DB) {
      try {
        await ensureD1Schema(env.DB);
        await env.DB.prepare(
          "INSERT INTO apk_download_events (id, version_name, object_key, source, downloaded_at) VALUES (?, ?, ?, ?, ?)"
        ).bind(crypto.randomUUID(), version, "apk/maaseecare-latest.apk", String(url.searchParams.get("source") || "apk").toLowerCase() === "qr" ? "qr" : "apk", new Date().toISOString()).run();
      } catch (error) {
        console.error("APK download analytics event could not be stored.", error);
      }
    }
    return new Response(obj.body, {
      status: 200,
      headers: {
        "Content-Type": "application/vnd.android.package-archive",
        "Content-Disposition": `attachment; filename="MaaSeeCare-${sanitizeFilename(version, "latest")}.apk"`,
        "X-Content-Type-Options": "nosniff",
        "Cache-Control": "public, max-age=300",
      },
    });
  }

  // 2. Admin / GitHub Actions CI: POST /api/admin/apk/upload (uploads real .apk binary to R2)
  if (request.method === "POST" && path === "/api/admin/apk/upload") {
    let uploadedBy = "admin";
    const deploySecretHeader = request.headers.get("X-Deploy-Upload-Secret") || "";
    const configuredDeploySecret = String(env?.APK_UPLOAD_SHARED_SECRET || "").trim();
    let authorizedByCiSecret = false;

    if (deploySecretHeader && configuredDeploySecret) {
      const a = new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(deploySecretHeader)));
      const b = new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(configuredDeploySecret)));
      let diff = 0;
      for (let i = 0; i < a.length; i += 1) diff |= a[i] ^ b[i];
      if (diff === 0) {
        authorizedByCiSecret = true;
        uploadedBy = "github-actions-ci";
      }
    }

    if (!authorizedByCiSecret) {
      if (!verifyAdminSession) {
        return jsonResponse({ ok: false, error: "Admin verification helper missing." }, 500);
      }
      const adminAuth = await verifyAdminSession(request, env, helpers, "apk_distribution");
      if (!adminAuth.ok) {
        return jsonResponse({ ok: false, error: adminAuth.error }, adminAuth.status || 401);
      }
      uploadedBy = adminAuth.staff?.email || "admin";
    }
    if (!env?.R2_BUCKET) {
      return jsonResponse({ ok: false, error: "R2_BUCKET binding is missing in wrangler.toml." }, 503);
    }

    const versionName = sanitizeFilename(url.searchParams.get("version") || request.headers.get("X-APK-Version") || "1.0.0", "1.0.0");
    const buffer = await request.arrayBuffer();
    if (!buffer || buffer.byteLength < 100) {
      return jsonResponse({ ok: false, error: "APK binary payload is empty or invalid." }, 400);
    }
    if (buffer.byteLength > MAX_APK_BYTES) {
      return jsonResponse({ ok: false, error: "APK exceeds 120 MB upload limit." }, 413);
    }
    const sha256Hex = await sha256HexBytes(buffer);
    const objectKey = "apk/maaseecare-latest.apk";
    await env.R2_BUCKET.put(objectKey, buffer, {
      httpMetadata: { contentType: "application/vnd.android.package-archive" },
      customMetadata: { versionName, sha256Hex, uploadedBy },
    });

    const releaseId = `apk_${crypto.randomUUID().slice(0, 10)}`;
    const nowIso = new Date().toISOString();
    if (env?.DB) {
      await ensureD1Schema(env.DB);
      await env.DB.prepare(
        `INSERT INTO apk_releases (id, version_name, object_key, size_bytes, sha256_hex, uploaded_by, created_at)
         VALUES (?, ?, ?, ?, ?, ?, ?)`
      )
        .bind(releaseId, versionName, objectKey, buffer.byteLength, sha256Hex, uploadedBy, nowIso)
        .run();
    }

    const downloadUrl = `${url.origin}/download/maaseecare.apk`;
    const payStore = helpers.getPaymentsStore(env);
    await payStore.put(
      "latest_apk_release",
      JSON.stringify({
        releaseId,
        versionName,
        downloadPath: "/download/maaseecare.apk",
        downloadUrl,
        sizeBytes: buffer.byteLength,
        sha256Hex,
        uploadedBy,
        uploadedAt: nowIso,
      })
    );

    // Auto-sync live apkAccess config so public website + app update prompt reflect the new release immediately.
    try {
      const existingRaw = await payStore.get("admin_config:apk");
      const existingCfg = existingRaw ? JSON.parse(existingRaw) : {};
      const nextCfg = {
        ...existingCfg,
        apkAccess: {
          ...(existingCfg.apkAccess || {}),
          latestVersionName: versionName,
          sha256Checksum: sha256Hex,
          apkDownloadUrl: existingCfg?.apkAccess?.apkDownloadUrl || downloadUrl,
        },
        updatedAt: nowIso,
        updatedBy: uploadedBy,
      };
      await payStore.put("admin_config:apk", JSON.stringify(nextCfg));
    } catch {
      // Non-fatal: release record is already stored.
    }

    return jsonResponse({
      ok: true,
      releaseId,
      versionName,
      sizeBytes: buffer.byteLength,
      sha256Hex,
      uploadedBy,
      downloadUrl,
    });
  }

  // Only handle /api/storage/* below
  if (!path.startsWith("/api/storage/")) return null;

  // All client storage endpoints require verified Bearer auth
  const auth = await parseAndValidateBearerToken(request.headers.get("Authorization"), env);
  if (!auth.valid) {
    return jsonResponse({ ok: false, error: auth.error || "Sign in required." }, 401);
  }
  if (!env?.R2_BUCKET) {
    return jsonResponse({ ok: false, error: "R2_BUCKET is not bound yet. Bind R2 in Cloudflare Wrangler settings." }, 503);
  }

  // 3. POST /api/storage/upload (raw binary or multipart/form-data)
  if (request.method === "POST" && path === "/api/storage/upload") {
    const reqContentType = (request.headers.get("Content-Type") || "").toLowerCase();
    let fileBytes;
    let fileName = "report.pdf";
    let mimeType = "application/pdf";
    let category = "MEDICAL_REPORT";

    if (reqContentType.includes("multipart/form-data")) {
      const form = await request.formData();
      const file = form.get("file");
      if (!file || typeof file === "string") {
        return jsonResponse({ ok: false, error: "Missing 'file' field in multipart upload." }, 400);
      }
      fileName = sanitizeFilename(file.name, "report.pdf");
      mimeType = String(file.type || "application/pdf").toLowerCase();
      category = sanitizeFilename(form.get("category") || "MEDICAL_REPORT", "MEDICAL_REPORT").toUpperCase();
      fileBytes = await file.arrayBuffer();
    } else {
      mimeType = reqContentType.split(";")[0].trim() || "application/pdf";
      fileName = sanitizeFilename(url.searchParams.get("filename") || request.headers.get("X-File-Name") || "report.pdf", "report.pdf");
      category = sanitizeFilename(url.searchParams.get("category") || "MEDICAL_REPORT", "MEDICAL_REPORT").toUpperCase();
      fileBytes = await request.arrayBuffer();
    }

    if (!ALLOWED_REPORT_TYPES.has(mimeType)) {
      return jsonResponse({ ok: false, error: `Unsupported file type '${mimeType}'. Allowed: PDF, JPG, PNG, WEBP.` }, 400);
    }
    if (!fileBytes || fileBytes.byteLength === 0) {
      return jsonResponse({ ok: false, error: "File is empty." }, 400);
    }
    if (fileBytes.byteLength > MAX_REPORT_BYTES) {
      return jsonResponse({ ok: false, error: "File exceeds 10 MB limit." }, 413);
    }

    const fileId = `rep_${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`;
    const objectKey = `users/${auth.uid}/${fileId}_${fileName}`;
    let objectUploaded = false;
    const meta = {
      id: fileId,
      ownerUid: auth.uid,
      objectKey,
      filename: fileName,
      contentType: mimeType,
      sizeBytes: fileBytes.byteLength,
      category,
      createdAt: new Date().toISOString(),
    };
    try {
      await env.R2_BUCKET.put(objectKey, fileBytes, {
        httpMetadata: { contentType: mimeType },
        customMetadata: { ownerUid: auth.uid, filename: fileName, category },
      });
      objectUploaded = true;
      await saveFileMeta(env, helpers, meta);
    } catch (error) {
      if (objectUploaded) {
        try { await env.R2_BUCKET.delete(objectKey); } catch { /* orphan cleanup is best-effort */ }
      }
      const module = /PROFILE|AVATAR|IMAGE/i.test(category) || mimeType.startsWith("image/") ? "IMAGE_UPLOAD" : "REPORT_UPLOAD";
      await recordServerDiagnostic(env, { module, error, clientUid: auth.uid });
      return jsonResponse({ ok: false, code: "STORAGE_UPLOAD_FAILED", error: "Upload could not be completed because of a server-side storage problem. Please try again." }, 502);
    }

    return jsonResponse({
      ok: true,
      file: {
        id: meta.id,
        filename: meta.filename,
        contentType: meta.contentType,
        sizeBytes: meta.sizeBytes,
        category: meta.category,
        createdAt: meta.createdAt,
        downloadUrl: `${url.origin}/api/storage/file/${encodeURIComponent(meta.id)}`,
      },
    });
  }

  // 4. GET /api/storage/files (strictly lists ONLY caller's files)
  if (request.method === "GET" && path === "/api/storage/files") {
    const items = await listFileMetasForOwner(env, helpers, auth.uid);
    return jsonResponse({
      ok: true,
      files: items.map((m) => ({
        id: m.id,
        filename: m.filename,
        contentType: m.contentType,
        sizeBytes: m.sizeBytes,
        category: m.category,
        createdAt: m.createdAt,
        downloadUrl: `${url.origin}/api/storage/file/${encodeURIComponent(m.id)}`,
      })),
    });
  }

  // 5. GET or DELETE /api/storage/file/:fileId (strict owner-only access + DPDP erasure)
  const fileMatch = path.match(/^\/api\/storage\/file\/([^/]+)$/);
  if (fileMatch) {
    const fileId = decodeURIComponent(fileMatch[1]);
    const meta = await getFileMeta(env, helpers, fileId);
    if (!meta) {
      return jsonResponse({ ok: false, error: "File not found." }, 404);
    }
    if (meta.ownerUid !== auth.uid) {
      return jsonResponse({ ok: false, error: "Access denied. You can only access your own medical files." }, 403);
    }

    if (request.method === "DELETE") {
      await env.R2_BUCKET.delete(meta.objectKey);
      await deleteFileMeta(env, helpers, meta);
      return jsonResponse({ ok: true, deleted: true, id: meta.id });
    }

    if (request.method === "GET") {
      const obj = await env.R2_BUCKET.get(meta.objectKey);
      if (!obj) {
        return jsonResponse({ ok: false, error: "File blob missing from R2 storage." }, 404);
      }
      return new Response(obj.body, {
        status: 200,
        headers: {
          "Content-Type": meta.contentType,
          "Content-Disposition": `inline; filename="${sanitizeFilename(meta.filename, "report")}"`,
          "X-Content-Type-Options": "nosniff",
          "Cache-Control": "private, no-store",
        },
      });
    }
  }

  return jsonResponse({ ok: false, error: "Unknown storage endpoint." }, 404);
}
