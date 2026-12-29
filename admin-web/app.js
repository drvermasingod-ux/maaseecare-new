import { el, clearNode, formatCurrencyInr, formatShortDate } from "./dom.js";
import {
  renderDownloadsTrendChart,
  renderPlansBreakdownChart,
  renderExpiryBucketsChart,
  renderTelemetryBarChart,
} from "./charts.js";
import { renderClientsView, renderReportsView } from "./views/clientsAndReports.js";
import { renderApkControlView } from "./views/apkControls.js";
import { renderPlansAndVouchersView } from "./views/plansAndVouchers.js";
import { renderHiringView, renderStaffAccessView, renderUiStudioView } from "./views/hiringAndStaff.js";
import {
  renderCampaignsAndRenewalsView,
  renderReferralsView,
  renderSecurityShieldView,
} from "./views/growthAndSecurity.js";
import { downloadServerReport } from "./reports.js";
import { mountLivingWatermarkLayer } from "./watermark3d.js";
import { setMotionProfile, attach3DTiltEffects, animateKpiCounters } from "./motion3d.js";
import { renderPublicLanding } from "./views/publicLanding.js";
import { renderReviewsAndFounderView } from "./views/reviewsAndFounder.js";
import { renderErrorIntelligenceView } from "./views/errorIntelligence.js";

let wmController = null;
let liveRefreshTimer = null;
let liveRefreshInFlight = false;

const NAV_ITEMS = [
  { id: "overview", label: "Overview & Graphs", perm: "view_analytics" },
  { id: "clients", label: "Clients & Expiry", perm: "view_clients" },
  { id: "reviews", label: "Reviews & Founder", permAny: ["view_clients", "control_apk_features", "view_analytics", "manage_staff_access"] },
  { id: "campaigns", label: "Push & WA Renewals", perm: "manage_campaigns" },
  { id: "referrals", label: "Doctor Referrals", perm: "manage_referrals" },
  { id: "security", label: "Cloudflare Cyber-Shield", perm: "manage_security" },
  { id: "reports", label: "Reports & Export", perm: "download_reports" },
  { id: "plans", label: "Plans, Vouchers & Access", perm: "manage_payments" },
  { id: "apk", label: "APK & Feature Control", permAny: ["control_apk_features", "apk_distribution", "manage_payments"] },
  { id: "hiring", label: "Staff Hiring Portal", perm: "manage_hiring" },
  { id: "staff", label: "Staff Access Control", perm: "manage_staff_access" },
  { id: "theme", label: "Custom UI Studio", perm: "customize_ui" },
  { id: "error-intelligence", label: "Error Detection & Resolution", perm: "view_error_intelligence", parentId: "theme" },
];

// Security: Auth token stays strictly in JS memory (never localStorage or sessionStorage).
const state = {
  apiBase: "https://maaseecare-payment-gateway.drvermasingod.workers.dev",
  token: "",
  staff: null,
  pendingGoogle: null,
  securityAlertBanner: "",
  statusInfo: null,
  publicConfig: null,
  publicReviews: null,
  reviewsAdmin: { summary: {}, settings: {}, founder: {}, reviews: [] },
  deployStatus: null,
  activeTab: "overview",
  analytics: null,
  clients: [],
  apkConfig: null,
  apkSecrets: {},
  plans: [],
  editingPlanDraft: null,
  vouchers: [],
  hiring: { jobs: [], applicants: [] },
  staffDirectory: [],
  permissionCatalog: [],
  rolePresets: {},
  auditLogs: [],
  campaigns: [],
  fcmConfigured: false,
  renewals: { config: {}, dueClients: [], logs: [], whatsappCloudConfigured: false },
  referrals: { summary: {}, doctors: [], logs: [] },
  security: { policy: {}, capabilities: {}, metrics: {}, blockedIps: [], threats: [] },
  uiTheme: {
    preset: "royal-lavender",
    accentColor: "#5b46c6",
    secondaryAccent: "#d81b60",
    darkMode: false,
    density: "comfortable",
    borderRadiusPx: 16,
    portalTitle: "Maa See Care Command Center",
    portalSubtitle: "Admin & Clinical Operations Portal",
    motionProfile: "ultra",
    watermarkEnabled: true,
  },
  rolePreview: null,
  motionProfile: "ultra",
  watermarkEnabled: true,
  mobileMenuOpen: false,
};

function hasPerm(perm) {
  if (state.rolePreview) {
    return Boolean(state.rolePreview.permissions?.includes(perm));
  }
  return Boolean(state.staff?.permissions?.includes(perm));
}

function getAllowedNavs() {
  const permitted = NAV_ITEMS.filter((n) =>
    n.perm ? hasPerm(n.perm) : (n.permAny || []).some((p) => hasPerm(p))
  );
  return permitted.filter((n) => !n.parentId || permitted.some((parent) => parent.id === n.parentId));
}

function showToast(message, kind = "info") {
  const host = document.getElementById("toastHost");
  if (!host) return;
  const node = el("div", { class: `toast ${kind}` }, message);
  host.appendChild(node);
  setTimeout(() => node.remove(), 4200);
}

function openModal(title, contentNode) {
  const host = document.getElementById("modalHost");
  if (!host) return;
  clearNode(host);
  host.hidden = false;
  host.appendChild(
    el("div", { class: "modal-card" }, [
      el("div", { class: "card-header" }, [
        el("h3", { class: "card-title" }, title),
        el("button", { class: "btn btn-secondary btn-sm", onclick: closeModal }, "Close"),
      ]),
      contentNode,
    ])
  );
}

function closeModal() {
  const host = document.getElementById("modalHost");
  if (!host) return;
  host.hidden = true;
  clearNode(host);
}

function applyThemeToDocument(theme) {
  const t = theme || state.uiTheme;
  const root = document.documentElement;
  root.setAttribute("data-theme", t.darkMode ? "dark" : "light");
  root.setAttribute("data-density", t.density || "comfortable");
  const mp = t.motionProfile || state.motionProfile || "ultra";
  state.motionProfile = mp;
  setMotionProfile(mp);
  const wmShow = t.watermarkEnabled !== false && state.watermarkEnabled !== false;
  state.watermarkEnabled = wmShow;
  wmController?.setVisible(wmShow);
  if (t.accentColor) root.style.setProperty("--accent", t.accentColor);
  if (t.secondaryAccent) root.style.setProperty("--secondary", t.secondaryAccent);
  if (t.borderRadiusPx) root.style.setProperty("--radius", `${Number(t.borderRadiusPx)}px`);
}

function cycleMotionProfile() {
  const order = ["ultra", "balanced", "calm"];
  const cur = state.motionProfile || "ultra";
  const next = order[(order.indexOf(cur) + 1) % order.length];
  state.motionProfile = next;
  state.uiTheme.motionProfile = next;
  setMotionProfile(next);
  renderPortal();
  showToast(`3D Motion Profile: ${next.toUpperCase()}`, "info");
}

function collectLiveAlerts() {
  const alerts = [];
  const criticalExpiring = (state.clients || []).filter((c) => c.isPremium && c.daysRemaining !== null && c.daysRemaining <= 3);
  if (criticalExpiring.length) {
    alerts.push({
      severity: "danger",
      title: `${criticalExpiring.length} Critical Plan(s) Expiring <= 3 Days`,
      detail: criticalExpiring.slice(0, 3).map((c) => `${c.accountId || c.fullName} (${c.daysRemaining <= 0 ? "Expired" : `${c.daysRemaining}d left`})`).join(", "),
      actionLabel: "Review Clients",
      onClick: () => {
        state.clientFilter = { search: "", filter: "EXPIRING_7D", planId: "ALL" };
        state.activeTab = "clients";
        closeModal();
        renderPortal();
      },
    });
  }
  const blockedClients = (state.clients || []).filter((c) => c.blocked);
  if (blockedClients.length) {
    alerts.push({
      severity: "warning",
      title: `${blockedClients.length} Account(s) Locked (3-Strike Password)`,
      detail: blockedClients.slice(0, 3).map((c) => c.email || c.accountId).join(", "),
      actionLabel: "Unlock Accounts",
      onClick: () => {
        state.clientFilter = { search: "", filter: "BLOCKED", planId: "ALL" };
        state.activeTab = "clients";
        closeModal();
        renderPortal();
      },
    });
  }
  const pendingApplicants = (state.hiring?.applicants || []).filter((a) => a.stage === "APPLIED" || a.stage === "INTERVIEW");
  if (pendingApplicants.length && hasPerm("manage_hiring")) {
    alerts.push({
      severity: "accent",
      title: `${pendingApplicants.length} Staff Candidate(s) Awaiting Review`,
      detail: pendingApplicants.slice(0, 3).map((a) => `${a.fullName} (${a.stage})`).join(", "),
      actionLabel: "Open Hiring",
      onClick: () => {
        state.activeTab = "hiring";
        closeModal();
        renderPortal();
      },
    });
  }
  return alerts;
}

function openAlertsModal() {
  const alerts = collectLiveAlerts();
  const body = alerts.length
    ? el("div", { class: "cmd-list" }, alerts.map((a) => el("div", { class: "cmd-item", style: { cursor: "default" } }, [
        el("div", {}, [
          el("div", { style: { fontWeight: "800" } }, a.title),
          el("div", { style: { fontSize: "12px", color: "var(--text-muted)", marginTop: "3px" } }, a.detail),
        ]),
        el("button", { class: "btn btn-primary btn-sm", onclick: a.onClick }, a.actionLabel),
      ])))
    : el("div", { class: "empty-state" }, "All clear! No critical expiring plans, blocked logins, or pending escalations right now.");
  openModal("Live Clinical & Ops Alerts Center", body);
}

function openCommandPalette() {
  const qIn = el("input", { type: "text", placeholder: "Search MSC27xxxxx client, screen, or quick action..." });
  const listHost = el("div", { class: "cmd-list" });

  function buildItems(query) {
    const q = query.trim().toLowerCase();
    const items = [];

    getAllowedNavs().forEach((nav) => {
      items.push({
        label: `Go to: ${nav.label}`,
        badge: "Section",
        run: () => { state.activeTab = nav.id; closeModal(); renderPortal(); },
      });
    });

    items.push({
      label: "Switch Maa & Baby Watermark Animation (Next Scene)",
      badge: "3D Motion",
      run: () => { document.querySelector(".wm-scene-pill")?.click(); closeModal(); },
    });
    items.push({
      label: `Cycle 3D Motion Profile (Current: ${state.motionProfile.toUpperCase()})`,
      badge: "3D UI",
      run: () => { closeModal(); cycleMotionProfile(); },
    });
    items.push({
      label: state.uiTheme.darkMode ? "Switch to Light Luminous Theme" : "Switch to Dark Clinical Midnight Theme",
      badge: "Theme",
      run: () => {
        state.uiTheme.darkMode = !state.uiTheme.darkMode;
        applyThemeToDocument(state.uiTheme);
        closeModal();
      },
    });
    if (hasPerm("download_reports")) {
      items.push({
        label: "Export Expiring Plans Report (CSV)",
        badge: "CSV",
        run: () => {
          closeModal();
          downloadServerReport({ apiBase: state.apiBase, token: state.token, type: "expiring", format: "csv", onToast: showToast });
        },
      });
    }

    if (hasPerm("view_clients")) {
      (state.clients || []).slice(0, 25).forEach((c) => {
        items.push({
          label: `Client: ${c.fullName || "Member"} (${c.accountId || c.email || c.uid})`,
          badge: c.isPremium ? (c.activePlanId || "PREMIUM") : "FREE",
          run: () => {
            state.clientFilter = { search: c.accountId || c.email || c.fullName || "", filter: "ALL", planId: "ALL" };
            state.activeTab = "clients";
            closeModal();
            renderPortal();
          },
        });
      });
    }

    const filtered = q ? items.filter((it) => `${it.label} ${it.badge}`.toLowerCase().includes(q)) : items.slice(0, 10);
    while (listHost.firstChild) listHost.removeChild(listHost.firstChild);
    if (!filtered.length) {
      listHost.appendChild(el("div", { class: "empty-state" }, "No matching commands or clients found."));
      return;
    }
    filtered.slice(0, 10).forEach((it) => {
      listHost.appendChild(el("button", { class: "cmd-item", onclick: it.run }, [
        el("span", {}, it.label),
        el("span", { class: "badge badge-accent" }, it.badge),
      ]));
    });
  }

  qIn.oninput = () => buildItems(qIn.value);
  buildItems("");
  openModal("Quick Command Palette (Ctrl + K)", el("div", {}, [qIn, listHost]));
  setTimeout(() => qIn.focus(), 40);
}

async function apiFetch(path, options = {}) {
  const headers = { ...(options.headers || {}) };
  if (options.body && !headers["Content-Type"]) {
    headers["Content-Type"] = "application/json";
  }
  if (state.token) {
    headers.Authorization = `Bearer ${state.token}`;
  }
  const hasExternalSignal = Boolean(options.signal);
  const controller = hasExternalSignal ? null : new AbortController();
  const timeoutMs = Number(options.timeoutMs || 15000);
  const timer = controller ? setTimeout(() => controller.abort(), timeoutMs) : null;
  let res;
  try {
    res = await fetch(`${state.apiBase.replace(/\/+$/, "")}${path}`, {
      ...options,
      headers,
      signal: options.signal || controller?.signal,
    });
  } catch (netErr) {
    const err = new Error(
      netErr?.name === "AbortError"
        ? "Request timed out. Please check your internet and try again."
        : (netErr?.message || "Network error reaching server.")
    );
    err.isTimeout = netErr?.name === "AbortError";
    err.isNetwork = true;
    throw err;
  } finally {
    if (timer) clearTimeout(timer);
  }
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    const err = new Error(data.error || data.message || `Request failed (${res.status})`);
    err.status = res.status;
    err.spamDetected = Boolean(data.spamDetected);
    err.forceLogout = Boolean(data.forceLogout);
    throw err;
  }
  return data;
}

function ensureLiveAnalyticsRefresh() {
  if (liveRefreshTimer || !state.token) return;
  liveRefreshTimer = setInterval(async () => {
    if (!state.token) {
      clearInterval(liveRefreshTimer);
      liveRefreshTimer = null;
      return;
    }
    if (document.hidden || liveRefreshInFlight) return;
    const tasks = [];
    if (hasPerm("view_analytics")) {
      tasks.push(apiFetch("/api/admin/analytics").then((d) => { state.analytics = d; }));
    }
    if (hasPerm("view_clients")) {
      tasks.push(apiFetch("/api/admin/clients").then((d) => { state.clients = d.clients || []; }));
    }
    if (!tasks.length) return;
    liveRefreshInFlight = true;
    try {
      await Promise.allSettled(tasks);
      if (state.activeTab === "overview" || state.activeTab === "clients") renderPortal();
    } finally {
      liveRefreshInFlight = false;
    }
  }, 30000);
}

async function loadAllAuthorizedData(options = {}) {
  const fast = Boolean(options.fast);
  const me = await apiFetch("/api/admin/auth/me");
  state.staff = me.staff;
  state.permissionCatalog = me.permissionCatalog || [];
  state.rolePresets = me.rolePresets || {};

  const jobs = [];
  if (hasPerm("view_analytics")) {
    jobs.push(apiFetch("/api/admin/analytics").then((d) => { state.analytics = d; }));
  }
  if (hasPerm("view_clients") || hasPerm("download_reports")) {
    jobs.push(apiFetch("/api/admin/clients").then((d) => { state.clients = d.clients || []; }));
  }
  if (hasPerm("control_apk_features") || hasPerm("apk_distribution") || hasPerm("manage_payments")) {
    jobs.push(apiFetch("/api/admin/apk-config").then((d) => {
      state.apkConfig = d.config;
      state.apkSecrets = d.gatewaySecretsReady || {};
    }));
  }
  if (hasPerm("apk_distribution")) {
    jobs.push(apiFetch("/api/admin/deploy/status").then((d) => { state.deployStatus = d; }).catch(() => {}));
  }
  if (hasPerm("view_clients") || hasPerm("control_apk_features") || hasPerm("view_analytics") || hasPerm("manage_staff_access")) {
    jobs.push(apiFetch("/api/admin/reviews").then((d) => { state.reviewsAdmin = d; }).catch(() => {}));
  }
  if (hasPerm("manage_payments")) {
    jobs.push(apiFetch("/api/admin/plans").then((d) => { state.plans = d.plans || []; }));
    jobs.push(apiFetch("/api/admin/vouchers").then((d) => { state.vouchers = d.vouchers || []; }));
  } else if (hasPerm("view_clients") || hasPerm("manage_memberships")) {
    jobs.push(apiFetch("/api/app/remote-config").then((d) => {
      if (Array.isArray(d.plans)) state.plans = d.plans;
    }));
  }
  if (hasPerm("manage_hiring")) {
    jobs.push(apiFetch("/api/admin/hiring").then((d) => { state.hiring = { jobs: d.jobs || [], applicants: d.applicants || [] }; }));
  }
  if (hasPerm("manage_staff_access")) {
    jobs.push(apiFetch("/api/admin/staff").then((d) => { state.staffDirectory = d.staff || []; }));
  }
  if (hasPerm("view_analytics") || hasPerm("manage_staff_access")) {
    jobs.push(apiFetch("/api/admin/audit-logs").then((d) => { state.auditLogs = d.logs || []; }));
  }
  if (hasPerm("manage_campaigns")) {
    jobs.push(apiFetch("/api/admin/campaigns").then((d) => {
      state.campaigns = d.campaigns || [];
      state.fcmConfigured = Boolean(d.fcmConfigured);
    }));
    jobs.push(apiFetch("/api/admin/renewals/overview").then((d) => {
      state.renewals = d;
    }));
  }
  if (hasPerm("manage_referrals")) {
    jobs.push(apiFetch("/api/admin/referrals").then((d) => { state.referrals = d; }));
  }
  if (hasPerm("manage_security")) {
    jobs.push(apiFetch("/api/admin/security/overview").then((d) => { state.security = d; }));
  }
  jobs.push(apiFetch("/api/admin/ui-theme").then((d) => {
    if (d.theme) {
      state.uiTheme = d.theme;
      applyThemeToDocument(d.theme);
    }
  }));

  if (fast) {
    // Google sign-in: let the portal open immediately; the rest of the
    // dashboards fill in silently in the background.
    Promise.allSettled(jobs);
  } else {
    await Promise.allSettled(jobs);
  }
  ensureLiveAnalyticsRefresh();

  const allowedNavs = NAV_ITEMS.filter((n) =>
    n.perm ? hasPerm(n.perm) : (n.permAny || []).some((p) => hasPerm(p))
  );
  if (allowedNavs.length && !allowedNavs.some((n) => n.id === state.activeTab)) {
    state.activeTab = allowedNavs[0].id;
  }
}

function forceGoogleLogoutAndReset(message) {
  state.pendingGoogle = null;
  state.token = "";
  state.staff = null;
  state.rolePreview = null;
  state.securityAlertBanner = message || "Cloudflare Security blocked this login. Your session was signed out immediately for safety.";
  try {
    window.google?.accounts?.id?.disableAutoSelect?.();
  } catch {
    // ignore GSI cleanup errors
  }
  renderAuthGate();
  showToast("Signed out by Cloudflare Security Shield", "error");
}

function createCloudflareShieldWidget({ turnstileSiteKey, initialChallenge, onStatusChange }) {
  let activeMode = turnstileSiteKey ? "TURNSTILE" : "EDGE_SHIELD";
  let challenge = initialChallenge || null;
  let turnstileToken = "";
  let turnstileWidgetId = null;

  const honeypotIn = el("input", {
    type: "text",
    name: "companyTrap",
    class: "cf-honeypot",
    tabindex: "-1",
    autocomplete: "off",
    "aria-hidden": "true",
  });
  const modePill = el("span", { class: "cf-shield-mode-pill" }, activeMode === "TURNSTILE" ? "LIVE TURNSTILE" : "EDGE ANTI-SPAM");
  const iconNode = el("span", { class: "cf-shield-icon", "aria-hidden": "true" }, "✓");
  const box = el("div", { class: "cf-shield-box" });
  const hintNode = el("p", { class: "cf-shield-hint" },
    activeMode === "TURNSTILE"
      ? "Official Cloudflare Turnstile verifies you are human before sign-in."
      : "Complete the human check below before signing in. Spam or bot attempts are blocked automatically.");

  const turnstileSlot = el("div", { class: "turnstile-slot" });
  const humanCheck = el("input", { type: "checkbox", id: `cfHuman_${Math.random().toString(36).slice(2, 8)}` });
  const humanLabel = el("span", { class: "cf-human-label" }, "I am human — verify with Cloudflare Shield");
  const promptNode = el("span", { class: "cf-math-prompt" }, challenge?.question || "Loading check...");
  const answerIn = el("input", {
    type: "text",
    inputmode: "numeric",
    class: "cf-math-input",
    placeholder: "Ans",
    "aria-label": "Security check answer",
    autocomplete: "off",
  });
  const refreshBtn = el("button", { type: "button", class: "cf-refresh-btn" }, "↻ New Check");

  const updateVerifiedUi = () => {
    const ok = activeMode === "TURNSTILE"
      ? Boolean(turnstileToken)
      : Boolean(humanCheck.checked && challenge?.challengeToken && answerIn.value.trim().length > 0);
    box.classList.toggle("verified", ok);
    modePill.textContent = ok
      ? "VERIFIED"
      : activeMode === "TURNSTILE" ? "LIVE TURNSTILE" : "EDGE ANTI-SPAM";
    if (ok) {
      hintNode.textContent = "Cloudflare Security check ready. You may continue to sign in.";
    } else if (activeMode === "TURNSTILE") {
      hintNode.textContent = "Official Cloudflare Turnstile verifies you are human before sign-in.";
    } else {
      hintNode.textContent = "Tick the box and solve the quick check. Automated spam logins are blocked & signed out.";
    }
    onStatusChange?.(ok);
  };

  humanCheck.onchange = updateVerifiedUi;
  answerIn.oninput = updateVerifiedUi;

  async function loadFreshChallenge(purpose = "ADMIN_AUTH") {
    if (activeMode === "TURNSTILE") {
      turnstileToken = "";
      if (window.turnstile && turnstileWidgetId !== null) {
        try { window.turnstile.reset(turnstileWidgetId); } catch {}
      }
      updateVerifiedUi();
      return;
    }
    promptNode.textContent = "Loading...";
    try {
      const next = await apiFetch(`/api/admin/auth/challenge?purpose=${encodeURIComponent(purpose)}`);
      if (next?.mode === "TURNSTILE" && next?.turnstileSiteKey) {
        activeMode = "TURNSTILE";
      }
      challenge = next;
      promptNode.textContent = next?.question || "Retry";
      answerIn.value = "";
      humanCheck.checked = false;
    } catch {
      promptNode.textContent = "Retry check";
    }
    updateVerifiedUi();
  }

  refreshBtn.onclick = () => loadFreshChallenge();

  const header = el("div", { class: "cf-shield-header" }, [
    el("div", { class: "cf-shield-title" }, [
      iconNode,
      el("span", {}, "Cloudflare Security Protection"),
    ]),
    modePill,
  ]);

  box.appendChild(honeypotIn);
  box.appendChild(header);

  if (activeMode === "TURNSTILE") {
    box.appendChild(turnstileSlot);
  } else {
    box.appendChild(
      el("label", { class: "cf-human-row", for: humanCheck.id }, [
        humanCheck,
        humanLabel,
      ])
    );
    box.appendChild(
      el("div", { class: "cf-math-row" }, [
        promptNode,
        answerIn,
        refreshBtn,
      ])
    );
  }
  box.appendChild(hintNode);

  const mountTurnstile = () => {
    if (activeMode !== "TURNSTILE" || !turnstileSiteKey) return;
    const render = () => {
      if (window.turnstile && turnstileSlot.isConnected && turnstileWidgetId === null) {
        turnstileWidgetId = window.turnstile.render(turnstileSlot, {
          sitekey: turnstileSiteKey,
          callback: (tok) => {
            turnstileToken = tok;
            updateVerifiedUi();
          },
          "expired-callback": () => {
            turnstileToken = "";
            updateVerifiedUi();
          },
          "error-callback": () => {
            turnstileToken = "";
            updateVerifiedUi();
          },
        });
      }
    };
    if (window.turnstile) {
      render();
    } else if (!document.getElementById("cfTurnstileScript")) {
      const s = document.createElement("script");
      s.id = "cfTurnstileScript";
      s.src = "https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit";
      s.async = true;
      s.defer = true;
      s.onload = render;
      document.head.appendChild(s);
    } else {
      document.getElementById("cfTurnstileScript").addEventListener("load", render, { once: true });
    }
  };

  if (activeMode === "EDGE_SHIELD" && !challenge?.challengeToken) {
    loadFreshChallenge();
  }

  return {
    node: box,
    mountTurnstile,
    loadFreshChallenge,
    getHoneypot: () => honeypotIn.value,
    isReady: () =>
      activeMode === "TURNSTILE"
        ? Boolean(turnstileToken)
        : Boolean(humanCheck.checked && challenge?.challengeToken && answerIn.value.trim().length > 0),
    getPayload: () => ({
      companyTrap: honeypotIn.value,
      turnstileToken: activeMode === "TURNSTILE" ? turnstileToken : "",
      edgeChallengeToken: activeMode === "EDGE_SHIELD" ? (challenge?.challengeToken || "") : "",
      edgeChallengeAnswer: activeMode === "EDGE_SHIELD" ? answerIn.value.trim() : "",
      edgeChallengeChecked: activeMode === "EDGE_SHIELD" ? Boolean(humanCheck.checked) : false,
    }),
  };
}

function renderAuthGate() {
  // Keep the decorative watermark pill off the login screen so it never overlaps
  // Google sign-in or the Cloudflare security strip.
  wmController?.setVisible(false);
  const root = document.getElementById("appRoot");
  clearNode(root);

  const requiresSetup = Boolean(state.statusInfo?.requiresSetup);
  const loginProtectionEnabled = Boolean(state.statusInfo?.cloudflareLoginProtectionEnabled);
  const turnstileSiteKey = loginProtectionEnabled ? String(state.statusInfo?.turnstileSiteKey || "").trim() : "";
  const googleClientId = String(state.statusInfo?.googleClientId || "").trim();
  const googleEnabled = Boolean(state.statusInfo?.googleLoginEnabled && googleClientId);
  const alertText = state.securityAlertBanner || "";
  const alertBanner = alertText
    ? el("div", { class: "cf-logout-alert", role: "alert" }, alertText)
    : null;

  // -------------------------------------------------------------------------
  // STEP 2 OF 2 FOR GOOGLE SIGN-IN: Gmail verified -> stay on Login Page until
  // Cloudflare Security Check passes. On spam/failure -> immediate logout!
  // -------------------------------------------------------------------------
  if (state.pendingGoogle) {
    const pg = state.pendingGoogle;
    const errBox = el("div", { style: { color: "var(--danger)", fontSize: "13px", fontWeight: "700", marginBottom: "10px" } });
    const verifyBtn = el("button", { type: "submit", class: "btn btn-primary", style: { width: "100%" } }, "Verify Cloudflare & Open Portal");

    const shieldWidget = createCloudflareShieldWidget({
      turnstileSiteKey,
      initialChallenge: pg.challenge,
    });

    const cancelBtn = el("button", {
      type: "button",
      class: "btn btn-secondary",
      style: { width: "100%", marginTop: "8px" },
      onclick: async () => {
        try {
          await apiFetch("/api/admin/auth/google/cancel", {
            method: "POST",
            body: JSON.stringify({ pendingGoogleToken: pg.pendingGoogleToken }),
          });
        } catch {}
        state.pendingGoogle = null;
        state.securityAlertBanner = "";
        try { window.google?.accounts?.id?.disableAutoSelect?.(); } catch {}
        renderAuthGate();
      },
    }, "Cancel & Sign Out Google");

    const step2Form = el("form", {
      onsubmit: async (e) => {
        e.preventDefault();
        errBox.textContent = "";
        if (!shieldWidget.isReady()) {
          errBox.textContent = "Please complete the Cloudflare Security Check below first.";
          return;
        }
        verifyBtn.disabled = true;
        verifyBtn.textContent = "Verifying with Cloudflare Shield...";
        try {
          const res = await apiFetch("/api/admin/auth/google/complete", {
            method: "POST",
            body: JSON.stringify({
              pendingGoogleToken: pg.pendingGoogleToken,
              ...shieldWidget.getPayload(),
            }),
          });
          state.pendingGoogle = null;
          state.securityAlertBanner = "";
          state.token = res.token;
          state.staff = res.staff;
          await loadAllAuthorizedData({ fast: true });
          renderPortal();
          showToast(`Verified & Welcome, ${state.staff.fullName}!`, "success");
        } catch (err) {
          if (err.isTimeout || err.isNetwork) {
            errBox.textContent = err.message || "Network timed out. Tap Verify again.";
            verifyBtn.textContent = "Verify Cloudflare & Open Portal";
          } else {
            forceGoogleLogoutAndReset(err.message || "Cloudflare Security check failed. Google account signed out immediately.");
          }
        } finally {
          verifyBtn.disabled = false;
        }
      },
    }, [
      el("span", { class: "restricted-badge" }, "STEP 2 OF 2 • CLOUDFLARE SECURITY CHECK"),
      el("h2", {}, "Complete Cloudflare Verification"),
      el("div", { class: "cf-verified-email-card" }, [
        el("div", { class: "cf-verified-email-top" }, [
          el("span", { class: "cf-verified-badge" }, "✓ GMAIL VERIFIED"),
          el("span", { class: "cf-shield-mode-pill" }, pg.verifiedUser?.role || "STAFF"),
        ]),
        el("div", { class: "cf-verified-email-addr" }, pg.verifiedUser?.email || ""),
        el("p", { class: "cf-verified-sub" }, "Portal is locked until Cloudflare verifies this login. If spam is detected, you will be signed out immediately."),
      ]),
      shieldWidget.node,
      errBox,
      verifyBtn,
      cancelBtn,
    ]);

    root.appendChild(
      el("div", { class: "auth-shell" }, [
        el("div", { class: "auth-hero" }, [
          el("div", {}, [
            el("div", { class: "auth-logo-showcase" }, [
              el("img", { src: "/assets/maaseecare-logo.png", alt: "Maa See Care Official Logo" }),
            ]),
            el("h1", {}, "Your maternal journey, held with care."),
            el("p", {}, "Two-layer protection: Gmail identity is verified first, then Cloudflare Security confirms you are human before unlocking the portal."),
          ]),
          el("div", { style: { fontSize: "12.5px", opacity: 0.78 } }, "Protected by Cloudflare WAF, Edge Anti-Spam Shield, Rate-Limiting Auto-Ban & Instant Spam Logout."),
        ]),
        el("div", { class: "auth-panel" }, [el("div", { class: "auth-card" }, step2Form)]),
      ])
    );
    shieldWidget.mountTurnstile();
    return;
  }

  // -------------------------------------------------------------------------
  // STEP 1: Email/Username & Password OR Login with Google
  // Cloudflare Security Protection Box shows whenever toggle is ON!
  // -------------------------------------------------------------------------
  const googleBtnHost = el("div", { class: "auth-google-host" });
  const honeypotOnlyIn = el("input", {
    type: "text",
    name: "companyTrap",
    class: "cf-honeypot",
    tabindex: "-1",
    autocomplete: "off",
    "aria-hidden": "true",
  });
  const shieldWidget = loginProtectionEnabled
    ? createCloudflareShieldWidget({
        turnstileSiteKey,
        initialChallenge: null,
      })
    : null;
  const getShieldHoneypot = () => (shieldWidget ? shieldWidget.getHoneypot() : honeypotOnlyIn.value);
  const getShieldPayload = () => (shieldWidget ? shieldWidget.getPayload() : { companyTrap: honeypotOnlyIn.value });

  const nameIn = el("input", { type: "text", placeholder: "Dr. Verma / Admin Name", required: true });
  const emailIn = el("input", { type: "email", placeholder: "admin@maaseecare.app", required: true });
  const passIn = el("input", { type: "password", placeholder: "Enter secure password (min 8 chars)", required: true });
  const errBox = el("div", { style: { color: "var(--danger)", fontSize: "13px", fontWeight: "700", marginBottom: "10px" } });
  const submitBtn = el("button", { type: "submit", class: "btn btn-primary", style: { width: "100%" } }, requiresSetup ? "Initialize Super Admin Account" : "Sign In to Admin / Staff Portal");

  const form = el("form", {
    onsubmit: async (e) => {
      e.preventDefault();
      errBox.textContent = "";
      state.securityAlertBanner = "";
      if (shieldWidget && !shieldWidget.isReady()) {
        errBox.textContent = "Please complete the Cloudflare Security Protection check first.";
        return;
      }
      submitBtn.disabled = true;
      try {
        const endpoint = requiresSetup ? "/api/admin/auth/claim" : "/api/admin/auth/login";
        const payload = requiresSetup
          ? { fullName: nameIn.value, email: emailIn.value, password: passIn.value, ...getShieldPayload() }
          : { email: emailIn.value, password: passIn.value, ...getShieldPayload() };
        const res = await apiFetch(endpoint, { method: "POST", body: JSON.stringify(payload) });
        state.securityAlertBanner = "";
        state.token = res.token;
        state.staff = res.staff;
        await loadAllAuthorizedData();
        renderPortal();
        showToast(`Welcome, ${state.staff.fullName}!`, "success");
      } catch (err) {
        if (!shieldWidget && err.status === 403 && err.spamDetected) {
          // Protection was turned ON from another tab — refresh status & show the shield box immediately
          await refreshBootstrapData();
          state.securityAlertBanner = err.message;
          renderAuthGate();
          return;
        }
        errBox.textContent = err.message;
        if (shieldWidget) await shieldWidget.loadFreshChallenge();
      } finally {
        submitBtn.disabled = false;
      }
    },
  }, [
    el("span", { class: "restricted-badge" }, loginProtectionEnabled ? "ADMIN & STAFF ONLY • CLOUDFLARE SHIELD ON" : "ADMIN & STAFF ONLY • CLOUDFLARE WAF ACTIVE"),
    el("h2", {}, requiresSetup ? "First-Time Super Admin Setup" : "Staff & Admin Sign In"),
    el("p", { class: "auth-sub" }, requiresSetup
      ? "Set up the primary Super Admin account for Maa See Care. Public registration is disabled."
      : loginProtectionEnabled
        ? "Sign in with your Admin or assigned Staff credentials. Cloudflare verifies every login first."
        : "Sign in directly with your Admin ID or Google account. Cloudflare Login Protection toggle is currently OFF (can be turned ON inside Admin Portal)."),
    alertBanner,
    honeypotOnlyIn,
    requiresSetup ? el("div", { class: "field" }, [el("label", {}, "Super Admin Full Name"), nameIn]) : null,
    el("div", { class: "field" }, [el("label", {}, "Admin / Staff Email ID"), emailIn]),
    el("div", { class: "field" }, [el("label", {}, "Password / Passcode"), passIn]),
    shieldWidget ? shieldWidget.node : null,
    state.statusInfo && state.statusInfo.kvBound === false
      ? el("div", { class: "kv-warning-banner", style: { marginBottom: "12px" } },
          "Warning: D1 / KV storage not bound in Cloudflare Worker — data will use ephemeral memory until storage is bound.")
      : null,
    errBox,
    submitBtn,
    el("div", { class: "auth-divider" }, [el("span", {}, "OR")]),
    googleEnabled
      ? el("div", { class: "auth-google-disabled" }, [
          googleBtnHost,
          el("p", { class: "auth-google-note" }, loginProtectionEnabled
            ? "Step 1: Verify authorized Gmail • Step 2: Cloudflare Security Check before entering portal."
            : "Direct Sign-In active (Login Protection toggle is OFF). Authorized Admin/Staff Gmail opens the portal directly."),
        ])
      : el("div", { class: "auth-google-disabled" }, [
          el("button", { type: "button", class: "auth-google-btn", disabled: true }, [
            el("span", { class: "auth-g-badge", "aria-hidden": "true" }, "G"),
            el("span", {}, "Login with Google (Setup Required)"),
          ]),
          el("p", { class: "auth-google-note" }, "Add GOOGLE_CLIENT_ID in Cloudflare Worker Variables to enable authorized Admin/Staff Google Sign-In."),
        ]),
    el("div", { class: "auth-shield-strip", role: "status" }, [
      el("span", { class: "shield-dot", "aria-hidden": "true", style: loginProtectionEnabled ? {} : { background: "var(--warning)" } }),
      el("span", {},
        !loginProtectionEnabled
          ? "Login Protection: OFF (toggle ON inside Admin Portal → Cloudflare Cyber-Shield) • WAF & Burst Auto-Ban Active"
          : turnstileSiteKey
            ? "Cloudflare Shield: Live Turnstile + WAF + Burst Auto-Ban + 3-Strike Lockout"
            : "Cloudflare Shield: Edge Anti-Spam + Honeypot + WAF + Burst Auto-Ban Active"
      ),
    ]),
    el("div", { style: { textAlign: "center", marginTop: "10px" } }, [
      el("button", {
        type: "button",
        class: "btn btn-secondary btn-sm",
        onclick: () => {
          state.securityAlertBanner = "";
          window.location.hash = "#public";
          renderPublicLanding({
            root: document.getElementById("appRoot"),
            remoteConfig: state.publicConfig,
            statusInfo: state.statusInfo,
            reviewsData: state.publicReviews,
            apiBase: state.apiBase,
            onOpenAdmin: () => {
              window.location.hash = "#admin";
              renderAuthGate();
            },
          });
        },
      }, "← Back to Public Maa See Care Website"),
    ]),
  ]);

  root.appendChild(
    el("div", { class: "auth-shell" }, [
      el("div", { class: "auth-hero" }, [
        el("div", {}, [
          el("div", { class: "auth-logo-showcase" }, [
            el("img", { src: "/assets/maaseecare-logo.png", alt: "Maa See Care Official Logo" }),
          ]),
          el("h1", {}, "Your maternal journey, held with care."),
          el("p", {}, "One gentle companion for pregnancy, fertility, newborn care and lifelong wellness — with reminders, records and guidance that respect your privacy."),
          el("div", { class: "hero-pills" }, [
            el("span", { class: "hero-pill" }, "Cloudflare Security Check"),
            el("span", { class: "hero-pill" }, "2-Step Google Sign-In"),
            el("span", { class: "hero-pill" }, "Spam Auto-Logout"),
            el("span", { class: "hero-pill" }, "Burst Attack Ban"),
            el("span", { class: "hero-pill" }, "APK Integrity Shield"),
          ]),
        ]),
        el("div", { style: { fontSize: "12.5px", opacity: 0.78 } }, "Protected by Cloudflare WAF, Edge Anti-Spam Verification, Rate-Limiting Auto-Ban, PBKDF2-SHA256 & 3-Strike Lockout."),
      ]),
      el("div", { class: "auth-panel" }, [el("div", { class: "auth-card" }, form)]),
    ])
  );

  shieldWidget?.mountTurnstile();

  if (googleEnabled) {
    const showGoogleOriginHelp = (msg) => {
      errBox.textContent = msg;
      if (!googleBtnHost.querySelector(".auth-google-note")) {
        googleBtnHost.appendChild(
          el("p", { class: "auth-google-note" }, `If Google blocks popup, add ${window.location.origin} under Authorized JavaScript origins in Google Cloud Console.`)
        );
      }
    };

    const handleGoogleCredential = async (response) => {
      errBox.textContent = "";
      state.securityAlertBanner = "";
      if (!response?.credential) {
        errBox.textContent = "Google did not return a sign-in token. Please try again.";
        return;
      }
      submitBtn.disabled = true;
      const statusToast = el("p", { class: "auth-google-note", style: { fontWeight: "700", color: "var(--accent)" } }, "Verifying your Gmail account...");
      googleBtnHost.appendChild(statusToast);
      try {
        const res = await apiFetch("/api/admin/auth/google/precheck", {
          method: "POST",
          body: JSON.stringify({
            credential: response.credential,
            companyTrap: getShieldHoneypot(),
          }),
        });
        if (res.step === "AUTHENTICATED" && res.token) {
          // Cloudflare Login Protection toggle is OFF -> open portal directly!
          state.pendingGoogle = null;
          state.securityAlertBanner = "";
          state.token = res.token;
          state.staff = res.staff;
          await loadAllAuthorizedData({ fast: true });
          renderPortal();
          showToast(`Welcome, ${state.staff.fullName}!`, "success");
          return;
        }
        // Protection toggle is ON -> stay on Login Page for Step 2 Cloudflare Security Check!
        state.pendingGoogle = {
          pendingGoogleToken: res.pendingGoogleToken,
          verifiedUser: res.verifiedUser,
          challenge: res.challenge,
        };
        if (state.statusInfo) state.statusInfo.cloudflareLoginProtectionEnabled = true;
        renderAuthGate();
        showToast("Gmail verified! Now complete Cloudflare Security Check.", "info");
      } catch (err) {
        statusToast.remove();
        if (err.isTimeout || err.isNetwork) {
          errBox.textContent = err.message || "Connection timed out while verifying Gmail. Please click Google Sign-In again.";
        } else {
          forceGoogleLogoutAndReset(err.message || "Google sign-in rejected by security check.");
        }
      } finally {
        submitBtn.disabled = false;
      }
    };

    const mountGoogleBtn = () => {
      if (!googleBtnHost.isConnected) return;
      if (!window.google?.accounts?.id) {
        showGoogleOriginHelp("Google Sign-In could not load. Check internet/ad-blocker or use email/password.");
        return;
      }
      requestAnimationFrame(() => {
        if (!googleBtnHost.isConnected) return;
        try {
          window.google.accounts.id.initialize({
            client_id: googleClientId,
            callback: handleGoogleCredential,
            auto_select: false,
            cancel_on_tap_outside: true,
            context: "signin",
            itp_support: true,
          });
          clearNode(googleBtnHost);
          const containerW = googleBtnHost.parentElement?.getBoundingClientRect?.().width || 320;
          const btnWidth = Math.min(340, Math.max(220, Math.floor(containerW - 4)));
          window.google.accounts.id.renderButton(googleBtnHost, {
            theme: state.uiTheme?.darkMode ? "filled_black" : "outline",
            size: "large",
            shape: "rectangular",
            text: "continue_with",
            width: btnWidth,
          });
        } catch (err) {
          showGoogleOriginHelp(err?.message || "Unable to initialize Google Sign-In.");
        }
      });
    };

    if (window.google?.accounts?.id) {
      mountGoogleBtn();
    } else {
      let gs = document.getElementById("googleGsiScript");
      if (!gs) {
        gs = document.createElement("script");
        gs.id = "googleGsiScript";
        gs.src = "https://accounts.google.com/gsi/client";
        gs.async = true;
        gs.defer = true;
        document.head.appendChild(gs);
      }
      gs.addEventListener("load", mountGoogleBtn, { once: true });
      gs.addEventListener("error", () => {
        showGoogleOriginHelp("Google Sign-In script blocked by network or browser extension.");
      }, { once: true });
    }
  }
  attach3DTiltEffects(root);
}

function renderOverviewView(ctx) {
  const a = state.analytics || {};
  const k = a.kpis || {};
  const wrap = el("div", { style: { display: "flex", flexDirection: "column", gap: "18px" } });

  // 4 Top 3D KPI Cards with Count-Up Animation
  wrap.appendChild(
    el("div", { class: "kpi-grid" }, [
      el("button", {
        type: "button",
        class: "card card-3d kpi-card",
        style: { textAlign: "left", width: "100%", cursor: "pointer", font: "inherit", color: "inherit" },
        "aria-label": "Open application download source breakdown",
        onclick: () => {
          const breakdown = a.downloadBreakdown || {};
          const rows = [
            ["Google Play Store", breakdown.playStore],
            ["Apple App Store", breakdown.appStore],
            ["QR Code", breakdown.qrCode],
            ["Direct APK", breakdown.apk],
            ["Installed applications — source not recorded", breakdown.installedSourceNotRecorded],
          ];
          openModal("Application Download Breakdown", el("div", { class: "cmd-list" }, [
            ...rows.map(([label, value]) => el("div", { class: "cmd-item" }, [
              el("strong", {}, label),
              el("span", { class: "badge badge-accent" }, String(Number(value || 0))),
            ])),
            el("p", { class: "card-sub" }, "The total includes tracked download events and unique app installations. Older installs without source attribution are shown separately; they are not guessed as APK, QR, or store downloads."),
          ]));
        },
      }, [
        el("div", { class: "kpi-label" }, "Total Application Downloads"),
        el("div", { class: "kpi-value", "data-count-to": String(k.totalDownloads ?? 0) }, String(k.totalDownloads ?? 0)),
        el("div", { class: "kpi-meta" }, `${k.totalInstalls ?? 0} installs • ${k.registeredAccounts ?? 0} registered • View breakdown ↗`),
      ]),
      el("div", { class: "card card-3d kpi-card" }, [
        el("div", { class: "kpi-label" }, "Live Clients Right Now"),
        el("div", { class: "kpi-value", style: { color: "var(--success)" }, "data-count-to": String(k.liveClientsNow ?? 0) }, String(k.liveClientsNow ?? 0)),
        el("div", { class: "kpi-meta" }, "Active heartbeat in last 5 minutes"),
      ]),
      el("div", { class: "card card-3d kpi-card" }, [
        el("div", { class: "kpi-label" }, "Premium Subscribers"),
        el("div", { class: "kpi-value", style: { color: "var(--accent)" }, "data-count-to": String(k.premiumClients ?? 0) }, String(k.premiumClients ?? 0)),
        el("div", { class: "kpi-meta" }, `Est. Revenue: ${formatCurrencyInr(k.estimatedRevenueInr ?? 0)}`),
      ]),
      el("div", { class: "card card-3d kpi-card" }, [
        el("div", { class: "kpi-label" }, "Expiring Plans (<= 30 Days)"),
        el("div", {
          class: "kpi-value",
          style: { color: (k.expiringWithin7Days || 0) > 0 ? "var(--danger)" : "var(--warning)" },
          "data-count-to": String(k.expiringWithin30Days ?? 0),
        }, String(k.expiringWithin30Days ?? 0)),
        el("div", { class: "kpi-meta" }, `${k.expiringWithin7Days ?? 0} critical <= 7d • ${k.expiredPlansCount ?? 0} expired`),
      ]),
    ])
  );

  // 4 Interactive Graphs Grid
  wrap.appendChild(
    el("div", { class: "charts-grid" }, [
      el("div", { class: "card card-3d" }, [
        el("div", { class: "card-header" }, [
          el("div", {}, [
            el("h3", { class: "card-title" }, "APK Downloads & Live Clients Trend (14 Days)"),
            el("p", { class: "card-sub" }, "Hover points to inspect daily app installs and peak live users."),
          ]),
        ]),
        renderDownloadsTrendChart(a.timeline || []),
      ]),
      el("div", { class: "card card-3d" }, [
        el("div", { class: "card-header" }, [
          el("div", {}, [
            el("h3", { class: "card-title" }, "Premium Plans & Revenue Mix"),
            el("p", { class: "card-sub" }, "Breakdown across Pregnancy ₹399, Conceive ₹299, IVF ₹499, Postpartum ₹349 & Annual ₹1299."),
          ]),
        ]),
        renderPlansBreakdownChart(a.planBreakdown || []),
      ]),
      el("div", { class: "card card-3d" }, [
        el("div", { class: "card-header" }, [
          el("div", {}, [
            el("h3", { class: "card-title" }, "Plan Expiry Countdown Graph"),
            el("p", { class: "card-sub" }, "Exact remaining validity buckets for active and expired plans."),
          ]),
        ]),
        renderExpiryBucketsChart(a.expiryBuckets || {}),
      ]),
      el("div", { class: "card card-3d" }, [
        el("div", { class: "card-header" }, [
          el("div", {}, [
            el("h3", { class: "card-title" }, "APK AI & Clinical Safety Telemetry"),
            el("p", { class: "card-sub" }, "Real voice check-ins, OCR reports analyzed & safety guard interceptions."),
          ]),
        ]),
        renderTelemetryBarChart(a.featureTelemetry || {}),
      ]),
    ])
  );

  // Upcoming Expiring Plans Action Table
  const expiringList = a.upcomingExpiringClients || [];
  wrap.appendChild(
    el("div", { class: "card card-3d" }, [
      el("div", { class: "card-header" }, [
        el("div", {}, [
          el("h3", { class: "card-title" }, "Plans Expiring Soon — Renewal Priority List"),
          el("p", { class: "card-sub" }, "Exact remaining days before client membership expires."),
        ]),
        ctx.hasPerm("download_reports")
          ? el("button", {
              class: "btn btn-secondary btn-sm",
              onclick: () => downloadServerReport({ apiBase: state.apiBase, token: state.token, type: "expiring", format: "csv", onToast: showToast }),
            }, "Download Expiry CSV")
          : null,
      ]),
      expiringList.length
        ? el("div", { class: "table-wrap" }, [
            el("table", {}, [
              el("thead", {}, el("tr", {}, [
                el("th", {}, "Account ID"),
                el("th", {}, "Client"),
                el("th", {}, "Plan"),
                el("th", {}, "Expiry Date"),
                el("th", {}, "Days Left"),
              ])),
              el("tbody", {}, expiringList.map((c) => el("tr", {}, [
                el("td", {}, el("strong", {}, c.accountId || c.uid)),
                el("td", {}, `${c.fullName || "Member"} (${c.email || "—"})`),
                el("td", {}, c.activePlanId || "PREMIUM"),
                el("td", {}, formatShortDate(c.expiresAt)),
                el("td", {}, el("span", { class: `badge ${(c.daysRemaining ?? 99) <= 3 ? "badge-danger" : (c.daysRemaining ?? 99) <= 7 ? "badge-warning" : "badge-accent"}` },
                  c.daysRemaining <= 0 ? "Expired" : `${c.daysRemaining} days left`)),
              ]))),
            ]),
          ])
        : el("div", { class: "empty-state" }, "No premium plans expiring within the next 30 days."),
    ])
  );

  return wrap;
}

function renderPortal() {
  wmController?.setVisible(state.watermarkEnabled !== false);
  const root = document.getElementById("appRoot");
  clearNode(root);

  const allowedNavs = getAllowedNavs();
  if (allowedNavs.length && !allowedNavs.some((n) => n.id === state.activeTab)) {
    state.activeTab = allowedNavs[0].id;
  }

  const ctx = {
    state,
    apiBase: state.apiBase,
    token: state.token,
    hasPerm,
    apiFetch,
    showToast,
    openModal,
    closeModal,
    applyThemeToDocument,
    wmController,
    setMotionProfile,
    startRolePreview: (staffMember) => {
      state.rolePreview = {
        fullName: staffMember.fullName,
        role: staffMember.role,
        permissions: staffMember.permissions || [],
      };
      const nextNavs = getAllowedNavs();
      if (nextNavs.length && !nextNavs.some((n) => n.id === state.activeTab)) {
        state.activeTab = nextNavs[0].id;
      }
      renderPortal();
      showToast(`Previewing portal as ${staffMember.fullName} (${staffMember.role})`, "info");
    },
    reloadData: async () => {
      await loadAllAuthorizedData();
      renderPortal();
    },
  };

  const sidebar = el("aside", { class: `sidebar ${state.mobileMenuOpen ? "open" : ""}` }, [
    el("div", {}, [
      el("div", { class: "sidebar-brand" }, [
        el("div", { class: "brand-emblem-wrap" }, [
          el("img", { class: "brand-emblem-img", src: "/assets/maaseecare-emblem.png", alt: "Maa See Care Emblem" }),
        ]),
        el("div", {}, [
          el("div", { class: "sidebar-brand-title" }, state.uiTheme.portalTitle || "Maa See Care"),
          el("div", { class: "sidebar-brand-sub" }, state.uiTheme.portalSubtitle || "Admin & Staff Portal"),
        ]),
      ]),
      el("nav", { class: "nav-list" }, allowedNavs.map((item) => {
        let badge = null;
        if (item.id === "clients" && state.clients.length) badge = String(state.clients.length);
        if (item.id === "hiring" && state.hiring.jobs.filter((j) => j.status === "OPEN").length) {
          badge = String(state.hiring.jobs.filter((j) => j.status === "OPEN").length);
        }
        return el("button", {
          class: `nav-item ${item.parentId ? "nav-item-child" : ""} ${state.activeTab === item.id ? "active" : ""}`,
          onclick: () => {
            state.activeTab = item.id;
            state.mobileMenuOpen = false;
            renderPortal();
          },
        }, [
          el("span", {}, item.label),
          badge ? el("span", { class: "nav-badge" }, badge) : null,
        ]);
      })),
    ]),
    el("div", { class: "sidebar-footer" }, [
      el("div", { class: "staff-chip" }, [
        el("div", { class: "staff-chip-name" }, state.staff?.fullName || "Admin"),
        el("div", { class: "staff-chip-role" }, `${state.staff?.role || "STAFF"} • ${(state.staff?.permissions || []).length} perms`),
      ]),
      el("button", {
        class: "btn btn-danger btn-sm",
        style: { width: "100%" },
        onclick: async () => {
          try {
            await apiFetch("/api/admin/auth/logout", { method: "POST" });
          } catch {
            // ignore logout network errors
          }
          state.token = "";
          state.staff = null;
          state.rolePreview = null;
          state.analytics = null;
          renderAuthGate();
        },
      }, "Sign Out"),
    ]),
  ]);

  let mainBody;
  if (state.activeTab === "overview" && hasPerm("view_analytics")) {
    mainBody = renderOverviewView(ctx);
  } else if (state.activeTab === "clients" && hasPerm("view_clients")) {
    mainBody = renderClientsView(ctx);
  } else if (state.activeTab === "reviews") {
    mainBody = renderReviewsAndFounderView(ctx);
  } else if (state.activeTab === "campaigns" && hasPerm("manage_campaigns")) {
    mainBody = renderCampaignsAndRenewalsView(ctx);
  } else if (state.activeTab === "referrals" && hasPerm("manage_referrals")) {
    mainBody = renderReferralsView(ctx);
  } else if (state.activeTab === "security" && hasPerm("manage_security")) {
    mainBody = renderSecurityShieldView(ctx);
  } else if (state.activeTab === "error-intelligence" && hasPerm("view_error_intelligence")) {
    mainBody = renderErrorIntelligenceView(ctx);
  } else if (state.activeTab === "reports" && hasPerm("download_reports")) {
    mainBody = renderReportsView(ctx);
  } else if (state.activeTab === "plans" && hasPerm("manage_payments")) {
    mainBody = renderPlansAndVouchersView(ctx);
  } else if (state.activeTab === "apk") {
    mainBody = renderApkControlView(ctx);
  } else if (state.activeTab === "hiring" && hasPerm("manage_hiring")) {
    mainBody = renderHiringView(ctx);
  } else if (state.activeTab === "staff" && hasPerm("manage_staff_access")) {
    mainBody = renderStaffAccessView(ctx);
  } else if (state.activeTab === "theme" && hasPerm("customize_ui")) {
    mainBody = renderUiStudioView(ctx);
  } else {
    mainBody = el("div", { class: "card card-3d" }, el("div", { class: "empty-state" }, "No modules enabled for this role preset."));
  }

  const activeNavObj = allowedNavs.find((n) => n.id === state.activeTab) || allowedNavs[0];
  const apkDlUrl = state.apkConfig?.apkAccess?.apkDownloadUrl || "";
  const liveAlerts = collectLiveAlerts();
  const motionLabel = state.motionProfile === "ultra" ? "Ultra 3D" : state.motionProfile === "balanced" ? "Balanced 3D" : "Calm";

  const topbar = el("header", { class: "topbar" }, [
    el("div", { class: "topbar-left" }, [
      el("button", {
        class: "mobile-menu-btn",
        "aria-label": "Toggle menu",
        onclick: () => {
          state.mobileMenuOpen = !state.mobileMenuOpen;
          renderPortal();
        },
      }, "☰"),
      el("div", {}, [
        el("strong", { style: { fontSize: "16px" } }, activeNavObj?.label || "Command Center"),
        el("div", { style: { fontSize: "12px", color: "var(--text-muted)" } },
          `APK Mode: ${state.apkConfig?.apkAccess?.accessMode || "OPEN"} • v${state.apkConfig?.apkAccess?.latestVersionName || "1.0.0"}`),
      ]),
    ]),
    el("div", { class: "topbar-actions" }, [
      el("span", { class: "live-indicator" }, [
        el("span", { class: "pulse-dot" }),
        `${state.analytics?.kpis?.liveClientsNow ?? 0} Live in APK`,
      ]),
      el("button", { class: "btn btn-secondary btn-sm", onclick: openCommandPalette, title: "Quick Jump (Ctrl + K)" }, "⌘ Search (Ctrl+K)"),
      el("button", {
        class: `btn btn-sm ${liveAlerts.length ? "btn-danger" : "btn-secondary"}`,
        onclick: openAlertsModal,
      }, `Alerts (${liveAlerts.length})`),
      el("button", { class: "btn btn-secondary btn-sm", onclick: cycleMotionProfile, title: "Switch 3D Motion Intensity" }, `3D: ${motionLabel}`),
      apkDlUrl ? el("a", { class: "btn btn-secondary btn-sm", href: apkDlUrl, target: "_blank", rel: "noopener noreferrer" }, "Access APK") : null,
      el("button", {
        class: "btn btn-secondary btn-sm",
        onclick: async () => {
          try {
            await ctx.reloadData();
            showToast("Dashboard refreshed", "success");
          } catch (err) {
            showToast(err.message, "error");
          }
        },
      }, "Refresh"),
    ]),
  ]);

  const previewBanner = state.rolePreview
    ? el("div", { class: "preview-banner" }, [
        el("span", {}, `Role Preview Sandbox Active — Viewing portal as "${state.rolePreview.fullName}" (${state.rolePreview.role}, ${state.rolePreview.permissions.length} perms)`),
        el("button", {
          class: "btn btn-secondary btn-sm",
          onclick: () => {
            state.rolePreview = null;
            renderPortal();
            showToast("Returned to your Admin view", "success");
          },
        }, "Exit Role Preview"),
      ])
    : null;

  const kvBanner = state.statusInfo && state.statusInfo.kvBound === false
    ? el("div", { class: "kv-warning-banner", style: { margin: "10px 24px 0" } }, [
        el("strong", {}, "Cloudflare KV Not Bound: "),
        el("span", {}, "AUTH_KV / PAYMENTS_KV are missing in wrangler.toml / Worker bindings. Client accounts, plans & vouchers will not persist across restarts until KV namespaces are bound."),
      ])
    : null;

  root.appendChild(
    el("div", { class: "portal-shell" }, [
      sidebar,
      el("div", { class: "main-area" }, [
        topbar,
        kvBanner,
        previewBanner,
        el("main", { class: "content-wrap" }, mainBody),
      ]),
    ])
  );

  attach3DTiltEffects(root);
  animateKpiCounters(root);
}

window.addEventListener("keydown", (e) => {
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "k" && state.token) {
    e.preventDefault();
    openCommandPalette();
  }
});

function wantsAdminPortal() {
  const path = window.location.pathname || "/";
  const hash = window.location.hash || "";
  const query = new URLSearchParams(window.location.search || "");
  return path.startsWith("/admin") || hash.startsWith("#admin") || query.get("portal") === "admin";
}

async function refreshBootstrapData() {
  const fetchWithRetry = async (path, timeoutMs = 15000, retries = 1) => {
    let lastErr = null;
    for (let i = 0; i <= retries; i += 1) {
      try {
        return await apiFetch(path, { timeoutMs });
      } catch (err) {
        lastErr = err;
        if (!err.isTimeout && !err.isNetwork) break;
      }
    }
    throw lastErr;
  };

  let statusErr = null;
  const [status, remoteCfg, pubReviews] = await Promise.all([
    fetchWithRetry("/api/admin/auth/status", 15000, 1).catch((err) => {
      statusErr = err;
      return null;
    }),
    apiFetch("/api/app/remote-config", { timeoutMs: 12000 }).catch(() => null),
    apiFetch("/api/reviews/public", { timeoutMs: 12000 }).catch(() => null),
  ]);
  state.statusInfo = status;
  state.apiError = status ? null : (statusErr?.isTimeout ? "Connection timed out" : (statusErr?.message || "Failed to fetch"));
  if (remoteCfg) state.publicConfig = remoteCfg;
  if (pubReviews) state.publicReviews = pubReviews;
}

function renderAdminConnectionError() {
  wmController?.setVisible(false);
  const root = document.getElementById("appRoot");
  clearNode(root);
  root.appendChild(
    el("div", { class: "boot-loader" }, [
      el("div", { class: "brand-emblem-wrap", style: { width: "68px", height: "68px" } }, [
        el("img", { class: "brand-emblem-img", src: "/assets/maaseecare-emblem.png", alt: "Maa See Care" }),
      ]),
      el("h2", { style: { margin: "12px 0 6px", fontSize: "20px", color: "var(--text)" } }, "Admin Portal Temporarily Unreachable"),
      el("p", { style: { color: "var(--danger)", fontWeight: "600", maxWidth: "460px", textAlign: "center", margin: "0 0 16px" } },
        `Could not connect to Cloudflare Worker (${state.apiError || "Network error"}). Please check your connection or retry in a moment.`),
      el("div", { style: { display: "flex", gap: "10px", flexWrap: "wrap", justifyContent: "center" } }, [
        el("button", {
          type: "button",
          class: "btn btn-primary",
          onclick: async () => {
            await refreshBootstrapData();
            if (state.statusInfo) {
              renderAuthGate();
            } else {
              renderAdminConnectionError();
            }
          },
        }, "Retry Connection"),
        el("button", {
          type: "button",
          class: "btn btn-secondary",
          onclick: () => {
            window.location.hash = "#public";
            renderLandingRoute();
          },
        }, "← Back to Public Website"),
      ]),
    ])
  );
}

async function openAdminRoute() {
  if (state.token && state.staff) {
    renderPortal();
    return;
  }
  if (!state.statusInfo) {
    await refreshBootstrapData();
  }
  if (state.statusInfo) {
    renderAuthGate();
  } else {
    renderAdminConnectionError();
  }
}

function renderLandingRoute() {
  wmController?.setVisible(false);
  const root = document.getElementById("appRoot");
  renderPublicLanding({
    root,
    remoteConfig: state.publicConfig,
    statusInfo: state.statusInfo,
    reviewsData: state.publicReviews,
    apiBase: state.apiBase,
    onOpenAdmin: () => {
      window.location.hash = "#admin";
      openAdminRoute();
    },
  });
}

window.addEventListener("hashchange", () => {
  if (wantsAdminPortal()) {
    openAdminRoute();
  } else {
    renderLandingRoute();
  }
});

async function boot() {
  wmController = mountLivingWatermarkLayer();
  applyThemeToDocument(state.uiTheme);
  // Show public landing immediately on non-admin routes once bootstrap completes (never blank out on transient API issues).
  await refreshBootstrapData();
  if (wantsAdminPortal()) {
    if (state.statusInfo) {
      renderAuthGate();
    } else {
      renderAdminConnectionError();
    }
  } else {
    renderLandingRoute();
  }
}

boot();
