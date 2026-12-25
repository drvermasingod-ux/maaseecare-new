/**
 * Maa See Care — Client Refer & Earn Wallet Engine (Mother, Husband & Family Members)
 *
 * Security & Fairness Rules:
 * 1. All reward credits, milestone unlocks, and wallet deductions happen strictly server-side.
 * 2. Self-referral is ALWAYS blocked (ownerUid === refereeUid).
 * 3. Each referred friend UID can trigger AT MOST ONE qualified reward (refer_credited:<uid>).
 * 4. Wallet deduction on checkout is locked inside HMAC-signed orderToken & verified on payment completion.
 * 5. Plan activation always unlocks the FULL target plan even when payable cash is reduced by wallet credit.
 */

import { readJsonKv, appendAuditLog } from "./admin.js";

const VALID_MODES = ["PER_REFERRAL", "MILESTONE_DISCOUNT", "MILESTONE_FREE_PLAN"];
const VALID_ROLES = ["MOTHER", "HUSBAND", "FAMILY_MEMBER"];

export function getDefaultReferEarnConfig() {
  return {
    enabled: false,
    rewardMode: "PER_REFERRAL",
    rewardPerReferralInr: 50,
    requiredReferralsForMilestone: 5,
    milestoneDiscountInr: 200,
    freePlanId: "PREGNANT_CARE",
    minPlanAmountToEarnInr: 299,
    minPlanAmountToRedeemInr: 299,
    maxWalletUsePerOrderInr: 0,
    friendWelcomeDiscountInr: 50,
    streakTargetCount: 3,
    streakBonusInr: 75,
    eligibleRoles: ["MOTHER", "HUSBAND", "FAMILY_MEMBER"],
    requirePaidActivation: true,
    allowSelfReferral: false,
    termsTextHi:
      "• रेफरल रिवॉर्ड केवल तभी मिलेगा जब नया क्लाइंट न्यूनतम प्लान राशि का सफल पेमेंट करेगा।\n• खुद के खाते या एक ही डिवाइस/ईमेल से सेल्फ-रेफरल मान्य नहीं है।\n• वॉलेट बैलेंस केवल ऐप प्लान खरीदने/रिन्यू करने में इस्तेमाल होगा (कैश निकासी नहीं)।\n• एडमिन किसी भी समय नियम व शर्तें अपडेट या रोक सकते हैं।",
    termsTextEn:
      "• Rewards credit only after a referred friend completes payment for an eligible plan meeting the minimum amount.\n• Self-referrals or duplicate accounts are strictly blocked.\n• Wallet credits apply toward Maa See Care plans only (non-withdrawable).\n• Admin may update or pause Refer & Earn terms at any time.",
    updatedAt: "",
  };
}

export function normalizeReferEarnConfig(raw = {}) {
  const base = getDefaultReferEarnConfig();
  const mode = String(raw.rewardMode || base.rewardMode).trim().toUpperCase();
  const rolesRaw = Array.isArray(raw.eligibleRoles) ? raw.eligibleRoles : base.eligibleRoles;
  const roles = [...new Set(rolesRaw.map((r) => String(r || "").trim().toUpperCase()).filter((r) => VALID_ROLES.includes(r)))];
  return {
    enabled: Boolean(raw.enabled),
    rewardMode: VALID_MODES.includes(mode) ? mode : "PER_REFERRAL",
    rewardPerReferralInr: Math.max(0, Math.min(5000, Math.round(Number(raw.rewardPerReferralInr ?? base.rewardPerReferralInr)))),
    requiredReferralsForMilestone: Math.max(1, Math.min(100, Math.round(Number(raw.requiredReferralsForMilestone ?? base.requiredReferralsForMilestone)))),
    milestoneDiscountInr: Math.max(0, Math.min(10000, Math.round(Number(raw.milestoneDiscountInr ?? base.milestoneDiscountInr)))),
    freePlanId: String(raw.freePlanId || base.freePlanId).trim().toUpperCase() || "PREGNANT_CARE",
    minPlanAmountToEarnInr: Math.max(0, Math.min(50000, Math.round(Number(raw.minPlanAmountToEarnInr ?? base.minPlanAmountToEarnInr)))),
    minPlanAmountToRedeemInr: Math.max(0, Math.min(50000, Math.round(Number(raw.minPlanAmountToRedeemInr ?? base.minPlanAmountToRedeemInr)))),
    maxWalletUsePerOrderInr: Math.max(0, Math.min(50000, Math.round(Number(raw.maxWalletUsePerOrderInr ?? base.maxWalletUsePerOrderInr)))),
    friendWelcomeDiscountInr: Math.max(0, Math.min(2000, Math.round(Number(raw.friendWelcomeDiscountInr ?? base.friendWelcomeDiscountInr)))),
    streakTargetCount: Math.max(0, Math.min(50, Math.round(Number(raw.streakTargetCount ?? base.streakTargetCount)))),
    streakBonusInr: Math.max(0, Math.min(5000, Math.round(Number(raw.streakBonusInr ?? base.streakBonusInr)))),
    eligibleRoles: roles.length > 0 ? roles : ["MOTHER"],
    requirePaidActivation: raw.requirePaidActivation !== false,
    allowSelfReferral: false, // Hard-locked false server-side
    termsTextHi: String(raw.termsTextHi ?? base.termsTextHi).trim().slice(0, 1500),
    termsTextEn: String(raw.termsTextEn ?? base.termsTextEn).trim().slice(0, 1500),
    updatedAt: String(raw.updatedAt || new Date().toISOString()),
  };
}

export function computeFamilyMilestoneBadge(role = "MOTHER", qualifiedReferrals = 0) {
  const count = Math.max(0, Math.floor(Number(qualifiedReferrals || 0)));
  const r = String(role || "MOTHER").trim().toUpperCase();
  if (count >= 5) {
    return {
      id: "AMBASSADOR",
      titleEn: "Maa See Care Ambassador",
      titleHi: "माँ सी केयर एंबेसडर",
      nextTarget: 10,
    };
  }
  if (count >= 3) {
    return {
      id: "STREAK_STAR",
      titleEn: "Streak Star",
      titleHi: "स्ट्रीक स्टार",
      nextTarget: 5,
    };
  }
  if (count >= 1) {
    if (r === "HUSBAND") {
      return { id: "PROUD_PAPA", titleEn: "Proud Papa", titleHi: "प्राउड पापा", nextTarget: 3 };
    }
    if (r === "FAMILY_MEMBER") {
      return { id: "SUPER_DIDI", titleEn: "Super Didi / Family", titleHi: "सुपर दीदी / परिवार", nextTarget: 3 };
    }
    return { id: "GOLDEN_MAMA", titleEn: "Golden Mama", titleHi: "गोल्डन मम्मा", nextTarget: 3 };
  }
  return {
    id: "WARM_CONNECTOR",
    titleEn: "Warm Connector",
    titleHi: "शुरुआती साथी",
    nextTarget: 1,
  };
}

export function computeFriendWelcomeDiscount({ config, plan, amountAfterDiscount }) {
  const safeBase = Math.max(0, Math.round(Number(amountAfterDiscount ?? plan?.amountInr ?? 0)));
  if (!config || !config.enabled) return { discountInr: 0, finalAmountInr: safeBase };
  const rawWelcome = Math.max(0, Math.round(Number(config.friendWelcomeDiscountInr || 0)));
  const planPrice = Math.max(0, Number(plan?.amountInr || safeBase));
  if (rawWelcome <= 0 || planPrice < Number(config.minPlanAmountToEarnInr || 0)) {
    return { discountInr: 0, finalAmountInr: safeBase };
  }
  const discountInr = Math.min(rawWelcome, safeBase);
  return {
    discountInr,
    finalAmountInr: Math.max(0, safeBase - discountInr),
  };
}

export async function getEffectiveReferEarnConfig(env, helpers) {
  const payStore = helpers.getPaymentsStore(env);
  const stored = await readJsonKv(payStore, "refer_earn_config", null);
  return stored ? normalizeReferEarnConfig(stored) : getDefaultReferEarnConfig();
}

export async function detectUserReferrerRole(env, helpers, uid) {
  if (!uid) return "MOTHER";
  const payStore = helpers.getPaymentsStore(env);
  const link = await readJsonKv(payStore, `family_link:${uid}`, null);
  if (!link || !link.ownerUid || link.ownerUid === uid) return "MOTHER";
  const rel = String(link.relation || "").trim().toUpperCase();
  if (rel === "HUSBAND" || rel === "SPOUSE" || rel === "PARTNER") return "HUSBAND";
  return "FAMILY_MEMBER";
}

async function resolveClientAccountId(env, helpers, uid, email = "") {
  const authStore = helpers.getAuthStore(env);
  if (!authStore || !uid) return "";
  try {
    const direct = await authStore.get(`user_account_id:${uid}`);
    if (direct && String(direct).trim()) return String(direct).trim().toUpperCase();
    const meta = await readJsonKv(authStore, `client_meta:${uid}`, null);
    if (meta?.accountId && String(meta.accountId).trim()) return String(meta.accountId).trim().toUpperCase();
    const cleanEmail = String(email || meta?.email || "").trim().toLowerCase();
    if (cleanEmail) {
      const user = await readJsonKv(authStore, `auth_user:${cleanEmail}`, null);
      if (user?.accountId && String(user.accountId).trim()) return String(user.accountId).trim().toUpperCase();
    }
  } catch {
    // ignore store lookup errors
  }
  return "";
}

function normalizeInviteCode(raw) {
  return String(raw || "").trim().toUpperCase().replace(/[^A-Z0-9_-]/g, "");
}

function buildReferralCode(seed = "") {
  const chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  let code = "";
  const rand = crypto.getRandomValues(new Uint8Array(6));
  for (let i = 0; i < 6; i++) code += chars[rand[i] % chars.length];
  return `MSCR${code}`;
}

export async function getOrCreateUserWallet(
  env,
  helpers,
  { uid, email = "", fullName = "", role = "", accountId = "" }
) {
  const payStore = helpers.getPaymentsStore(env);
  const walletKey = `refer_wallet:${uid}`;
  const resolvedRole = role || (await detectUserReferrerRole(env, helpers, uid));
  const resolvedAccountId =
    normalizeInviteCode(accountId) || (await resolveClientAccountId(env, helpers, uid, email));

  let wallet = await readJsonKv(payStore, walletKey, null);
  if (!wallet) {
    let code = resolvedAccountId || "";
    if (code) {
      const existingOwner = await readJsonKv(payStore, `refer_code_owner:${code}`, null);
      if (existingOwner?.uid && existingOwner.uid !== uid) {
        code = "";
      }
    }
    if (!code) {
      code = buildReferralCode(uid);
      for (let i = 0; i < 5; i++) {
        const existingOwner = await payStore.get(`refer_code_owner:${code}`);
        if (!existingOwner) break;
        code = buildReferralCode(uid + i);
      }
    }
    wallet = {
      uid,
      accountId: resolvedAccountId || "",
      email: String(email || "").trim().toLowerCase(),
      fullName: String(fullName || "").trim().slice(0, 80),
      role: resolvedRole,
      code,
      legacyCodes: [],
      walletBalanceInr: 0,
      totalEarnedInr: 0,
      totalRedeemedInr: 0,
      totalSignupsReferred: 0,
      qualifiedReferrals: 0,
      pendingReferrals: 0,
      freePlanCredits: 0,
      streakBonusCount: 0,
      milestoneAwardsClaimed: 0,
      transactions: [],
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
    };
    await payStore.put(walletKey, JSON.stringify(wallet));
    await payStore.put(`refer_code_owner:${code}`, JSON.stringify({ uid, code, role: resolvedRole }));
    const idx = await readJsonKv(payStore, "refer_wallet_index", []);
    const nextIdx = [uid, ...idx.filter((id) => id !== uid)].slice(0, 500);
    await payStore.put("refer_wallet_index", JSON.stringify(nextIdx));
  } else {
    let changed = false;
    if (resolvedAccountId && wallet.accountId !== resolvedAccountId) {
      wallet.accountId = resolvedAccountId;
      changed = true;
    }
    // Upgrade legacy random MSCRxxxxxx code to permanent Account ID (MSC27xxxxx), keeping old code as alias
    if (resolvedAccountId && wallet.code !== resolvedAccountId) {
      const existingOwner = await readJsonKv(payStore, `refer_code_owner:${resolvedAccountId}`, null);
      if (!existingOwner?.uid || existingOwner.uid === uid) {
        const oldCode = wallet.code;
        if (oldCode) {
          const legacySet = new Set(Array.isArray(wallet.legacyCodes) ? wallet.legacyCodes : []);
          legacySet.add(oldCode);
          wallet.legacyCodes = Array.from(legacySet);
          await payStore.put(
            `refer_code_owner:${oldCode}`,
            JSON.stringify({ uid, code: resolvedAccountId, aliasFrom: oldCode, role: resolvedRole || wallet.role })
          );
        }
        wallet.code = resolvedAccountId;
        await payStore.put(
          `refer_code_owner:${resolvedAccountId}`,
          JSON.stringify({ uid, code: resolvedAccountId, role: resolvedRole || wallet.role })
        );
        changed = true;
      }
    }
    if (resolvedRole && wallet.role !== resolvedRole) {
      wallet.role = resolvedRole;
      changed = true;
    }
    if (email && !wallet.email) {
      wallet.email = String(email).trim().toLowerCase();
      changed = true;
    }
    if (fullName && (!wallet.fullName || wallet.fullName === "Maa See Care Member")) {
      wallet.fullName = String(fullName).trim().slice(0, 80);
      changed = true;
    }
    if (wallet.totalSignupsReferred === undefined) {
      wallet.totalSignupsReferred = Math.max(
        Number(wallet.qualifiedReferrals || 0) + Number(wallet.pendingReferrals || 0),
        0
      );
      changed = true;
    }
    if (changed) {
      wallet.updatedAt = new Date().toISOString();
      await payStore.put(walletKey, JSON.stringify(wallet));
      await payStore.put(`refer_code_owner:${wallet.code}`, JSON.stringify({ uid, code: wallet.code, role: wallet.role }));
    }
  }
  return wallet;
}

export async function lookupPublicInviteCode(env, helpers, rawCode) {
  const code = normalizeInviteCode(rawCode);
  if (!code || code.length < 4) {
    return { ok: true, valid: false, code, message: "Enter at least 4 characters." };
  }
  const payStore = helpers.getPaymentsStore(env);
  const config = await getEffectiveReferEarnConfig(env, helpers);

  // 1. Check client permanent Account ID / legacy MSCR invite codes
  const owner = await readJsonKv(payStore, `refer_code_owner:${code}`, null);
  if (owner?.uid) {
    const ownerWallet = await readJsonKv(payStore, `refer_wallet:${owner.uid}`, null);
    let displayName = String(ownerWallet?.fullName || "").trim();
    if (!displayName) {
      const authStore = helpers.getAuthStore(env);
      const meta = await readJsonKv(authStore, `client_meta:${owner.uid}`, null);
      displayName = String(meta?.fullName || "").trim();
    }
    if (!displayName) displayName = "Maa See Care Member";
    return {
      ok: true,
      valid: true,
      isDoctorCode: false,
      code: ownerWallet?.code || code,
      ownerName: displayName,
      ownerRole: ownerWallet?.role || owner.role || "MOTHER",
      friendWelcomeDiscountInr: Number(config.friendWelcomeDiscountInr || 0),
      programEnabled: Boolean(config.enabled),
      message: `Invited by ${displayName}`,
    };
  }

  // 2. Fallback: Check Doctor / Partner Clinic referral codes (privacy-safe: only doctor/clinic name)
  const docCatalog = await readJsonKv(payStore, "doctor_referrals_store", {});
  const doc = docCatalog?.[code];
  if (doc && doc.active !== false) {
    const ownerName = String(doc.doctorName || doc.clinicName || "Partner Clinic").trim();
    return {
      ok: true,
      valid: true,
      isDoctorCode: true,
      code,
      ownerName,
      ownerRole: "DOCTOR_PARTNER",
      clinicName: String(doc.clinicName || "").trim(),
      discountPercent: Math.max(0, Math.min(50, Number(doc.discountPercent || 0))),
      friendWelcomeDiscountInr: 0,
      programEnabled: true,
      message: `Referred by ${ownerName}${doc.clinicName ? ` (${doc.clinicName})` : ""}`,
    };
  }

  return { ok: true, valid: false, code, message: "Invite code not found." };
}

export async function recordClientReferralSignup(
  env,
  helpers,
  { referralCode, refereeUid, refereeEmail = "", refereeName = "" }
) {
  const code = normalizeInviteCode(referralCode);
  if (!code || !refereeUid) return { attributed: false, reason: "MISSING_PARAMS" };
  const payStore = helpers.getPaymentsStore(env);
  const owner = await readJsonKv(payStore, `refer_code_owner:${code}`, null);
  if (!owner?.uid) return { attributed: false, reason: "NOT_CLIENT_CODE" };
  if (owner.uid === refereeUid) return { attributed: false, reason: "SELF_REFERRAL" };

  const dedupeKey = `refer_signup_uid:${refereeUid}`;
  const already = await payStore.get(dedupeKey);
  if (already) return { attributed: false, reason: "ALREADY_ATTRIBUTED" };

  const ownerWallet = await getOrCreateUserWallet(env, helpers, { uid: owner.uid });
  ownerWallet.totalSignupsReferred = Number(ownerWallet.totalSignupsReferred || 0) + 1;
  ownerWallet.pendingReferrals = Number(ownerWallet.pendingReferrals || 0) + 1;
  const safeName = String(refereeName || "New member").trim().slice(0, 60);
  ownerWallet.transactions = [
    {
      id: `wt_${crypto.randomUUID().slice(0, 8)}`,
      type: "SIGNUP_PENDING",
      amountInr: 0,
      orderId: "",
      planId: "",
      note: `${safeName} joined using your invite code (reward unlocks on paid plan activation)`,
      timestamp: new Date().toISOString(),
    },
    ...(Array.isArray(ownerWallet.transactions) ? ownerWallet.transactions : []),
  ].slice(0, 40);
  ownerWallet.updatedAt = new Date().toISOString();
  await payStore.put(`refer_wallet:${owner.uid}`, JSON.stringify(ownerWallet));
  await payStore.put(
    dedupeKey,
    JSON.stringify({ code: ownerWallet.code, ownerUid: owner.uid, refereeUid, at: new Date().toISOString() })
  );

  const stats = await readJsonKv(payStore, "refer_earn_stats", {
    totalSignupsReferred: 0,
    totalQualifiedReferrals: 0,
    totalCreditedInr: 0,
    totalRedeemedInr: 0,
    totalStreakBonusInr: 0,
    freePlansAwarded: 0,
    freePlansRedeemed: 0,
  });
  stats.totalSignupsReferred = Number(stats.totalSignupsReferred || 0) + 1;
  await payStore.put("refer_earn_stats", JSON.stringify(stats));

  return {
    attributed: true,
    code: ownerWallet.code,
    ownerUid: owner.uid,
    ownerName: ownerWallet.fullName || "Maa See Care Member",
    ownerRole: ownerWallet.role || "MOTHER",
  };
}

export async function validateClientReferralCode(env, helpers, rawCode, buyerUid = "") {
  const code = normalizeInviteCode(rawCode);
  if (!code || code.length < 4) {
    return { valid: false, error: "Invalid referral code." };
  }
  const config = await getEffectiveReferEarnConfig(env, helpers);
  if (!config.enabled) {
    return { valid: false, error: "Refer & Earn program is currently paused by Admin." };
  }
  const payStore = helpers.getPaymentsStore(env);
  const owner = await readJsonKv(payStore, `refer_code_owner:${code}`, null);
  if (!owner || !owner.uid) {
    return { valid: false, isDoctorCodeCandidate: true, error: "Referral code not found." };
  }
  if (buyerUid && owner.uid === buyerUid) {
    return { valid: false, error: "Self-referral is not allowed. Please share your code with friends or family." };
  }
  const ownerWallet = await readJsonKv(payStore, `refer_wallet:${owner.uid}`, null);
  const role = ownerWallet?.role || owner.role || "MOTHER";
  if (!config.eligibleRoles.includes(role)) {
    return { valid: false, error: `Referrals by ${role} accounts are not currently eligible under active T&C.` };
  }
  return {
    valid: true,
    code: ownerWallet?.code || code,
    ownerUid: owner.uid,
    ownerName: ownerWallet?.fullName || "Maa See Care Member",
    ownerRole: role,
    friendWelcomeDiscountInr: Number(config.friendWelcomeDiscountInr || 0),
    config,
  };
}

export function computeWalletDeduction({ wallet, config, plan, amountAfterDiscount, useWallet, requestedWalletAmount }) {
  const safeBase = Math.max(0, Math.round(Number(amountAfterDiscount || 0)));
  if (!useWallet && !(Number(requestedWalletAmount || 0) > 0)) {
    return { allowed: true, walletUsedInr: 0, finalAmountInr: safeBase, reason: "" };
  }
  if (!config || !config.enabled) {
    return { allowed: false, walletUsedInr: 0, finalAmountInr: safeBase, reason: "Refer & Earn wallet redemption is currently paused by Admin." };
  }
  if (!wallet || Number(wallet.walletBalanceInr || 0) <= 0) {
    return { allowed: true, walletUsedInr: 0, finalAmountInr: safeBase, reason: "" };
  }
  const planPrice = Math.max(0, Number(plan?.amountInr || 0));
  if (planPrice < Number(config.minPlanAmountToRedeemInr || 0)) {
    return {
      allowed: false,
      walletUsedInr: 0,
      finalAmountInr: safeBase,
      reason: `Wallet credit applies on plans of ₹${config.minPlanAmountToRedeemInr} or above.`,
    };
  }
  const available = Math.max(0, Math.round(Number(wallet.walletBalanceInr || 0)));
  const maxPolicyCap = Number(config.maxWalletUsePerOrderInr || 0) > 0 ? Math.round(Number(config.maxWalletUsePerOrderInr)) : safeBase;
  const requestedCap = Number(requestedWalletAmount || 0) > 0 ? Math.round(Number(requestedWalletAmount)) : safeBase;
  const walletUsedInr = Math.max(0, Math.min(available, safeBase, maxPolicyCap, requestedCap));
  return {
    allowed: true,
    walletUsedInr,
    finalAmountInr: Math.max(0, safeBase - walletUsedInr),
    reason: "",
  };
}

export async function consumeWalletForOrder(env, helpers, { uid, orderId, walletUsedInr = 0, freePlanUsed = false, planId = "" }) {
  const cleanUse = Math.max(0, Math.round(Number(walletUsedInr || 0)));
  if (!uid || (!cleanUse && !freePlanUsed)) return { ok: true, skipped: true };
  const payStore = helpers.getPaymentsStore(env);
  const dedupeKey = `wallet_consumed:${orderId}`;
  if (orderId && (await payStore.get(dedupeKey))) {
    return { ok: true, alreadyConsumed: true };
  }
  const walletKey = `refer_wallet:${uid}`;
  const wallet = await readJsonKv(payStore, walletKey, null);
  if (!wallet) return { ok: false, error: "Wallet not found." };

  if (freePlanUsed) {
    if (Number(wallet.freePlanCredits || 0) < 1) {
      return { ok: false, error: "No free plan milestone credit available." };
    }
    wallet.freePlanCredits = Math.max(0, Number(wallet.freePlanCredits || 0) - 1);
    wallet.transactions = [
      {
        id: `wt_${crypto.randomUUID().slice(0, 8)}`,
        type: "REDEEM_FREE_PLAN",
        amountInr: 0,
        orderId,
        planId,
        note: `Redeemed 1 free ${planId} milestone reward`,
        timestamp: new Date().toISOString(),
      },
      ...(Array.isArray(wallet.transactions) ? wallet.transactions : []),
    ].slice(0, 40);
  } else {
    const avail = Math.max(0, Math.round(Number(wallet.walletBalanceInr || 0)));
    if (avail < cleanUse) {
      return { ok: false, error: `Insufficient wallet balance (available ₹${avail}).` };
    }
    wallet.walletBalanceInr = avail - cleanUse;
    wallet.totalRedeemedInr = Number(wallet.totalRedeemedInr || 0) + cleanUse;
    wallet.transactions = [
      {
        id: `wt_${crypto.randomUUID().slice(0, 8)}`,
        type: "REDEEM",
        amountInr: -cleanUse,
        orderId,
        planId,
        note: `Used ₹${cleanUse} toward ${planId} plan`,
        timestamp: new Date().toISOString(),
      },
      ...(Array.isArray(wallet.transactions) ? wallet.transactions : []),
    ].slice(0, 40);
  }

  wallet.updatedAt = new Date().toISOString();
  await payStore.put(walletKey, JSON.stringify(wallet));
  if (orderId) {
    await payStore.put(dedupeKey, new Date().toISOString());
  }

  const stats = await readJsonKv(payStore, "refer_earn_stats", {
    totalQualifiedReferrals: 0,
    totalCreditedInr: 0,
    totalRedeemedInr: 0,
    freePlansAwarded: 0,
    freePlansRedeemed: 0,
  });
  if (freePlanUsed) stats.freePlansRedeemed = Number(stats.freePlansRedeemed || 0) + 1;
  else stats.totalRedeemedInr = Number(stats.totalRedeemedInr || 0) + cleanUse;
  await payStore.put("refer_earn_stats", JSON.stringify(stats));

  return { ok: true, walletBalanceInr: wallet.walletBalanceInr, freePlanCredits: wallet.freePlanCredits };
}

export async function creditReferralRewardOnConversion(
  env,
  helpers,
  { referralCode, refereeUid, refereeEmail = "", orderId = "", planId = "", paidAmountInr = 0, planAmountInr = 0 }
) {
  const code = String(referralCode || "").trim().toUpperCase();
  if (!code || !refereeUid) return { credited: false, reason: "MISSING_PARAMS" };

  const payStore = helpers.getPaymentsStore(env);
  const owner = await readJsonKv(payStore, `refer_code_owner:${code}`, null);
  if (!owner || !owner.uid) return { credited: false, reason: "NOT_CLIENT_CODE" };
  if (owner.uid === refereeUid) return { credited: false, reason: "SELF_REFERRAL" };

  const dedupeKey = `refer_credited:${refereeUid}`;
  if (await payStore.get(dedupeKey)) {
    return { credited: false, reason: "ALREADY_CREDITED_REFEREE" };
  }

  const config = await getEffectiveReferEarnConfig(env, helpers);
  if (!config.enabled) return { credited: false, reason: "PROGRAM_DISABLED" };

  const gross = Math.max(0, Number(paidAmountInr || 0));
  const eligibilityBase = Math.max(gross, Number(planAmountInr || 0));
  if (config.requirePaidActivation && eligibilityBase < Number(config.minPlanAmountToEarnInr || 0)) {
    return { credited: false, reason: "BELOW_MIN_PLAN_AMOUNT" };
  }

  const ownerWallet = await getOrCreateUserWallet(env, helpers, { uid: owner.uid });
  if (!config.eligibleRoles.includes(ownerWallet.role)) {
    return { credited: false, reason: "ROLE_NOT_ELIGIBLE" };
  }

  ownerWallet.qualifiedReferrals = Number(ownerWallet.qualifiedReferrals || 0) + 1;
  if (Number(ownerWallet.pendingReferrals || 0) > 0) {
    ownerWallet.pendingReferrals = Math.max(0, Number(ownerWallet.pendingReferrals || 0) - 1);
  }
  ownerWallet.totalSignupsReferred = Math.max(
    Number(ownerWallet.totalSignupsReferred || 0),
    Number(ownerWallet.qualifiedReferrals || 0) + Number(ownerWallet.pendingReferrals || 0)
  );
  let creditedInr = 0;
  let streakBonusAwardedInr = 0;
  let freePlanAwarded = false;
  const reqCount = Math.max(1, Number(config.requiredReferralsForMilestone || 5));

  if (config.rewardMode === "PER_REFERRAL") {
    creditedInr = Math.max(0, Math.round(Number(config.rewardPerReferralInr || 0)));
    ownerWallet.walletBalanceInr = Number(ownerWallet.walletBalanceInr || 0) + creditedInr;
    ownerWallet.totalEarnedInr = Number(ownerWallet.totalEarnedInr || 0) + creditedInr;
  } else if (config.rewardMode === "MILESTONE_DISCOUNT") {
    const earnedMilestones = Math.floor(ownerWallet.qualifiedReferrals / reqCount);
    const alreadyClaimed = Number(ownerWallet.milestoneAwardsClaimed || 0);
    if (earnedMilestones > alreadyClaimed) {
      const countNew = earnedMilestones - alreadyClaimed;
      creditedInr = countNew * Math.max(0, Math.round(Number(config.milestoneDiscountInr || 0)));
      ownerWallet.walletBalanceInr = Number(ownerWallet.walletBalanceInr || 0) + creditedInr;
      ownerWallet.totalEarnedInr = Number(ownerWallet.totalEarnedInr || 0) + creditedInr;
      ownerWallet.milestoneAwardsClaimed = earnedMilestones;
    }
  } else if (config.rewardMode === "MILESTONE_FREE_PLAN") {
    const earnedMilestones = Math.floor(ownerWallet.qualifiedReferrals / reqCount);
    const alreadyClaimed = Number(ownerWallet.milestoneAwardsClaimed || 0);
    if (earnedMilestones > alreadyClaimed) {
      const countNew = earnedMilestones - alreadyClaimed;
      ownerWallet.freePlanCredits = Number(ownerWallet.freePlanCredits || 0) + countNew;
      ownerWallet.milestoneAwardsClaimed = earnedMilestones;
      freePlanAwarded = true;
    }
  }

  // Extra Milestone Streak Bonus (e.g., every 3 referrals -> +₹75 surprise credit!)
  const streakTarget = Math.max(0, Math.floor(Number(config.streakTargetCount || 0)));
  const streakBonusAmt = Math.max(0, Math.round(Number(config.streakBonusInr || 0)));
  if (streakTarget > 0 && streakBonusAmt > 0 && ownerWallet.qualifiedReferrals % streakTarget === 0) {
    streakBonusAwardedInr = streakBonusAmt;
    ownerWallet.walletBalanceInr = Number(ownerWallet.walletBalanceInr || 0) + streakBonusAwardedInr;
    ownerWallet.totalEarnedInr = Number(ownerWallet.totalEarnedInr || 0) + streakBonusAwardedInr;
    ownerWallet.streakBonusCount = Number(ownerWallet.streakBonusCount || 0) + 1;
  }

  const txNote = freePlanAwarded
    ? `Milestone reached (${ownerWallet.qualifiedReferrals} referrals): +1 Free ${config.freePlanId} Plan!`
    : creditedInr > 0
    ? `Earned ₹${creditedInr} from referred client (${planId || "Plan"} ₹${eligibilityBase})`
    : `Qualified referral #${ownerWallet.qualifiedReferrals} (${reqCount - (ownerWallet.qualifiedReferrals % reqCount)} more for reward)`;

  const newTxs = [
    {
      id: `wt_${crypto.randomUUID().slice(0, 8)}`,
      type: freePlanAwarded ? "MILESTONE_FREE_PLAN" : creditedInr > 0 ? "CREDIT" : "QUALIFIED_PROGRESS",
      amountInr: creditedInr,
      orderId,
      planId,
      note: txNote,
      timestamp: new Date().toISOString(),
    },
  ];
  if (streakBonusAwardedInr > 0) {
    newTxs.unshift({
      id: `wt_${crypto.randomUUID().slice(0, 8)}`,
      type: "STREAK_BONUS",
      amountInr: streakBonusAwardedInr,
      orderId,
      planId,
      note: `Streak Bonus (${ownerWallet.qualifiedReferrals} referrals!): +₹${streakBonusAwardedInr} extra!`,
      timestamp: new Date().toISOString(),
    });
  }

  ownerWallet.transactions = [
    ...newTxs,
    ...(Array.isArray(ownerWallet.transactions) ? ownerWallet.transactions : []),
  ].slice(0, 40);
  ownerWallet.updatedAt = new Date().toISOString();

  await payStore.put(`refer_wallet:${owner.uid}`, JSON.stringify(ownerWallet));
  await payStore.put(dedupeKey, JSON.stringify({ code, ownerUid: owner.uid, orderId, creditedInr, streakBonusAwardedInr, at: new Date().toISOString() }));

  const stats = await readJsonKv(payStore, "refer_earn_stats", {
    totalQualifiedReferrals: 0,
    totalCreditedInr: 0,
    totalRedeemedInr: 0,
    totalStreakBonusInr: 0,
    freePlansAwarded: 0,
    freePlansRedeemed: 0,
  });
  stats.totalQualifiedReferrals = Number(stats.totalQualifiedReferrals || 0) + 1;
  stats.totalCreditedInr = Number(stats.totalCreditedInr || 0) + creditedInr + streakBonusAwardedInr;
  stats.totalStreakBonusInr = Number(stats.totalStreakBonusInr || 0) + streakBonusAwardedInr;
  if (freePlanAwarded) stats.freePlansAwarded = Number(stats.freePlansAwarded || 0) + 1;
  await payStore.put("refer_earn_stats", JSON.stringify(stats));

  return {
    credited: true,
    ownerUid: owner.uid,
    creditedInr,
    streakBonusAwardedInr,
    freePlanAwarded,
    qualifiedReferrals: ownerWallet.qualifiedReferrals,
    walletBalanceInr: ownerWallet.walletBalanceInr,
    badge: computeFamilyMilestoneBadge(ownerWallet.role, ownerWallet.qualifiedReferrals),
  };
}

export async function handleReferEarnAdminAndAppRoutes(request, url, env, helpers, ctx) {
  const path = url.pathname;
  const { adminJson, authenticateAdminRequest } = ctx;
  const payStore = helpers.getPaymentsStore(env);

  // Client: GET /api/app/refer-earn/status
  if (request.method === "GET" && path === "/api/app/refer-earn/status") {
    const auth = await helpers.parseAndValidateBearerToken(request.headers.get("Authorization"), env);
    if (!auth.valid) {
      return helpers.jsonResponse({ ok: false, error: auth.error || "Sign in required." }, 401);
    }
    const config = await getEffectiveReferEarnConfig(env, helpers);
    const role = await detectUserReferrerRole(env, helpers, auth.uid);
    const wallet = await getOrCreateUserWallet(env, helpers, {
      uid: auth.uid,
      email: auth.email || "",
      role,
    });
    const eligible = config.enabled && config.eligibleRoles.includes(wallet.role);
    const shareUrl = `${url.origin}/?ref=${encodeURIComponent(wallet.code)}`;
    const badge = computeFamilyMilestoneBadge(wallet.role, wallet.qualifiedReferrals);
    return helpers.jsonResponse({
      ok: true,
      config,
      role: wallet.role,
      eligible,
      shareUrl,
      badge,
      wallet: {
        code: wallet.code,
        accountId: wallet.accountId || "",
        walletBalanceInr: Number(wallet.walletBalanceInr || 0),
        totalEarnedInr: Number(wallet.totalEarnedInr || 0),
        totalRedeemedInr: Number(wallet.totalRedeemedInr || 0),
        totalSignupsReferred: Math.max(
          Number(wallet.totalSignupsReferred || 0),
          Number(wallet.qualifiedReferrals || 0) + Number(wallet.pendingReferrals || 0)
        ),
        pendingReferrals: Number(wallet.pendingReferrals || 0),
        qualifiedReferrals: Number(wallet.qualifiedReferrals || 0),
        freePlanCredits: Number(wallet.freePlanCredits || 0),
        streakBonusCount: Number(wallet.streakBonusCount || 0),
        milestoneAwardsClaimed: Number(wallet.milestoneAwardsClaimed || 0),
        transactions: Array.isArray(wallet.transactions) ? wallet.transactions.slice(0, 20) : [],
      },
    });
  }

  // Client: POST /api/app/refer-earn/validate-code
  if (request.method === "POST" && path === "/api/app/refer-earn/validate-code") {
    const auth = await helpers.parseAndValidateBearerToken(request.headers.get("Authorization"), env);
    if (!auth.valid) {
      return helpers.jsonResponse({ ok: false, error: auth.error || "Sign in required." }, 401);
    }
    const body = await request.json().catch(() => ({}));
    const res = await validateClientReferralCode(env, helpers, body.referralCode || body.code, auth.uid);
    if (!res.valid) return helpers.jsonResponse({ ok: false, error: res.error }, 400);
    return helpers.jsonResponse({
      ok: true,
      valid: true,
      code: res.code,
      ownerName: res.ownerName,
      ownerRole: res.ownerRole,
      message: `Verified referral code from ${res.ownerName} (${res.ownerRole}).`,
    });
  }

  // Admin: GET /api/admin/refer-earn-config
  if (request.method === "GET" && path === "/api/admin/refer-earn-config") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_payments");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const config = await getEffectiveReferEarnConfig(env, helpers);
    return adminJson(request, env, { ok: true, config });
  }

  // Admin: PUT /api/admin/refer-earn-config
  if (request.method === "PUT" && path === "/api/admin/refer-earn-config") {
    const auth = await authenticateAdminRequest(request, env, helpers, "manage_payments");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const body = await request.json().catch(() => ({}));
    const current = await getEffectiveReferEarnConfig(env, helpers);
    const updated = normalizeReferEarnConfig({ ...current, ...body, updatedAt: new Date().toISOString() });
    await payStore.put("refer_earn_config", JSON.stringify(updated));
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role || "ADMIN",
      action: "UPDATE_REFER_EARN_CONFIG",
      target: updated.enabled ? `ENABLED (${updated.rewardMode})` : "DISABLED",
      detail: `mode=${updated.rewardMode}, perRef=₹${updated.rewardPerReferralInr}, req=${updated.requiredReferralsForMilestone}, roles=${updated.eligibleRoles.join(",")}`,
    });
    return adminJson(request, env, { ok: true, config: updated });
  }

  // Admin: GET /api/admin/refer-earn-overview
  if (request.method === "GET" && path === "/api/admin/refer-earn-overview") {
    const auth = await authenticateAdminRequest(request, env, helpers, "view_analytics");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);
    const config = await getEffectiveReferEarnConfig(env, helpers);
    const stats = await readJsonKv(payStore, "refer_earn_stats", {
      totalSignupsReferred: 0,
      totalQualifiedReferrals: 0,
      totalCreditedInr: 0,
      totalRedeemedInr: 0,
      totalStreakBonusInr: 0,
      freePlansAwarded: 0,
      freePlansRedeemed: 0,
    });
    const idx = await readJsonKv(payStore, "refer_wallet_index", []);
    const wallets = [];
    let sumSignups = 0;
    let sumQualified = 0;
    let sumEarned = 0;
    let sumRedeemed = 0;
    let sumBalance = 0;
    for (const uid of idx.slice(0, 120)) {
      const w = await readJsonKv(payStore, `refer_wallet:${uid}`, null);
      if (w) {
        const qualified = Number(w.qualifiedReferrals || 0);
        const pending = Number(w.pendingReferrals || 0);
        const totalSignups = Math.max(Number(w.totalSignupsReferred || 0), qualified + pending);
        const earned = Number(w.totalEarnedInr || 0);
        const redeemed = Number(w.totalRedeemedInr || 0);
        const balance = Number(w.walletBalanceInr || 0);
        sumSignups += totalSignups;
        sumQualified += qualified;
        sumEarned += earned;
        sumRedeemed += redeemed;
        sumBalance += balance;
        const resolvedAccountId = w.accountId || (await resolveClientAccountId(env, helpers, w.uid, w.email));
        wallets.push({
          uid: w.uid,
          accountId: resolvedAccountId || "",
          email: w.email || "",
          fullName: w.fullName || "",
          role: w.role || "MOTHER",
          code: w.code || resolvedAccountId || "",
          walletBalanceInr: balance,
          totalEarnedInr: earned,
          totalRedeemedInr: redeemed,
          totalSignupsReferred: totalSignups,
          pendingReferrals: pending,
          qualifiedReferrals: qualified,
          freePlanCredits: Number(w.freePlanCredits || 0),
          streakBonusCount: Number(w.streakBonusCount || 0),
          badge: computeFamilyMilestoneBadge(w.role || "MOTHER", qualified),
        });
      }
    }
    const autoStats = {
      ...stats,
      totalSignupsReferred: Math.max(Number(stats.totalSignupsReferred || 0), sumSignups),
      totalQualifiedReferrals: Math.max(Number(stats.totalQualifiedReferrals || 0), sumQualified),
      totalCreditedInr: Math.max(Number(stats.totalCreditedInr || 0), sumEarned),
      totalRedeemedInr: Math.max(Number(stats.totalRedeemedInr || 0), sumRedeemed),
      totalOutstandingBalanceInr: sumBalance,
      activeReferrersCount: wallets.filter((w) => w.totalSignupsReferred > 0 || w.qualifiedReferrals > 0).length,
    };
    wallets.sort(
      (a, b) =>
        b.qualifiedReferrals - a.qualifiedReferrals ||
        b.totalSignupsReferred - a.totalSignupsReferred ||
        b.totalEarnedInr - a.totalEarnedInr
    );
    return adminJson(request, env, { ok: true, config, stats: autoStats, wallets });
  }

  return null;
}
