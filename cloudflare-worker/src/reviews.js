/**
 * Maa See Care — Client Reviews (1–5★ Dynamic Feedback) & Founder Message Module
 *
 * Persistence: Cloudflare D1 (`reviews` table + `app_kv` fallback) & R2 (`env.R2_BUCKET`).
 * Zero Firestore required.
 *
 * DPDP Privacy Rules:
 * - Public feed NEVER leaks client email, phone, Account ID, or UID.
 * - Client photo & review appear publicly ONLY when `consentPublic === true`.
 * - Deleting a review removes BOTH the D1 row AND the R2 photo blob (Right to Erasure).
 */

import { ensureD1Schema } from "./storage.js";

const REVIEWS_D1_SQL = [
  `CREATE TABLE IF NOT EXISTS reviews (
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
  )`,
  `CREATE INDEX IF NOT EXISTS idx_reviews_status_created ON reviews (status, created_at DESC)`,
  `CREATE INDEX IF NOT EXISTS idx_reviews_owner ON reviews (owner_uid, created_at DESC)`,
];

let reviewsSchemaReady = new WeakSet();

async function ensureReviewsSchema(db) {
  if (!db || reviewsSchemaReady.has(db)) return;
  await ensureD1Schema(db);
  for (const sql of REVIEWS_D1_SQL) {
    await db.prepare(sql).run();
  }
  reviewsSchemaReady.add(db);
}

/**
 * Distinct rating-specific prompt sets for 1★, 2★, 3★, 4★, and 5★.
 */
export const RATING_PROMPTS = {
  1: {
    labelEn: "Very Poor — Tell us what went wrong",
    labelHi: "बहुत परेशानी हुई — हमें अपनी दिक्कत बताएं",
    sentiment: "CRITICAL",
    fields: [
      { key: "problemFaced", labelEn: "What problem / issue did you face?", labelHi: "आपको क्या दिक्कत या problem हुई?", required: true },
      { key: "expectedWhat", labelEn: "What were you hoping / expecting from the app?", labelHi: "आपको इस ऐप से क्या चाहिए था?", required: true },
      { key: "whatToFixNext", labelEn: "What should we fix or change immediately?", labelHi: "अब हमें तुरंत क्या सुधार करना चाहिए?", required: false },
    ],
  },
  2: {
    labelEn: "Needs Improvement — What is missing?",
    labelHi: "सुधार की ज़रूरत — क्या कमी लगी?",
    sentiment: "LOW",
    fields: [
      { key: "problemFaced", labelEn: "Which part or feature felt difficult/missing?", labelHi: "कौन-सा फीचर या मदद अधूरी लगी?", required: true },
      { key: "expectedWhat", labelEn: "What new options/updates would you need?", labelHi: "आपके लिए क्या-क्या नए ऑप्शन लाने होंगे?", required: true },
      { key: "whatToFixNext", labelEn: "One improvement that would win your trust back?", labelHi: "कौन-सी एक चीज़ सुधारने से आपको खुशी होगी?", required: false },
    ],
  },
  3: {
    labelEn: "Average — Help us make it great",
    labelHi: "ठीक लगा — इसे और बेहतर बनाने में मदद करें",
    sentiment: "NEUTRAL",
    fields: [
      { key: "whatWorkedWell", labelEn: "What felt okay / useful so far?", labelHi: "अब तक क्या ठीक या उपयोगी लगा?", required: false },
      { key: "whatToImprove", labelEn: "What felt average and needs polish?", labelHi: "क्या चीज़ साधारण लगी जिसे और अच्छा बनाएं?", required: true },
      { key: "expectedWhat", labelEn: "What feature would make it 5★ for you?", labelHi: "ऐसा क्या जोड़ें जिससे आपको यह 5★ लगे?", required: false },
    ],
  },
  4: {
    labelEn: "Good — Glad we could help!",
    labelHi: "अच्छा लगा — खुशी हुई कि हम मदद कर पाए!",
    sentiment: "GOOD",
    fields: [
      { key: "whatWorkedWell", labelEn: "What did you like the most?", labelHi: "आपको ऐप में सबसे अच्छा क्या लगा?", required: true },
      { key: "howItHelped", labelEn: "How did Maa See Care help in your care?", labelHi: "इसने आपकी देखभाल में कैसे मदद की?", required: false },
      { key: "whatToImprove", labelEn: "One small suggestion to earn 5★?", labelHi: "5★ बनने के लिए आपका एक छोटा सुझाव?", required: false },
    ],
  },
  5: {
    labelEn: "Loved It! Share your joyful story",
    labelHi: "दिल से खुश! अपनी खुशी का अनुभव साझा करें",
    sentiment: "EXCELLENT",
    fields: [
      { key: "whatWorkedWell", labelEn: "What did you love the most?", labelHi: "आपको सबसे ज़्यादा क्या पसंद आया?", required: true },
      { key: "howItHelped", labelEn: "How did Maa See Care help you / your baby & family?", labelHi: "Maa See Care ने आपकी, बेबी या परिवार की कैसे मदद की?", required: true },
      { key: "message", labelEn: "Your warm message for other mothers & families", labelHi: "दूसरी माताओं और परिवारों के लिए आपका संदेश", required: false },
    ],
  },
};

const DEFAULT_REVIEW_SETTINGS = {
  autoPublishMinStars: 1, // 1 = auto-publish ALL consented reviews (1-5★), set to 4 to hold 1-3★ for review
  allowPhotoUpload: true,
};

const DEFAULT_FOUNDER_MESSAGE = {
  name: "Dr. Verma",
  title: "Founder & Care Mission Lead — Maa See Care",
  message:
    "Har maa aur parivar ki muskaan humari sabse badi taqat hai. Chahe aapka review 5★ khushi ho ya 1★ koi dikkat — hum har shabd ko dil se padhte hain aur Maa See Care ko aapke liye aur surakshit, saral aur bharosemand banane ke liye lagataar kaam karte hain.",
  photoObjectKey: "",
  photoDataUrl: "",
  updatedAt: "2026-12-01T00:00:00.000Z",
};

const ALLOWED_IMAGE_MIMES = new Set(["image/jpeg", "image/jpg", "image/png", "image/webp"]);
const MAX_REVIEW_PHOTO_BYTES = 1.5 * 1024 * 1024; // 1.5 MB compressed avatar/review photo

function cleanStr(val, max = 500) {
  return String(val ?? "").trim().slice(0, max);
}

function decodeBase64Bytes(b64Input) {
  const cleaned = String(b64Input || "").replace(/^data:[^;]+;base64,/, "").replace(/\s+/g, "");
  if (!cleaned) return new Uint8Array(0);
  const bin = atob(cleaned);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i += 1) out[i] = bin.charCodeAt(i);
  return out;
}

function rowToReview(r) {
  return {
    id: r.id,
    ownerUid: r.owner_uid,
    displayName: r.display_name,
    district: r.district,
    state: r.state,
    journey: r.journey || "PREGNANT",
    rating: Number(r.rating || 5),
    problemFaced: r.problem_faced || "",
    expectedWhat: r.expected_what || "",
    whatToFixNext: r.what_to_fix_next || "",
    whatWorkedWell: r.what_worked_well || "",
    whatToImprove: r.what_to_improve || "",
    howItHelped: r.how_it_helped || "",
    message: r.message || "",
    photoObjectKey: r.photo_object_key || "",
    photoMime: r.photo_mime || "",
    photoDataUrl: r.photo_data_url || "",
    consentPublic: Boolean(Number(r.consent_public ?? r.consentPublic ?? 0)),
    status: r.status || "PUBLISHED",
    featured: Boolean(Number(r.featured ?? 0)),
    adminReply: r.admin_reply || "",
    createdAt: r.created_at,
    updatedAt: r.updated_at,
  };
}

function buildPublicSummaryMessage(rev) {
  const parts = [];
  if (rev.rating <= 2) {
    if (rev.problemFaced) parts.push(`Problem: ${rev.problemFaced}`);
    if (rev.expectedWhat) parts.push(`Needed: ${rev.expectedWhat}`);
    if (rev.whatToFixNext) parts.push(`Suggestion: ${rev.whatToFixNext}`);
  } else if (rev.rating === 3) {
    if (rev.whatWorkedWell) parts.push(`Good: ${rev.whatWorkedWell}`);
    if (rev.whatToImprove) parts.push(`Improve: ${rev.whatToImprove}`);
    if (rev.expectedWhat) parts.push(`Wish: ${rev.expectedWhat}`);
  } else {
    if (rev.whatWorkedWell) parts.push(rev.whatWorkedWell);
    if (rev.howItHelped) parts.push(`Helped: ${rev.howItHelped}`);
    if (rev.whatToImprove) parts.push(`Tip: ${rev.whatToImprove}`);
  }
  if (rev.message) parts.push(rev.message);
  return parts.join(" • ").slice(0, 900);
}

function toPublicReview(rev, origin) {
  const photoUrl = rev.photoObjectKey
    ? `${origin}/api/reviews/photo/${encodeURIComponent(rev.id)}`
    : rev.photoDataUrl || "";
  return {
    id: rev.id,
    displayName: rev.displayName,
    district: rev.district,
    state: rev.state,
    journey: rev.journey,
    rating: rev.rating,
    problemFaced: rev.problemFaced,
    expectedWhat: rev.expectedWhat,
    whatToFixNext: rev.whatToFixNext,
    whatWorkedWell: rev.whatWorkedWell,
    whatToImprove: rev.whatToImprove,
    howItHelped: rev.howItHelped,
    message: rev.message,
    summaryText: buildPublicSummaryMessage(rev),
    photoUrl,
    verifiedClient: true,
    featured: rev.featured,
    adminReply: rev.adminReply,
    createdAt: rev.createdAt,
  };
}

async function readReviewSettings(payStore) {
  try {
    const raw = await payStore.get("reviews_settings");
    const parsed = raw ? JSON.parse(raw) : {};
    return {
      autoPublishMinStars: Math.min(5, Math.max(1, Number(parsed.autoPublishMinStars || DEFAULT_REVIEW_SETTINGS.autoPublishMinStars))),
      allowPhotoUpload: parsed.allowPhotoUpload !== false,
    };
  } catch {
    return { ...DEFAULT_REVIEW_SETTINGS };
  }
}

async function readFounderMessage(payStore, origin) {
  let saved = {};
  try {
    const raw = await payStore.get("founder_message");
    saved = raw ? JSON.parse(raw) : {};
  } catch {
    saved = {};
  }
  const merged = { ...DEFAULT_FOUNDER_MESSAGE, ...saved };
  const photoUrl = merged.photoObjectKey
    ? `${origin}/api/reviews/photo/founder`
    : merged.photoUrl || merged.photoDataUrl || "";
  return {
    name: cleanStr(merged.name || DEFAULT_FOUNDER_MESSAGE.name, 80),
    title: cleanStr(merged.title || DEFAULT_FOUNDER_MESSAGE.title, 120),
    message: cleanStr(merged.message || DEFAULT_FOUNDER_MESSAGE.message, 1200),
    photoObjectKey: merged.photoObjectKey || "",
    photoUrl,
    updatedAt: merged.updatedAt || DEFAULT_FOUNDER_MESSAGE.updatedAt,
  };
}

async function listAllReviews(env, payStore) {
  if (env?.DB) {
    await ensureReviewsSchema(env.DB);
    const res = await env.DB.prepare(
      "SELECT * FROM reviews ORDER BY featured DESC, created_at DESC LIMIT 250"
    ).all();
    return (res?.results || []).map(rowToReview);
  }
  try {
    const raw = await payStore.get("reviews_all_list");
    return raw ? JSON.parse(raw) : [];
  } catch {
    return [];
  }
}

async function getReviewById(env, payStore, reviewId) {
  if (env?.DB) {
    await ensureReviewsSchema(env.DB);
    const row = await env.DB.prepare("SELECT * FROM reviews WHERE id = ?").bind(reviewId).first();
    return row ? rowToReview(row) : null;
  }
  const all = await listAllReviews(env, payStore);
  return all.find((r) => r.id === reviewId) || null;
}

async function saveReview(env, payStore, rev) {
  if (env?.DB) {
    await ensureReviewsSchema(env.DB);
    await env.DB.prepare(
      `INSERT INTO reviews (
        id, owner_uid, display_name, district, state, journey, rating,
        problem_faced, expected_what, what_to_fix_next,
        what_worked_well, what_to_improve, how_it_helped, message,
        photo_object_key, photo_mime, photo_data_url,
        consent_public, status, featured, admin_reply, created_at, updated_at
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
      ON CONFLICT(id) DO UPDATE SET
        status = excluded.status,
        featured = excluded.featured,
        admin_reply = excluded.admin_reply,
        updated_at = excluded.updated_at`
    )
      .bind(
        rev.id,
        rev.ownerUid,
        rev.displayName,
        rev.district,
        rev.state,
        rev.journey,
        rev.rating,
        rev.problemFaced,
        rev.expectedWhat,
        rev.whatToFixNext,
        rev.whatWorkedWell,
        rev.whatToImprove,
        rev.howItHelped,
        rev.message,
        rev.photoObjectKey,
        rev.photoMime,
        rev.photoDataUrl,
        rev.consentPublic ? 1 : 0,
        rev.status,
        rev.featured ? 1 : 0,
        rev.adminReply,
        rev.createdAt,
        rev.updatedAt
      )
      .run();
    return;
  }
  const all = await listAllReviews(env, payStore);
  const next = [rev, ...all.filter((r) => r.id !== rev.id)].slice(0, 250);
  await payStore.put("reviews_all_list", JSON.stringify(next));
}

async function deleteReviewRow(env, payStore, reviewId) {
  if (env?.DB) {
    await ensureReviewsSchema(env.DB);
    await env.DB.prepare("DELETE FROM reviews WHERE id = ?").bind(reviewId).run();
    return;
  }
  const all = await listAllReviews(env, payStore);
  await payStore.put("reviews_all_list", JSON.stringify(all.filter((r) => r.id !== reviewId)));
}

function computeSummary(reviews) {
  const counts = { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 };
  let sum = 0;
  reviews.forEach((r) => {
    const rt = Math.min(5, Math.max(1, Number(r.rating || 5)));
    counts[rt] = (counts[rt] || 0) + 1;
    sum += rt;
  });
  return {
    totalCount: reviews.length,
    avgRating: reviews.length ? Math.round((sum / reviews.length) * 10) / 10 : 0,
    ratingCounts: counts,
  };
}

export async function handlePublicAndClientReviewRoutes(request, url, env, helpers) {
  const path = url.pathname;
  const { jsonResponse, parseAndValidateBearerToken } = helpers;
  const payStore = helpers.getPaymentsStore(env);

  // 1. Public photo streamer for approved reviews & founder portrait
  const photoMatch = path.match(/^\/api\/reviews\/photo\/([^/]+)$/);
  if (request.method === "GET" && photoMatch) {
    const photoId = decodeURIComponent(photoMatch[1]);
    if (!env?.R2_BUCKET) {
      return jsonResponse({ ok: false, error: "R2 photo storage not bound." }, 404);
    }

    if (photoId === "founder") {
      const founder = await readFounderMessage(payStore, url.origin);
      if (!founder.photoObjectKey) {
        return jsonResponse({ ok: false, error: "Founder photo not uploaded yet." }, 404);
      }
      const obj = await env.R2_BUCKET.get(founder.photoObjectKey);
      if (!obj) return jsonResponse({ ok: false, error: "Founder image missing in R2." }, 404);
      return new Response(obj.body, {
        status: 200,
        headers: {
          "Content-Type": obj.httpMetadata?.contentType || "image/jpeg",
          "X-Content-Type-Options": "nosniff",
          "Cache-Control": "public, max-age=600",
        },
      });
    }

    const rev = await getReviewById(env, payStore, photoId);
    if (!rev || !rev.photoObjectKey || !rev.consentPublic || rev.status !== "PUBLISHED") {
      return jsonResponse({ ok: false, error: "Review photo not publicly available." }, 404);
    }
    const obj = await env.R2_BUCKET.get(rev.photoObjectKey);
    if (!obj) return jsonResponse({ ok: false, error: "Review photo missing in R2." }, 404);
    return new Response(obj.body, {
      status: 200,
      headers: {
        "Content-Type": rev.photoMime || obj.httpMetadata?.contentType || "image/jpeg",
        "X-Content-Type-Options": "nosniff",
        "Cache-Control": "public, max-age=600",
      },
    });
  }

  // 2. Public feed for Website Reviews Wall + Founder Message
  if (request.method === "GET" && path === "/api/reviews/public") {
    const [all, settings, founder] = await Promise.all([
      listAllReviews(env, payStore),
      readReviewSettings(payStore),
      readFounderMessage(payStore, url.origin),
    ]);
    const published = all
      .filter((r) => r.consentPublic && r.status === "PUBLISHED")
      .sort((a, b) => (Number(b.featured) - Number(a.featured)) || String(b.createdAt).localeCompare(String(a.createdAt)));
    const summary = computeSummary(published);
    return jsonResponse({
      ok: true,
      summary,
      settings,
      prompts: RATING_PROMPTS,
      reviews: published.slice(0, 60).map((r) => toPublicReview(r, url.origin)),
      founder: {
        name: founder.name,
        title: founder.title,
        message: founder.message,
        photoUrl: founder.photoUrl,
        updatedAt: founder.updatedAt,
      },
    });
  }

  // 3. Authenticated: GET /api/reviews/mine
  if (request.method === "GET" && path === "/api/reviews/mine") {
    const auth = await parseAndValidateBearerToken(request.headers.get("Authorization"), env);
    if (!auth.valid) return jsonResponse({ ok: false, error: auth.error || "Sign in required." }, 401);
    const all = await listAllReviews(env, payStore);
    const mine = all.filter((r) => r.ownerUid === auth.uid).map((r) => toPublicReview(r, url.origin));
    return jsonResponse({ ok: true, reviews: mine, prompts: RATING_PROMPTS });
  }

  // 4. Authenticated: POST /api/reviews/submit (1–5★ tailored feedback + optional R2 photo)
  if (request.method === "POST" && path === "/api/reviews/submit") {
    const auth = await parseAndValidateBearerToken(request.headers.get("Authorization"), env);
    if (!auth.valid) return jsonResponse({ ok: false, error: auth.error || "Sign in required to submit review." }, 401);

    const body = await request.json().catch(() => ({}));
    const rating = Math.round(Number(body.rating || 0));
    if (rating < 1 || rating > 5) {
      return jsonResponse({ ok: false, error: "Please select a rating between 1 and 5 stars." }, 400);
    }

    const displayName = cleanStr(body.displayName || auth.displayName || "Verified Mother", 60);
    const district = cleanStr(body.district, 60);
    const state = cleanStr(body.state, 60);
    if (!displayName || !district || !state) {
      return jsonResponse({ ok: false, error: "Please enter your Name, District, and State." }, 400);
    }

    const journey = cleanStr(body.journey || "PREGNANT", 24).toUpperCase();
    const problemFaced = cleanStr(body.problemFaced, 450);
    const expectedWhat = cleanStr(body.expectedWhat, 450);
    const whatToFixNext = cleanStr(body.whatToFixNext, 450);
    const whatWorkedWell = cleanStr(body.whatWorkedWell, 450);
    const whatToImprove = cleanStr(body.whatToImprove, 450);
    const howItHelped = cleanStr(body.howItHelped, 450);
    const message = cleanStr(body.message, 600);
    const consentPublic = body.consentPublic !== false;

    // Rating-specific validation matching exact star prompt flow
    if (rating === 1 || rating === 2) {
      if (!problemFaced && !expectedWhat && !whatToFixNext) {
        return jsonResponse(
          { ok: false, error: `For ${rating}★ feedback, please tell us what problem happened and what you need us to fix.` },
          400
        );
      }
    } else if (rating === 3) {
      if (!whatToImprove && !expectedWhat && !whatWorkedWell && !message) {
        return jsonResponse(
          { ok: false, error: "For 3★ feedback, please share what felt average or what we can improve." },
          400
        );
      }
    } else {
      if (!whatWorkedWell && !howItHelped && !message) {
        return jsonResponse(
          { ok: false, error: `For ${rating}★ feedback, please share what you liked or how Maa See Care helped you.` },
          400
        );
      }
    }

    const settings = await readReviewSettings(payStore);
    const reviewId = `rev_${crypto.randomUUID().replace(/-/g, "").slice(0, 14)}`;

    // Handle optional review photo (saved in R2 when bound, otherwise validated small data URL)
    let photoObjectKey = "";
    let photoMime = "";
    let photoDataUrl = "";
    if (settings.allowPhotoUpload && body.photoBase64) {
      const mime = cleanStr(body.photoMimeType || "image/jpeg", 40).toLowerCase();
      if (!ALLOWED_IMAGE_MIMES.has(mime)) {
        return jsonResponse({ ok: false, error: "Photo must be JPG, PNG, or WEBP." }, 400);
      }
      const bytes = decodeBase64Bytes(body.photoBase64);
      if (bytes.byteLength > MAX_REVIEW_PHOTO_BYTES) {
        return jsonResponse({ ok: false, error: "Photo must be under 1.5 MB." }, 413);
      }
      if (bytes.byteLength > 0) {
        photoMime = mime;
        if (env?.R2_BUCKET) {
          const ext = mime === "image/png" ? "png" : mime === "image/webp" ? "webp" : "jpg";
          photoObjectKey = `reviews/${reviewId}.${ext}`;
          await env.R2_BUCKET.put(photoObjectKey, bytes, {
            httpMetadata: { contentType: mime },
            customMetadata: { ownerUid: auth.uid, reviewId },
          });
        } else {
          // Dev fallback when R2 isn't bound yet
          const b64Clean = String(body.photoBase64).replace(/^data:[^;]+;base64,/, "").replace(/\s+/g, "");
          photoDataUrl = `data:${mime};base64,${b64Clean}`;
        }
      }
    }

    const status = consentPublic && rating >= settings.autoPublishMinStars ? "PUBLISHED" : "PENDING";
    const nowIso = new Date().toISOString();
    const record = {
      id: reviewId,
      ownerUid: auth.uid,
      displayName,
      district,
      state,
      journey,
      rating,
      problemFaced,
      expectedWhat,
      whatToFixNext,
      whatWorkedWell,
      whatToImprove,
      howItHelped,
      message,
      photoObjectKey,
      photoMime,
      photoDataUrl,
      consentPublic,
      status,
      featured: false,
      adminReply: "",
      createdAt: nowIso,
      updatedAt: nowIso,
    };

    await saveReview(env, payStore, record);

    const thankYouMsg =
      rating <= 2
        ? "Aapki pareshani batane ke liye shukriya. Humari care team isey priority par theek karegi."
        : rating === 3
          ? "Aapke honest suggestion ke liye shukriya! Hum isey 5★ banane par kaam karenge."
          : "Dil se shukriya! Aapka pyaar bhara review humari website par live ho gaya hai.";

    return jsonResponse({
      ok: true,
      publishedOnWebsite: status === "PUBLISHED",
      message: status === "PUBLISHED" ? thankYouMsg : `${thankYouMsg} (Pending Admin Review)`,
      review: toPublicReview(record, url.origin),
    });
  }

  return null;
}

export async function handleAdminReviewRoutes(request, url, env, helpers, ctx) {
  const path = url.pathname;
  const { adminJson, authenticateAdminRequest, appendAuditLog } = ctx;
  const payStore = helpers.getPaymentsStore(env);

  async function requireReviewsPerm() {
    const auth = await authenticateAdminRequest(request, env, helpers);
    if (!auth.ok) return auth;
    const perms = auth.staff?.permissions || [];
    if (
      !perms.includes("view_clients") &&
      !perms.includes("control_apk_features") &&
      !perms.includes("view_analytics") &&
      !perms.includes("manage_staff_access")
    ) {
      return { ok: false, status: 403, error: "Permission denied for Reviews moderation." };
    }
    return auth;
  }

  // 1. Admin list all reviews + founder msg + summary
  if (request.method === "GET" && path === "/api/admin/reviews") {
    const auth = await requireReviewsPerm();
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const [all, settings, founder] = await Promise.all([
      listAllReviews(env, payStore),
      readReviewSettings(payStore),
      readFounderMessage(payStore, url.origin),
    ]);
    return adminJson(request, env, {
      ok: true,
      summary: computeSummary(all),
      settings,
      prompts: RATING_PROMPTS,
      founder,
      reviews: all.map((r) => ({
        ...toPublicReview(r, url.origin),
        consentPublic: r.consentPublic,
        status: r.status,
        ownerUid: r.ownerUid,
      })),
    });
  }

  // 2. Admin settings (autoPublishMinStars, allowPhotoUpload)
  if (request.method === "PUT" && path === "/api/admin/reviews/settings") {
    const auth = await requireReviewsPerm();
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const body = await request.json().catch(() => ({}));
    const updated = {
      autoPublishMinStars: Math.min(5, Math.max(1, Number(body.autoPublishMinStars || 1))),
      allowPhotoUpload: body.allowPhotoUpload !== false,
    };
    await payStore.put("reviews_settings", JSON.stringify(updated));
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "UPDATE_REVIEW_SETTINGS",
      detail: `autoPublishMinStars=${updated.autoPublishMinStars}`,
    });
    return adminJson(request, env, { ok: true, settings: updated });
  }

  // 3. Admin Founder Message update (name, title, msg, optional photoUrl)
  if (request.method === "PUT" && path === "/api/admin/founder-message") {
    const auth = await requireReviewsPerm();
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const body = await request.json().catch(() => ({}));
    const current = await readFounderMessage(payStore, url.origin);
    let nextPhotoUrl = current.photoUrl || "";
    let nextPhotoKey = current.photoObjectKey || "";
    let nextPhotoDataUrl = "";
    if (body.photoUrl && /^https?:\/\//i.test(String(body.photoUrl).trim())) {
      nextPhotoUrl = cleanStr(body.photoUrl, 400);
      nextPhotoKey = "";
    }
    if (body.clearPhoto === true) {
      if (nextPhotoKey && env?.R2_BUCKET) await env.R2_BUCKET.delete(nextPhotoKey).catch(() => {});
      nextPhotoKey = "";
      nextPhotoUrl = "";
    }

    const updated = {
      name: cleanStr(body.name || current.name, 80),
      title: cleanStr(body.title || current.title, 120),
      message: cleanStr(body.message || current.message, 1200),
      photoObjectKey: nextPhotoKey,
      photoUrl: nextPhotoUrl,
      photoDataUrl: nextPhotoDataUrl,
      updatedAt: new Date().toISOString(),
    };
    await payStore.put("founder_message", JSON.stringify(updated));
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "UPDATE_FOUNDER_MESSAGE",
      detail: updated.name,
    });
    return adminJson(request, env, { ok: true, founder: await readFounderMessage(payStore, url.origin) });
  }

  // 4. Admin Founder Photo Upload to R2
  if (request.method === "POST" && path === "/api/admin/founder-message/photo") {
    const auth = await requireReviewsPerm();
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const contentType = (request.headers.get("Content-Type") || "").toLowerCase();
    let bytes = new Uint8Array(0);
    let mime = "image/jpeg";
    if (contentType.includes("application/json")) {
      const body = await request.json().catch(() => ({}));
      mime = cleanStr(body.mimeType || "image/jpeg", 40).toLowerCase();
      bytes = decodeBase64Bytes(body.photoBase64);
    } else {
      mime = contentType.split(";")[0].trim() || "image/jpeg";
      bytes = new Uint8Array(await request.arrayBuffer());
    }
    if (!ALLOWED_IMAGE_MIMES.has(mime)) {
      return adminJson(request, env, { ok: false, error: "Founder photo must be JPG, PNG, or WEBP." }, 400);
    }
    if (bytes.byteLength === 0 || bytes.byteLength > MAX_REVIEW_PHOTO_BYTES) {
      return adminJson(request, env, { ok: false, error: "Founder photo must be 1B–1.5 MB." }, 400);
    }

    const current = await readFounderMessage(payStore, url.origin);
    let photoObjectKey = "";
    let photoDataUrl = "";
    if (env?.R2_BUCKET) {
      const ext = mime === "image/png" ? "png" : mime === "image/webp" ? "webp" : "jpg";
      photoObjectKey = `founder/portrait.${ext}`;
      await env.R2_BUCKET.put(photoObjectKey, bytes, { httpMetadata: { contentType: mime } });
    } else {
      let bin = "";
      for (let i = 0; i < bytes.length; i += 1) bin += String.fromCharCode(bytes[i]);
      photoDataUrl = `data:${mime};base64,${btoa(bin)}`;
    }

    const saved = {
      name: current.name,
      title: current.title,
      message: current.message,
      photoObjectKey,
      photoUrl: "",
      photoDataUrl,
      updatedAt: new Date().toISOString(),
    };
    await payStore.put("founder_message", JSON.stringify(saved));
    return adminJson(request, env, { ok: true, founder: await readFounderMessage(payStore, url.origin) });
  }

  // 5. Moderate or Delete single review
  const revMatch = path.match(/^\/api\/admin\/reviews\/([^/]+)$/);
  if (revMatch) {
    const auth = await requireReviewsPerm();
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const reviewId = decodeURIComponent(revMatch[1]);
    const existing = await getReviewById(env, payStore, reviewId);
    if (!existing) return adminJson(request, env, { ok: false, error: "Review not found." }, 404);

    if (request.method === "DELETE") {
      if (existing.photoObjectKey && env?.R2_BUCKET) {
        await env.R2_BUCKET.delete(existing.photoObjectKey).catch(() => {});
      }
      await deleteReviewRow(env, payStore, reviewId);
      await appendAuditLog(payStore, {
        actorEmail: auth.staff.email,
        actorRole: auth.staff.role,
        action: "DELETE_REVIEW",
        detail: reviewId,
      });
      return adminJson(request, env, { ok: true, deleted: true, id: reviewId });
    }

    if (request.method === "PUT") {
      const body = await request.json().catch(() => ({}));
      const allowedStatus = new Set(["PUBLISHED", "PENDING", "HIDDEN"]);
      const updated = {
        ...existing,
        status: allowedStatus.has(String(body.status || "").toUpperCase())
          ? String(body.status).toUpperCase()
          : existing.status,
        featured: body.featured !== undefined ? Boolean(body.featured) : existing.featured,
        adminReply: body.adminReply !== undefined ? cleanStr(body.adminReply, 400) : existing.adminReply,
        updatedAt: new Date().toISOString(),
      };
      await saveReview(env, payStore, updated);
      return adminJson(request, env, { ok: true, review: { ...toPublicReview(updated, url.origin), status: updated.status, consentPublic: updated.consentPublic } });
    }
  }

  return null;
}
