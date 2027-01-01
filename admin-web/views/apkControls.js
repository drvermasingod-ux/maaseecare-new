import { el, makeToggleRow } from "../dom.js";

const JOURNEYS = [
  { code: "PREGNANT", label: "I'm Pregnant (₹399)" },
  { code: "CONCEIVE", label: "Trying to Conceive (₹299)" },
  { code: "IVF_IUI", label: "IUI / IVF Treatment (₹499)" },
  { code: "POSTPARTUM", label: "Postpartum & Baby (₹349)" },
];

const GATEWAYS = ["YOUPI", "RAZORPAY", "CASHFREE", "MOBIKWIK", "UPI"];

export function renderApkControlView(ctx) {
  const { state, apiFetch, showToast, reloadData } = ctx;
  const canDistribute = ctx.hasPerm("apk_distribution");
  const canFeatures = ctx.hasPerm("control_apk_features");
  const canPayments = ctx.hasPerm("manage_payments");

  const cfg = JSON.parse(JSON.stringify(state.apkConfig || {}));
  let selectedJourney = "PREGNANT";

  const wrap = el("div", { style: { display: "flex", flexDirection: "column", gap: "18px" } });

  // 1. APK Access, Maintenance Lock & Distribution Link
  if (canDistribute) {
    const modeSelect = el("select", {}, [
      el("option", { value: "OPEN" }, "OPEN — Normal APK Access"),
      el("option", { value: "MAINTENANCE_LOCK" }, "MAINTENANCE_LOCK — Pause APK Access With Notice"),
      el("option", { value: "FORCE_UPDATE" }, "FORCE_UPDATE — Require Latest APK Version"),
    ]);
    modeSelect.value = cfg.apkAccess?.accessMode || "OPEN";
    modeSelect.onchange = () => { cfg.apkAccess.accessMode = modeSelect.value; };

    const verNameInput = el("input", { type: "text", value: cfg.apkAccess?.latestVersionName || "1.0.0", placeholder: "1.0.0" });
    verNameInput.oninput = () => { cfg.apkAccess.latestVersionName = verNameInput.value; };

    const verCodeInput = el("input", { type: "number", value: cfg.apkAccess?.latestVersionCode || 1, min: 1 });
    verCodeInput.oninput = () => { cfg.apkAccess.latestVersionCode = Number(verCodeInput.value || 1); };

    const minCodeInput = el("input", { type: "number", value: cfg.apkAccess?.minSupportedVersionCode || 1, min: 1 });
    minCodeInput.oninput = () => { cfg.apkAccess.minSupportedVersionCode = Number(minCodeInput.value || 1); };

    const apkUrlInput = el("input", {
      type: "url",
      value: cfg.apkAccess?.apkDownloadUrl || "",
      placeholder: "https://releases.maaseecare.app/maaseecare-latest.apk",
    });
    apkUrlInput.oninput = () => { cfg.apkAccess.apkDownloadUrl = apkUrlInput.value; };

    const shaInput = el("input", {
      type: "text",
      value: cfg.apkAccess?.sha256Checksum || "",
      placeholder: "Optional APK SHA-256 verification digest",
    });
    shaInput.oninput = () => { cfg.apkAccess.sha256Checksum = shaInput.value; };

    const apkDownloadToggle = makeToggleRow({
      title: "Public Website APK Download Live",
      subtitle: "Turn OFF to hide APK download link & display 'Coming Soon' on the public website",
      checked: cfg.apkAccess?.apkDownloadEnabled !== false,
      onChange: (v) => { cfg.apkAccess.apkDownloadEnabled = v; },
    });

    const comingSoonInput = el("input", {
      type: "text",
      value: cfg.apkAccess?.comingSoonMessage || "Coming Soon — Official Maa See Care Android APK release is being prepared.",
      placeholder: "Coming Soon message shown when download is paused",
    });
    comingSoonInput.oninput = () => { cfg.apkAccess.comingSoonMessage = comingSoonInput.value; };

    const maintTitleInput = el("input", { type: "text", value: cfg.apkAccess?.maintenanceTitle || "Scheduled Care Upgrade" });
    maintTitleInput.oninput = () => { cfg.apkAccess.maintenanceTitle = maintTitleInput.value; };

    const maintMsgInput = el("textarea", { rows: 2 }, cfg.apkAccess?.maintenanceMessage || "");
    maintMsgInput.value = cfg.apkAccess?.maintenanceMessage || "";
    maintMsgInput.oninput = () => { cfg.apkAccess.maintenanceMessage = maintMsgInput.value; };

    const dlUrl = cfg.apkAccess?.apkDownloadUrl || "";
    const dlEnabled = cfg.apkAccess?.apkDownloadEnabled !== false;
    wrap.appendChild(
      el("div", { class: "card card-3d" }, [
        el("div", { class: "card-header" }, [
          el("div", {}, [
            el("h3", { class: "card-title" }, "APK Access, Release & Maintenance Control"),
            el("p", { class: "card-sub" }, "Control who can access the Android APK, toggle Public Website Download (Live vs Coming Soon), enforce updates, or enable emergency maintenance lock."),
          ]),
          el("div", { class: "btn-row" }, [
            dlUrl && dlEnabled
              ? el("a", { class: "btn btn-success btn-sm", href: dlUrl, target: "_blank", rel: "noopener noreferrer" }, "Download Live APK")
              : el("span", { class: "badge badge-warning" }, "Coming Soon Mode"),
            el("button", {
              class: "btn btn-primary btn-sm",
              onclick: async () => {
                try {
                  await apiFetch("/api/admin/apk-config", { method: "PUT", body: JSON.stringify({ apkAccess: cfg.apkAccess }) });
                  showToast("APK Access & Distribution saved!", "success");
                  await reloadData();
                } catch (err) {
                  showToast(err.message, "error");
                }
              },
            }, "Save APK Access"),
          ]),
        ]),
        apkDownloadToggle,
        el("div", { class: "form-grid", style: { marginTop: "10px" } }, [
          el("div", { class: "field" }, [el("label", {}, "Global APK Access Mode"), modeSelect]),
          el("div", { class: "field" }, [el("label", {}, "Direct APK Download URL (HTTPS)"), apkUrlInput]),
          el("div", { class: "field" }, [el("label", {}, "Latest Version Name"), verNameInput]),
          el("div", { class: "field" }, [el("label", {}, "Latest Version Code / Min Supported"), el("div", { class: "form-grid" }, [verCodeInput, minCodeInput])]),
          el("div", { class: "field" }, [el("label", {}, "Maintenance Banner Title"), maintTitleInput]),
          el("div", { class: "field" }, [el("label", {}, "APK SHA-256 Checksum"), shaInput]),
        ]),
        el("div", { class: "field" }, [el("label", {}, "Coming Soon Message (When Public Download is OFF)"), comingSoonInput]),
        el("div", { class: "field" }, [el("label", {}, "Maintenance / Lock Notice Shown in APK"), maintMsgInput]),
      ])
    );

    // 1B. Cloud APK Build, Website Deploy & Direct R2 Upload
    const dep = state.deployStatus || {};
    const buildVerIn = el("input", { type: "text", value: cfg.apkAccess?.latestVersionName || "1.0.1", placeholder: "1.0.1" });
    const buildCodeIn = el("input", { type: "number", value: (Number(cfg.apkAccess?.latestVersionCode || 1) + 1), min: 1 });
    const buildNotesIn = el("input", { type: "text", value: "Updated features & fixes", placeholder: "Release notes for this APK..." });
    const apkFileInput = el("input", { type: "file", accept: ".apk,application/vnd.android.package-archive", style: { display: "none" } });
    apkFileInput.onchange = async () => {
      const f = apkFileInput.files?.[0];
      if (!f) return;
      try {
        showToast(`Uploading ${f.name} to Cloudflare R2...`, "info");
        const ver = encodeURIComponent(buildVerIn.value.trim() || "1.0.1");
        const resp = await fetch(`${ctx.apiBase}/api/admin/apk/upload?version=${ver}`, {
          method: "POST",
          headers: {
            Authorization: `Bearer ${ctx.token}`,
            "Content-Type": "application/vnd.android.package-archive",
          },
          body: await f.arrayBuffer(),
        });
        const json = await resp.json().catch(() => ({}));
        if (!resp.ok || !json.ok) throw new Error(json.error || `Upload failed (${resp.status})`);
        showToast(`APK v${json.versionName} live on R2 (${json.downloadUrl})!`, "success");
        await reloadData();
      } catch (err) {
        showToast(err.message, "error");
      }
    };

    const runsList = Array.isArray(dep.apkRuns) ? dep.apkRuns : [];
    wrap.appendChild(
      el("div", { class: "card card-3d" }, [
        el("div", { class: "card-header" }, [
          el("div", {}, [
            el("h3", { class: "card-title" }, "Cloud Build, Deploy & Generate New APK (GitHub Actions → R2)"),
            el("p", { class: "card-sub" }, "Build a signed Android APK directly in the cloud without any laptop download, and auto-release it to Cloudflare R2."),
          ]),
          el("div", { class: "btn-row" }, [
            el("span", { class: `badge ${dep.githubConfigured ? "badge-success" : "badge-warning"}` },
              dep.githubConfigured ? `GitHub Connected (${dep.githubRepo})` : "Add GITHUB_DISPATCH_TOKEN & GITHUB_REPO"
            ),
            el("span", { class: `badge ${dep.r2Bound ? "badge-success" : "badge-muted"}` }, dep.r2Bound ? "R2 Ready" : "R2 Not Bound"),
          ]),
        ]),
        el("div", { class: "form-grid" }, [
          el("div", { class: "field" }, [el("label", {}, "New APK Version Name"), buildVerIn]),
          el("div", { class: "field" }, [el("label", {}, "Version Code"), buildCodeIn]),
          el("div", { class: "field" }, [el("label", {}, "Release Notes"), buildNotesIn]),
        ]),
        el("div", { class: "btn-row", style: { marginTop: "10px", flexWrap: "wrap" } }, [
          el("button", {
            class: "btn btn-primary",
            onclick: async () => {
              try {
                const res = await apiFetch("/api/admin/deploy/trigger-apk", {
                  method: "POST",
                  body: JSON.stringify({
                    versionName: buildVerIn.value.trim() || "1.0.1",
                    versionCode: buildCodeIn.value,
                    releaseNotes: buildNotesIn.value.trim(),
                  }),
                });
                showToast(res.message || "APK cloud build triggered!", "success");
                await reloadData();
              } catch (err) {
                showToast(err.message, "error");
              }
            },
          }, "Build & Release New APK"),
          el("button", {
            class: "btn btn-secondary",
            onclick: async () => {
              try {
                const res = await apiFetch("/api/admin/deploy/trigger-web", { method: "POST" });
                showToast(res.message || "Website deploy triggered!", "success");
                await reloadData();
              } catch (err) {
                showToast(err.message, "error");
              }
            },
          }, "Deploy Website & API"),
          apkFileInput,
          el("button", { class: "btn btn-secondary", onclick: () => apkFileInput.click() }, "Upload .apk Manually to R2"),
        ]),
        dep.latestApk
          ? el("div", { style: { fontSize: "12px", color: "var(--text-muted)", marginTop: "10px" } },
              `Latest R2 Release: v${dep.latestApk.versionName} • Uploaded ${dep.latestApk.uploadedAt || ""} • SHA256: ${String(dep.latestApk.sha256Hex || "").slice(0, 16)}…`
            )
          : null,
        runsList.length
          ? el("div", { style: { marginTop: "10px", display: "flex", flexDirection: "column", gap: "6px" } }, [
              el("strong", { style: { fontSize: "12.5px" } }, "Recent Cloud APK Build Runs"),
              ...runsList.map((r) => el("div", { class: "review-qa", style: { display: "flex", justifyContent: "space-between", alignItems: "center", gap: "8px" } }, [
                el("span", {}, `${r.displayTitle || "APK Build"} • ${r.status}${r.conclusion ? ` (${r.conclusion})` : ""}`),
                r.htmlUrl ? el("a", { href: r.htmlUrl, target: "_blank", rel: "noopener noreferrer", style: { fontSize: "12px" } }, "View Logs →") : null,
              ])),
            ])
          : null,
      ])
    );
  }

  // 2. APK Master Feature Switches + 4 Independent Journeys + Gemini AI Governance
  if (canFeatures) {
    const journeyTabsHost = el("div", { class: "chip-row", style: { marginBottom: "12px" } });
    const journeyControlsHost = el("div");

    function drawJourneyControls() {
      while (journeyControlsHost.firstChild) journeyControlsHost.removeChild(journeyControlsHost.firstChild);
      const jc = cfg.aiGovernance.journeyConfigs[selectedJourney];

      journeyControlsHost.appendChild(makeToggleRow({
        title: `Enable ${selectedJourney} Section`,
        subtitle: "Master availability for this journey tab & voice companion",
        checked: jc.enabled,
        onChange: (v) => { jc.enabled = v; },
      }));
      journeyControlsHost.appendChild(makeToggleRow({
        title: "AI Voice Assistant & TTS",
        subtitle: "Allow Gemini conversational check-ins & audio replies",
        checked: jc.voiceEnabled,
        onChange: (v) => { jc.voiceEnabled = v; },
      }));
      journeyControlsHost.appendChild(makeToggleRow({
        title: "Medical Report OCR Analysis",
        subtitle: "Allow uploading lab reports & ultrasound summaries",
        checked: jc.ocrEnabled,
        onChange: (v) => { jc.ocrEnabled = v; },
      }));
      journeyControlsHost.appendChild(makeToggleRow({
        title: "Daily Reminders & Medicine Alarms",
        subtitle: "Allow scheduling check-ins and care alerts",
        checked: jc.remindersEnabled,
        onChange: (v) => { jc.remindersEnabled = v; },
      }));
      journeyControlsHost.appendChild(makeToggleRow({
        title: "Require Paid Active Membership",
        subtitle: "Lock AI assistant behind active section plan or bundle",
        checked: jc.requireActiveMembership,
        onChange: (v) => { jc.requireActiveMembership = v; },
      }));

      const strictSel = el("select", {}, [
        el("option", { value: "STRICT_CLINICAL_GUARD" }, "Strict Clinical Guard (Recommended)"),
        el("option", { value: "BALANCED_CARE" }, "Balanced Guidance + Safety Rules"),
      ]);
      strictSel.value = jc.safetyStrictness || "STRICT_CLINICAL_GUARD";
      strictSel.onchange = () => { jc.safetyStrictness = strictSel.value; };

      const personaSel = el("select", {}, [
        el("option", { value: "WARM_NURTURING" }, "Warm & Nurturing"),
        el("option", { value: "CALM_CLINICAL" }, "Calm & Structured"),
        el("option", { value: "SIMPLE_RURAL" }, "Simple Everyday Hindi/English"),
      ]);
      personaSel.value = jc.personaStyle || "WARM_NURTURING";
      personaSel.onchange = () => { jc.personaStyle = personaSel.value; };

      journeyControlsHost.appendChild(el("div", { class: "form-grid", style: { marginTop: "10px" } }, [
        el("div", { class: "field" }, [el("label", {}, "Safety Rule Strictness"), strictSel]),
        el("div", { class: "field" }, [el("label", {}, "Assistant Persona Tone"), personaSel]),
      ]));
    }

    JOURNEYS.forEach((j) => {
      const chip = el("button", {
        class: `chip ${selectedJourney === j.code ? "active" : ""}`,
        onclick: () => {
          selectedJourney = j.code;
          journeyTabsHost.querySelectorAll(".chip").forEach((n) => n.classList.remove("active"));
          chip.classList.add("active");
          drawJourneyControls();
        },
      }, j.label);
      journeyTabsHost.appendChild(chip);
    });
    drawJourneyControls();

    const primaryModelSel = el("select", {}, [
      el("option", { value: "gemini-4-hydrogen" }, "Gemini 4 Hydrogen (Clinical Reasoning)"),
      el("option", { value: "gemini-3.8-flash" }, "Gemini 3.8 Flash (Balanced Multimodal)"),
      el("option", { value: "gemini-3.5-flash-lite" }, "Gemini 3.5 Flash Lite (Fast & Low Latency)"),
    ]);
    primaryModelSel.value = cfg.aiGovernance?.primaryModelId || "gemini-4-hydrogen";
    primaryModelSel.onchange = () => { cfg.aiGovernance.primaryModelId = primaryModelSel.value; };

    const fallbackModelSel = el("select", {}, [
      el("option", { value: "gemini-3.5-flash-lite" }, "Gemini 3.5 Flash Lite"),
      el("option", { value: "gemini-3.8-flash" }, "Gemini 3.8 Flash"),
      el("option", { value: "gemini-4-hydrogen" }, "Gemini 4 Hydrogen"),
    ]);
    fallbackModelSel.value = cfg.aiGovernance?.fallbackModelId || "gemini-3.5-flash-lite";
    fallbackModelSel.onchange = () => { cfg.aiGovernance.fallbackModelId = fallbackModelSel.value; };

    const memInput = el("input", { type: "number", min: 0, max: 30, value: cfg.aiGovernance?.maxMemoryItemsInPrompt ?? 12 });
    memInput.oninput = () => { cfg.aiGovernance.maxMemoryItemsInPrompt = Number(memInput.value || 12); };

    wrap.appendChild(
      el("div", { class: "split-grid" }, [
        el("div", { class: "card card-3d" }, [
          el("div", { class: "card-header" }, [
            el("div", {}, [
              el("h3", { class: "card-title" }, "Master APK Functions & AI Models"),
              el("p", { class: "card-sub" }, "Global switches synced immediately to every Maa See Care APK."),
            ]),
          ]),
          makeToggleRow({
            title: "Global AI Baby Voice Assistant",
            checked: cfg.featureControls?.aiVoiceEnabled,
            onChange: (v) => { cfg.featureControls.aiVoiceEnabled = v; },
          }),
          makeToggleRow({
            title: "Global Medical Report OCR",
            checked: cfg.featureControls?.ocrReportsEnabled,
            onChange: (v) => { cfg.featureControls.ocrReportsEnabled = v; },
          }),
          makeToggleRow({
            title: "Global Care & Medicine Reminders",
            checked: cfg.featureControls?.remindersEnabled,
            onChange: (v) => { cfg.featureControls.remindersEnabled = v; },
          }),
          makeToggleRow({
            title: "Partner / Husband Sharing Module",
            checked: cfg.featureControls?.partnerSharingEnabled,
            onChange: (v) => { cfg.featureControls.partnerSharingEnabled = v; },
          }),
          makeToggleRow({
            title: "Cry Observation Guide Preview",
            checked: cfg.featureControls?.cryObservationPreviewEnabled,
            onChange: (v) => { cfg.featureControls.cryObservationPreviewEnabled = v; },
          }),
          el("div", { class: "form-grid", style: { marginTop: "10px" } }, [
            el("div", { class: "field" }, [el("label", {}, "Primary Gemini Model"), primaryModelSel]),
            el("div", { class: "field" }, [el("label", {}, "Fallback Model"), fallbackModelSel]),
          ]),
          el("div", { class: "field" }, [el("label", {}, "Max Memory Items in Prompt (0–30)"), memInput]),
        ]),

        el("div", { class: "card card-3d" }, [
          el("div", { class: "card-header" }, [
            el("div", {}, [
              el("h3", { class: "card-title" }, "4-Section Journey Remote Controls"),
              el("p", { class: "card-sub" }, "Configure Pregnancy, Conceive, IVF/IUI & Postpartum rules independently."),
            ]),
            el("button", {
              class: "btn btn-primary btn-sm",
              onclick: async () => {
                try {
                  await apiFetch("/api/admin/apk-config", {
                    method: "PUT",
                    body: JSON.stringify({
                      featureControls: cfg.featureControls,
                      aiGovernance: cfg.aiGovernance,
                    }),
                  });
                  showToast("All APK features & 4-journey rules synced!", "success");
                  await reloadData();
                } catch (err) {
                  showToast(err.message, "error");
                }
              },
            }, "Publish Feature Controls"),
          ]),
          journeyTabsHost,
          journeyControlsHost,
        ]),
      ])
    );
  }

  // 3. Payment Gateways & Dynamic Vouchers
  if (canPayments) {
    const enabledSet = new Set(cfg.paymentConfig?.enabledGateways || GATEWAYS);
    const primarySel = el("select", {}, GATEWAYS.map((g) => el("option", { value: g }, g)));
    primarySel.value = cfg.paymentConfig?.primaryGateway || "YOUPI";
    primarySel.onchange = () => { cfg.paymentConfig.primaryGateway = primarySel.value; };

    const upiInput = el("input", { type: "text", value: cfg.paymentConfig?.fallbackUpiVpa || "", placeholder: "clinic@icici" });
    upiInput.oninput = () => { cfg.paymentConfig.fallbackUpiVpa = upiInput.value; };

    const gwChips = el("div", { class: "chip-row", style: { marginBottom: "12px" } });
    GATEWAYS.forEach((gw) => {
      const ready = state.apkSecrets?.[gw];
      const chip = el("button", {
        class: `chip ${enabledSet.has(gw) ? "active" : ""}`,
        onclick: () => {
          if (enabledSet.has(gw) && enabledSet.size > 1) enabledSet.delete(gw);
          else enabledSet.add(gw);
          chip.classList.toggle("active", enabledSet.has(gw));
          cfg.paymentConfig.enabledGateways = Array.from(enabledSet);
        },
      }, ready ? `${gw} (ready)` : gw);
      gwChips.appendChild(chip);
    });

    // Dynamic Voucher Builder
    const vCodeIn = el("input", { type: "text", placeholder: "E.g. MAA50" });
    const vTypeSel = el("select", {}, [
      el("option", { value: "PERCENT" }, "Percent Discount (%)"),
      el("option", { value: "FLAT_INR" }, "Flat ₹ Off"),
    ]);
    const vValIn = el("input", { type: "number", value: 25, min: 1 });
    const livePlans = Array.isArray(state.plans) && state.plans.length
      ? state.plans
      : [
          { id: "PREGNANT_CARE", title: "Pregnant Care", amountInr: 399 },
          { id: "CONCEIVE_CARE", title: "Conceive Care", amountInr: 299 },
          { id: "IVF_CARE", title: "IVF Care", amountInr: 499 },
          { id: "POSTPARTUM_CARE", title: "Postpartum Care", amountInr: 349 },
          { id: "ALL_JOURNEYS_BUNDLE", title: "Annual Bundle", amountInr: 1299 },
        ];
    const vPlanSel = el("select", {}, [
      el("option", { value: "ALL" }, "All Plans"),
      ...livePlans.map((p) => el("option", { value: p.id }, `${p.title} (₹${p.amountInr})`)),
    ]);

    const voucherTableBody = el("tbody");
    (state.vouchers || []).forEach((v) => {
      voucherTableBody.appendChild(
        el("tr", {}, [
          el("td", {}, el("strong", {}, v.code)),
          el("td", {}, v.type === "PERCENT" ? `${v.value}% OFF` : `₹${v.value} OFF`),
          el("td", {}, (v.plans || ["ALL"]).join(", ")),
          el("td", {}, el("span", { class: `badge ${v.active !== false ? "badge-success" : "badge-muted"}` }, v.active !== false ? "Active (1-use)" : "Paused")),
          el("td", {}, el("span", { class: "badge badge-accent" }, v.source || "ADMIN")),
          el("td", {}, v.source === "ADMIN_PORTAL"
            ? el("button", {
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
              }, "Delete")
            : el("span", { style: { fontSize: "12px", color: "var(--text-muted)" } }, "CF Secret")),
        ])
      );
    });

    wrap.appendChild(
      el("div", { class: "split-grid" }, [
        el("div", { class: "card card-3d" }, [
          el("div", { class: "card-header" }, [
            el("div", {}, [
              el("h3", { class: "card-title" }, "Payment Gateways Control"),
              el("p", { class: "card-sub" }, "Toggle Youpi PG, Razorpay, Cashfree, MobiKwik & Direct UPI for the APK."),
            ]),
            el("button", {
              class: "btn btn-primary btn-sm",
              onclick: async () => {
                try {
                  await apiFetch("/api/admin/apk-config", { method: "PUT", body: JSON.stringify({ paymentConfig: cfg.paymentConfig }) });
                  showToast("Payment gateways updated!", "success");
                  await reloadData();
                } catch (err) {
                  showToast(err.message, "error");
                }
              },
            }, "Save Gateways"),
          ]),
          el("label", { style: { fontSize: "12px", fontWeight: "700", color: "var(--text-muted)", display: "block", marginBottom: "8px" } }, "Active Gateways (marked Ready = secret set in Cloudflare)"),
          gwChips,
          el("div", { class: "form-grid" }, [
            el("div", { class: "field" }, [el("label", {}, "Primary Gateway"), primarySel]),
            el("div", { class: "field" }, [el("label", {}, "Direct UPI VPA"), upiInput]),
          ]),
        ]),

        el("div", { class: "card card-3d" }, [
          el("div", { class: "card-header" }, [
            el("div", {}, [
              el("h3", { class: "card-title" }, "Single-Use Promo Vouchers"),
              el("p", { class: "card-sub" }, "Each coupon code is enforced 1 time per client account on Cloudflare."),
            ]),
          ]),
          el("div", { class: "form-grid" }, [
            el("div", { class: "field" }, [el("label", {}, "Coupon Code"), vCodeIn]),
            el("div", { class: "field" }, [el("label", {}, "Discount Type"), vTypeSel]),
            el("div", { class: "field" }, [el("label", {}, "Value (% or ₹)"), vValIn]),
            el("div", { class: "field" }, [el("label", {}, "Valid Plan"), vPlanSel]),
          ]),
          el("button", {
            class: "btn btn-primary btn-sm",
            style: { marginBottom: "12px" },
            onclick: async () => {
              try {
                await apiFetch("/api/admin/vouchers", {
                  method: "POST",
                  body: JSON.stringify({
                    code: vCodeIn.value,
                    type: vTypeSel.value,
                    value: Number(vValIn.value || 10),
                    plans: [vPlanSel.value],
                    active: true,
                  }),
                });
                showToast("Promo voucher published!", "success");
                await reloadData();
              } catch (err) {
                showToast(err.message, "error");
              }
            },
          }, "Create / Update Voucher"),
          el("div", { class: "table-wrap" }, [
            (state.vouchers || []).length
              ? el("table", {}, [
                  el("thead", {}, el("tr", {}, [
                    el("th", {}, "Code"),
                    el("th", {}, "Offer"),
                    el("th", {}, "Plan"),
                    el("th", {}, "Status"),
                    el("th", {}, "Source"),
                    el("th", {}, "Action"),
                  ])),
                  voucherTableBody,
                ])
              : el("div", { class: "empty-state" }, "No promo vouchers created yet."),
          ]),
        ]),
      ])
    );
  }

  // 4. 7-Day Free Trial & Baby Voice Reminders Configuration
  if (canFeatures || canPayments) {
    if (!cfg.freeTrialConfig || typeof cfg.freeTrialConfig !== "object") {
      cfg.freeTrialConfig = {
        enabled: true,
        durationDays: 7,
        reminderDaysLeft: [3, 2, 1],
        voicePitchBaby: 1.25,
        allowAutoTrialOnSignup: true,
        babyReminderTemplateHi:
          "Mama, humara free trial khatam hone wala hai — sirf {days} din baki hain! Aap Papa ko bolkar recharge karva lo, jisse hum aur bahut saari baatein karein aur main aapki care karti rahoon.",
        babyReminderTemplateEn:
          "Mama, our free trial has only {days} day(s) left! Please ask Papa to recharge soon so we can keep talking and growing together.",
      };
    }

    const ft = cfg.freeTrialConfig;
    const durationIn = el("input", { type: "number", min: 1, max: 60, value: ft.durationDays ?? 7 });
    durationIn.oninput = () => { ft.durationDays = Number(durationIn.value || 7); };

    const reminderDaysIn = el("input", {
      type: "text",
      value: Array.isArray(ft.reminderDaysLeft) ? ft.reminderDaysLeft.join(",") : "3,2,1",
      placeholder: "3,2,1",
    });
    reminderDaysIn.oninput = () => {
      ft.reminderDaysLeft = reminderDaysIn.value
        .split(",")
        .map((s) => Number(s.trim()))
        .filter((n) => Number.isFinite(n) && n >= 1);
    };

    const pitchIn = el("input", {
      type: "number",
      step: "0.05",
      min: "1.0",
      max: "1.5",
      value: ft.voicePitchBaby ?? 1.25,
    });
    pitchIn.oninput = () => { ft.voicePitchBaby = Number(pitchIn.value || 1.25); };

    const hiTemplateIn = el("textarea", { rows: 2 });
    hiTemplateIn.value = ft.babyReminderTemplateHi || "";
    hiTemplateIn.oninput = () => { ft.babyReminderTemplateHi = hiTemplateIn.value; };

    const enTemplateIn = el("textarea", { rows: 2 });
    enTemplateIn.value = ft.babyReminderTemplateEn || "";
    enTemplateIn.oninput = () => { ft.babyReminderTemplateEn = enTemplateIn.value; };

    wrap.appendChild(
      el("div", { class: "card card-3d" }, [
        el("div", { class: "card-header" }, [
          el("div", {}, [
            el("h3", { class: "card-title" }, "7-Day Free Trial & Baby Voice Reminders"),
            el("p", { class: "card-sub" }, "Server-anchored free trial (cannot reset on reinstall) with sweet baby voice reminders on final days ({days}) and conversational plan selection."),
          ]),
          el("button", {
            class: "btn btn-primary btn-sm",
            onclick: async () => {
              try {
                await apiFetch("/api/admin/apk-config", {
                  method: "PUT",
                  body: JSON.stringify({ freeTrialConfig: ft }),
                });
                showToast("Free Trial & Baby Voice settings saved!", "success");
                await reloadData();
              } catch (err) {
                showToast(err.message, "error");
              }
            },
          }, "Save Free Trial Settings"),
        ]),
        makeToggleRow({
          title: "Enable Free Trial Program",
          subtitle: "Grant new users a timed free trial anchored securely to their account UID",
          checked: ft.enabled !== false,
          onChange: (v) => { ft.enabled = v; },
        }),
        makeToggleRow({
          title: "Auto-Start Trial on First Sign-In",
          subtitle: "Automatically begin countdown when a new Mama signs in for the first time",
          checked: ft.allowAutoTrialOnSignup !== false,
          onChange: (v) => { ft.allowAutoTrialOnSignup = v; },
        }),
        makeToggleRow({
          title: "Quiet Hours Protection (No Night Alarms/Voice)",
          subtitle: "Pause baby voice reminders & notifications during sleep hours (default 9 PM – 8 AM)",
          checked: ft.quietHoursEnabled !== false,
          onChange: (v) => { ft.quietHoursEnabled = v; },
        }),
        el("div", { class: "form-grid", style: { marginTop: "10px" } }, [
          el("div", { class: "field" }, [el("label", {}, "Trial Duration (Days)"), durationIn]),
          el("div", { class: "field" }, [el("label", {}, "Baby Reminder Days Left (CSV)"), reminderDaysIn]),
          el("div", { class: "field" }, [el("label", {}, "Baby Voice Pitch (1.0 – 1.5)"), pitchIn]),
          el("div", { class: "field" }, [
            el("label", {}, "Quiet Hours Start (0–23h)"),
            (() => {
              const i = el("input", { type: "number", min: 0, max: 23, value: ft.quietHoursStartHour ?? 21 });
              i.oninput = () => { ft.quietHoursStartHour = Number(i.value ?? 21); };
              return i;
            })(),
          ]),
          el("div", { class: "field" }, [
            el("label", {}, "Quiet Hours End (0–23h)"),
            (() => {
              const i = el("input", { type: "number", min: 0, max: 23, value: ft.quietHoursEndHour ?? 8 });
              i.oninput = () => { ft.quietHoursEndHour = Number(i.value ?? 8); };
              return i;
            })(),
          ]),
        ]),
        el("div", { class: "field" }, [el("label", {}, "Hindi / Hinglish Baby Reminder Template (use {days})"), hiTemplateIn]),
        el("div", { class: "field" }, [el("label", {}, "English Baby Reminder Template (use {days})"), enTemplateIn]),
      ])
    );

    // Live Trial Conversion Funnel Analytics Card
    const funnelBody = el("div", { style: { fontSize: "13px", color: "var(--text-muted)" } }, "Loading conversion analytics...");
    async function loadTrialFunnel() {
      try {
        const res = await apiFetch("/api/admin/trial-analytics");
        const a = res?.analytics || {};
        const r = res?.rates || {};
        while (funnelBody.firstChild) funnelBody.removeChild(funnelBody.firstChild);
        const statTile = (label, value, sub = "") =>
          el("div", { style: { padding: "12px", borderRadius: "12px", background: "var(--surface-2, rgba(91,70,198,0.06))", border: "1px solid var(--border, rgba(91,70,198,0.14))" } }, [
            el("div", { style: { fontSize: "11px", color: "var(--text-muted)", fontWeight: "700" } }, label),
            el("div", { style: { fontSize: "20px", fontWeight: "800", marginTop: "4px", color: "var(--text, #1f1635)" } }, String(value)),
            sub ? el("div", { style: { fontSize: "11px", color: "var(--text-muted)", marginTop: "2px" } }, sub) : null,
          ]);
        funnelBody.appendChild(
          el("div", { class: "form-grid" }, [
            statTile("Trials Started", a.trialsStarted || 0, `Overall Conv: ${r.overallRatePct || 0}%`),
            statTile("Total Conversions", a.conversionsTotal || 0, `Direct Trial: ${a.conversionsDirectTrial || 0}`),
            statTile("Day 3 Reminder", `${a.remindersSpokenDay3 || 0} spoken`, `Conv: ${a.conversionsFromDay3 || 0} (${r.day3RatePct || 0}%)`),
            statTile("Day 2 Reminder", `${a.remindersSpokenDay2 || 0} spoken`, `Conv: ${a.conversionsFromDay2 || 0} (${r.day2RatePct || 0}%)`),
            statTile("Day 1 Reminder", `${a.remindersSpokenDay1 || 0} spoken`, `Conv: ${a.conversionsFromDay1 || 0} (${r.day1RatePct || 0}%)`),
            statTile("Expired Reminder", `${a.remindersSpokenExpired || 0} spoken`, `Conv: ${a.conversionsFromExpired || 0} (${r.expiredRatePct || 0}%)`),
            statTile("Papa WhatsApp Shares", a.papaWhatsappShares || 0),
            statTile("Voice Coupons Applied", a.voiceCouponApplied || 0),
            statTile("Abuse Reuses Locked", a.abuseBlockedReuses || 0, "Same device/phone blocked"),
          ])
        );
      } catch (err) {
        funnelBody.textContent = err.message || "Analytics unavailable.";
      }
    }
    loadTrialFunnel();

    wrap.appendChild(
      el("div", { class: "card card-3d" }, [
        el("div", { class: "card-header" }, [
          el("div", {}, [
            el("h3", { class: "card-title" }, "Free Trial & Baby Voice Conversion Funnel"),
            el("p", { class: "card-sub" }, "Live conversion tracking for Day 3 vs Day 2 vs Day 1 reminders, Papa WhatsApp shares, voice coupons & anti-abuse locks."),
          ]),
          el("button", { class: "btn btn-sm", onclick: loadTrialFunnel }, "Refresh Stats"),
        ]),
        funnelBody,
      ])
    );
  }

  // 4. Client Refer & Earn Wallet Program + Mandatory T&C Rules Sheet
  if (canPayments || canFeatures) {
    const referBody = el("div", { style: { fontSize: "13px", color: "var(--text-muted)" } }, "Loading Refer & Earn settings...");
    let referCfg = {
      enabled: false,
      rewardMode: "PER_REFERRAL",
      rewardPerReferralInr: 50,
      requiredReferralsForMilestone: 5,
      milestoneDiscountInr: 200,
      freePlanId: "PREGNANT_CARE",
      minPlanAmountToEarnInr: 299,
      minPlanAmountToRedeemInr: 299,
      maxWalletUsePerOrderInr: 0,
      eligibleRoles: ["MOTHER", "HUSBAND", "FAMILY_MEMBER"],
      requirePaidActivation: true,
      termsTextHi: "",
      termsTextEn: "",
    };

    function openReferEarnTermsModal(draft, onSaved) {
      const overlay = el("div", {
        style: {
          position: "fixed", inset: "0", zIndex: "9999",
          background: "rgba(18, 12, 34, 0.62)",
          display: "flex", alignItems: "center", justifyContent: "center",
          padding: "16px", overflowY: "auto",
        },
      });
      const working = JSON.parse(JSON.stringify(draft));
      working.eligibleRoles = Array.isArray(working.eligibleRoles) ? [...working.eligibleRoles] : ["MOTHER"];

      const modeSel = el("select", {}, [
        el("option", { value: "PER_REFERRAL" }, "Per Referral Credit (e.g. ₹50 each)"),
        el("option", { value: "MILESTONE_DISCOUNT" }, "Milestone Wallet Bonus (e.g. ₹200 after 5 referrals)"),
        el("option", { value: "MILESTONE_FREE_PLAN" }, "Milestone Free Plan (1 free plan after X referrals)"),
      ]);
      modeSel.value = working.rewardMode || "PER_REFERRAL";
      modeSel.onchange = () => { working.rewardMode = modeSel.value; };

      const perRefIn = el("input", { type: "number", min: 0, max: 5000, value: working.rewardPerReferralInr ?? 50 });
      perRefIn.oninput = () => { working.rewardPerReferralInr = Number(perRefIn.value || 0); };

      const reqRefIn = el("input", { type: "number", min: 1, max: 100, value: working.requiredReferralsForMilestone ?? 5 });
      reqRefIn.oninput = () => { working.requiredReferralsForMilestone = Number(reqRefIn.value || 5); };

      const milestoneIn = el("input", { type: "number", min: 0, max: 10000, value: working.milestoneDiscountInr ?? 200 });
      milestoneIn.oninput = () => { working.milestoneDiscountInr = Number(milestoneIn.value || 0); };

      const freePlanIn = el("select", {}, [
        el("option", { value: "CONCEIVE_CARE" }, "CONCEIVE_CARE (₹299)"),
        el("option", { value: "POSTPARTUM_CARE" }, "POSTPARTUM_CARE (₹349)"),
        el("option", { value: "PREGNANT_CARE" }, "PREGNANT_CARE (₹399)"),
        el("option", { value: "IVF_CARE" }, "IVF_CARE (₹499)"),
        el("option", { value: "COUPLE_SHARE_PLAN" }, "COUPLE_SHARE_PLAN (₹499)"),
      ]);
      freePlanIn.value = working.freePlanId || "PREGNANT_CARE";
      freePlanIn.onchange = () => { working.freePlanId = freePlanIn.value; };

      const minEarnIn = el("input", { type: "number", min: 0, value: working.minPlanAmountToEarnInr ?? 299 });
      minEarnIn.oninput = () => { working.minPlanAmountToEarnInr = Number(minEarnIn.value || 0); };

      const minRedeemIn = el("input", { type: "number", min: 0, value: working.minPlanAmountToRedeemInr ?? 299 });
      minRedeemIn.oninput = () => { working.minPlanAmountToRedeemInr = Number(minRedeemIn.value || 0); };

      const maxUseIn = el("input", { type: "number", min: 0, value: working.maxWalletUsePerOrderInr ?? 0 });
      maxUseIn.oninput = () => { working.maxWalletUsePerOrderInr = Number(maxUseIn.value || 0); };

      const friendWelcomeIn = el("input", { type: "number", min: 0, max: 2000, value: working.friendWelcomeDiscountInr ?? 50 });
      friendWelcomeIn.oninput = () => { working.friendWelcomeDiscountInr = Number(friendWelcomeIn.value || 0); };

      const streakCountIn = el("input", { type: "number", min: 0, max: 50, value: working.streakTargetCount ?? 3 });
      streakCountIn.oninput = () => { working.streakTargetCount = Number(streakCountIn.value || 0); };

      const streakBonusIn = el("input", { type: "number", min: 0, max: 5000, value: working.streakBonusInr ?? 75 });
      streakBonusIn.oninput = () => { working.streakBonusInr = Number(streakBonusIn.value || 0); };

      const makeRoleCheck = (roleId, label) => {
        const cb = el("input", { type: "checkbox" });
        cb.checked = working.eligibleRoles.includes(roleId);
        cb.onchange = () => {
          if (cb.checked) {
            if (!working.eligibleRoles.includes(roleId)) working.eligibleRoles.push(roleId);
          } else {
            working.eligibleRoles = working.eligibleRoles.filter((r) => r !== roleId);
          }
        };
        return el("label", { style: { display: "inline-flex", alignItems: "center", gap: "6px", marginRight: "14px", fontWeight: "600" } }, [cb, label]);
      };

      const paidToggle = makeToggleRow({
        title: "Require Paid Plan Activation",
        subtitle: "Credit rewards only after referred friend completes payment >= min earn amount",
        checked: working.requirePaidActivation !== false,
        onChange: (v) => { working.requirePaidActivation = v; },
      });

      const termsHiIn = el("textarea", { rows: 3 });
      termsHiIn.value = working.termsTextHi || "";
      termsHiIn.oninput = () => { working.termsTextHi = termsHiIn.value; };

      const termsEnIn = el("textarea", { rows: 3 });
      termsEnIn.value = working.termsTextEn || "";
      termsEnIn.oninput = () => { working.termsTextEn = termsEnIn.value; };

      const modal = el("div", {
        class: "card card-3d",
        style: { maxWidth: "680px", width: "100%", maxHeight: "90vh", overflowY: "auto", background: "var(--surface, #fff)", padding: "20px" },
      }, [
        el("div", { class: "card-header" }, [
          el("div", {}, [
            el("h3", { class: "card-title" }, "Refer & Earn — Terms, Conditions & Rules"),
            el("p", { class: "card-sub" }, "Set eligible roles (Mother, Husband, Family Members), reward mode, minimum plan amount & client-facing T&C before enabling."),
          ]),
          el("button", { class: "btn btn-sm", onclick: () => overlay.remove() }, "Close"),
        ]),
        el("div", { class: "form-grid" }, [
          el("div", { class: "field" }, [el("label", {}, "Reward Mode"), modeSel]),
          el("div", { class: "field" }, [el("label", {}, "Per Referral Wallet Credit (₹)"), perRefIn]),
          el("div", { class: "field" }, [el("label", {}, "Referrals Needed for Milestone"), reqRefIn]),
          el("div", { class: "field" }, [el("label", {}, "Milestone Wallet Bonus (₹)"), milestoneIn]),
          el("div", { class: "field" }, [el("label", {}, "Milestone Free Plan"), freePlanIn]),
          el("div", { class: "field" }, [el("label", {}, "Min Plan Price to Earn (₹)"), minEarnIn]),
          el("div", { class: "field" }, [el("label", {}, "Min Plan Price to Redeem (₹)"), minRedeemIn]),
          el("div", { class: "field" }, [el("label", {}, "Max Wallet Use / Order (0 = Full)"), maxUseIn]),
          el("div", { class: "field" }, [el("label", {}, "Friend Welcome Discount (₹)"), friendWelcomeIn]),
          el("div", { class: "field" }, [el("label", {}, "Streak Target (Every X Referrals, 0=Off)"), streakCountIn]),
          el("div", { class: "field" }, [el("label", {}, "Streak Surprise Bonus (₹)"), streakBonusIn]),
        ]),
        el("div", { class: "field", style: { marginTop: "8px" } }, [
          el("label", {}, "Who Can Refer & Earn?"),
          el("div", { style: { display: "flex", flexWrap: "wrap", padding: "6px 0" } }, [
            makeRoleCheck("MOTHER", "Mother (Primary Client)"),
            makeRoleCheck("HUSBAND", "Husband / Partner"),
            makeRoleCheck("FAMILY_MEMBER", "Family Circle Members"),
          ]),
        ]),
        paidToggle,
        el("div", { class: "field", style: { marginTop: "8px" } }, [el("label", {}, "Terms & Conditions (Hindi / Client App)"), termsHiIn]),
        el("div", { class: "field" }, [el("label", {}, "Terms & Conditions (English / Client App)"), termsEnIn]),
        el("div", { class: "btn-row", style: { justifyContent: "flex-end", marginTop: "14px" } }, [
          el("button", { class: "btn", onclick: () => overlay.remove() }, "Cancel"),
          el("button", {
            class: "btn btn-primary",
            onclick: async () => {
              try {
                const payload = { ...working, eligibleRoles: working.eligibleRoles.length ? working.eligibleRoles : ["MOTHER"] };
                await apiFetch("/api/admin/refer-earn-config", { method: "PUT", body: JSON.stringify(payload) });
                showToast(payload.enabled ? "Refer & Earn ENABLED with T&C!" : "Refer & Earn rules saved!", "success");
                overlay.remove();
                await onSaved();
              } catch (err) {
                showToast(err.message, "error");
              }
            },
          }, working.enabled ? "Accept T&C & Enable Program" : "Save Rules & T&C"),
        ]),
      ]);
      overlay.appendChild(modal);
      document.body.appendChild(overlay);
    }

    async function loadReferEarn() {
      try {
        const res = await apiFetch("/api/admin/refer-earn-overview");
        referCfg = res?.config || referCfg;
        const st = res?.stats || {};
        const wallets = res?.wallets || [];
        while (referBody.firstChild) referBody.removeChild(referBody.firstChild);

        const masterToggle = makeToggleRow({
          title: "Enable Client Refer & Earn Wallet",
          subtitle: "Turning ON automatically opens the T&C & Rules sheet (Mother, Husband & Family eligibility, rewards & min plan prices).",
          checked: Boolean(referCfg.enabled),
          onChange: async (v) => {
            if (v) {
              openReferEarnTermsModal({ ...referCfg, enabled: true }, loadReferEarn);
            } else {
              try {
                await apiFetch("/api/admin/refer-earn-config", { method: "PUT", body: JSON.stringify({ ...referCfg, enabled: false }) });
                showToast("Refer & Earn paused for clients.", "success");
                await loadReferEarn();
              } catch (err) {
                showToast(err.message, "error");
              }
            }
          },
        });
        referBody.appendChild(masterToggle);

        const summary = el("div", { class: "form-grid", style: { marginTop: "10px" } }, [
          el("div", { style: { padding: "10px", borderRadius: "10px", background: "var(--surface-2, rgba(91,70,198,0.06))" } }, [
            el("div", { style: { fontSize: "11px", color: "var(--text-muted)", fontWeight: "700" } }, "Program Mode"),
            el("div", { style: { fontSize: "14px", fontWeight: "700", marginTop: "3px" } }, `${referCfg.rewardMode} (₹${referCfg.rewardPerReferralInr}/ref • ${referCfg.requiredReferralsForMilestone}→₹${referCfg.milestoneDiscountInr})`),
          ]),
          el("div", { style: { padding: "10px", borderRadius: "10px", background: "var(--surface-2, rgba(91,70,198,0.06))" } }, [
            el("div", { style: { fontSize: "11px", color: "var(--text-muted)", fontWeight: "700" } }, "Eligible Roles"),
            el("div", { style: { fontSize: "14px", fontWeight: "700", marginTop: "3px" } }, (referCfg.eligibleRoles || []).join(", ")),
          ]),
          el("div", { style: { padding: "10px", borderRadius: "10px", background: "var(--surface-2, rgba(91,70,198,0.06))" } }, [
            el("div", { style: { fontSize: "11px", color: "var(--text-muted)", fontWeight: "700" } }, "Signups / Qualified Referrals"),
            el("div", { style: { fontSize: "18px", fontWeight: "800", marginTop: "3px" } }, `${st.totalSignupsReferred || 0} / ${st.totalQualifiedReferrals || 0}`),
          ]),
          el("div", { style: { padding: "10px", borderRadius: "10px", background: "var(--surface-2, rgba(91,70,198,0.06))" } }, [
            el("div", { style: { fontSize: "11px", color: "var(--text-muted)", fontWeight: "700" } }, "Friend Bonus & Streak"),
            el("div", { style: { fontSize: "14px", fontWeight: "700", marginTop: "3px" } }, `Friend -₹${referCfg.friendWelcomeDiscountInr || 0} • Every ${referCfg.streakTargetCount || 0}→+₹${referCfg.streakBonusInr || 0}`),
          ]),
          el("div", { style: { padding: "10px", borderRadius: "10px", background: "var(--surface-2, rgba(91,70,198,0.06))" } }, [
            el("div", { style: { fontSize: "11px", color: "var(--text-muted)", fontWeight: "700" } }, "Total Earned / Redeemed (Streak)"),
            el("div", { style: { fontSize: "16px", fontWeight: "800", marginTop: "3px" } }, `₹${st.totalCreditedInr || 0} / ₹${st.totalRedeemedInr || 0} (₹${st.totalStreakBonusInr || 0})`),
          ]),
        ]);
        referBody.appendChild(summary);

        if (wallets.length > 0) {
          const table = el("table", { style: { width: "100%", marginTop: "12px", fontSize: "12px", borderCollapse: "collapse" } }, [
            el("thead", {}, [
              el("tr", {}, [
                el("th", { style: { textAlign: "left", padding: "6px" } }, "Invite Code (ID)"),
                el("th", { style: { textAlign: "left", padding: "6px" } }, "Member"),
                el("th", { style: { textAlign: "left", padding: "6px" } }, "Role / Badge"),
                el("th", { style: { textAlign: "right", padding: "6px" } }, "Referred (Signups/Paid)"),
                el("th", { style: { textAlign: "right", padding: "6px" } }, "Total Earned"),
                el("th", { style: { textAlign: "right", padding: "6px" } }, "Wallet Balance"),
              ]),
            ]),
            el("tbody", {}, wallets.slice(0, 25).map((w) =>
              el("tr", {}, [
                el("td", { style: { padding: "6px", fontWeight: "700" } }, w.code || w.accountId || "—"),
                el("td", { style: { padding: "6px" } }, w.fullName || w.email || w.uid),
                el("td", { style: { padding: "6px" } }, `${w.role}${w.badge?.titleEn ? ` • ${w.badge.titleEn}` : ""}`),
                el("td", { style: { padding: "6px", textAlign: "right" } }, `${w.totalSignupsReferred ?? w.qualifiedReferrals} / ${w.qualifiedReferrals}`),
                el("td", { style: { padding: "6px", textAlign: "right", fontWeight: "700", color: "var(--success, #16a34a)" } }, `₹${w.totalEarnedInr || 0}`),
                el("td", { style: { padding: "6px", textAlign: "right", fontWeight: "700" } }, `₹${w.walletBalanceInr || 0}`),
              ])
            )),
          ]);
          referBody.appendChild(table);
        }
      } catch (err) {
        referBody.textContent = err.message || "Refer & Earn overview unavailable.";
      }
    }
    loadReferEarn();

    wrap.appendChild(
      el("div", { class: "card card-3d" }, [
        el("div", { class: "card-header" }, [
          el("div", {}, [
            el("h3", { class: "card-title" }, "Client Refer & Earn Wallet (T&C & Rules)"),
            el("p", { class: "card-sub" }, "Let Mothers, Husbands & Family Circle members refer friends, earn wallet credits or free plans, and pay only the remaining amount at checkout."),
          ]),
          el("div", { class: "btn-row" }, [
            el("button", { class: "btn btn-sm", onclick: () => openReferEarnTermsModal(referCfg, loadReferEarn) }, "Edit Rules & T&C"),
            el("button", { class: "btn btn-sm", onclick: loadReferEarn }, "Refresh"),
          ]),
        ]),
        referBody,
      ])
    );
  }

  return wrap;
}

