import { el, makeToggleRow, formatCurrencyInr, formatShortDate } from "../dom.js";

const SEGMENTS = [
  { id: "ALL", label: "All Clients" },
  { id: "PREGNANT", label: "I'm Pregnant (₹399)" },
  { id: "CONCEIVE", label: "Trying to Conceive (₹299)" },
  { id: "IVF_IUI", label: "IUI / IVF Treatment (₹499)" },
  { id: "POSTPARTUM", label: "Postpartum & Baby (₹349)" },
  { id: "PREMIUM", label: "Premium Members Only" },
  { id: "FREE", label: "Free Tier Only" },
  { id: "EXPIRING_7D", label: "Expiring <= 7 Days" },
  { id: "EXPIRED", label: "Expired Plans" },
];

const DEEP_LINK_TABS = ["HOME", "VOICE", "REPORTS", "TOOLS", "SETTINGS"];

export function renderCampaignsAndRenewalsView(ctx) {
  const { state, apiFetch, showToast, reloadData } = ctx;
  const campaigns = state.campaigns || [];
  const renewal = state.renewals || { config: {}, dueClients: [], logs: [], whatsappCloudConfigured: false };
  const cfg = JSON.parse(JSON.stringify(renewal.config || { enabled: true, autoRunDaily: true, languageMode: "BILINGUAL", templateName: "" }));

  const wrap = el("div", { style: { display: "flex", flexDirection: "column", gap: "18px" } });

  // 1. Top KPI strip
  wrap.appendChild(
    el("div", { class: "kpi-grid" }, [
      el("div", { class: "card card-3d kpi-card" }, [
        el("div", { class: "kpi-label" }, "Active Push Campaigns"),
        el("div", { class: "kpi-value" }, String(campaigns.filter((c) => c.active !== false).length)),
        el("div", { class: "kpi-meta" }, `${state.fcmConfigured ? "FCM Push + APK Pull Active" : "APK Live Sync Active"}`),
      ]),
      el("div", { class: "card card-3d kpi-card" }, [
        el("div", { class: "kpi-label" }, "Plans Due for Renewal (<=7d)"),
        el("div", { class: "kpi-value", style: { color: (renewal.dueClients || []).length > 0 ? "var(--warning)" : "var(--success)" } }, String((renewal.dueClients || []).length)),
        el("div", { class: "kpi-meta" }, "Auto-monitored daily by Worker Cron"),
      ]),
      el("div", { class: "card card-3d kpi-card" }, [
        el("div", { class: "kpi-label" }, "WhatsApp Cloud API"),
        el("div", { class: "kpi-value", style: { fontSize: "20px", color: renewal.whatsappCloudConfigured ? "var(--success)" : "var(--accent)" } }, renewal.whatsappCloudConfigured ? "CONNECTED" : "1-CLICK QUEUE"),
        el("div", { class: "kpi-meta" }, renewal.whatsappCloudConfigured ? "Meta Graph API live" : "Generates wa.me bilingual links"),
      ]),
      el("div", { class: "card card-3d kpi-card" }, [
        el("div", { class: "kpi-label" }, "Recent Renewal Dispatches"),
        el("div", { class: "kpi-value" }, String((renewal.logs || []).length)),
        el("div", { class: "kpi-meta" }, cfg.lastRunAt ? `Last run: ${formatShortDate(cfg.lastRunAt)}` : "Ready for sweep"),
      ]),
    ])
  );

  // 2. Push Campaign Broadcaster Composer
  const titleIn = el("input", { type: "text", placeholder: "e.g., Week 28 Sugar Screening Reminder" });
  const bodyIn = el("textarea", { rows: 2, placeholder: "Important guidance or renewal notice delivered to matching Android APKs..." });
  const segSelect = el("select", {}, SEGMENTS.map((s) => el("option", { value: s.id }, s.label)));
  const tabSelect = el("select", {}, DEEP_LINK_TABS.map((t) => el("option", { value: t }, t)));
  const priSelect = el("select", {}, [
    el("option", { value: "NORMAL" }, "NORMAL — Banner + Notification"),
    el("option", { value: "URGENT" }, "URGENT — High-Priority Alert"),
  ]);
  const ctaIn = el("input", { type: "text", value: "Open Care Guide", placeholder: "CTA Button Label" });

  wrap.appendChild(
    el("div", { class: "card card-3d" }, [
      el("div", { class: "card-header" }, [
        el("div", {}, [
          el("h3", { class: "card-title" }, "Push Campaign & Segment Broadcaster"),
          el("p", { class: "card-sub" }, "Target mothers by journey stage, premium tier, or expiring plan. Dispatches via FCM (if configured) and syncs directly to the Android APK notification center."),
        ]),
        el("button", {
          class: "btn btn-primary btn-sm",
          onclick: async () => {
            try {
              if (!titleIn.value.trim() || !bodyIn.value.trim()) {
                showToast("Enter campaign title and message", "error");
                return;
              }
              await apiFetch("/api/admin/campaigns", {
                method: "POST",
                body: JSON.stringify({
                  title: titleIn.value.trim(),
                  body: bodyIn.value.trim(),
                  segment: segSelect.value,
                  deepLinkTab: tabSelect.value,
                  priority: priSelect.value,
                  ctaLabel: ctaIn.value.trim() || "Open Care Guide",
                }),
              });
              showToast("Campaign broadcast queued & synced to APKs!", "success");
              await reloadData();
            } catch (err) {
              showToast(err.message, "error");
            }
          },
        }, "Broadcast Campaign"),
      ]),
      el("div", { class: "form-grid" }, [
        el("div", { class: "field" }, [el("label", {}, "Campaign Headline"), titleIn]),
        el("div", { class: "field" }, [el("label", {}, "Target Client Segment"), segSelect]),
        el("div", { class: "field" }, [el("label", {}, "Priority Level"), priSelect]),
        el("div", { class: "field" }, [el("label", {}, "APK Target Tab / CTA Label"), el("div", { class: "form-grid" }, [tabSelect, ctaIn])]),
      ]),
      el("div", { class: "field" }, [el("label", {}, "Notification Message"), bodyIn]),
      campaigns.length
        ? el("div", { class: "table-wrap", style: { marginTop: "12px" } }, [
            el("table", {}, [
              el("thead", {}, el("tr", {}, [
                el("th", {}, "Campaign"),
                el("th", {}, "Segment"),
                el("th", {}, "Delivery"),
                el("th", {}, "Status"),
                el("th", {}, "Actions"),
              ])),
              el("tbody", {}, campaigns.map((c) => el("tr", {}, [
                el("td", {}, [
                  el("div", { style: { fontWeight: "700" } }, c.title),
                  el("div", { style: { fontSize: "12px", color: "var(--text-muted)" } }, c.body),
                ]),
                el("td", {}, el("span", { class: "badge badge-accent campaign-pill" }, c.segment || "ALL")),
                el("td", {}, el("span", { class: "badge badge-info" }, c.fcmStatus || "QUEUED_FOR_APK_PULL")),
                el("td", {}, el("span", { class: `badge ${c.active !== false ? "badge-success" : "badge-warning"}` }, c.active !== false ? "ACTIVE" : "PAUSED")),
                el("td", {}, el("div", { class: "btn-row" }, [
                  el("button", {
                    class: "btn btn-secondary btn-sm",
                    onclick: async () => {
                      await apiFetch(`/api/admin/campaigns/${encodeURIComponent(c.id)}`, {
                        method: "PUT",
                        body: JSON.stringify({ active: c.active === false }),
                      });
                      showToast(c.active === false ? "Campaign resumed" : "Campaign paused", "success");
                      await reloadData();
                    },
                  }, c.active === false ? "Resume" : "Pause"),
                  el("button", {
                    class: "btn btn-danger btn-sm",
                    onclick: async () => {
                      await apiFetch(`/api/admin/campaigns/${encodeURIComponent(c.id)}`, { method: "DELETE" });
                      showToast("Campaign deleted", "success");
                      await reloadData();
                    },
                  }, "Delete"),
                ])),
              ]))),
            ]),
          ])
        : el("div", { class: "empty-state", style: { marginTop: "10px" } }, "No push campaigns broadcasted yet."),
    ])
  );

  // 3. Automated WhatsApp Cloud Renewal Reminders
  const langSelect = el("select", {}, [
    el("option", { value: "BILINGUAL" }, "BILINGUAL (Hindi + English)"),
    el("option", { value: "HI" }, "Hindi Only"),
    el("option", { value: "EN" }, "English Only"),
  ]);
  langSelect.value = cfg.languageMode || "BILINGUAL";
  langSelect.onchange = () => { cfg.languageMode = langSelect.value; };

  const tplIn = el("input", { type: "text", value: cfg.templateName || "", placeholder: "Optional Meta approved template name" });
  tplIn.oninput = () => { cfg.templateName = tplIn.value; };

  wrap.appendChild(
    el("div", { class: "card card-3d" }, [
      el("div", { class: "card-header" }, [
        el("div", {}, [
          el("h3", { class: "card-title" }, "Automated WhatsApp Cloud Renewal Engine"),
          el("p", { class: "card-sub" }, "Runs automatically every day at 09:00 UTC via Cloudflare Cron Trigger for clients expiring in <=7d, <=3d, <=1d, or expired (deduplicated per bucket)."),
        ]),
        el("div", { class: "btn-row" }, [
          el("button", {
            class: "btn btn-secondary btn-sm",
            onclick: async () => {
              try {
                await apiFetch("/api/admin/renewals/config", { method: "PUT", body: JSON.stringify(cfg) });
                showToast("WhatsApp renewal config saved", "success");
                await reloadData();
              } catch (err) {
                showToast(err.message, "error");
              }
            },
          }, "Save Config"),
          el("button", {
            class: "btn btn-primary btn-sm",
            onclick: async () => {
              try {
                const res = await apiFetch("/api/admin/renewals/run", { method: "POST", body: JSON.stringify({ dryRun: false }) });
                showToast(`Sweep done: ${res.processedCount} processed (${res.sentCount} Cloud API, ${res.queuedCount} WA links)`, "success");
                await reloadData();
              } catch (err) {
                showToast(err.message, "error");
              }
            },
          }, "Run Renewal Sweep Now"),
        ]),
      ]),
      makeToggleRow({
        title: "Enable Daily Cron Auto-Renewal Sweep",
        subtitle: "Automatically dispatch reminders when plans approach expiry",
        checked: cfg.enabled !== false,
        onChange: (v) => { cfg.enabled = v; },
      }),
      el("div", { class: "form-grid", style: { marginTop: "10px" } }, [
        el("div", { class: "field" }, [el("label", {}, "Reminder Language Mode"), langSelect]),
        el("div", { class: "field" }, [el("label", {}, "Meta WhatsApp Template Name (Optional)"), tplIn]),
      ]),
      (renewal.dueClients || []).length
        ? el("div", { class: "table-wrap", style: { marginTop: "12px" } }, [
            el("table", {}, [
              el("thead", {}, el("tr", {}, [
                el("th", {}, "Account / Client"),
                el("th", {}, "Plan & Expiry"),
                el("th", {}, "Phone"),
                el("th", {}, "Action"),
              ])),
              el("tbody", {}, (renewal.dueClients || []).map((c) => el("tr", {}, [
                el("td", {}, `${c.accountId || c.uid} — ${c.fullName || "Member"}`),
                el("td", {}, el("span", { class: `badge ${(c.daysRemaining ?? 9) <= 1 ? "badge-danger" : "badge-warning"}` }, `${c.activePlanId || "CARE"} • ${c.daysRemaining <= 0 ? "Expired" : `${c.daysRemaining}d left`}`)),
                el("td", {}, c.mobileNumber || "Missing phone"),
                el("td", {}, el("button", {
                  class: "btn btn-secondary btn-sm",
                  disabled: !c.mobileNumber,
                  onclick: async () => {
                    try {
                      const res = await apiFetch("/api/admin/renewals/send-one", {
                        method: "POST",
                        body: JSON.stringify({
                          uid: c.uid,
                          accountId: c.accountId,
                          fullName: c.fullName,
                          mobileNumber: c.mobileNumber,
                          planId: c.activePlanId,
                          daysRemaining: c.daysRemaining,
                          message: c.message,
                        }),
                      });
                      if (res.result?.status === "QUEUED_MANUAL_WA" && res.result?.waLink) {
                        window.open(res.result.waLink, "_blank", "noopener,noreferrer");
                      }
                      showToast(`Status: ${res.result?.status}`, "success");
                      await reloadData();
                    } catch (err) {
                      showToast(err.message, "error");
                    }
                  },
                }, renewal.whatsappCloudConfigured ? "Send via Cloud API" : "Send / Open WhatsApp")),
              ]))),
            ]),
          ])
        : el("div", { class: "empty-state", style: { marginTop: "10px" } }, "No active premium plans due within 7 days right now."),
    ])
  );

  return wrap;
}

export function renderReferralsView(ctx) {
  const { state, apiFetch, showToast, reloadData } = ctx;
  const data = state.referrals || { summary: {}, doctors: [], logs: [] };
  const s = data.summary || {};
  const doctors = data.doctors || [];
  const logs = data.logs || [];

  const wrap = el("div", { style: { display: "flex", flexDirection: "column", gap: "18px" } });

  wrap.appendChild(
    el("div", { class: "kpi-grid" }, [
      el("div", { class: "card card-3d kpi-card" }, [
        el("div", { class: "kpi-label" }, "Partner Doctors & Clinics"),
        el("div", { class: "kpi-value" }, String(s.totalDoctors ?? 0)),
        el("div", { class: "kpi-meta" }, "Active clinical referral codes"),
      ]),
      el("div", { class: "card card-3d kpi-card" }, [
        el("div", { class: "kpi-label" }, "Referred Signups & Paid"),
        el("div", { class: "kpi-value", style: { color: "var(--accent)" } }, `${s.totalSignups ?? 0} / ${s.totalConversions ?? 0}`),
        el("div", { class: "kpi-meta" }, "Signups / Paid conversions"),
      ]),
      el("div", { class: "card card-3d kpi-card" }, [
        el("div", { class: "kpi-label" }, "Partner Gross Revenue"),
        el("div", { class: "kpi-value", style: { color: "var(--success)" } }, formatCurrencyInr(s.totalRevenueInr ?? 0)),
        el("div", { class: "kpi-meta" }, "Attributed verified orders"),
      ]),
      el("div", { class: "card card-3d kpi-card" }, [
        el("div", { class: "kpi-label" }, "Doctor Commissions"),
        el("div", { class: "kpi-value" }, formatCurrencyInr(s.totalCommissionEarnedInr ?? 0)),
        el("div", { class: "kpi-meta" }, `Paid: ${formatCurrencyInr(s.totalCommissionPaidInr ?? 0)}`),
      ]),
    ])
  );

  // Add / Update Partner Doctor Form
  const codeIn = el("input", { type: "text", placeholder: "DRMEERA" });
  const nameIn = el("input", { type: "text", placeholder: "Dr. Meera Kulkarni" });
  const clinicIn = el("input", { type: "text", placeholder: "MatruCare Maternity Clinic" });
  const cityIn = el("input", { type: "text", placeholder: "Pune / Delhi / Jaipur" });
  const discIn = el("input", { type: "number", value: "10", min: "0", max: "50" });
  const commIn = el("input", { type: "number", value: "15", min: "1", max: "50" });

  wrap.appendChild(
    el("div", { class: "card card-3d" }, [
      el("div", { class: "card-header" }, [
        el("div", {}, [
          el("h3", { class: "card-title" }, "Register Doctor / Partner Clinic Referral Code"),
          el("p", { class: "card-sub" }, "Clients entering this code during Sign-Up or Checkout automatically receive the configured patient discount and credit commission to the partner doctor."),
        ]),
        el("button", {
          class: "btn btn-primary btn-sm",
          onclick: async () => {
            try {
              await apiFetch("/api/admin/referrals", {
                method: "POST",
                body: JSON.stringify({
                  code: codeIn.value.trim().toUpperCase(),
                  doctorName: nameIn.value.trim(),
                  clinicName: clinicIn.value.trim(),
                  city: cityIn.value.trim(),
                  discountPercent: Number(discIn.value || 0),
                  commissionPercent: Number(commIn.value || 15),
                }),
              });
              showToast("Doctor partner code saved!", "success");
              await reloadData();
            } catch (err) {
              showToast(err.message, "error");
            }
          },
        }, "Save Partner Code"),
      ]),
      el("div", { class: "form-grid" }, [
        el("div", { class: "field" }, [el("label", {}, "Referral Code (Alphanumeric)"), codeIn]),
        el("div", { class: "field" }, [el("label", {}, "Doctor Full Name"), nameIn]),
        el("div", { class: "field" }, [el("label", {}, "Clinic / Hospital Name"), clinicIn]),
        el("div", { class: "field" }, [el("label", {}, "City"), cityIn]),
        el("div", { class: "field" }, [el("label", {}, "Patient Discount (%)"), discIn]),
        el("div", { class: "field" }, [el("label", {}, "Doctor Commission (%)"), commIn]),
      ]),
    ])
  );

  // Partner Leaderboard & Payout Table
  wrap.appendChild(
    el("div", { class: "card card-3d" }, [
      el("div", { class: "card-header" }, [
        el("h3", { class: "card-title" }, "Partner Clinics & Commission Settlements"),
      ]),
      doctors.length
        ? el("div", { class: "table-wrap" }, [
            el("table", {}, [
              el("thead", {}, el("tr", {}, [
                el("th", {}, "Code"),
                el("th", {}, "Doctor & Clinic"),
                el("th", {}, "Discount / Comm"),
                el("th", {}, "Signups / Paid"),
                el("th", {}, "Earned / Pending Payout"),
                el("th", {}, "Actions"),
              ])),
              el("tbody", {}, doctors.map((d) => {
                const pending = Math.max(0, Number(d.commissionEarnedInr || 0) - Number(d.commissionPaidInr || 0));
                return el("tr", {}, [
                  el("td", {}, el("strong", {}, d.code)),
                  el("td", {}, `${d.doctorName} (${d.clinicName}${d.city ? `, ${d.city}` : ""})`),
                  el("td", {}, `-${d.discountPercent}% • ${d.commissionPercent}%`),
                  el("td", {}, `${d.signupsCount || 0} / ${d.conversionsCount || 0}`),
                  el("td", {}, `${formatCurrencyInr(d.commissionEarnedInr || 0)} (${formatCurrencyInr(pending)} due)`),
                  el("td", {}, el("div", { class: "btn-row" }, [
                    pending > 0
                      ? el("button", {
                          class: "btn btn-success btn-sm",
                          onclick: async () => {
                            await apiFetch(`/api/admin/referrals/${encodeURIComponent(d.code)}`, {
                              method: "PUT",
                              body: JSON.stringify({ settlePayoutInr: pending }),
                            });
                            showToast(`Settled ${formatCurrencyInr(pending)} for ${d.code}`, "success");
                            await reloadData();
                          },
                        }, "Settle Payout")
                      : null,
                    el("button", {
                      class: "btn btn-secondary btn-sm",
                      onclick: async () => {
                        await apiFetch(`/api/admin/referrals/${encodeURIComponent(d.code)}`, {
                          method: "PUT",
                          body: JSON.stringify({ active: !d.active }),
                        });
                        showToast(d.active ? "Partner paused" : "Partner activated", "success");
                        await reloadData();
                      },
                    }, d.active ? "Pause" : "Activate"),
                  ])),
                ]);
              })),
            ]),
          ])
        : el("div", { class: "empty-state" }, "No partner doctors registered yet."),
    ])
  );

  // Recent Referral Attributions
  if (logs.length) {
    wrap.appendChild(
      el("div", { class: "card card-3d" }, [
        el("div", { class: "card-header" }, [
          el("h3", { class: "card-title" }, "Recent Referral Signups & Paid Conversions"),
        ]),
        el("div", { class: "table-wrap" }, [
          el("table", {}, [
            el("thead", {}, el("tr", {}, [
              el("th", {}, "Event"),
              el("th", {}, "Code & Doctor"),
              el("th", {}, "Client"),
              el("th", {}, "Commission"),
              el("th", {}, "Time"),
            ])),
            el("tbody", {}, logs.slice(0, 20).map((l) => el("tr", {}, [
              el("td", {}, el("span", { class: `badge ${l.type === "PURCHASE" ? "badge-success" : "badge-accent"}` }, l.type)),
              el("td", {}, `${l.code} (${l.doctorName || ""})`),
              el("td", {}, l.email || l.fullName || l.uid),
              el("td", {}, l.commissionInr ? formatCurrencyInr(l.commissionInr) : "Signup tracked"),
              el("td", {}, formatShortDate(l.timestamp)),
            ]))),
          ]),
        ]),
      ])
    );
  }

  return wrap;
}

export function renderSecurityShieldView(ctx) {
  const { state, apiFetch, showToast, reloadData } = ctx;
  const sec = state.security || { policy: {}, capabilities: {}, metrics: {}, blockedIps: [], threats: [] };
  const p = JSON.parse(JSON.stringify(sec.policy || {}));
  const m = sec.metrics || {};
  const caps = sec.capabilities || {};

  const wrap = el("div", { style: { display: "flex", flexDirection: "column", gap: "18px" } });

  // 1. Cyber-Attack KPI Row
  wrap.appendChild(
    el("div", { class: "kpi-grid" }, [
      el("div", { class: "card card-3d kpi-card" }, [
        el("div", { class: "kpi-label" }, "WAF Attack Blocks"),
        el("div", { class: "kpi-value", style: { color: "var(--danger)" } }, String(m.wafBlockedCount ?? 0)),
        el("div", { class: "kpi-meta" }, "SQLi, XSS, Traversal, Scanners"),
      ]),
      el("div", { class: "card card-3d kpi-card" }, [
        el("div", { class: "kpi-label" }, "Rate-Limited Floods"),
        el("div", { class: "kpi-value", style: { color: "var(--warning)" } }, String(m.rateLimitedCount ?? 0)),
        el("div", { class: "kpi-meta" }, `${m.activeBlockedIpCount ?? 0} active banned IPs`),
      ]),
      el("div", { class: "card card-3d kpi-card" }, [
        el("div", { class: "kpi-label" }, "APK Signed Requests"),
        el("div", { class: "kpi-value", style: { color: "var(--success)" } }, String(m.integrityVerifiedCount ?? 0)),
        el("div", { class: "kpi-meta" }, `${m.integrityRejectedCount ?? 0} tampered/replay rejected`),
      ]),
      el("div", { class: "card card-3d kpi-card" }, [
        el("div", { class: "kpi-label" }, "Login Bot & Spam Shield"),
        el("div", {
          class: "kpi-value",
          style: { fontSize: "19px", color: p.loginProtectionEnabled ? "var(--success)" : "var(--warning)" },
        }, !p.loginProtectionEnabled ? "OFF (DIRECT LOGIN)" : caps.turnstileConfigured ? "TURNSTILE LIVE" : "EDGE SHIELD ON"),
        el("div", { class: "kpi-meta" }, !p.loginProtectionEnabled
          ? "WAF & rate-limit still ON • Toggle below"
          : `${m.turnstileBlockedCount ?? 0} spam/bot logins blocked`),
      ]),
    ])
  );

  // 2. Cloudflare Cyber-Shield Policy Form
  const wafSelect = el("select", {}, [
    el("option", { value: "BLOCK" }, "BLOCK — Actively Reject Attack Payloads (403)"),
    el("option", { value: "MONITOR" }, "MONITOR — Log Only (Audit Mode)"),
  ]);
  wafSelect.value = p.wafMode || "BLOCK";
  wafSelect.onchange = () => { p.wafMode = wafSelect.value; };

  const authRpmIn = el("input", { type: "number", value: String(p.rateLimitAuthPerMin ?? 25), min: "5", max: "300" });
  authRpmIn.oninput = () => { p.rateLimitAuthPerMin = Number(authRpmIn.value || 25); };

  const payRpmIn = el("input", { type: "number", value: String(p.rateLimitPaymentPerMin ?? 30), min: "5", max: "300" });
  payRpmIn.oninput = () => { p.rateLimitPaymentPerMin = Number(payRpmIn.value || 30); };

  const banThreshIn = el("input", { type: "number", value: String(p.autoBanThreshold ?? 5), min: "2", max: "50" });
  banThreshIn.oninput = () => { p.autoBanThreshold = Number(banThreshIn.value || 5); };

  const banMinIn = el("input", { type: "number", value: String(p.autoBanMinutes ?? 15), min: "1", max: "1440" });
  banMinIn.oninput = () => { p.autoBanMinutes = Number(banMinIn.value || 15); };

  const toggleLoginProtection = async (nextVal) => {
    const prevVal = Boolean(p.loginProtectionEnabled);
    p.loginProtectionEnabled = Boolean(nextVal);
    try {
      const res = await apiFetch("/api/admin/security/policy", {
        method: "PUT",
        body: JSON.stringify({ ...p, loginProtectionEnabled: Boolean(nextVal) }),
      });
      const active = Boolean(res?.policy?.loginProtectionEnabled);
      if (state.statusInfo) {
        state.statusInfo.cloudflareLoginProtectionEnabled = active;
        state.statusInfo.cloudflareShieldActive = active;
        state.statusInfo.edgeShieldActive = active;
        state.statusInfo.turnstileEnabled = active && Boolean(caps.turnstileConfigured);
        state.statusInfo.securityMode = !active ? "OFF" : caps.turnstileConfigured ? "TURNSTILE" : "EDGE_SHIELD";
      }
      showToast(
        active
          ? "Cloudflare Login Protection turned ON (2-step check active)."
          : "Cloudflare Login Protection turned OFF (direct Admin/Google login active).",
        "success"
      );
      await reloadData();
    } catch (err) {
      p.loginProtectionEnabled = prevVal;
      showToast(err.message, "error");
    }
  };

  wrap.appendChild(
    el("div", { class: "card card-3d" }, [
      el("div", { class: "card-header" }, [
        el("div", {}, [
          el("h3", { class: "card-title" }, "Cloudflare Login Protection (ON / OFF Control)"),
          el("p", { class: "card-sub" }, p.loginProtectionEnabled
            ? "ON: Admin & Staff must pass Cloudflare Security Check (and Step 2 after Google Sign-In) before entering the portal."
            : "OFF: Admin & Staff can sign in directly with Email/Password or Google Sign-In without the login challenge. WAF, rate limits, and honeypot trap remain active."),
        ]),
        el("button", {
          type: "button",
          class: `btn btn-sm ${p.loginProtectionEnabled ? "btn-danger" : "btn-primary"}`,
          onclick: () => toggleLoginProtection(!p.loginProtectionEnabled),
        }, p.loginProtectionEnabled ? "Turn Protection OFF" : "Turn Protection ON"),
      ]),
      makeToggleRow({
        title: `Require Cloudflare Security Check on Login (${p.loginProtectionEnabled ? "ON" : "OFF"})`,
        subtitle: caps.turnstileConfigured
          ? "When ON, enforces live Cloudflare Turnstile verification + instant spam auto-logout."
          : "When ON, enforces HMAC-signed Edge Anti-Spam check + 2-Step Google verification + instant spam auto-logout.",
        checked: Boolean(p.loginProtectionEnabled),
        onChange: (v) => { toggleLoginProtection(v); },
      }),
    ])
  );

  wrap.appendChild(
    el("div", { class: "card card-3d" }, [
      el("div", { class: "card-header" }, [
        el("div", {}, [
          el("h3", { class: "card-title" }, "Cloudflare Edge WAF, Anti-DDoS & APK Integrity Policy"),
          el("p", { class: "card-sub" }, "Protect both Website and Android APK APIs against brute force, bots, replay tampering, SQLi/XSS, and DDoS floods."),
        ]),
        el("button", {
          class: "btn btn-primary btn-sm",
          onclick: async () => {
            try {
              await apiFetch("/api/admin/security/policy", { method: "PUT", body: JSON.stringify(p) });
              showToast("Cloudflare Security Policy updated!", "success");
              await reloadData();
            } catch (err) {
              showToast(err.message, "error");
            }
          },
        }, "Save Security Policy"),
      ]),
      el("div", { class: "shield-status-pill" }, `Login Check: ${p.loginProtectionEnabled ? "ON" : "OFF"} • CSP Strict Nonce: ON • HTTPS-Only APK Config: ON • Order HMAC Signing: ${caps.apkSigningSecretBound ? "BOUND" : "SET ORDER_SIGNING_SECRET"}`),
      el("div", { class: "form-grid", style: { marginTop: "12px" } }, [
        el("div", { class: "field" }, [el("label", {}, "WAF Inspection Mode"), wafSelect]),
        el("div", { class: "field" }, [el("label", {}, "Auth Endpoint Limit (req/min/IP)"), authRpmIn]),
        el("div", { class: "field" }, [el("label", {}, "Payment Endpoint Limit (req/min/IP)"), payRpmIn]),
        el("div", { class: "field" }, [el("label", {}, "Auto-Ban Flood Overage / Duration (min)"), el("div", { class: "form-grid" }, [banThreshIn, banMinIn])]),
      ]),
      makeToggleRow({
        title: "Strict Android APK Signed Integrity Enforcement",
        subtitle: "Reject /api/auth/*, /api/payments/* & /api/app/heartbeat calls missing valid X-MSC-Client-Digest + fresh non-replayed X-MSC-Nonce",
        checked: Boolean(p.enforceApkIntegrity),
        onChange: (v) => { p.enforceApkIntegrity = v; },
      }),
    ])
  );

  // 3. IP Banlist + Live Threat Log
  const ipIn = el("input", { type: "text", placeholder: "Attacker IPv4/IPv6 (e.g., 203.0.113.45)" });
  const reasonIn = el("input", { type: "text", placeholder: "Reason (e.g., Brute force / payment probing)" });
  const durIn = el("input", { type: "number", value: "1440", min: "5", max: "43200" });

  wrap.appendChild(
    el("div", { class: "split-grid" }, [
      el("div", { class: "card card-3d" }, [
        el("div", { class: "card-header" }, [
          el("h3", { class: "card-title" }, "Active IP Firewall Blocklist"),
        ]),
        el("div", { class: "form-grid" }, [
          el("div", { class: "field" }, [el("label", {}, "IP Address"), ipIn]),
          el("div", { class: "field" }, [el("label", {}, "Block Duration (Minutes)"), durIn]),
        ]),
        el("div", { class: "field" }, [el("label", {}, "Block Reason"), reasonIn]),
        el("button", {
          class: "btn btn-danger btn-sm",
          onclick: async () => {
            try {
              await apiFetch("/api/admin/security/block-ip", {
                method: "POST",
                body: JSON.stringify({ ip: ipIn.value.trim(), reason: reasonIn.value.trim(), durationMinutes: Number(durIn.value || 1440) }),
              });
              showToast(`Blocked IP ${ipIn.value.trim()}`, "success");
              await reloadData();
            } catch (err) {
              showToast(err.message, "error");
            }
          },
        }, "Block IP Address"),
        (sec.blockedIps || []).length
          ? el("div", { class: "table-wrap", style: { marginTop: "12px" } }, [
              el("table", {}, [
                el("thead", {}, el("tr", {}, [el("th", {}, "IP"), el("th", {}, "Reason"), el("th", {}, "Action")])),
                el("tbody", {}, (sec.blockedIps || []).map((b) => el("tr", {}, [
                  el("td", {}, el("strong", {}, b.ip)),
                  el("td", {}, b.reason || "Blocked"),
                  el("td", {}, el("button", {
                    class: "btn btn-secondary btn-sm",
                    onclick: async () => {
                      await apiFetch("/api/admin/security/unblock-ip", { method: "POST", body: JSON.stringify({ ip: b.ip }) });
                      showToast(`Unblocked ${b.ip}`, "success");
                      await reloadData();
                    },
                  }, "Unblock")),
                ]))),
              ]),
            ])
          : el("div", { class: "empty-state", style: { marginTop: "12px" } }, "No active blocked IPs."),
      ]),
      el("div", { class: "card card-3d" }, [
        el("div", { class: "card-header" }, [
          el("h3", { class: "card-title" }, "Live Cloudflare Threat Telemetry"),
          el("button", {
            class: "btn btn-secondary btn-sm",
            onclick: async () => {
              await apiFetch("/api/admin/security/logs", { method: "DELETE" });
              showToast("Threat log cleared", "success");
              await reloadData();
            },
          }, "Clear Logs"),
        ]),
        (sec.threats || []).length
          ? el("div", { class: "table-wrap" }, [
              el("table", {}, [
                el("thead", {}, el("tr", {}, [
                  el("th", {}, "Rule / Severity"),
                  el("th", {}, "IP & Path"),
                  el("th", {}, "Detail"),
                  el("th", {}, "Action"),
                ])),
                el("tbody", {}, (sec.threats || []).slice(0, 25).map((t) => el("tr", {}, [
                  el("td", {}, [
                    el("span", { class: `badge ${t.severity === "CRITICAL" || t.severity === "HIGH" ? "badge-danger" : "badge-warning"} threat-severity-${String(t.severity || "medium").toLowerCase()}` }, `${t.rule} (${t.severity})`),
                  ]),
                  el("td", {}, `${t.ip} • ${t.method} ${t.path}`),
                  el("td", {}, t.detail || t.action),
                  el("td", {}, el("button", {
                    class: "btn btn-danger btn-sm",
                    onclick: async () => {
                      await apiFetch("/api/admin/security/block-ip", {
                        method: "POST",
                        body: JSON.stringify({ ip: t.ip, reason: `Blocked from WAF alert (${t.rule})`, durationMinutes: 1440 }),
                      });
                      showToast(`Blocked ${t.ip}`, "success");
                      await reloadData();
                    },
                  }, "Block IP")),
                ]))),
              ]),
            ])
          : el("div", { class: "empty-state" }, "No attacks or WAF violations logged."),
      ]),
    ])
  );

  return wrap;
}
