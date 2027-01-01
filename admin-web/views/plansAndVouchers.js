import { el, formatCurrencyInr, makeToggleRow } from "../dom.js";

const ACCESS_FEATURES = [
  { id: "aiVoice", label: "AI Voice Assistant & Check-ins", shortLabel: "AI Voice", subtitle: "Conversational Gemini voice & audio replies" },
  { id: "ocrReports", label: "Medical Report OCR & Lab Insights", shortLabel: "OCR Reports", subtitle: "Upload ultrasound/lab scans & AI analysis" },
  { id: "reminders", label: "Medicine & Scan Alarms", shortLabel: "Reminders", subtitle: "Daily supplement, injection & appointment reminders" },
  { id: "partnerSharing", label: "Husband / Partner View", shortLabel: "Partner Mode", subtitle: "Consent-gated partner care visibility" },
  { id: "cryGuide", label: "Newborn Cry Observation Guide", shortLabel: "Cry Guide", subtitle: "Baby soothing & observation guide" },
  { id: "doctorPdfExport", label: "Doctor Summary PDF Export", shortLabel: "Doctor PDF", subtitle: "Export clinical summary PDF for doctor visits" },
  { id: "unlimitedAiChat", label: "Unlimited Gemini AI Q&A", shortLabel: "Unlimited AI", subtitle: "Full daily allowance for care questions" },
];

const JOURNEY_SCOPES = [
  { value: "PREGNANT", label: "PREGNANT — I'm Pregnant" },
  { value: "CONCEIVE", label: "CONCEIVE — Trying to Conceive" },
  { value: "IVF_IUI", label: "IVF_IUI — IUI / IVF Treatment" },
  { value: "POSTPARTUM", label: "POSTPARTUM — Postpartum & Baby" },
  { value: "ALL", label: "ALL — All 4 Journeys Bundle" },
];

function createEmptyPlanDraft() {
  return {
    id: "",
    title: "",
    titleHi: "",
    badgeEn: "",
    amountInr: 499,
    durationDays: 90,
    journeyScope: "ALL",
    maxSharedMembers: 1,
    active: true,
    isDefault: false,
    highlights: ["Share Live Care with Husband", "Medical Report OCR", "Reminders & Doctor PDF"],
    access: {
      aiVoice: true,
      ocrReports: true,
      reminders: true,
      partnerSharing: true,
      cryGuide: false,
      doctorPdfExport: true,
      unlimitedAiChat: true,
    },
  };
}

export function renderPlansAndVouchersView(ctx) {
  const { state, apiFetch, showToast, reloadData } = ctx;
  const plans = Array.isArray(state.plans) && state.plans.length ? state.plans : [];
  const vouchers = Array.isArray(state.vouchers) ? state.vouchers : [];

  let draft = state.editingPlanDraft
    ? JSON.parse(JSON.stringify(state.editingPlanDraft))
    : (plans[0] ? JSON.parse(JSON.stringify(plans[0])) : createEmptyPlanDraft());

  const wrap = el("div", { style: { display: "flex", flexDirection: "column", gap: "18px" } });

  // 1. Live Subscription Plans & Per-Plan Feature Access Matrix
  const planCardsGrid = el("div", { class: "plans-grid" });

  const editorHost = el("div");

  function renderEditorForm() {
    while (editorHost.firstChild) editorHost.removeChild(editorHost.firstChild);

    const idInput = el("input", {
      type: "text",
      value: draft.id || "",
      placeholder: "e.g. VIP_PREGNANCY_180",
      disabled: Boolean(draft.isDefault),
    });
    idInput.oninput = () => {
      draft.id = idInput.value.toUpperCase().replace(/[^A-Z0-9_]/g, "_");
    };

    const titleEnIn = el("input", { type: "text", value: draft.title || "", placeholder: "Pregnancy Care Gold Plan" });
    titleEnIn.oninput = () => { draft.title = titleEnIn.value; };

    const titleHiIn = el("input", { type: "text", value: draft.titleHi || "", placeholder: "गर्भावस्था गोल्ड केयर प्लान" });
    titleHiIn.oninput = () => { draft.titleHi = titleHiIn.value; };

    const badgeIn = el("input", { type: "text", value: draft.badgeEn || "", placeholder: "I'm Pregnant • 180 Days" });
    badgeIn.oninput = () => { draft.badgeEn = badgeIn.value; };

    const priceIn = el("input", { type: "number", min: 1, max: 100000, value: draft.amountInr ?? 399 });
    priceIn.oninput = () => { draft.amountInr = Number(priceIn.value || 1); };

    const daysIn = el("input", { type: "number", min: 1, max: 1825, value: draft.durationDays ?? 90 });
    daysIn.oninput = () => { draft.durationDays = Number(daysIn.value || 30); };

    const scopeSel = el("select", {}, JOURNEY_SCOPES.map((s) => el("option", { value: s.value }, s.label)));
    scopeSel.value = draft.journeyScope || "PREGNANT";
    scopeSel.onchange = () => { draft.journeyScope = scopeSel.value; };

    const shareSeatsIn = el("input", {
      type: "number",
      min: 0,
      max: 10,
      value: Number(draft.maxSharedMembers ?? 0),
    });
    const sharePresetSel = el("select", {}, [
      el("option", { value: "0" }, "0 Shares — Solo Lady Only"),
      el("option", { value: "1" }, "1 Share — Couple Care (Husband)"),
      el("option", { value: "3" }, "3 Shares — Family Circle (Husband + 2 Family)"),
      el("option", { value: "CUSTOM" }, "Custom Share Seats (0–10)"),
    ]);
    const syncPresetFromNumber = (n) => {
      if (n === 0 || n === 1 || n === 3) sharePresetSel.value = String(n);
      else sharePresetSel.value = "CUSTOM";
    };
    syncPresetFromNumber(Number(draft.maxSharedMembers ?? 0));
    sharePresetSel.onchange = () => {
      if (sharePresetSel.value !== "CUSTOM") {
        const val = Number(sharePresetSel.value);
        draft.maxSharedMembers = val;
        shareSeatsIn.value = String(val);
        if (val > 0) {
          draft.access = { ...(draft.access || {}), partnerSharing: true };
        }
      }
    };
    shareSeatsIn.oninput = () => {
      const val = Math.max(0, Math.min(10, Math.round(Number(shareSeatsIn.value || 0))));
      draft.maxSharedMembers = val;
      syncPresetFromNumber(val);
      if (val > 0) {
        draft.access = { ...(draft.access || {}), partnerSharing: true };
      }
    };

    const highlightsArea = el("textarea", { rows: 3, placeholder: "One feature highlight per line..." });
    highlightsArea.value = (draft.highlights || []).join("\n");
    highlightsArea.oninput = () => {
      draft.highlights = highlightsArea.value.split(/\r?\n/).map((s) => s.trim()).filter(Boolean);
    };

    const accessRows = ACCESS_FEATURES.map((feat) =>
      makeToggleRow({
        title: feat.label,
        subtitle: feat.subtitle,
        checked: Boolean(draft.access?.[feat.id]),
        onChange: (checked) => {
          draft.access = { ...(draft.access || {}), [feat.id]: checked };
        },
      })
    );

    const activeToggle = makeToggleRow({
      title: "Plan Live & Purchasable in Android APK",
      subtitle: "Turn off to pause this plan from new purchases without affecting current subscribers",
      checked: draft.active !== false,
      onChange: (v) => { draft.active = v; },
    });

    editorHost.appendChild(
      el("div", { class: "card card-3d" }, [
        el("div", { class: "card-header" }, [
          el("div", {}, [
            el("h3", { class: "card-title" }, draft.id ? `Edit Plan & Access: ${draft.id}` : "Create New Subscription Plan"),
            el("p", { class: "card-sub" }, "Set price (₹), validity days, journey access scope, and exactly which app features this plan unlocks."),
          ]),
          el("div", { class: "btn-row" }, [
            el("button", {
              class: "btn btn-secondary btn-sm",
              onclick: () => {
                draft = createEmptyPlanDraft();
                state.editingPlanDraft = draft;
                renderEditorForm();
              },
            }, "+ New Custom Plan"),
            el("button", {
              class: "btn btn-primary btn-sm",
              onclick: async () => {
                try {
                  const res = await apiFetch("/api/admin/plans", {
                    method: "POST",
                    body: JSON.stringify({
                      id: draft.id,
                      title: draft.title,
                      titleHi: draft.titleHi,
                      badgeEn: draft.badgeEn,
                      amountInr: Number(draft.amountInr),
                      durationDays: Number(draft.durationDays),
                      journeyScope: draft.journeyScope,
                      maxSharedMembers: Math.max(0, Math.min(10, Math.round(Number(draft.maxSharedMembers ?? 0)))),
                      active: draft.active !== false,
                      highlights: draft.highlights,
                      access: draft.access,
                    }),
                  });
                  state.editingPlanDraft = res.plan;
                  showToast(`Saved ${res.plan.title} (₹${res.plan.amountInr} • ${res.plan.maxSharedMembers || 0} Shares) & synced to APK!`, "success");
                  await reloadData();
                } catch (err) {
                  showToast(err.message, "error");
                }
              },
            }, "Save Plan & Sync APK"),
          ]),
        ]),
        el("div", { class: "split-grid" }, [
          el("div", {}, [
            el("div", { class: "form-grid" }, [
              el("div", { class: "field" }, [el("label", {}, "Plan ID (Unique Code)"), idInput]),
              el("div", { class: "field" }, [el("label", {}, "Unlocked Journey Scope"), scopeSel]),
              el("div", { class: "field" }, [el("label", {}, "Plan Title (English)"), titleEnIn]),
              el("div", { class: "field" }, [el("label", {}, "Plan Title (Hindi)"), titleHiIn]),
              el("div", { class: "field" }, [el("label", {}, "Price (₹ INR)"), priceIn]),
              el("div", { class: "field" }, [el("label", {}, "Validity (Days)"), daysIn]),
              el("div", { class: "field" }, [el("label", {}, "Family Share Preset"), sharePresetSel]),
              el("div", { class: "field" }, [el("label", {}, "Max Shared Family Seats (0–10)"), shareSeatsIn]),
            ]),
            el("div", { class: "field" }, [el("label", {}, "Subtitle / Badge Shown in APK"), badgeIn]),
            el("div", { class: "field" }, [el("label", {}, "Plan Highlights (Shown to Client in APK)"), highlightsArea]),
            activeToggle,
          ]),
          el("div", {}, [
            el("h4", { style: { margin: "0 0 10px", fontSize: "14px", fontWeight: "800" } }, "Per-Plan Feature Access (Konse Plan Me Kya Access Hoga)"),
            ...accessRows,
          ]),
        ]),
      ])
    );
  }

  plans.forEach((p) => {
    const accessPills = ACCESS_FEATURES.map((feat) => {
      const granted = Boolean(p.access?.[feat.id]);
      return el("span", {
        class: `badge ${granted ? "badge-success" : "badge-muted"}`,
        style: granted ? {} : { opacity: "0.55", textDecoration: "line-through" },
      }, granted ? feat.shortLabel : `${feat.shortLabel} (off)`);
    });

    const sharesCount = Number(p.maxSharedMembers ?? 0);
    const sharesBadgeText = sharesCount === 0
      ? "Solo (0 Share)"
      : sharesCount === 1
        ? "1 Share (Husband)"
        : `${sharesCount} Shares (Family)`;

    planCardsGrid.appendChild(
      el("div", { class: "card card-3d plan-catalog-card" }, [
        el("div", { class: "card-header", style: { marginBottom: "8px" } }, [
          el("div", {}, [
            el("div", { class: "btn-row", style: { marginBottom: "4px" } }, [
              el("span", { class: "badge badge-accent" }, p.journeyScope),
              el("span", { class: `badge ${sharesCount > 0 ? "badge-success" : "badge-muted"}` }, sharesBadgeText),
              el("span", { class: `badge ${p.active !== false ? "badge-success" : "badge-warning"}` }, p.active !== false ? "Live in APK" : "Paused"),
            ]),
            el("h4", { class: "card-title" }, p.title),
            el("div", { class: "card-sub" }, `${p.titleHi || p.title} • ${p.id}`),
          ]),
          el("div", { style: { textAlign: "right" } }, [
            el("div", { style: { fontSize: "22px", fontWeight: "900", color: "var(--accent)" } }, formatCurrencyInr(p.amountInr)),
            el("div", { style: { fontSize: "11.5px", color: "var(--text-muted)", fontWeight: "700" } }, `${p.durationDays} Days`),
          ]),
        ]),
        el("div", { class: "btn-row", style: { margin: "8px 0 10px" } }, accessPills),
        (p.highlights || []).length
          ? el("ul", { class: "plan-highlights-list" }, p.highlights.slice(0, 4).map((h) => el("li", {}, h)))
          : null,
        el("div", { class: "btn-row", style: { marginTop: "auto", paddingTop: "10px" } }, [
          el("button", {
            class: "btn btn-primary btn-sm",
            onclick: () => {
              draft = JSON.parse(JSON.stringify(p));
              state.editingPlanDraft = draft;
              renderEditorForm();
              editorHost.scrollIntoView({ behavior: "smooth", block: "nearest" });
            },
          }, "Edit Plan & Access"),
          el("button", {
            class: "btn btn-secondary btn-sm",
            onclick: async () => {
              try {
                await apiFetch("/api/admin/plans", {
                  method: "POST",
                  body: JSON.stringify({ ...p, active: p.active === false }),
                });
                showToast(`${p.id} ${p.active === false ? "resumed" : "paused"}!`, "success");
                await reloadData();
              } catch (err) {
                showToast(err.message, "error");
              }
            },
          }, p.active === false ? "Resume" : "Pause"),
          p.updatedAt || !p.isDefault
            ? el("button", {
                class: "btn btn-danger btn-sm",
                onclick: async () => {
                  try {
                    await apiFetch(`/api/admin/plans/${encodeURIComponent(p.id)}`, { method: "DELETE" });
                    state.editingPlanDraft = null;
                    showToast(p.isDefault ? `Reset ${p.id} to defaults` : `Deleted custom plan ${p.id}`, "success");
                    await reloadData();
                  } catch (err) {
                    showToast(err.message, "error");
                  }
                },
              }, p.isDefault ? "Reset Default" : "Delete")
            : null,
        ]),
      ])
    );
  });

  renderEditorForm();

  wrap.appendChild(
    el("div", { class: "card card-3d" }, [
      el("div", { class: "card-header" }, [
        el("div", {}, [
          el("h3", { class: "card-title" }, "Subscription Plans & Feature Access Matrix"),
          el("p", { class: "card-sub" }, "Create new plans, update prices (₹) and validity days, or control exact feature access per plan. Synced live to the Android APK."),
        ]),
        el("button", {
          class: "btn btn-primary btn-sm",
          onclick: () => {
            draft = createEmptyPlanDraft();
            state.editingPlanDraft = draft;
            renderEditorForm();
            editorHost.scrollIntoView({ behavior: "smooth", block: "nearest" });
          },
        }, "+ Create Custom Plan"),
      ]),
      planCardsGrid,
    ])
  );

  wrap.appendChild(editorHost);

  // 2. Single-Use Promo Vouchers & Discount Builder
  const vCodeIn = el("input", { type: "text", placeholder: "e.g. MAA50 or DIWALI25" });
  const vTypeSel = el("select", {}, [
    el("option", { value: "PERCENT" }, "Percent Discount (%)"),
    el("option", { value: "FLAT_INR" }, "Flat ₹ Off"),
  ]);
  const vValIn = el("input", { type: "number", value: 25, min: 1 });
  const vExpiryIn = el("input", { type: "date" });
  const vPlanSel = el("select", {}, [
    el("option", { value: "ALL" }, "All Plans (Any Journey)"),
    ...plans.map((p) => el("option", { value: p.id }, `${p.title} (₹${p.amountInr})`)),
  ]);

  const voucherRows = vouchers.map((v) =>
    el("tr", {}, [
      el("td", {}, el("strong", {}, v.code)),
      el("td", {}, v.type === "PERCENT" ? `${v.value}% OFF` : `₹${v.value} OFF`),
      el("td", {}, (v.plans || ["ALL"]).join(", ")),
      el("td", {}, v.expiresAt || "No Expiry"),
      el("td", {}, el("span", { class: `badge ${v.active !== false ? "badge-success" : "badge-muted"}` }, v.active !== false ? "Active (1-use)" : "Paused")),
      el("td", {}, el("span", { class: "badge badge-accent" }, v.source || "ADMIN")),
      el("td", {}, v.source === "ADMIN_PORTAL"
        ? el("div", { class: "btn-row" }, [
            el("button", {
              class: "btn btn-secondary btn-sm",
              onclick: async () => {
                try {
                  await apiFetch("/api/admin/vouchers", {
                    method: "POST",
                    body: JSON.stringify({
                      code: v.code,
                      type: v.type,
                      value: v.value,
                      plans: v.plans || ["ALL"],
                      expiresAt: v.expiresAt || "",
                      active: v.active === false,
                    }),
                  });
                  showToast(`${v.code} ${v.active === false ? "activated" : "paused"}!`, "success");
                  await reloadData();
                } catch (err) {
                  showToast(err.message, "error");
                }
              },
            }, v.active === false ? "Activate" : "Pause"),
            el("button", {
              class: "btn btn-danger btn-sm",
              onclick: async () => {
                try {
                  await apiFetch(`/api/admin/vouchers/${encodeURIComponent(v.code)}`, { method: "DELETE" });
                  showToast(`Removed voucher ${v.code}`, "success");
                  await reloadData();
                } catch (err) {
                  showToast(err.message, "error");
                }
              },
            }, "Delete"),
          ])
        : el("span", { style: { fontSize: "12px", color: "var(--text-muted)" } }, "CF Secret")),
    ])
  );

  wrap.appendChild(
    el("div", { class: "card card-3d" }, [
      el("div", { class: "card-header" }, [
        el("div", {}, [
          el("h3", { class: "card-title" }, "Promo Vouchers & Percentage / Flat Discounts"),
          el("p", { class: "card-sub" }, "Create 1-time-per-client discount vouchers (% or Flat ₹) for any plan or all plans. (Doctor Referral % codes are in Doctor Referrals.)"),
        ]),
      ]),
      el("div", { class: "form-grid" }, [
        el("div", { class: "field" }, [el("label", {}, "Voucher / Coupon Code"), vCodeIn]),
        el("div", { class: "field" }, [el("label", {}, "Discount Type"), vTypeSel]),
        el("div", { class: "field" }, [el("label", {}, "Discount Value (% or ₹)"), vValIn]),
        el("div", { class: "field" }, [el("label", {}, "Valid For Plan"), vPlanSel]),
        el("div", { class: "field" }, [el("label", {}, "Expiry Date (Optional)"), vExpiryIn]),
      ]),
      el("div", { class: "btn-row", style: { marginBottom: "14px" } }, [
        el("button", {
          class: "btn btn-primary btn-sm",
          onclick: async () => {
            try {
              await apiFetch("/api/admin/vouchers", {
                method: "POST",
                body: JSON.stringify({
                  code: vCodeIn.value,
                  type: vTypeSel.value,
                  value: Number(vValIn.value || 10),
                  plans: [vPlanSel.value],
                  expiresAt: vExpiryIn.value || "",
                  active: true,
                }),
              });
              showToast("Promo voucher published!", "success");
              await reloadData();
            } catch (err) {
              showToast(err.message, "error");
            }
          },
        }, "Create / Publish Voucher"),
      ]),
      el("div", { class: "table-wrap" }, [
        voucherRows.length
          ? el("table", {}, [
              el("thead", {}, el("tr", {}, [
                el("th", {}, "Code"),
                el("th", {}, "Discount Offer"),
                el("th", {}, "Target Plans"),
                el("th", {}, "Expiry"),
                el("th", {}, "Status"),
                el("th", {}, "Source"),
                el("th", {}, "Actions"),
              ])),
              el("tbody", {}, voucherRows),
            ])
          : el("div", { class: "empty-state" }, "No promo vouchers created yet."),
      ]),
    ])
  );

  return wrap;
}
