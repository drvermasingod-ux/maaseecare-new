const JOURNEY_TO_DB = Object.freeze({
  PREGNANT: "pregnant",
  CONCEIVE: "trying",
  IVF_IUI: "ivf",
  POSTPARTUM: "postpartum",
});

const DB_TO_JOURNEY = Object.freeze({
  pregnant: "PREGNANT",
  trying: "CONCEIVE",
  ivf: "IVF_IUI",
  postpartum: "POSTPARTUM",
});

const JOURNEY_CODES = new Set(Object.keys(JOURNEY_TO_DB));

function journeyCode(value) {
  const raw = String(value || "").trim().toUpperCase();
  if (JOURNEY_CODES.has(raw)) return raw;
  const fromDb = DB_TO_JOURNEY[String(value || "").trim().toLowerCase()];
  return fromDb || "";
}

function jsonObject(value) {
  if (value && typeof value === "object" && !Array.isArray(value)) return value;
  return {};
}

const initializedDatabases = new WeakSet();

function errorResponse(jsonResponse, status, errorCode, message) {
  return jsonResponse({ ok: false, errorCode, message }, status);
}

async function ensureClientProfileSchema(db) {
  if (initializedDatabases.has(db)) return;
  await db.prepare(`
    CREATE TABLE IF NOT EXISTS profiles (
      user_id TEXT PRIMARY KEY,
      email TEXT NOT NULL DEFAULT '',
      display_name TEXT NOT NULL DEFAULT '',
      phone TEXT,
      journey TEXT CHECK(journey IN ('pregnant','ivf','postpartum','trying')),
      profile_json TEXT NOT NULL DEFAULT '{}',
      created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
      updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
    )
  `).run();
  await db.prepare(`
    CREATE TABLE IF NOT EXISTS user_data (
      user_id TEXT NOT NULL,
      resource TEXT NOT NULL,
      item_id TEXT NOT NULL,
      payload TEXT NOT NULL,
      updated_at TEXT NOT NULL,
      PRIMARY KEY(user_id, resource, item_id)
    )
  `).run();
  await db.prepare(
    "CREATE INDEX IF NOT EXISTS idx_user_data_user_resource_updated ON user_data(user_id, resource, updated_at)"
  ).run();
  initializedDatabases.add(db);
}

async function getProfileRow(db, uid) {
  return db.prepare(
    "SELECT user_id, email, display_name, phone, journey, profile_json, created_at, updated_at FROM profiles WHERE user_id = ?"
  ).bind(uid).first();
}

async function getJourneyRow(db, uid, code) {
  const dbJourney = JOURNEY_TO_DB[code];
  const itemId = `${dbJourney}_active`;
  return db.prepare(
    "SELECT item_id, payload, updated_at FROM user_data WHERE user_id = ? AND resource = 'journey_profiles' AND item_id = ?"
  ).bind(uid, itemId).first();
}

async function saveJourneyRow(db, uid, code, payload, updatedAt) {
  const itemId = `${JOURNEY_TO_DB[code]}_active`;
  await db.prepare(`
    INSERT INTO user_data (user_id, resource, item_id, payload, updated_at)
    VALUES (?, 'journey_profiles', ?, ?, ?)
    ON CONFLICT(user_id, resource, item_id) DO UPDATE SET
      payload = excluded.payload,
      updated_at = excluded.updated_at
  `).bind(uid, itemId, JSON.stringify(payload), updatedAt).run();
}

export async function handleClientProfileRoutes(request, url, env, helpers) {
  const path = url.pathname;
  const isClientRoute =
    path === "/api/client/profile" ||
    path === "/api/client/onboarding" ||
    path === "/api/client/onboarding/status" ||
    path === "/api/client/journeys" ||
    path === "/api/client/journeys/transition" ||
    /^\/api\/client\/journeys\/[A-Za-z_-]+$/.test(path);

  if (!isClientRoute) return null;

  const { jsonResponse, parseAndValidateBearerToken } = helpers;
  const auth = await parseAndValidateBearerToken(request.headers.get("Authorization"), env);
  if (!auth.valid) {
    return errorResponse(jsonResponse, 401, "UNAUTHENTICATED", auth.error || "Please sign in again.");
  }
  if (!env?.DB) {
    return errorResponse(jsonResponse, 503, "D1_NOT_CONFIGURED", "Client profile storage is temporarily unavailable. Please try again later.");
  }

  try {
    await ensureClientProfileSchema(env.DB);
    const uid = String(auth.uid || "").trim();
    if (!uid) return errorResponse(jsonResponse, 401, "INVALID_SESSION", "Your sign-in session is invalid. Please sign in again.");

    if (request.method === "GET" && (path === "/api/client/profile" || path === "/api/client/onboarding/status")) {
      const row = await getProfileRow(env.DB, uid);
      const profile = row ? jsonObject(JSON.parse(row.profile_json || "{}")) : null;
      return jsonResponse({
        ok: true,
        profile,
        onboardingCompleted: profile?.onboardingCompleted === true,
      });
    }

    if (request.method === "GET" && path === "/api/client/journeys") {
      const result = await env.DB.prepare(
        "SELECT item_id, payload, updated_at FROM user_data WHERE user_id = ? AND resource = 'journey_profiles' ORDER BY updated_at DESC"
      ).bind(uid).all();
      const journeys = (result?.results || []).map((row) => {
        const payload = jsonObject(JSON.parse(row.payload || "{}"));
        return { ...payload, id: row.item_id, updatedAt: row.updated_at };
      });
      return jsonResponse({ ok: true, journeys });
    }

    if (request.method === "GET" && path.startsWith("/api/client/journeys/")) {
      const code = journeyCode(path.split("/").pop());
      if (!code) return errorResponse(jsonResponse, 400, "INVALID_JOURNEY", "Choose a valid care journey.");
      const row = await getJourneyRow(env.DB, uid, code);
      return jsonResponse({ ok: true, journeyProfile: row ? jsonObject(JSON.parse(row.payload || "{}")) : null });
    }

    if (request.method === "POST" && path === "/api/client/onboarding") {
      const body = await request.json().catch(() => null);
      if (!body) return errorResponse(jsonResponse, 400, "INVALID_JSON", "The onboarding request is not valid JSON.");
      const inputProfile = jsonObject(body.profile);
      const inputJourney = jsonObject(body.journeyProfile);
      const code = journeyCode(inputProfile.activeJourney || inputJourney.journeyType);
      if (!code || journeyCode(inputJourney.journeyType) !== code) {
        return errorResponse(jsonResponse, 400, "JOURNEY_MISMATCH", "The selected care journey does not match the submitted details.");
      }
      const fullName = String(inputProfile.fullName || "").trim();
      if (fullName.length < 2) return errorResponse(jsonResponse, 400, "PROFILE_NAME_REQUIRED", "Please enter your full name.");
      const now = new Date().toISOString();
      const existing = await getProfileRow(env.DB, uid);
      const accountId = String(inputProfile.accountId || existing?.profile_json && JSON.parse(existing.profile_json)?.accountId || "").trim()
        || await helpers.allocateNextAccountId(env);
      const profile = {
        ...inputProfile,
        userId: uid,
        accountId,
        email: String(auth.email || inputProfile.email || existing?.email || "").trim().toLowerCase(),
        activeJourney: code,
        onboardingCompleted: false,
        createdAt: existing?.created_at || now,
        updatedAt: now,
      };
      const journeyProfile = {
        ...inputJourney,
        userId: uid,
        journeyType: code,
        status: "ACTIVE",
        createdAt: now,
        updatedAt: now,
      };
      const dbJourney = JOURNEY_TO_DB[code];

      // D1 batch is transactional: the completion flag is the final statement and
      // cannot commit unless both the root profile and selected journey are saved.
      await env.DB.batch([
        env.DB.prepare(`
          INSERT INTO profiles (user_id, email, display_name, phone, journey, profile_json, created_at, updated_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?)
          ON CONFLICT(user_id) DO UPDATE SET
            email = excluded.email,
            display_name = excluded.display_name,
            phone = excluded.phone,
            journey = excluded.journey,
            profile_json = excluded.profile_json,
            updated_at = excluded.updated_at
        `).bind(uid, profile.email, fullName, String(profile.mobileNumber || ""), dbJourney, JSON.stringify(profile), profile.createdAt, now),
        env.DB.prepare(`
          INSERT INTO user_data (user_id, resource, item_id, payload, updated_at)
          VALUES (?, 'journey_profiles', ?, ?, ?)
          ON CONFLICT(user_id, resource, item_id) DO UPDATE SET
            payload = excluded.payload,
            updated_at = excluded.updated_at
        `).bind(uid, `${dbJourney}_active`, JSON.stringify(journeyProfile), now),
        env.DB.prepare(
          "UPDATE profiles SET profile_json = ?, updated_at = ? WHERE user_id = ?"
        ).bind(JSON.stringify({ ...profile, onboardingCompleted: true }), now, uid),
      ]);

      const savedProfile = { ...profile, onboardingCompleted: true, updatedAt: now };
      // Audit logging is deliberately best-effort and is never part of onboarding success.
      try {
        await env.DB.prepare(
          "INSERT INTO audit_events (id, actor_id, action, resource, record_id, created_at) VALUES (?, ?, ?, ?, ?, ?)"
        ).bind(crypto.randomUUID(), uid, "ONBOARDING_COMPLETED", "client_profile", uid, now).run();
      } catch {
        // Core profile + journey transaction has already committed.
      }
      return jsonResponse({ ok: true, profile: savedProfile, journeyProfile, onboardingCompleted: true });
    }

    if (request.method === "PATCH" && path === "/api/client/profile") {
      const body = await request.json().catch(() => null);
      const row = await getProfileRow(env.DB, uid);
      if (!row) return errorResponse(jsonResponse, 404, "PROFILE_NOT_FOUND", "Your profile has not been created yet.");
      if (!body || !body.fields || typeof body.fields !== "object") {
        return errorResponse(jsonResponse, 400, "INVALID_PROFILE_UPDATE", "No profile changes were supplied.");
      }
      const current = jsonObject(JSON.parse(row.profile_json || "{}"));
      const fields = jsonObject(body.fields);
      delete fields.userId;
      delete fields.createdAt;
      delete fields.onboardingCompleted;
      const updated = { ...current, ...fields, userId: uid, onboardingCompleted: current.onboardingCompleted === true, updatedAt: new Date().toISOString() };
      const code = journeyCode(updated.activeJourney) || "PREGNANT";
      await env.DB.prepare(
        "UPDATE profiles SET email = ?, display_name = ?, phone = ?, journey = ?, profile_json = ?, updated_at = ? WHERE user_id = ?"
      ).bind(
        String(updated.email || row.email || ""),
        String(updated.fullName || row.display_name || ""),
        String(updated.mobileNumber || row.phone || ""),
        JOURNEY_TO_DB[code],
        JSON.stringify(updated),
        updated.updatedAt,
        uid
      ).run();
      return jsonResponse({ ok: true, profile: updated, onboardingCompleted: updated.onboardingCompleted === true });
    }

    if (request.method === "PUT" && path === "/api/client/profile") {
      const body = await request.json().catch(() => null);
      if (!body || !body.profile || typeof body.profile !== "object") {
        return errorResponse(jsonResponse, 400, "INVALID_PROFILE", "Profile details were not supplied.");
      }
      const input = jsonObject(body.profile);
      const row = await getProfileRow(env.DB, uid);
      const now = new Date().toISOString();
      if (!row) {
        const fullName = String(input.fullName || "").trim();
        if (fullName.length < 2) return errorResponse(jsonResponse, 400, "PROFILE_NAME_REQUIRED", "Please enter your full name.");
        const code = journeyCode(input.activeJourney) || "PREGNANT";
        const accountId = String(input.accountId || "").trim() || await helpers.allocateNextAccountId(env);
        const created = {
          ...input,
          userId: uid,
          accountId,
          email: String(auth.email || input.email || "").trim().toLowerCase(),
          activeJourney: code,
          onboardingCompleted: false,
          createdAt: now,
          updatedAt: now,
        };
        await env.DB.prepare(
          "INSERT INTO profiles (user_id, email, display_name, phone, journey, profile_json, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)"
        ).bind(
          uid,
          created.email,
          fullName,
          String(created.mobileNumber || ""),
          JOURNEY_TO_DB[code],
          JSON.stringify(created),
          now,
          now
        ).run();
        return jsonResponse({ ok: true, profile: created, onboardingCompleted: false }, 201);
      }
      const current = jsonObject(JSON.parse(row.profile_json || "{}"));
      const updated = { ...current, ...input, userId: uid, onboardingCompleted: current.onboardingCompleted === true, updatedAt: now };
      const code = journeyCode(updated.activeJourney) || "PREGNANT";
      await env.DB.prepare(
        "UPDATE profiles SET email = ?, display_name = ?, phone = ?, journey = ?, profile_json = ?, updated_at = ? WHERE user_id = ?"
      ).bind(
        String(updated.email || row.email || ""),
        String(updated.fullName || row.display_name || ""),
        String(updated.mobileNumber || row.phone || ""),
        JOURNEY_TO_DB[code],
        JSON.stringify(updated),
        updated.updatedAt,
        uid
      ).run();
      return jsonResponse({ ok: true, profile: updated, onboardingCompleted: updated.onboardingCompleted === true });
    }

    if (request.method === "PUT" && path.startsWith("/api/client/journeys/")) {
      const code = journeyCode(path.split("/").pop());
      if (!code) return errorResponse(jsonResponse, 400, "INVALID_JOURNEY", "Choose a valid care journey.");
      const body = await request.json().catch(() => null);
      const input = jsonObject(body?.journeyProfile);
      const now = new Date().toISOString();
      const payload = { ...input, userId: uid, journeyType: code, status: "ACTIVE", updatedAt: now };
      await saveJourneyRow(env.DB, uid, code, payload, now);
      return jsonResponse({ ok: true, journeyProfile: payload });
    }

    if (request.method === "POST" && path === "/api/client/journeys/transition") {
      const body = await request.json().catch(() => null);
      const fromCode = journeyCode(body?.fromJourney);
      const toCode = journeyCode(body?.toJourney);
      const input = jsonObject(body?.journeyProfile);
      if (!fromCode || !toCode || journeyCode(input.journeyType) !== toCode) {
        return errorResponse(jsonResponse, 400, "INVALID_JOURNEY_TRANSITION", "The selected care journey is not valid.");
      }
      const row = await getProfileRow(env.DB, uid);
      if (!row) return errorResponse(jsonResponse, 404, "PROFILE_NOT_FOUND", "Your profile has not been created yet.");
      const now = new Date().toISOString();
      const current = jsonObject(JSON.parse(row.profile_json || "{}"));
      const active = { ...input, userId: uid, journeyType: toCode, status: "ACTIVE", updatedAt: now };
      const statements = [];
      if (fromCode !== toCode) {
        const old = await getJourneyRow(env.DB, uid, fromCode);
        if (old) {
          const archived = { ...jsonObject(JSON.parse(old.payload || "{}")), status: "ARCHIVED", updatedAt: now };
          statements.push(env.DB.prepare(
            "UPDATE user_data SET payload = ?, updated_at = ? WHERE user_id = ? AND resource = 'journey_profiles' AND item_id = ?"
          ).bind(JSON.stringify(archived), now, uid, old.item_id));
        }
      }
      const itemId = `${JOURNEY_TO_DB[toCode]}_active`;
      statements.push(env.DB.prepare(`
        INSERT INTO user_data (user_id, resource, item_id, payload, updated_at)
        VALUES (?, 'journey_profiles', ?, ?, ?)
        ON CONFLICT(user_id, resource, item_id) DO UPDATE SET payload = excluded.payload, updated_at = excluded.updated_at
      `).bind(uid, itemId, JSON.stringify(active), now));
      const updatedProfile = { ...current, activeJourney: toCode, onboardingCompleted: true, updatedAt: now };
      statements.push(env.DB.prepare(
        "UPDATE profiles SET journey = ?, profile_json = ?, updated_at = ? WHERE user_id = ?"
      ).bind(JOURNEY_TO_DB[toCode], JSON.stringify(updatedProfile), now, uid));
      await env.DB.batch(statements);
      return jsonResponse({ ok: true, profile: updatedProfile, journeyProfile: active, onboardingCompleted: true });
    }

    return errorResponse(jsonResponse, 405, "METHOD_NOT_ALLOWED", "This operation is not supported for this endpoint.");
  } catch (error) {
    console.error("Client profile D1 route failed", error);
    return errorResponse(jsonResponse, 500, "CLIENT_PROFILE_STORAGE_ERROR", "Could not save client profile data. Please try again.");
  }
}
