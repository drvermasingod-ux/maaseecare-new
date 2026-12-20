/**
 * Maa See Care — Family Circle Sharing Module (Husband + Up to 2 Family Members)
 *
 * Plan-Enforced Seat Limits:
 *  - Single Care Plans (₹299 / ₹349 / ₹399): 0 shared seats
 *  - Couple Care Plan / IVF Plan (₹499): 1 shared seat (Husband)
 *  - Family Circle Plan (₹799) & Annual Pass (₹1299): 3 shared seats (Husband + 2 Family Members)
 *  - Custom Admin Plans: configurable maxSharedMembers (0..10) in Admin Portal
 */

import {
  readJsonKv,
  appendAuditLog,
  resolveEffectivePlan,
  getEffectivePlanCatalog,
  computePlanExpiry,
  recordClientDirectoryEntry,
} from "./admin.js";

const VALID_RELATIONS = ["HUSBAND", "MOTHER", "CAREGIVER"];

function sanitizePermissions(raw = {}) {
  const src = raw && typeof raw === "object" ? raw : {};
  return {
    reports: src.reports !== false,
    reminders: src.reminders !== false,
    appointments: src.appointments !== false,
    expenses: Boolean(src.expenses),
    sos: src.sos !== false,
    cycleAndIvf: src.cycleAndIvf !== false,
    contractionAndBag: src.contractionAndBag !== false,
  };
}

function generateSixDigitSuffix() {
  const arr = new Uint32Array(1);
  crypto.getRandomValues(arr);
  return String(100000 + (arr[0] % 900000));
}

async function resolveOwnerPlanContext(env, helpers, uid) {
  const authStore = helpers.getAuthStore(env);
  const [meta, plansMap] = await Promise.all([
    readJsonKv(authStore, `client_meta:${uid}`, {}),
    getEffectivePlanCatalog(env, helpers),
  ]);

  const activePlanId = String(meta?.activePlanId || "").trim().toUpperCase();
  const membershipTier = String(meta?.membershipTier || "STANDARD").trim().toUpperCase();
  const expiry = computePlanExpiry(meta?.planActivatedAt, activePlanId, membershipTier, plansMap);
  const plan = activePlanId
    ? await resolveEffectivePlan(env, helpers, activePlanId, { includePaused: true })
    : null;

  const isActive = membershipTier === "ACTIVE" && expiry.expiryBucket !== "EXPIRED" && Boolean(plan);
  const maxSharedMembers = isActive ? Math.max(0, Number(plan?.maxSharedMembers ?? 0)) : 0;
  const partnerSharingAllowed = isActive && plan?.access?.partnerSharing !== false;

  return {
    meta,
    plansMap,
    plan,
    activePlanId,
    membershipTier,
    expiry,
    isActive,
    maxSharedMembers: partnerSharingAllowed ? maxSharedMembers : 0,
    partnerSharingAllowed,
  };
}

function buildUpgradeSuggestion(plansMap, currentSeatLimit = 0) {
  const candidates = Object.values(plansMap || {})
    .filter((p) => p && p.active !== false && Number(p.maxSharedMembers || 0) > currentSeatLimit)
    .sort((a, b) => Number(a.amountInr || 0) - Number(b.amountInr || 0));
  const best = candidates[0] || plansMap?.FAMILY_CIRCLE_PLAN || plansMap?.COUPLE_SHARE_PLAN || null;
  if (!best) return null;
  return {
    planId: best.id,
    title: best.title,
    amountInr: best.amountInr,
    durationDays: best.durationDays,
    maxSharedMembers: Number(best.maxSharedMembers || 0),
  };
}

function filterSnapshotByPermissions(snapshot, permissions, relation) {
  if (!snapshot || typeof snapshot !== "object") return null;
  const perms = sanitizePermissions(permissions);
  const isHusband = String(relation || "").toUpperCase() === "HUSBAND";
  const allReminders = Array.isArray(snapshot.reminders) ? snapshot.reminders : [];
  const allReports = Array.isArray(snapshot.reports) ? snapshot.reports : [];

  return {
    activeJourney: String(snapshot.activeJourney || "PREGNANT").toUpperCase(),
    ownerName: String(snapshot.ownerName || ""),
    ownerAccountId: String(snapshot.ownerAccountId || ""),
    stageTitle: String(snapshot.stageTitle || ""),
    stageSubtitle: String(snapshot.stageSubtitle || ""),
    journeyHighlights: Array.isArray(snapshot.journeyHighlights) ? snapshot.journeyHighlights.slice(0, 8) : [],
    husbandTip: isHusband ? String(snapshot.husbandTip || "") : "",
    elderHindiSummary: String(snapshot.elderHindiSummary || ""),
    doctorName: perms.appointments || perms.sos ? String(snapshot.doctorName || "") : "",
    hospitalName: perms.appointments || perms.sos ? String(snapshot.hospitalName || "") : "",
    bloodGroup: perms.sos ? String(snapshot.bloodGroup || "") : "",
    allergies: perms.sos ? String(snapshot.allergies || "") : "",
    emergencyContact: perms.sos ? String(snapshot.emergencyContact || "") : "",
    reminders: perms.reminders
      ? allReminders
      : perms.appointments
        ? allReminders.filter((r) => String(r.type || "").toUpperCase() === "APPOINTMENT")
        : [],
    reports: perms.reports ? allReports : [],
    hospitalBagPackedCount: perms.contractionAndBag ? Number(snapshot.hospitalBagPackedCount || 0) : null,
    hospitalBagTotalCount: perms.contractionAndBag ? Number(snapshot.hospitalBagTotalCount || 0) : null,
    hospitalBagItems: perms.contractionAndBag && Array.isArray(snapshot.hospitalBagItems)
      ? snapshot.hospitalBagItems
      : [],
    contractionActive: perms.contractionAndBag ? Boolean(snapshot.contractionActive) : false,
    contractionElapsedSec: perms.contractionAndBag ? Number(snapshot.contractionElapsedSec || 0) : 0,
    contractionAvgIntervalMin: perms.contractionAndBag ? Number(snapshot.contractionAvgIntervalMin || 0) : 0,
    contractionCount: perms.contractionAndBag ? Number(snapshot.contractionCount || 0) : 0,
    contractionAlertReady: perms.contractionAndBag ? Boolean(snapshot.contractionAlertReady) : false,
    ivfTriggerTime: perms.cycleAndIvf ? String(snapshot.ivfTriggerTime || "") : "",
    ivfStage: perms.cycleAndIvf ? String(snapshot.ivfStage || "") : "",
    ttcFertileWindow: perms.cycleAndIvf ? String(snapshot.ttcFertileWindow || "") : "",
    postpartumLastFeed: perms.reminders ? String(snapshot.postpartumLastFeed || "") : "",
    postpartumLastDiaper: perms.reminders ? String(snapshot.postpartumLastDiaper || "") : "",
    expensesTotalInr: perms.expenses ? Number(snapshot.expensesTotalInr || 0) : null,
    sosAlertActive: perms.sos ? Boolean(snapshot.sosAlertActive) : false,
    updatedAt: snapshot.updatedAt || null,
  };
}

export async function handleFamilyRoutes(request, url, env, helpers) {
  const path = url.pathname;
  if (!path.startsWith("/api/family/")) return null;

  const authCheck = await helpers.parseAndValidateBearerToken(request.headers.get("Authorization"), env);
  if (!authCheck.valid) {
    return helpers.jsonResponse({ ok: false, error: authCheck.error }, 401);
  }

  const authStore = helpers.getAuthStore(env);
  const payStore = helpers.getPaymentsStore(env);
  const uid = authCheck.uid;

  // 1. GET /api/family/circle — Owner seat usage, invitees, notes + caller's own family link if any
  if (request.method === "GET" && path === "/api/family/circle") {
    const [planCtx, rawCircle, linkedMembership] = await Promise.all([
      resolveOwnerPlanContext(env, helpers, uid),
      readJsonKv(authStore, `family_circle:${uid}`, null),
      readJsonKv(authStore, `family_member_link:${uid}`, null),
    ]);

    const circle = rawCircle || {
      ownerUid: uid,
      ownerAccountId: planCtx.meta?.accountId || "",
      ownerName: planCtx.meta?.fullName || "",
      members: [],
      careNotes: [],
      snapshot: null,
    };

    const members = Array.isArray(circle.members) ? circle.members : [];
    const usedSeats = members.length;
    const seatLimit = planCtx.maxSharedMembers;
    const availableSeats = Math.max(0, seatLimit - usedSeats);
    const upgradeSuggestion = buildUpgradeSuggestion(planCtx.plansMap, seatLimit);

    return helpers.jsonResponse({
      ok: true,
      ownerUid: uid,
      ownerAccountId: planCtx.meta?.accountId || circle.ownerAccountId || "",
      activePlanId: planCtx.activePlanId || "",
      activePlanTitle: planCtx.plan?.title || "Free Standard",
      isActivePlan: planCtx.isActive,
      partnerSharingAllowed: planCtx.partnerSharingAllowed,
      seatLimit,
      usedSeats,
      availableSeats,
      canInviteMore: availableSeats > 0,
      upgradeSuggestion,
      members,
      careNotes: Array.isArray(circle.careNotes) ? circle.careNotes.slice(0, 30) : [],
      snapshotUpdatedAt: circle.snapshot?.updatedAt || null,
      linkedMembership,
    });
  }

  // 2. POST /api/family/invite — Create invite (enforces ₹499 = 1 Share, ₹799 = 3 Shares, etc.)
  if (request.method === "POST" && path === "/api/family/invite") {
    const body = await request.json().catch(() => ({}));
    const name = String(body.name || "").trim();
    const relationRaw = String(body.relation || "HUSBAND").trim().toUpperCase();
    const relation = VALID_RELATIONS.includes(relationRaw) ? relationRaw : "CAREGIVER";
    const email = String(body.email || "").trim().toLowerCase();
    const phone = String(body.phone || "").trim();
    const permissions = sanitizePermissions(body.permissions);

    if (name.length < 2) {
      return helpers.jsonResponse({ ok: false, errorCode: "INVALID_NAME", message: "Please enter family member's name." }, 400);
    }
    if (email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      return helpers.jsonResponse({ ok: false, errorCode: "INVALID_EMAIL", message: "Please enter a valid email address." }, 400);
    }

    const planCtx = await resolveOwnerPlanContext(env, helpers, uid);
    if (!planCtx.isActive || !planCtx.partnerSharingAllowed || planCtx.maxSharedMembers <= 0) {
      const upgradeSuggestion = buildUpgradeSuggestion(planCtx.plansMap, 0);
      return helpers.jsonResponse({
        ok: false,
        errorCode: "UPGRADE_REQUIRED_FOR_FAMILY_SHARE",
        seatLimit: 0,
        usedSeats: 0,
        upgradeSuggestion,
        message: "Your current plan does not include Family Sharing seats. Upgrade to Couple Care (₹499 • 1 Share) or Family Circle (₹799 • 3 Shares).",
      }, 403);
    }

    const circle = await readJsonKv(authStore, `family_circle:${uid}`, {
      ownerUid: uid,
      ownerAccountId: planCtx.meta?.accountId || "",
      ownerName: planCtx.meta?.fullName || "Maa See Care Member",
      members: [],
      careNotes: [],
      snapshot: null,
    });
    const members = Array.isArray(circle.members) ? circle.members : [];
    if (members.length >= planCtx.maxSharedMembers) {
      const upgradeSuggestion = buildUpgradeSuggestion(planCtx.plansMap, planCtx.maxSharedMembers);
      return helpers.jsonResponse({
        ok: false,
        errorCode: "FAMILY_LIMIT_REACHED",
        seatLimit: planCtx.maxSharedMembers,
        usedSeats: members.length,
        upgradeSuggestion,
        message: upgradeSuggestion
          ? `All ${planCtx.maxSharedMembers} family share seat(s) are used on ${planCtx.plan.title}. Upgrade to ${upgradeSuggestion.title} (₹${upgradeSuggestion.amountInr}) for ${upgradeSuggestion.maxSharedMembers} shares.`
          : `All ${planCtx.maxSharedMembers} family share seat(s) on your plan are already used.`,
      }, 409);
    }

    let inviteCode = "";
    for (let i = 0; i < 6; i++) {
      const candidate = `MSC-FAM-${generateSixDigitSuffix()}`;
      const taken = await authStore.get(`family_invite:${candidate}`);
      if (!taken) {
        inviteCode = candidate;
        break;
      }
    }
    if (!inviteCode) {
      inviteCode = `MSC-FAM-${Date.now().toString().slice(-6)}`;
    }

    const baseAcc = String(planCtx.meta?.accountId || circle.ownerAccountId || "MSC2700001").trim();
    const usedNums = new Set(members.map((m) => Number(String(m.memberId || "").split("-P")[1] || 0)));
    let slotNum = 1;
    while (usedNums.has(slotNum)) slotNum++;
    const memberId = `${baseAcc}-P${slotNum}`;

    const newMember = {
      inviteCode,
      memberId,
      uid: "",
      name,
      relation,
      email,
      phone,
      status: "PENDING",
      permissions,
      createdAt: new Date().toISOString(),
      joinedAt: null,
    };

    circle.ownerAccountId = baseAcc;
    circle.ownerName = planCtx.meta?.fullName || circle.ownerName || "Maa See Care Member";
    circle.members = [...members, newMember];
    circle.updatedAt = new Date().toISOString();

    await Promise.all([
      authStore.put(`family_circle:${uid}`, JSON.stringify(circle)),
      authStore.put(
        `family_invite:${inviteCode}`,
        JSON.stringify({
          inviteCode,
          ownerUid: uid,
          ownerAccountId: baseAcc,
          memberId,
          createdAt: newMember.createdAt,
        })
      ),
      appendAuditLog(payStore, {
        actorEmail: authCheck.email || uid,
        actorRole: "CLIENT_OWNER",
        action: "CREATE_FAMILY_INVITE",
        target: memberId,
        detail: `${relation} (${name})`,
      }),
    ]);

    return helpers.jsonResponse({
      ok: true,
      member: newMember,
      seatLimit: planCtx.maxSharedMembers,
      usedSeats: circle.members.length,
      availableSeats: Math.max(0, planCtx.maxSharedMembers - circle.members.length),
      message: `Invite ${inviteCode} created for ${name} (${relation}).`,
    });
  }

  // 3. POST /api/family/member-action — Pause, Resume, Update Permissions, or Remove Member
  if (request.method === "POST" && path === "/api/family/member-action") {
    const body = await request.json().catch(() => ({}));
    const action = String(body.action || "").trim().toUpperCase();
    const targetId = String(body.memberId || "").trim();
    const targetCode = String(body.inviteCode || "").trim().toUpperCase();

    const circle = await readJsonKv(authStore, `family_circle:${uid}`, null);
    if (!circle || !Array.isArray(circle.members)) {
      return helpers.jsonResponse({ ok: false, error: "Family circle not found." }, 404);
    }

    const idx = circle.members.findIndex(
      (m) => (targetId && m.memberId === targetId) || (targetCode && m.inviteCode === targetCode)
    );
    if (idx === -1) {
      return helpers.jsonResponse({ ok: false, error: "Family member not found." }, 404);
    }

    const target = circle.members[idx];
    if (action === "REMOVE") {
      circle.members.splice(idx, 1);
      circle.updatedAt = new Date().toISOString();
      await Promise.all([
        authStore.put(`family_circle:${uid}`, JSON.stringify(circle)),
        target.inviteCode ? authStore.delete(`family_invite:${target.inviteCode}`) : Promise.resolve(),
        target.uid ? authStore.delete(`family_member_link:${target.uid}`) : Promise.resolve(),
      ]);
      return helpers.jsonResponse({ ok: true, removedMemberId: target.memberId, members: circle.members });
    }

    if (action === "PAUSE") {
      target.status = "PAUSED";
    } else if (action === "RESUME") {
      target.status = target.uid ? "ACTIVE" : "PENDING";
    } else if (action === "UPDATE_PERMISSIONS") {
      target.permissions = sanitizePermissions(body.permissions || target.permissions);
    } else {
      return helpers.jsonResponse({ ok: false, error: "Unsupported member action." }, 400);
    }

    circle.members[idx] = target;
    circle.updatedAt = new Date().toISOString();
    await authStore.put(`family_circle:${uid}`, JSON.stringify(circle));

    return helpers.jsonResponse({ ok: true, member: target, members: circle.members });
  }

  // 4. POST /api/family/join — Husband / Family Member redeems 6-digit invite code
  if (request.method === "POST" && path === "/api/family/join") {
    const body = await request.json().catch(() => ({}));
    const rawCode = String(body.inviteCode || "").trim().toUpperCase();
    const cleanCode = rawCode.startsWith("MSC-FAM-") ? rawCode : `MSC-FAM-${rawCode.replace(/[^0-9]/g, "")}`;

    if (!/^MSC-FAM-\d{6}$/.test(cleanCode)) {
      return helpers.jsonResponse({
        ok: false,
        errorCode: "INVALID_INVITE_CODE",
        message: "Please enter a valid 6-digit Family Invite Code (e.g. MSC-FAM-123456).",
      }, 400);
    }

    const invite = await readJsonKv(authStore, `family_invite:${cleanCode}`, null);
    if (!invite || !invite.ownerUid) {
      return helpers.jsonResponse({
        ok: false,
        errorCode: "INVITE_NOT_FOUND",
        message: "Family Invite Code is invalid or expired.",
      }, 404);
    }
    if (invite.ownerUid === uid) {
      return helpers.jsonResponse({
        ok: false,
        errorCode: "SELF_JOIN_NOT_ALLOWED",
        message: "You cannot join your own invite code as a family member.",
      }, 400);
    }

    const circle = await readJsonKv(authStore, `family_circle:${invite.ownerUid}`, null);
    if (!circle || !Array.isArray(circle.members)) {
      return helpers.jsonResponse({ ok: false, message: "Owner's family circle was not found." }, 404);
    }

    const mIdx = circle.members.findIndex((m) => m.inviteCode === cleanCode);
    if (mIdx === -1) {
      return helpers.jsonResponse({ ok: false, message: "This invite was revoked by the primary member." }, 410);
    }
    const member = circle.members[mIdx];
    if (member.status === "PAUSED") {
      return helpers.jsonResponse({ ok: false, errorCode: "PAUSED_BY_OWNER", message: "Access for this invite is currently paused." }, 403);
    }
    if (member.uid && member.uid !== uid) {
      return helpers.jsonResponse({ ok: false, errorCode: "INVITE_ALREADY_CLAIMED", message: "This invite code has already been claimed on another device." }, 409);
    }

    const ownerCtx = await resolveOwnerPlanContext(env, helpers, invite.ownerUid);
    if (!ownerCtx.isActive || !ownerCtx.partnerSharingAllowed) {
      return helpers.jsonResponse({
        ok: false,
        errorCode: "OWNER_PLAN_INACTIVE",
        message: "The primary member's Family Share plan is inactive or expired.",
      }, 403);
    }

    const joinedAt = new Date().toISOString();
    member.uid = uid;
    member.email = authCheck.email || member.email || String(body.email || "").trim().toLowerCase();
    member.name = String(body.memberName || member.name || "Family Companion").trim();
    member.status = "ACTIVE";
    member.joinedAt = member.joinedAt || joinedAt;
    circle.members[mIdx] = member;
    circle.updatedAt = joinedAt;

    const linkRecord = {
      ownerUid: invite.ownerUid,
      ownerAccountId: ownerCtx.meta?.accountId || circle.ownerAccountId || "",
      ownerName: ownerCtx.meta?.fullName || circle.ownerName || "Maa See Care Member",
      memberId: member.memberId,
      relation: member.relation,
      memberName: member.name,
      inviteCode: cleanCode,
      joinedAt: member.joinedAt,
    };

    await Promise.all([
      authStore.put(`family_circle:${invite.ownerUid}`, JSON.stringify(circle)),
      authStore.put(`family_member_link:${uid}`, JSON.stringify(linkRecord)),
      recordClientDirectoryEntry(env, helpers, {
        uid,
        email: member.email,
        accountId: member.memberId,
        fullName: member.name,
        accountType: "FAMILY_MEMBER",
        familyOwnerUid: invite.ownerUid,
        familyRelation: member.relation,
      }),
    ]);

    return helpers.jsonResponse({
      ok: true,
      link: linkRecord,
      member,
      message: `Connected to ${linkRecord.ownerName}'s care circle (${member.relation})!`,
    });
  }

  // 5. POST /api/family/sync-snapshot — Primary Lady client syncs live care snapshot for family
  if (request.method === "POST" && path === "/api/family/sync-snapshot") {
    const body = await request.json().catch(() => ({}));
    const planCtx = await resolveOwnerPlanContext(env, helpers, uid);
    const circle = await readJsonKv(authStore, `family_circle:${uid}`, {
      ownerUid: uid,
      ownerAccountId: planCtx.meta?.accountId || "",
      ownerName: planCtx.meta?.fullName || "",
      members: [],
      careNotes: [],
      snapshot: null,
    });

    const prevSos = Boolean(circle.snapshot?.sosAlertActive);
    const prevContraction = Boolean(circle.snapshot?.contractionAlertReady);
    circle.ownerAccountId = planCtx.meta?.accountId || circle.ownerAccountId || "";
    circle.ownerName = String(body.ownerName || planCtx.meta?.fullName || circle.ownerName || "").trim();
    const nextUpdatedAt = new Date().toISOString();
    circle.snapshot = {
      activeJourney: String(body.activeJourney || "PREGNANT").toUpperCase(),
      ownerName: circle.ownerName,
      ownerAccountId: circle.ownerAccountId,
      stageTitle: String(body.stageTitle || "").slice(0, 140),
      stageSubtitle: String(body.stageSubtitle || "").slice(0, 220),
      journeyHighlights: Array.isArray(body.journeyHighlights) ? body.journeyHighlights.slice(0, 8).map((s) => String(s).slice(0, 140)) : [],
      husbandTip: String(body.husbandTip || "").slice(0, 280),
      elderHindiSummary: String(body.elderHindiSummary || "").slice(0, 420),
      doctorName: String(body.doctorName || "").slice(0, 100),
      hospitalName: String(body.hospitalName || "").slice(0, 120),
      bloodGroup: String(body.bloodGroup || "").slice(0, 20),
      allergies: String(body.allergies || "").slice(0, 220),
      emergencyContact: String(body.emergencyContact || "").slice(0, 60),
      reminders: Array.isArray(body.reminders) ? body.reminders.slice(0, 20) : [],
      reports: Array.isArray(body.reports) ? body.reports.slice(0, 15) : [],
      hospitalBagPackedCount: Number(body.hospitalBagPackedCount || 0),
      hospitalBagTotalCount: Number(body.hospitalBagTotalCount || 0),
      hospitalBagItems: Array.isArray(body.hospitalBagItems) ? body.hospitalBagItems.slice(0, 12) : [],
      contractionActive: Boolean(body.contractionActive),
      contractionElapsedSec: Number(body.contractionElapsedSec || 0),
      contractionAvgIntervalMin: Number(body.contractionAvgIntervalMin || 0),
      contractionCount: Number(body.contractionCount || 0),
      contractionAlertReady: Boolean(body.contractionAlertReady),
      ivfTriggerTime: String(body.ivfTriggerTime || "").slice(0, 80),
      ivfStage: String(body.ivfStage || "").slice(0, 100),
      ttcFertileWindow: String(body.ttcFertileWindow || "").slice(0, 100),
      postpartumLastFeed: String(body.postpartumLastFeed || "").slice(0, 100),
      postpartumLastDiaper: String(body.postpartumLastDiaper || "").slice(0, 100),
      expensesTotalInr: Number(body.expensesTotalInr || 0),
      sosAlertActive: Boolean(body.sosAlertActive),
      updatedAt: nextUpdatedAt,
    };

    const sosFlippedOn = !prevSos && circle.snapshot.sosAlertActive;
    const contractionFlippedOn = !prevContraction && circle.snapshot.contractionAlertReady;
    if (sosFlippedOn || contractionFlippedOn) {
      const notes = Array.isArray(circle.careNotes) ? circle.careNotes : [];
      if (contractionFlippedOn) {
        notes.unshift({
          id: `alert_ctr_${Date.now()}`,
          fromUid: uid,
          fromName: circle.ownerName || "Primary Member",
          relation: "OWNER",
          message: `URGENT HOSPITAL ALERT: Regular contractions (~${circle.snapshot.contractionAvgIntervalMin} min apart). Please prepare hospital bag & call ${circle.snapshot.doctorName || "doctor"}!`,
          kind: "URGENT_ALERT",
          createdAt: nextUpdatedAt,
        });
      }
      if (sosFlippedOn) {
        notes.unshift({
          id: `alert_sos_${Date.now()}`,
          fromUid: uid,
          fromName: circle.ownerName || "Primary Member",
          relation: "OWNER",
          message: `URGENT SOS ALERT triggered by ${circle.ownerName || "Primary Member"}. Please check immediately!`,
          kind: "URGENT_ALERT",
          createdAt: nextUpdatedAt,
        });
      }
      circle.careNotes = notes.slice(0, 30);
    }

    circle.updatedAt = nextUpdatedAt;
    await authStore.put(`family_circle:${uid}`, JSON.stringify(circle));

    return helpers.jsonResponse({ ok: true, updatedAt: nextUpdatedAt });
  }

  // 6. GET /api/family/feed — Linked Husband / Family member fetches filtered live care feed
  if (request.method === "GET" && path === "/api/family/feed") {
    const link = await readJsonKv(authStore, `family_member_link:${uid}`, null);
    if (!link || !link.ownerUid) {
      return helpers.jsonResponse({
        ok: false,
        errorCode: "NO_FAMILY_LINK",
        message: "No family circle linked to this account yet.",
      }, 404);
    }

    const [ownerCtx, circle] = await Promise.all([
      resolveOwnerPlanContext(env, helpers, link.ownerUid),
      readJsonKv(authStore, `family_circle:${link.ownerUid}`, null),
    ]);
    if (!circle || !Array.isArray(circle.members)) {
      return helpers.jsonResponse({ ok: false, errorCode: "CIRCLE_NOT_FOUND", message: "Family circle not found." }, 404);
    }

    const member = circle.members.find((m) => m.uid === uid || m.memberId === link.memberId);
    if (!member) {
      await authStore.delete(`family_member_link:${uid}`);
      return helpers.jsonResponse({ ok: false, errorCode: "ACCESS_REVOKED", message: "Your access was removed by the primary member." }, 403);
    }
    if (member.status === "PAUSED") {
      return helpers.jsonResponse({ ok: false, errorCode: "PAUSED_BY_OWNER", message: "Family view is currently paused by the primary member." }, 403);
    }
    if (!ownerCtx.isActive || !ownerCtx.partnerSharingAllowed) {
      return helpers.jsonResponse({
        ok: false,
        errorCode: "OWNER_PLAN_INACTIVE",
        message: "The primary member's Family Sharing plan has expired or is paused.",
      }, 403);
    }

    const filteredSnapshot = filterSnapshotByPermissions(circle.snapshot, member.permissions, member.relation);
    return helpers.jsonResponse({
      ok: true,
      link,
      member,
      ownerPlanTitle: ownerCtx.plan?.title || "",
      snapshot: filteredSnapshot,
      careNotes: Array.isArray(circle.careNotes) ? circle.careNotes.slice(0, 30) : [],
    });
  }

  // 7. POST /api/family/care-note — 1-Tap Quick Care Status / Encouragement Note (bidirectional)
  if (request.method === "POST" && path === "/api/family/care-note") {
    const body = await request.json().catch(() => ({}));
    const message = String(body.message || "").trim().slice(0, 240);
    const kind = String(body.kind || "QUICK_STATUS").trim().toUpperCase();
    if (!message) {
      return helpers.jsonResponse({ ok: false, message: "Care note message cannot be empty." }, 400);
    }

    const link = await readJsonKv(authStore, `family_member_link:${uid}`, null);
    const targetOwnerUid = link?.ownerUid || uid;
    const circle = await readJsonKv(authStore, `family_circle:${targetOwnerUid}`, null);
    if (!circle) {
      return helpers.jsonResponse({ ok: false, message: "Family circle not found." }, 404);
    }

    let senderName = circle.ownerName || "Primary Member";
    let senderRelation = "OWNER";
    if (link?.ownerUid) {
      const m = (circle.members || []).find((x) => x.uid === uid || x.memberId === link.memberId);
      if (!m || m.status === "PAUSED") {
        return helpers.jsonResponse({ ok: false, message: "Family sharing access is paused or removed." }, 403);
      }
      senderName = m.name || link.memberName || "Family Member";
      senderRelation = m.relation || link.relation || "CAREGIVER";
    }

    const note = {
      id: `cn_${Date.now()}_${crypto.randomUUID().slice(0, 6)}`,
      fromUid: uid,
      fromName: senderName,
      relation: senderRelation,
      kind,
      message,
      createdAt: new Date().toISOString(),
    };

    const existing = Array.isArray(circle.careNotes) ? circle.careNotes : [];
    circle.careNotes = [note, ...existing].slice(0, 50);
    circle.updatedAt = note.createdAt;
    await authStore.put(`family_circle:${targetOwnerUid}`, JSON.stringify(circle));

    return helpers.jsonResponse({ ok: true, note, careNotes: circle.careNotes.slice(0, 30) });
  }

  return null;
}
