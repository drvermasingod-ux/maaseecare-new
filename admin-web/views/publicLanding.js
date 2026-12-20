import { el, clearNode, formatCurrencyInr } from "../dom.js";

function planBadge(text, cls = "badge-muted") {
  return el("span", { class: `badge ${cls}` }, text);
}

export function renderPublicLanding({ root, remoteConfig, statusInfo, onOpenAdmin }) {
  clearNode(root);

  const apk = remoteConfig?.apkAccess || {};
  const banner = remoteConfig?.uiBanner || {};
  const plans = Array.isArray(remoteConfig?.plans) && remoteConfig.plans.length
    ? remoteConfig.plans.filter((p) => p.active !== false)
    : [];
  const features = remoteConfig?.features || {};

  const apkUrl = String(apk.apkDownloadUrl || "").trim();
  const safeApkHref = apkUrl && /^https?:\/\//i.test(apkUrl) ? apkUrl : "";
  const apkDownloadLive = apk.apkDownloadEnabled !== false && Boolean(safeApkHref);
  const comingSoonText = String(
    apk.comingSoonMessage ||
      "Coming Soon — Official Maa See Care Android APK release is being prepared for your clinic."
  ).trim();

  // Interactive Privacy, Terms & DPDP 2023 / Rules 2025 / May 2027 Modal
  let policyOverlay = null;
  let activePolicyTab = "DPDP";

  const POLICY_DOCS = {
    DPDP: {
      title: "DPDP Act 2023, DPDP Rules 2025 & May 13, 2027 Compliance",
      subtitle: "Version 2026.2 • Full Phase 1–3 Compliance Ready",
      items: [
        {
          h: "1. Phased Indian Law Timeline (Rules 2025 -> May 13, 2027)",
          b: "India's data privacy framework operates under the DPDP Act, 2023 and DPDP Rules, 2025: Phase 1 (Nov 2025: Data Protection Board), Phase 2 (Nov 2026: Consent Managers), and Phase 3 (May 13, 2027: mandatory full fiduciary obligations). Maa See Care already implements May 2027 Phase 3 mandates.",
        },
        {
          h: "2. Rule 3 Itemized Notice & Unbundled Consent (§5–6)",
          b: "Bilingual/regional consent notices (English, Hindi, Hinglish, Marathi, Bengali, Tamil) explain exact health data usage before collection. AI Voice Memory and Family/Husband Sharing are unbundled and withdrawable anytime.",
        },
        {
          h: "3. Rule 6 & Rule 7 Security Safeguards & 72h Breach Protocol",
          b: "All records are encrypted in transit (HTTPS/TLS + Cloudflare WAF + App Check) and isolated under per-user UID rules in Firestore and AES-256-GCM hardware Keystore locally. 1-year audit logs are maintained, and Rule 7 requires Data Protection Board & user notice within 72 hours of any breach.",
        },
        {
          h: "4. §9 & Rule 10 Newborn/Child Verifiable Guardian Consent",
          b: "Accounts strictly require 18+ adult verification. Newborn logs are entered only by verified parents/guardians with zero behavioral tracking or targeted ads.",
        },
        {
          h: "5. §11–13 & Rule 14 Data Portability, Erasure & 90-Day Grievance SLA",
          b: "Export all 9 health categories in JSON or permanently delete your account, cloud collections, local vault, and alarms anytime inside Settings. Grievance Officer / DPO: grievance@maaseecare.app (statutory resolution within 90 days).",
        },
      ],
    },
    PRIVACY: {
      title: "Privacy Policy — Maa See Care",
      subtitle: "Zero Ads • Zero Data Sale • Owner-Only Health Vault",
      items: [
        {
          h: "1. Purpose-Limited Maternal Data Collection",
          b: "We process only the identity, pregnancy/TTC/IVF/postpartum records, medication reminders, and lab summaries you voluntarily provide to power your companion & family care circle.",
        },
        {
          h: "2. Microphone & Report Photo Picker Privacy",
          b: "Voice input runs only when you tap Speak; raw voice audio is not stored permanently on servers. Report images/PDFs use Android's zero-permission Photo Picker without broad storage scanning.",
        },
        {
          h: "3. Zero Third-Party Advertising or Broker Sharing",
          b: "Maa See Care never sells, rents, or shares your personal or reproductive health records with ad networks or data brokers. Family sharing stays OFF until you invite a partner or elder.",
        },
      ],
    },
    TERMS: {
      title: "Terms & Conditions, Medical & PCPNDT Disclaimer",
      subtitle: "Educational Companion • Strictly Follows Indian Law",
      items: [
        {
          h: "1. Non-Diagnostic Medical Wellness Disclaimer",
          b: "Maa See Care is a digital care organizer & educational companion — not a hospital, diagnostic medical device, or prescription replacement. Always verify blurry OCR scans or critical symptoms with your OB/GYN, fertility specialist, or pediatrician. Call 108 / 112 in emergencies.",
        },
        {
          h: "2. Zero Tolerance for PCPNDT Act Violations",
          b: "In strict compliance with India's PCPNDT Act, 1994, Maa See Care automatically blocks any request seeking fetal sex determination or gender prediction.",
        },
        {
          h: "3. Subscription, Vouchers & Auto-Expiry",
          b: "Membership plans activate immediately upon verified gateway payment or valid single-use voucher/admin grant and expire automatically at the exact end date & time displayed in your account.",
        },
      ],
    },
  };

  function closePolicyModal() {
    if (policyOverlay && policyOverlay.parentNode) {
      policyOverlay.parentNode.removeChild(policyOverlay);
    }
    policyOverlay = null;
  }

  function renderPolicyModalBody(container) {
    clearNode(container);
    const doc = POLICY_DOCS[activePolicyTab] || POLICY_DOCS.DPDP;
    const tabsRow = el("div", { class: "chip-row", style: { marginBottom: "14px" } }, [
      el("button", {
        class: `chip ${activePolicyTab === "DPDP" ? "active" : ""}`,
        onclick: () => { activePolicyTab = "DPDP"; renderPolicyModalBody(container); },
      }, "DPDP Act & May 2027"),
      el("button", {
        class: `chip ${activePolicyTab === "PRIVACY" ? "active" : ""}`,
        onclick: () => { activePolicyTab = "PRIVACY"; renderPolicyModalBody(container); },
      }, "Privacy Policy"),
      el("button", {
        class: `chip ${activePolicyTab === "TERMS" ? "active" : ""}`,
        onclick: () => { activePolicyTab = "TERMS"; renderPolicyModalBody(container); },
      }, "Terms & PCPNDT"),
    ]);

    container.appendChild(
      el("div", { class: "card-header" }, [
        el("div", {}, [
          el("h3", { class: "card-title" }, doc.title),
          el("p", { class: "card-sub" }, doc.subtitle),
        ]),
        el("button", { class: "btn btn-secondary btn-sm", onclick: closePolicyModal }, "Close ✕"),
      ])
    );
    container.appendChild(tabsRow);
    doc.items.forEach((sec) => {
      container.appendChild(
        el("div", { class: "card", style: { marginBottom: "10px", padding: "12px 14px", background: "var(--surface-alt)" } }, [
          el("strong", { style: { display: "block", marginBottom: "4px", fontSize: "13.5px", color: "var(--accent-deep)" } }, sec.h),
          el("p", { style: { margin: 0, fontSize: "13px", lineHeight: "1.55", color: "var(--text)" } }, sec.b),
        ])
      );
    });
    container.appendChild(
      el("div", { style: { fontSize: "12px", color: "var(--text-muted)", marginTop: "8px" } },
        "Grievance Officer / DPO: grievance@maaseecare.app • Resolution SLA: Max 90 Days (DPDP Rule 14)"
      )
    );
  }

  function openPolicyModal(tabKey = "DPDP") {
    activePolicyTab = tabKey;
    closePolicyModal();
    const card = el("div", { class: "modal-card", style: { maxWidth: "680px" } });
    renderPolicyModalBody(card);
    policyOverlay = el("div", {
      class: "modal-host",
      onclick: (e) => { if (e.target === policyOverlay) closePolicyModal(); },
    }, [card]);
    document.body.appendChild(policyOverlay);
  }

  const topNav = el("header", { class: "public-nav" }, [
    el("div", { class: "public-brand" }, [
      el("div", { class: "brand-emblem-wrap" }, [
        el("img", { class: "brand-emblem-img", src: "/assets/maaseecare-emblem.png", alt: "Maa See Care" }),
      ]),
      el("div", {}, [
        el("strong", {}, "Maa See Care"),
        el("div", { style: { fontSize: "12px", color: "var(--text-muted)" } }, "4-Stage Maternal & Family Companion"),
      ]),
    ]),
    el("div", { class: "btn-row" }, [
      el("span", { class: "badge badge-success" }, "DPDP 2027 & Cyber-Shield Active"),
      apkDownloadLive
        ? el("a", {
            class: "btn btn-primary btn-sm",
            href: safeApkHref,
            target: "_blank",
            rel: "noopener noreferrer",
          }, `Download APK v${apk.latestVersionName || "1.0.0"}`)
        : el("a", { class: "btn btn-secondary btn-sm", href: "#apk-download" }, "APK: Coming Soon"),
      el("button", {
        class: "btn btn-secondary btn-sm",
        onclick: onOpenAdmin,
      }, "Admin & Staff Portal →"),
    ]),
  ]);

  const announcementBanner = banner?.enabled && banner?.title
    ? el("div", { class: "public-announcement" }, [
        el("div", { style: { display: "flex", alignItems: "center", gap: "10px", flexWrap: "wrap" } }, [
          banner.badge ? el("span", { class: "badge badge-accent" }, banner.badge) : null,
          el("strong", {}, banner.title),
          banner.subtitle ? el("span", { style: { color: "var(--text-muted)", fontSize: "13px" } }, banner.subtitle) : null,
        ]),
      ])
    : null;

  const kvNotice = statusInfo && statusInfo.kvBound === false
    ? el("div", { class: "kv-warning-banner" }, [
        el("strong", {}, "Cloudflare Storage Notice: "),
        el("span", {}, "AUTH_KV / PAYMENTS_KV namespaces are not bound yet — configure KV bindings in Cloudflare before production rollout."),
      ])
    : null;

  const heroSection = el("section", { class: "public-hero" }, [
    el("div", { class: "public-hero-copy" }, [
      el("span", { class: "restricted-badge" }, "BILINGUAL HINDI & ENGLISH • CLINICAL AI + FAMILY SYNC"),
      el("h1", {}, "Complete Care Across Fertility, IVF/IUI, Pregnancy & Postpartum"),
      el("p", {}, "Maa See Care combines voice-guided maternal guidance, lab report OCR & automatic stage detection, overdue medicine escalation alerts, and a synchronized Family Care Circle for husbands and elders."),
      el("div", { class: "btn-row", style: { marginTop: "18px" } }, [
        apkDownloadLive
          ? el("a", {
              class: "btn btn-primary",
              href: safeApkHref,
              target: "_blank",
              rel: "noopener noreferrer",
            }, `Download Official APK (v${apk.latestVersionName || "1.0.0"})`)
          : el("span", { class: "badge badge-warning", style: { padding: "10px 16px", fontSize: "13px" } }, "APK Coming Soon"),
        el("button", { class: "btn btn-secondary", onclick: onOpenAdmin }, "Clinic Staff & Admin Login"),
      ]),
      el("div", { class: "hero-pills", style: { marginTop: "18px" } }, [
        el("span", { class: "hero-pill" }, "Auto Report Stage Detector"),
        el("span", { class: "hero-pill" }, "Hindi Audio Elder Summary"),
        el("span", { class: "hero-pill" }, "Hospital Contraction & SOS Alerts"),
        el("span", { class: "hero-pill" }, "DPDP 2023 & May 2027 Compliant"),
      ]),
    ]),
    el("div", { class: "public-hero-visual" }, [
      el("img", { src: "/assets/maaseecare-logo.png", alt: "Maa See Care Official Logo" }),
      el("div", { style: { fontSize: "12px", color: "var(--text-muted)", marginTop: "10px", textAlign: "center" } },
        `Server Policy: ${apk.accessMode || "OPEN"} • Release v${apk.latestVersionName || "1.0.0"} (Code ${apk.latestVersionCode || 1})`
      ),
    ]),
  ]);

  const journeys = [
    {
      title: "1. Trying to Conceive (TTC)",
      badge: "Cycle & Ovulation",
      desc: "Fertile window tracking, folic/zinc lifestyle guidance, thyroid & AMH report OCR, plus supportive partner reminders without pressure.",
    },
    {
      title: "2. IVF / IUI Treatment",
      badge: "Precision Protocol",
      desc: "HCG trigger injection countdowns, follicle scan timeline, stimulation expense tracker, and urgent 15-min partner trigger verification.",
    },
    {
      title: "3. I'm Pregnant",
      badge: "Week 1–40 Care",
      desc: "Trimester milestones, live kick & contraction timer (6-min hospital alert), hospital bag sync with husband, and high-risk symptom escalation.",
    },
    {
      title: "4. Postpartum & Newborn",
      badge: "Mother & Baby",
      desc: "Breastfeeding, diaper & sleep logs, vaccination schedule, cry pattern observation guide, and recovery rest delegation for family.",
    },
  ];

  const journeysSection = el("section", { class: "card", style: { marginTop: "20px" } }, [
    el("div", { class: "card-head" }, [
      el("div", {}, [
        el("h3", {}, "4 Personalized Maternal Journeys + Smart Report Auto-Detect"),
        el("p", { style: { margin: "4px 0 0", fontSize: "13px", color: "var(--text-muted)" } },
          "Unsure which stage fits? Upload or scan any prescription/ultrasound report in the APK — AI automatically identifies your exact stage and explains it in Hindi & English."
        ),
      ]),
    ]),
    el("div", { class: "journey-cards-grid" }, journeys.map((j) =>
      el("div", { class: "card journey-mini-card", style: { marginBottom: 0 } }, [
        el("div", { style: { display: "flex", justifyContent: "space-between", alignItems: "center", gap: "8px", marginBottom: "8px" } }, [
          el("strong", {}, j.title),
          el("span", { class: "badge badge-accent" }, j.badge),
        ]),
        el("p", { style: { margin: 0, fontSize: "13px", color: "var(--text-muted)", lineHeight: "1.5" } }, j.desc),
      ])
    )),
  ]);

  const familyCircleSection = el("section", { class: "card", style: { marginTop: "20px" } }, [
    el("div", { class: "card-head" }, [
      el("div", {}, [
        el("h3", {}, "Husband & Family Care Circle (Live Sync + Hindi Elder Voice)"),
        el("p", { style: { margin: "4px 0 0", fontSize: "13px", color: "var(--text-muted)" } },
          features.partnerSharingEnabled === false
            ? "Family sharing is currently paused by clinic admin."
            : "Invite 1 partner (Husband) or up to 3 family members with granular privacy controls, hospital alerts, and Hindi voice playback for grandparents."
        ),
      ]),
      el("span", { class: "badge badge-accent" }, "Live 45s Alert Polling"),
    ]),
    el("div", { class: "split-grid" }, [
      el("div", { class: "card", style: { marginBottom: 0, background: "var(--surface-alt)" } }, [
        el("strong", {}, "What Husband Sees (Live Companion Mode)"),
        el("ul", { class: "plan-highlights-list", style: { marginTop: "8px" } }, [
          el("li", {}, "Real-time contraction hospital-ready alerts & instant SOS banners"),
          el("li", {}, "Overdue medicine / IVF trigger shot escalation reminders"),
          el("li", {}, "Shared hospital bag checklist, fertile window, or baby feed/diaper status"),
          el("li", {}, "1-tap encouragement notes synced straight to the mother's app"),
        ]),
      ]),
      el("div", { class: "card", style: { marginBottom: 0, background: "var(--surface-alt)" } }, [
        el("strong", {}, "Safe Privacy + Elder Accessibility"),
        el("ul", { class: "plan-highlights-list", style: { marginTop: "8px" } }, [
          el("li", {}, "Per-member toggles for Medical Reports, Expenses, and Personal Logs"),
          el("li", {}, "Dedicated Hindi voice summary button designed for parents & in-laws"),
          el("li", {}, "Instant revoke or pause anytime from the primary client's app"),
        ]),
      ]),
    ]),
  ]);

  const plansSection = el("section", { id: "plans-showcase", class: "card", style: { marginTop: "20px" } }, [
    el("div", { class: "card-head" }, [
      el("div", {}, [
        el("h3", {}, "Live Subscription Plans & Family Sharing Tiers"),
        el("p", { style: { margin: "4px 0 0", fontSize: "13px", color: "var(--text-muted)" } },
          "Synced live with our Admin Control Portal — redeem single-use promo vouchers or doctor referral discounts directly inside the APK checkout."
        ),
      ]),
      el("span", { class: "badge badge-success" }, `${plans.length} Active Plans`),
    ]),
    el("div", { class: "plans-grid" }, plans.map((p) => {
      const acc = p.access || {};
      const seatCount = Number(p.shareMemberLimit ?? 0);
      const pills = [
        planBadge(`${seatCount} Family Seat${seatCount === 1 ? "" : "s"}`, seatCount > 0 ? "badge-accent" : "badge-muted"),
        acc.aiVoice !== false ? planBadge("AI Voice", "badge-success") : null,
        acc.ocrReports !== false ? planBadge("OCR Reports", "badge-success") : null,
        acc.doctorPdfExport !== false ? planBadge("Doctor PDF", "badge-success") : null,
        acc.cryGuide ? planBadge("Cry Guide", "badge-accent") : null,
        acc.unlimitedAiChat ? planBadge("Unlimited AI", "badge-accent") : null,
      ].filter(Boolean);

      return el("div", { class: "card plan-catalog-card", style: { marginBottom: 0 } }, [
        el("div", { style: { display: "flex", justifyContent: "space-between", alignItems: "flex-start", gap: "8px" } }, [
          el("div", {}, [
            el("strong", { style: { fontSize: "15px" } }, p.title),
            el("div", { style: { fontSize: "12px", color: "var(--text-muted)", marginTop: "2px" } }, `${p.journeyScope} • ${p.durationDays} Days`),
          ]),
          el("span", { style: { fontSize: "20px", fontWeight: "800", color: "var(--accent)" } }, formatCurrencyInr(p.amountInr)),
        ]),
        p.tagline ? el("p", { style: { fontSize: "13px", color: "var(--text-muted)", margin: "8px 0" } }, p.tagline) : null,
        el("div", { class: "btn-row", style: { marginTop: "auto", paddingTop: "10px" } }, pills),
      ]);
    })),
  ]);

  const downloadSection = el("section", { id: "apk-download", class: "card", style: { marginTop: "20px" } }, [
    el("div", { class: "card-head" }, [
      el("div", {}, [
        el("h3", {}, "Official Android APK Release"),
        el("p", { style: { margin: "4px 0 0", fontSize: "13px", color: "var(--text-muted)" } },
          apkDownloadLive
            ? `Version ${apk.latestVersionName || "1.0.0"} (Build ${apk.latestVersionCode || 1}) • ${apk.releaseNotes || "Cloudflare WAF protected Android build with live Admin sync."}`
            : comingSoonText
        ),
      ]),
      apkDownloadLive
        ? el("a", {
            class: "btn btn-primary",
            href: safeApkHref,
            target: "_blank",
            rel: "noopener noreferrer",
          }, "Download Official APK")
        : el("span", { class: "badge badge-warning", style: { padding: "8px 14px", fontSize: "13px" } }, "Coming Soon"),
    ]),
  ]);

  root.appendChild(
    el("div", { class: "public-shell" }, [
      topNav,
      announcementBanner,
      kvNotice,
      heroSection,
      journeysSection,
      familyCircleSection,
      plansSection,
      downloadSection,
      el("footer", { class: "public-footer" }, [
        el("div", { style: { display: "flex", flexDirection: "column", gap: "4px" } }, [
          el("span", {}, "© Maa See Care • Educational & Companion Wellness Guidance (Non-Diagnostic)"),
          el("span", { style: { fontSize: "11.5px" } }, "Grievance Officer / DPO: grievance@maaseecare.app • DPDP Act 2023 & May 13, 2027 Phase 3 Compliant"),
        ]),
        el("div", { class: "btn-row" }, [
          el("button", { class: "btn btn-secondary btn-sm", onclick: () => openPolicyModal("PRIVACY") }, "Privacy Policy"),
          el("button", { class: "btn btn-secondary btn-sm", onclick: () => openPolicyModal("DPDP") }, "DPDP 2027 Notice"),
          el("button", { class: "btn btn-secondary btn-sm", onclick: () => openPolicyModal("TERMS") }, "Terms & PCPNDT"),
          el("button", { class: "btn btn-secondary btn-sm", onclick: onOpenAdmin }, "Staff & Admin Control Center →"),
        ]),
      ]),
    ])
  );
}
