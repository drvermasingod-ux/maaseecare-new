import { el, clearNode, formatCurrencyInr } from "../dom.js";
import { createScenePreviewSvg } from "../watermark3d.js";

const COPY = {
  en: {
    pcpndt: "PCPNDT compliant",
    livePill: "Live Cloudflare D1 + R2",
    loginBtn: "Login",
    heroTitleA: "Every Journey to Motherhood Deserves ",
    heroTitleB: "Care, Confidence & Support.",
    heroDesc:
      "From your first cycle to your baby's first steps — gentle, clinician-led guidance and a calm place to keep everything that matters.",
    exploreCta: "Explore Our Care →",
    downloadCta: "Download App",
    comingSoonCta: "APK Coming Soon",
    heroFinePrint:
      "Educational companion, not a medical device. Never predicts fetal sex and never replaces your qualified doctor's advice.",
    wombFrames: [
      { src: "/assets/hero-womb-1.jpg", caption: "Baby Playing & Kicking Gently Inside" },
      { src: "/assets/hero-womb-2.jpg", caption: "Baby Waving Tiny Hands Joyfully" },
      { src: "/assets/hero-womb-3.jpg", caption: "Happy Kicks, Giggles & Light Bubbles" },
    ],
    floatTopLabel: "WEEK 20 · DAY 3",
    floatTopTitle: "Halfway there — anomaly scan window",
    floatBotLabel: "NEXT REMINDER",
    floatBotTitle: "Glucose screening · 24–28 weeks",
    floatBotSub: "Discuss timing with your obstetrician",
    journeysKicker: "FOUR JOURNEYS, ONE COMPANION",
    journeysTitle: "Wherever you are today, we meet you there",
    journeysSub:
      "Each journey opens its own dashboard, onboarding and guidance track — and you can move between them as life changes.",
    alsoIncluded:
      "Also included: Maternal wellness — your health beyond pregnancy, with records, reports and wellness reminders.",
    stepsKicker: "HOW MAA SEE CARE WORKS",
    stepsTitle: "Four gentle steps to a calmer journey",
    pregKicker: "PREGNANCY TRACKING",
    pregTitle: "Week-accurate, illustration-matched, honest",
    pregSub:
      "Enter your last menstrual period once. Maa See Care calculates your current week and day, estimates your due date, and automatically shows the development illustration that matches your week.",
    fertKicker: "FERTILITY & TREATMENT MANAGEMENT",
    fertTitle: "From hopeful cycles to IUI and IVF, one clear timeline",
    fertSub:
      "The Trying-to-Conceive dashboard adapts to your stage — trying naturally, evaluation, treatment, IUI, IVF or post-treatment follow-up — and keeps every test, scan, medication and expense in one place.",
    bondKicker: "LIVING 3D MOTHER & BABY ART",
    bondTitle: "Every smile, toss & playful chase — alive in 3D",
    bondSub:
      "Inspired by the official Maa See Care emblem — gentle animated moments celebrating motherhood across every stage.",
    aiKicker: "INTELLIGENT COMPANIONS",
    aiTitle: "Assistance that knows its limits",
    aiSub:
      "Two bilingual companions designed for calm reassurance. Neither ever identifies or predicts fetal sex — strictly complying with India's PCPNDT Act.",
    plansKicker: "SIMPLE, TRANSPARENT PLANS",
    plansTitle: "Choose the care tier your family needs",
    plansSub: "Synced live from our Admin Portal — redeem referral wallet balance or single-use vouchers inside the app.",
    reviewsKicker: "CLIENT STORIES",
    reviewsTitle: "Stories we will earn, not invent",
    reviewsEmptyTitle: "No published testimonials yet",
    reviewsEmptySub:
      "Maa See Care does not fabricate client stories or ratings. Verified testimonials and consented ratings appear here automatically once real clients share them from the app.",
    reviewsEmptyPill: "Awaiting consented client stories",
    founderKicker: "A MESSAGE FROM OUR FOUNDER",
    downloadTitle: "Take Maa See Care with you",
    downloadSub: "Install the official Android app and keep your care journey close, private and in your control.",
  },
  hi: {
    pcpndt: "PCPNDT सुरक्षित",
    livePill: "लाइव Cloudflare D1 + R2",
    loginBtn: "लॉगिन",
    heroTitleA: "मातृत्व की हर यात्रा को मिले ",
    heroTitleB: "देखभाल, भरोसा और सच्चा साथ।",
    heroDesc:
      "पहले साइकिल से लेकर बच्चे के पहले कदम तक — डॉक्टरों की सलाह के अनुरूप, शांत और सुरक्षित हिंदी/इंग्लिश मार्गदर्शक।",
    exploreCta: "हमारी देखभाल देखें →",
    downloadCta: "ऐप डाउनलोड करें",
    comingSoonCta: "APK: जल्द आ रहा है",
    heroFinePrint:
      "यह एक शैक्षिक साथी ऐप है, मेडिकल डिवाइस नहीं। भ्रूण लिंग परीक्षण कभी नहीं करता और डॉक्टर की सलाह का विकल्प नहीं है।",
    wombFrames: [
      { src: "/assets/hero-womb-1.jpg", caption: "बेबी माँ के पेट में प्यार से खेल रहा है" },
      { src: "/assets/hero-womb-2.jpg", caption: "नन्हे हाथ हिलाकर मुस्कुरा रहा है बेबी" },
      { src: "/assets/hero-womb-3.jpg", caption: "खुशी से हाथ-पैर मारता हुआ नन्हा बेबी" },
    ],
    floatTopLabel: "सप्ताह 20 · दिन 3",
    floatTopTitle: "आधा सफ़र पूरा — एनॉमली स्कैन समय",
    floatBotLabel: "अगला रिमाइंडर",
    floatBotTitle: "शुगर जाँच · 24–28 सप्ताह",
    floatBotSub: "अपनी डॉक्टर से सही समय पूछें",
    journeysKicker: "चार यात्राएँ, एक सच्चा साथी",
    journeysTitle: "आप आज जहाँ भी हैं, हम आपके साथ हैं",
    journeysSub:
      "हर चरण का अपना अलग डैशबोर्ड, रिमाइंडर और गाइड है — जैसे जीवन आगे बढ़े, आप आसानी से स्विच कर सकती हैं।",
    alsoIncluded:
      "साथ ही शामिल: मैटरनल वेलनेस — गर्भावस्था के बाद भी आपकी रिपोर्ट, सेहत और रिमाइंडर का पूरा ख्याल।",
    stepsKicker: "MAA SEE CARE कैसे काम करता है",
    stepsTitle: "शांत और सुरक्षित सफ़र के चार आसान कदम",
    pregKicker: "प्रेगनेंसी ट्रैकिंग",
    pregTitle: "सप्ताह-दर-सप्ताह सही जानकारी और चित्र",
    pregSub:
      "सिर्फ एक बार LMP तारीख दर्ज करें। ऐप आपका सही सप्ताह, दिन और संभावित डिलीवरी तारीख निकालकर उसी के अनुरूप बेबी चित्र दिखाता है।",
    fertKicker: "फ़र्टिलिटी और IVF/IUI प्रबंधन",
    fertTitle: "उम्मीद से लेकर IUI और IVF तक एक स्पष्ट टाइमलाइन",
    fertSub:
      "प्राकृतिक प्रयास, जाँच, IUI या IVF — हर रिपोर्ट, इंजेक्शन, स्कैन और खर्च एक ही सुरक्षित जगह पर।",
    bondKicker: "3D माँ और बेबी एनीमेशन",
    bondTitle: "हर मुस्कान, उछाल और खिलखिलाती दौड़ — 3D में जीवंत",
    bondSub:
      "Maa See Care के असली लोगो से प्रेरित — माँ और बच्चे के अनमोल पलों को दर्शाते प्यारे 3D वॉटरमार्क।",
    aiKicker: "स्मार्ट केयर साथी",
    aiTitle: "समझदार सहायता, सुरक्षित सीमाओं के साथ",
    aiSub:
      "बोलकर सुनने वाला बेबी वॉइस असिस्टेंट और चैटबॉट। PCPNDT क़ानून का सख़्त पालन — लिंग भविष्यवाणी कभी नहीं।",
    plansKicker: "सरल और पारदर्शी प्लान",
    plansTitle: "अपने परिवार के अनुसार सही प्लान चुनें",
    plansSub: "एडमिन पोर्टल से लाइव सिंक — ऐप के अंदर रेफ़र वॉलेट या कूपन से तुरंत छूट पाएं।",
    reviewsKicker: "ग्राहक अनुभव",
    reviewsTitle: "सच्ची कहानियाँ जो हम दिल से कमाते हैं",
    reviewsEmptyTitle: "अभी कोई प्रकाशित रिव्यू नहीं है",
    reviewsEmptySub:
      "Maa See Care नकली रिव्यू या रेटिंग कभी नहीं बनाता। जैसे ही असली माताएँ ऐप से सहमति के साथ अनुभव साझा करेंगी, वे यहाँ अपने आप दिखेंगे।",
    reviewsEmptyPill: "सच्चे अनुभवों की प्रतीक्षा",
    founderKicker: "फाउंडर का संदेश",
    downloadTitle: "Maa See Care को अपने साथ रखें",
    downloadSub: "आधिकारिक Android ऐप डाउनलोड करें और अपनी केयर जर्नी को सुरक्षित व निजी रखें।",
  },
};

const POLICY_DOCS = {
  DPDP: {
    title: "DPDP Act 2023, DPDP Rules 2025 & May 13, 2027 Compliance",
    subtitle: "Cloudflare D1 + R2 • Full Phase 1–3 Privacy Ready",
    items: [
      {
        h: "1. Phased Indian Law Compliance (Rules 2025 → May 2027)",
        b: "Maa See Care implements itemized bilingual consent notices, unbundled AI & Family Sharing consent, and full May 13, 2027 fiduciary readiness.",
      },
      {
        h: "2. Per-User Isolated D1 + R2 Health Vault",
        b: "All medical reports, images and account data are isolated strictly per user UID with HTTPS/TLS, Cloudflare WAF, signed tokens, and zero third-party ad tracking.",
      },
      {
        h: "3. Data Portability, Erasure & 90-Day Grievance SLA",
        b: "Clients may export their health records or permanently erase account data, R2 files, and published reviews anytime. DPO: grievance@maaseecare.app",
      },
    ],
  },
  PRIVACY: {
    title: "Privacy Policy — Maa See Care",
    subtitle: "Zero Ads • Zero Data Sale • Owner-Only Health Records",
    items: [
      {
        h: "1. Purpose-Limited Maternal Data",
        b: "Only voluntarily entered cycle, pregnancy, IVF/IUI, newborn, and review records are processed. Public reviews never expose email, phone, or Account ID.",
      },
      {
        h: "2. Zero-Permission Photo Picker & Voice Privacy",
        b: "Review and report photos use Android's zero-permission Photo Picker. Microphone activates only when tapped by the user.",
      },
    ],
  },
  TERMS: {
    title: "Terms & Conditions, Medical & PCPNDT Disclaimer",
    subtitle: "Educational Companion • Strictly Compliant With Indian Law",
    items: [
      {
        h: "1. Non-Diagnostic Companion",
        b: "Maa See Care never replaces qualified OB/GYN, fertility specialist, or pediatrician advice. Call 108 / 112 in emergencies.",
      },
      {
        h: "2. Zero Tolerance for PCPNDT Violations",
        b: "Any request asking for fetal sex determination or gender prediction is strictly blocked in compliance with India's PCPNDT Act, 1994.",
      },
    ],
  },
};

export function renderPublicLanding({ root, remoteConfig, statusInfo, reviewsData, onOpenAdmin }) {
  clearNode(root);

  let activeLang = "en";
  let activeFrame = 0;
  let drawerOpen = false;
  let carouselTimer = null;
  let policyOverlay = null;
  let activePolicyTab = "DPDP";

  const apk = remoteConfig?.apkAccess || {};
  const banner = remoteConfig?.uiBanner || {};
  const plans = Array.isArray(remoteConfig?.plans) && remoteConfig.plans.length
    ? remoteConfig.plans.filter((p) => p.active !== false)
    : [];

  const apkUrl = String(apk.apkDownloadUrl || "").trim();
  const safeApkHref = apkUrl && /^https?:\/\//i.test(apkUrl) ? apkUrl : "";
  const apkDownloadLive = apk.apkDownloadEnabled !== false && Boolean(safeApkHref);
  const comingSoonText = String(
    apk.comingSoonMessage ||
      "Coming Soon — Official Maa See Care Android APK release is being prepared."
  ).trim();

  function closePolicyModal() {
    if (policyOverlay && policyOverlay.parentNode) policyOverlay.parentNode.removeChild(policyOverlay);
    policyOverlay = null;
  }

  function renderPolicyModalBody(container) {
    clearNode(container);
    const doc = POLICY_DOCS[activePolicyTab] || POLICY_DOCS.DPDP;
    container.appendChild(
      el("div", { class: "card-header" }, [
        el("div", {}, [
          el("h3", { class: "card-title" }, doc.title),
          el("p", { class: "card-sub" }, doc.subtitle),
        ]),
        el("button", { class: "btn btn-secondary btn-sm", onclick: closePolicyModal }, "Close ✕"),
      ])
    );
    container.appendChild(
      el("div", { class: "chip-row", style: { marginBottom: "14px" } }, [
        el("button", { class: `chip ${activePolicyTab === "DPDP" ? "active" : ""}`, onclick: () => { activePolicyTab = "DPDP"; renderPolicyModalBody(container); } }, "DPDP Act & May 2027"),
        el("button", { class: `chip ${activePolicyTab === "PRIVACY" ? "active" : ""}`, onclick: () => { activePolicyTab = "PRIVACY"; renderPolicyModalBody(container); } }, "Privacy Policy"),
        el("button", { class: `chip ${activePolicyTab === "TERMS" ? "active" : ""}`, onclick: () => { activePolicyTab = "TERMS"; renderPolicyModalBody(container); } }, "Terms & PCPNDT"),
      ])
    );
    doc.items.forEach((sec) => {
      container.appendChild(
        el("div", { style: { marginBottom: "10px", padding: "12px 14px", borderRadius: "14px", background: "#fdf4f7", border: "1px solid #eadde6" } }, [
          el("strong", { style: { display: "block", marginBottom: "4px", color: "#2d0e29", fontSize: "13.5px" } }, sec.h),
          el("p", { style: { margin: 0, fontSize: "13px", lineHeight: "1.55", color: "#5c4557" } }, sec.b),
        ])
      );
    });
  }

  function openPolicyModal(tabKey = "DPDP") {
    activePolicyTab = tabKey;
    closePolicyModal();
    const card = el("div", { class: "modal-card", style: { maxWidth: "660px", background: "#fff", color: "#2a1026" } });
    renderPolicyModalBody(card);
    policyOverlay = el("div", {
      class: "modal-host",
      onclick: (e) => { if (e.target === policyOverlay) closePolicyModal(); },
    }, [card]);
    document.body.appendChild(policyOverlay);
  }

  function cleanupTimer() {
    if (carouselTimer) {
      clearInterval(carouselTimer);
      carouselTimer = null;
    }
  }

  function renderPage() {
    cleanupTimer();
    clearNode(root);
    const t = COPY[activeLang];

    // 1. Sticky Header
    let drawerNode = null;
    const toggleDrawer = () => {
      drawerOpen = !drawerOpen;
      renderPage();
    };

    if (drawerOpen) {
      drawerNode = el("div", { class: "msc-drawer" }, [
        el("a", { href: "#journeys", onclick: () => { drawerOpen = false; } }, "4 Journeys"),
        el("a", { href: "#how-it-works", onclick: () => { drawerOpen = false; } }, "How It Works"),
        el("a", { href: "#pregnancy-tracking", onclick: () => { drawerOpen = false; } }, "Week Tracker"),
        el("a", { href: "#bond-3d", onclick: () => { drawerOpen = false; } }, "3D Mother & Baby"),
        el("a", { href: "#plans", onclick: () => { drawerOpen = false; } }, "Plans & Pricing"),
        el("a", { href: "#reviews", onclick: () => { drawerOpen = false; } }, "Client Stories"),
        el("a", { href: "#download", onclick: () => { drawerOpen = false; } }, "Download App"),
        el("button", { onclick: () => { drawerOpen = false; openPolicyModal("DPDP"); } }, "Privacy & DPDP 2027"),
        el("button", { style: { color: "#c82a5d" }, onclick: () => { drawerOpen = false; onOpenAdmin(); } }, "→ Admin / Staff Login"),
      ]);
    }

    const header = el("header", { class: "msc-header" }, [
      el("div", { class: "msc-header-inner" }, [
        el("button", { class: "msc-brand", onclick: () => window.scrollTo({ top: 0, behavior: "smooth" }) }, [
          el("span", { class: "msc-logo-badge" }, [
            el("img", { src: "/assets/maaseecare-emblem.png", alt: "Maa See Care" }),
          ]),
          el("span", { class: "msc-brand-name" }, "Maa See Care"),
        ]),
        el("nav", { class: "msc-nav-links" }, [
          el("a", { href: "#journeys" }, "Journeys"),
          el("a", { href: "#how-it-works" }, "How it works"),
          el("a", { href: "#bond-3d" }, "3D Art"),
          el("a", { href: "#plans" }, "Plans"),
          el("a", { href: "#reviews" }, "Reviews"),
        ]),
        el("div", { class: "msc-header-actions" }, [
          el("button", {
            class: "msc-lang-pill",
            onclick: () => { activeLang = activeLang === "en" ? "hi" : "en"; renderPage(); },
          }, activeLang === "en" ? "EN | हिं" : "हिं | EN"),
          el("button", { class: "msc-login-pill", onclick: onOpenAdmin }, `→ ${t.loginBtn}`),
          el("button", { class: "msc-menu-btn", "aria-label": "Menu", onclick: toggleDrawer }, drawerOpen ? "✕" : "☰"),
        ]),
      ]),
    ]);

    // Optional Admin Live Announcement
    const bannerBar = banner?.enabled && banner?.title
      ? el("div", { style: { background: "#fce6ed", borderBottom: "1px solid #f0c9d6", padding: "9px 18px", textAlign: "center", fontSize: "13px", color: "#2d0e29" } }, [
          banner.badge ? el("span", { class: "msc-pill msc-pill-rose", style: { marginRight: "8px" } }, banner.badge) : null,
          el("strong", {}, banner.title),
          banner.subtitle ? ` — ${banner.subtitle}` : "",
        ])
      : null;

    // 2. Hero Section with 3 Separate Animated Baby-in-Womb Frames
    const frameImgs = t.wombFrames.map((f, idx) =>
      el("img", {
        src: f.src,
        alt: f.caption,
        class: `msc-womb-frame ${idx === activeFrame ? "active" : ""}`,
      })
    );
    const captionNode = el("div", { class: "msc-stage-caption" }, t.wombFrames[activeFrame].caption);
    const dotBtns = t.wombFrames.map((f, idx) =>
      el("button", {
        class: `msc-dot ${idx === activeFrame ? "active" : ""}`,
        "aria-label": f.caption,
        onclick: () => setFrame(idx),
      })
    );

    function setFrame(idx) {
      activeFrame = idx % t.wombFrames.length;
      frameImgs.forEach((img, i) => img.classList.toggle("active", i === activeFrame));
      dotBtns.forEach((b, i) => b.classList.toggle("active", i === activeFrame));
      captionNode.textContent = t.wombFrames[activeFrame].caption;
    }

    const wombStage = el("div", { class: "msc-womb-stage" }, [
      ...frameImgs,
      el("div", { class: "msc-womb-glow" }),
      el("div", { class: "msc-carousel-dots" }, dotBtns),
    ]);

    const heroVisual = el("div", { class: "msc-hero-visual" }, [
      el("div", { style: { width: "100%", display: "flex", flexDirection: "column", alignItems: "center" } }, [
        wombStage,
        captionNode,
      ]),
      el("div", { class: "msc-float-card msc-float-top" }, [
        el("div", { class: "msc-float-label" }, t.floatTopLabel),
        el("div", { class: "msc-float-title" }, t.floatTopTitle),
        el("div", { class: "msc-progress-track" }, el("div", { class: "msc-progress-fill" })),
      ]),
      el("div", { class: "msc-float-card msc-float-bottom" }, [
        el("div", { class: "msc-float-label" }, `🔔 ${t.floatBotLabel}`),
        el("div", { class: "msc-float-title" }, t.floatBotTitle),
        el("div", { class: "msc-float-sub" }, t.floatBotSub),
      ]),
    ]);

    // Gentle 3D tilt tracking on hero stage
    heroVisual.addEventListener("pointermove", (e) => {
      if (e.pointerType === "touch") return;
      const rect = heroVisual.getBoundingClientRect();
      const px = (e.clientX - rect.left) / rect.width - 0.5;
      const py = (e.clientY - rect.top) / rect.height - 0.5;
      wombStage.style.transform = `perspective(1200px) rotateY(${(px * 10).toFixed(2)}deg) rotateX(${(-py * 8).toFixed(2)}deg)`;
    });
    heroVisual.addEventListener("pointerleave", () => {
      wombStage.style.transform = "";
    });

    carouselTimer = setInterval(() => {
      if (!document.body.contains(wombStage)) {
        cleanupTimer();
        return;
      }
      setFrame((activeFrame + 1) % t.wombFrames.length);
    }, 3600);

    const heroSection = el("section", { class: "msc-hero" }, [
      el("div", { class: "msc-container" }, [
        el("div", { class: "msc-hero-grid" }, [
          el("div", {}, [
            el("div", { class: "msc-hero-pills" }, [
              el("span", { class: "msc-pill msc-pill-mint" }, t.pcpndt),
              el("span", { class: "msc-pill msc-pill-blush" }, t.livePill),
            ]),
            el("h1", { class: "msc-hero-h1" }, [
              t.heroTitleA,
              el("span", { class: "accent" }, t.heroTitleB),
            ]),
            el("p", { class: "msc-hero-desc" }, t.heroDesc),
            el("div", { class: "msc-hero-cta" }, [
              el("a", { class: "msc-btn-rose", href: "#journeys" }, t.exploreCta),
              apkDownloadLive
                ? el("a", { class: "msc-btn-outline", href: safeApkHref, target: "_blank", rel: "noopener noreferrer" }, t.downloadCta)
                : el("a", { class: "msc-btn-outline", href: "#download" }, t.comingSoonCta),
            ]),
            el("p", { class: "msc-hero-note" }, t.heroFinePrint),
          ]),
          heroVisual,
        ]),
      ]),
    ]);

    // 3. Four Journeys 2×2 Cards
    const journeysData = [
      {
        img: "/assets/journey-pregnant.jpg",
        icon: "♡",
        title: activeLang === "hi" ? "मैं गर्भवती हूँ" : "I am pregnant",
        desc: activeLang === "hi"
          ? "पहले पॉज़िटिव टेस्ट से बच्चे के आगमन तक सप्ताह-दर-सप्ताह आपका सच्चा साथी।"
          : "A week-by-week companion from your first positive test to the day you meet your baby.",
        bullets: [
          "LMP onboarding & due-date estimate",
          "Age-matched development illustrations",
          "Appointments, warnings & self-care",
        ],
      },
      {
        img: "/assets/journey-ttc.jpg",
        icon: "🌱",
        title: activeLang === "hi" ? "गर्भधारण की कोशिश (TTC)" : "Trying to conceive",
        desc: activeLang === "hi"
          ? "प्राकृतिक कोशिश के लिए सही साइकिल और फ़र्टाइल-विंडो समझ और रिमाइंडर।"
          : "Cycle intelligence for natural trying — cycles, fertile-window education and treatment readiness.",
        bullets: [
          "Cycle & fertile-window tracking",
          "Ovulation education",
          "Medication, test & expense logs",
        ],
      },
      {
        img: "/assets/journey-ivf.jpg",
        icon: "🧪",
        title: activeLang === "hi" ? "IVF और IUI ट्रीटमेंट केयर" : "IVF & IUI treatment care",
        desc: activeLang === "hi"
          ? "स्टिम्युलेशन, रिट्रीवल, ट्रांसफ़र, टेस्ट और खर्चों का पूरा सुरक्षित डैशबोर्ड।"
          : "A complete treatment dashboard: stimulation, retrieval, embryology, transfer/FET, IUI, tests and expenses.",
        bullets: [
          "Stage-wise IVF & IUI timeline",
          "Medication & trigger reminders",
          "Embryology, reports & expense logs",
        ],
      },
      {
        img: "/assets/journey-postpartum.jpg",
        icon: "☺",
        title: activeLang === "hi" ? "पोस्टपार्टम माँ और नवजात" : "Postpartum mother & newborn",
        desc: activeLang === "hi"
          ? "माँ की रिकवरी, दूध पिलाना, नींद, विकास और टीकाकरण का कोमल साथ।"
          : "The fourth trimester, held gently: recovery, feeding, growth, sleep and immunisation.",
        bullets: [
          "Postpartum recovery guidance",
          "Feeding, growth & sleep records",
          "Vaccination reminders",
        ],
      },
    ];

    const journeysSection = el("section", { id: "journeys", class: "msc-section" }, [
      el("div", { class: "msc-container" }, [
        el("div", { class: "msc-section-center" }, [
          el("p", { class: "msc-kicker" }, t.journeysKicker),
          el("h2", { class: "msc-section-title" }, t.journeysTitle),
          el("p", { class: "msc-section-sub" }, t.journeysSub),
        ]),
        el("div", { class: "msc-journeys-grid" }, journeysData.map((j) =>
          el("article", { class: "msc-journey-card" }, [
            el("div", { class: "msc-journey-media" }, [
              el("img", { src: j.img, alt: j.title }),
              el("div", { class: "msc-journey-icon" }, j.icon),
            ]),
            el("div", { class: "msc-journey-body" }, [
              el("h3", {}, j.title),
              el("p", {}, j.desc),
              el("ul", { class: "msc-journey-list" }, j.bullets.map((b) => el("li", {}, b))),
              el("a", { class: "msc-journey-link", href: "#download" }, "Explore journey →"),
            ]),
          ])
        )),
        el("p", { class: "msc-extra-note" }, t.alsoIncluded),
      ]),
    ]);

    // 4. Dark Plum Band: 4 Gentle Steps
    const stepsData = [
      { num: "01", icon: "📋", title: "Choose your journey", desc: "Pick the path that matches today — pregnancy, trying to conceive, IVF/IUI, newborn care or wellness. Move between journeys anytime." },
      { num: "02", icon: "📅", title: "Complete gentle onboarding", desc: "Share only what you consent to share: dates, preferences, language and reminder settings. Everything stays editable in Settings." },
      { num: "03", icon: "📈", title: "Live personalised dashboard", desc: "Your week, cycle or recovery day is calculated automatically, with the right illustration, guidance and reminders for where you are." },
      { num: "04", icon: "🔔", title: "Never miss what matters", desc: "Appointment windows, medication times, vaccination dates and wellness check-ins arrive right inside your dashboard & alarms." },
    ];

    const howItWorksBand = el("section", { id: "how-it-works", class: "msc-dark-band" }, [
      el("div", { class: "msc-container" }, [
        el("p", { class: "msc-kicker" }, t.stepsKicker),
        el("h2", { class: "msc-section-title" }, t.stepsTitle),
        el("div", { class: "msc-steps-grid" }, stepsData.map((s) =>
          el("div", { class: "msc-step-card" }, [
            el("span", { class: "msc-step-num" }, s.num),
            el("div", { class: "msc-step-icon" }, s.icon),
            el("h4", {}, s.title),
            el("p", {}, s.desc),
          ])
        )),
      ]),
    ]);

    // 5. Pregnancy Tracking Spotlight
    const pregnancySpotlight = el("section", { id: "pregnancy-tracking", class: "msc-section" }, [
      el("div", { class: "msc-container" }, [
        el("div", { class: "msc-split" }, [
          el("div", { class: "msc-sphere-card" }, [
            el("img", { src: "/assets/womb-sphere.jpg", alt: "Peaceful baby in translucent womb illustration" }),
            el("p", { class: "msc-sphere-caption" }, "Illustrative reference artwork — not a medical image. Illustration updates automatically with your pregnancy week."),
          ]),
          el("div", {}, [
            el("p", { class: "msc-kicker" }, t.pregKicker),
            el("h2", { class: "msc-section-title" }, t.pregTitle),
            el("p", { class: "msc-section-sub" }, t.pregSub),
            el("div", { class: "msc-check-stack" }, [
              el("div", { class: "msc-check-pill" }, "Current week & day with trimester context"),
              el("div", { class: "msc-check-pill" }, "Baby development, approximate length & weight reference"),
              el("div", { class: "msc-check-pill" }, "Mother's body changes, common symptoms and self-care"),
              el("div", { class: "msc-check-pill" }, "Nutrition, hydration, rest and safe-activity guidance"),
              el("div", { class: "msc-check-pill" }, "Appointment windows and warning signs that need a doctor"),
            ]),
            el("div", { style: { display: "flex", flexWrap: "wrap", gap: "8px" } }, [
              el("span", { class: "msc-pill msc-pill-amber" }, "Clinical guidance • review with doctor"),
              el("span", { class: "msc-pill msc-pill-mint" }, "Never predicts fetal sex"),
            ]),
          ]),
        ]),
      ]),
    ]);

    // 6. Fertility & Treatment Management Split
    const fertilitySpotlight = el("section", { class: "msc-section", style: { paddingTop: "12px" } }, [
      el("div", { class: "msc-container" }, [
        el("div", { class: "msc-split" }, [
          el("div", {}, [
            el("p", { class: "msc-kicker" }, t.fertKicker),
            el("h2", { class: "msc-section-title" }, t.fertTitle),
            el("p", { class: "msc-section-sub" }, t.fertSub),
            el("div", { class: "msc-check-grid-2" }, [
              el("div", { class: "msc-check-pill" }, "Menstrual cycle & symptom logging"),
              el("div", { class: "msc-check-pill" }, "Fertile-window estimate with clarity"),
              el("div", { class: "msc-check-pill" }, "Ovulation education (never a prediction)"),
              el("div", { class: "msc-check-pill" }, "IUI cycle milestones and clinic visits"),
              el("div", { class: "msc-check-pill" }, "IVF treatment stages and reminders"),
              el("div", { class: "msc-check-pill" }, "Prescription-based medication reminders"),
              el("div", { class: "msc-check-pill" }, "Blood test, ultrasound & expense logs"),
            ]),
            el("a", { class: "msc-pill msc-pill-rose", style: { padding: "10px 18px", fontSize: "13px", textDecoration: "none" }, href: "#download" }, "Learn about this journey →"),
          ]),
          el("div", { class: "msc-feature-photo" }, [
            el("img", { src: "/assets/journey-ttc.jpg", alt: "Couple holding pregnancy test warmly" }),
          ]),
        ]),
      ]),
    ]);

    // 7. 3D Animated Mother & Baby Bond Showcase (Requested expressly by User!)
    const bondSection = el("section", { id: "bond-3d", class: "msc-3d-bond-band" }, [
      el("div", { class: "msc-container" }, [
        el("div", { class: "msc-section-center", style: { marginBottom: "18px" } }, [
          el("p", { class: "msc-kicker" }, t.bondKicker),
          el("h2", { class: "msc-section-title" }, t.bondTitle),
          el("p", { class: "msc-section-sub" }, t.bondSub),
        ]),
        el("div", { class: "msc-bond-grid" }, [
          el("div", { class: "msc-bond-card" }, [
            el("div", { class: "msc-bond-stage" }, createScenePreviewSvg("feeding")),
            el("h4", {}, "Maa Baby ko Khila Rahi Hai"),
            el("p", {}, "Gentle nurturing, giggles & feeding care animation."),
          ]),
          el("div", { class: "msc-bond-card" }, [
            el("div", { class: "msc-bond-stage" }, createScenePreviewSvg("tossing")),
            el("h4", {}, "Maa Baby ko Upar Uchal Rahi Hai"),
            el("p", {}, "Laughing baby lifted high with joyful floating hearts."),
          ]),
          el("div", { class: "msc-bond-card" }, [
            el("div", { class: "msc-bond-stage" }, createScenePreviewSvg("chasing")),
            el("h4", {}, "Baby Aage, Maa Peeche Bhaag Rahi Hai"),
            el("p", {}, "Playful smiling chase inspired by our official logo."),
          ]),
        ]),
      ]),
    ]);

    // 8. Intelligent Companions
    const aiSection = el("section", { class: "msc-section" }, [
      el("div", { class: "msc-container" }, [
        el("div", { class: "msc-section-center" }, [
          el("p", { class: "msc-kicker" }, t.aiKicker),
          el("h2", { class: "msc-section-title" }, t.aiTitle),
          el("p", { class: "msc-section-sub" }, t.aiSub),
        ]),
        el("div", { class: "msc-ai-grid" }, [
          el("article", { class: "msc-ai-card" }, [
            el("div", { class: "msc-ai-icon rose" }, "🔊"),
            el("h3", {}, "AI Baby Voice Assistant"),
            el("p", {}, "A warm spoken companion that reads your week's highlights, reminders, and gentle care tips aloud in Hindi & English. The voice persona choice has nothing to do with your baby's sex."),
            el("div", { style: { display: "flex", flexWrap: "wrap", gap: "8px" } }, [
              el("span", { class: "msc-pill msc-pill-rose" }, "Native Hindi & English Voice"),
              el("span", { class: "msc-pill msc-pill-mint" }, "Persona choice = voice only"),
            ]),
          ]),
          el("article", { class: "msc-ai-card" }, [
            el("div", { class: "msc-ai-icon plum" }, "💬"),
            el("h3", {}, "AI Chatbot & Report OCR"),
            el("p", {}, "Ask questions about your week, fertile window, newborn care, or upload lab scans. Powered by Firebase AI Logic + App Check with strict doctor-escalation rules."),
            el("div", { style: { display: "flex", flexWrap: "wrap", gap: "8px" } }, [
              el("span", { class: "msc-pill msc-pill-blush" }, "Strict DPDP Privacy"),
              el("span", { class: "msc-pill msc-pill-rose" }, "Escalates symptoms to doctor"),
            ]),
          ]),
        ]),
      ]),
    ]);

    // 9. Live Subscription Plans
    const plansSection = plans.length
      ? el("section", { id: "plans", class: "msc-section", style: { paddingTop: "8px" } }, [
          el("div", { class: "msc-container" }, [
            el("div", { class: "msc-section-center" }, [
              el("p", { class: "msc-kicker" }, t.plansKicker),
              el("h2", { class: "msc-section-title" }, t.plansTitle),
              el("p", { class: "msc-section-sub" }, t.plansSub),
            ]),
            el("div", { class: "msc-plans-grid" }, plans.map((p) =>
              el("div", { class: "msc-plan-card" }, [
                el("strong", { style: { fontSize: "16px", color: "#2d0e29" } }, p.title),
                el("div", { style: { fontSize: "12px", color: "#7b6374", marginTop: "2px" } }, `${p.journeyScope} • ${p.durationDays} Days`),
                el("div", { class: "msc-plan-price" }, formatCurrencyInr(p.amountInr)),
                p.tagline ? el("p", { style: { fontSize: "13px", color: "#5e4a5a", margin: "4px 0 12px", lineHeight: "1.5" } }, p.tagline) : null,
                el("span", { class: "msc-pill msc-pill-blush", style: { marginTop: "auto", width: "fit-content" } },
                  `${Number(p.shareMemberLimit || 0)} Family Seat${Number(p.shareMemberLimit || 0) === 1 ? "" : "s"}`
                ),
              ])
            )),
          ]),
        ])
      : null;

    // 10. Client Stories + Founder Message (Live D1 + R2!)
    const pubReviews = Array.isArray(reviewsData?.reviews) ? reviewsData.reviews : [];
    const revSummary = reviewsData?.summary || { avgRating: 0, totalCount: 0 };
    const founder = reviewsData?.founder || {
      name: "D.R. Verma",
      title: "Founder, Maa See Care",
      message:
        "Maa See Care was born from a simple belief — every woman deserves to feel informed, supported and cared for throughout her journey to motherhood. Our mission is to make compassionate healthcare guidance accessible to every family.",
      photoUrl: "",
    };

    const safeFounderPhoto = founder.photoUrl && (/^https?:\/\//i.test(founder.photoUrl) || founder.photoUrl.startsWith("/") || founder.photoUrl.startsWith("data:image/")) ? founder.photoUrl : "";

    const reviewsSection = el("section", { id: "reviews", class: "msc-section" }, [
      el("div", { class: "msc-container" }, [
        el("div", { class: "msc-section-center" }, [
          el("p", { class: "msc-kicker" }, t.reviewsKicker),
          el("h2", { class: "msc-section-title" }, t.reviewsTitle),
          revSummary.totalCount > 0
            ? el("span", { class: "msc-pill msc-pill-mint", style: { marginTop: "6px" } }, `${revSummary.avgRating} ★ • ${revSummary.totalCount} Verified Reviews`)
            : null,
        ]),
        pubReviews.length
          ? el("div", { class: "msc-reviews-grid" }, pubReviews.map((r) => {
              const safePhoto = r.photoUrl && (/^https?:\/\//i.test(r.photoUrl) || r.photoUrl.startsWith("/") || r.photoUrl.startsWith("data:image/")) ? r.photoUrl : "";
              const avatar = safePhoto
                ? el("img", { src: safePhoto, alt: r.displayName || "Mother", class: "review-avatar" })
                : el("div", { class: "review-avatar-fallback" }, String(r.displayName || "M").slice(0, 1).toUpperCase());
              const stars = "★".repeat(Math.min(5, Math.max(1, Number(r.rating || 5)))) + "☆".repeat(5 - Math.min(5, Math.max(1, Number(r.rating || 5))));
              return el("article", { class: "msc-review-card" }, [
                el("div", { class: "review-card-top" }, [
                  el("div", { style: { display: "flex", alignItems: "center", gap: "10px" } }, [
                    avatar,
                    el("div", {}, [
                      el("strong", { style: { color: "#2d0e29", fontSize: "14.5px" } }, r.displayName || "Verified Mother"),
                      el("div", { style: { fontSize: "12px", color: "#6e5768" } }, `${r.district || ""}${r.district && r.state ? ", " : ""}${r.state || ""}`),
                    ]),
                  ]),
                  el("span", { class: `msc-pill ${r.rating >= 4 ? "msc-pill-mint" : r.rating === 3 ? "msc-pill-amber" : "msc-pill-rose"}` }, stars),
                ]),
                r.summaryText ? el("p", { style: { margin: "12px 0 0", fontSize: "13.5px", lineHeight: "1.55", color: "#3d2239" } }, r.summaryText) : null,
                r.adminReply
                  ? el("div", { style: { marginTop: "10px", padding: "8px 12px", borderLeft: "3px solid #c82a5d", borderRadius: "8px", background: "#fdf4f7", fontSize: "12.5px", color: "#2d0e29" } }, [
                      el("strong", {}, "Founder Reply: "),
                      r.adminReply,
                    ])
                  : null,
              ]);
            }))
          : el("div", { class: "msc-reviews-empty" }, [
              el("div", { style: { fontSize: "26px", color: "#b688aa", marginBottom: "8px" } }, "☆"),
              el("h3", { style: { fontFamily: "var(--msc-serif)", margin: "0 0 8px", color: "#2d0e29", fontSize: "20px" } }, t.reviewsEmptyTitle),
              el("p", { style: { margin: "0 auto 14px", maxWidth: "460px", fontSize: "13.5px", color: "#6e5768", lineHeight: "1.55" } }, t.reviewsEmptySub),
              el("span", { class: "msc-pill msc-pill-amber" }, t.reviewsEmptyPill),
            ]),

        // Founder Message Card directly underneath
        el("div", { class: "msc-founder-card" }, [
          safeFounderPhoto
            ? el("img", { src: safeFounderPhoto, alt: founder.name || "Founder", class: "msc-founder-photo" })
            : el("div", { class: "msc-founder-fallback" }, [
                el("img", { src: "/assets/maaseecare-emblem.png", alt: "Maa See Care Founder" }),
              ]),
          el("div", { style: { flex: "1", minWidth: "240px" } }, [
            el("p", { class: "msc-kicker", style: { marginBottom: "4px" } }, t.founderKicker),
            el("blockquote", { class: "msc-founder-quote" }, `“${founder.message}”`),
            el("div", { style: { fontSize: "13.5px", color: "#5c4557" } }, [
              el("strong", { style: { color: "#2d0e29" } }, founder.name || "D.R. Verma"),
              ` · ${founder.title || "Founder, Maa See Care"}`,
            ]),
          ]),
        ]),
      ]),
    ]);

    // 11. Dark Plum Download Banner
    const downloadSection = el("section", { id: "download", class: "msc-container" }, [
      el("div", { class: "msc-download-banner" }, [
        el("div", { style: { maxWidth: "640px" } }, [
          el("h3", {}, t.downloadTitle),
          el("p", { style: { margin: "0 0 12px" } }, apkDownloadLive ? t.downloadSub : comingSoonText),
          el("ol", { style: { margin: 0, paddingLeft: "18px" } }, [
            el("li", {}, apkDownloadLive ? `Download official APK v${apk.latestVersionName || "1.0.0"} from Cloudflare R2.` : "Official signed APK release is managed live from our Admin Portal."),
            el("li", {}, "Sign in with Google or your MSC27xxxxx Account ID."),
            el("li", {}, "All journeys, reminders, reports & plans sync seamlessly."),
          ]),
        ]),
        apkDownloadLive
          ? el("a", { class: "msc-btn-rose", href: safeApkHref, target: "_blank", rel: "noopener noreferrer" }, `Download APK v${apk.latestVersionName || "1.0.0"}`)
          : el("span", { class: "msc-pill msc-pill-amber", style: { padding: "10px 18px", fontSize: "13px" } }, "Coming Soon"),
      ]),
    ]);

    // 12. Dark Plum Footer
    const footer = el("footer", { class: "msc-footer" }, [
      el("div", { class: "msc-container" }, [
        el("div", { class: "msc-footer-grid" }, [
          el("div", {}, [
            el("div", { class: "msc-logo-badge", style: { marginBottom: "14px" } }, [
              el("img", { src: "/assets/maaseecare-emblem.png", alt: "Maa See Care" }),
            ]),
            el("p", { style: { margin: "0 0 14px", fontSize: "13.5px", lineHeight: "1.6", maxWidth: "280px" } },
              "A companion for every step of the maternal journey — from trying to conceive, through pregnancy, into newborn care and lifelong wellness."
            ),
            el("span", { class: "msc-pill", style: { background: "rgba(255,255,255,0.1)", color: "#f6d7e4" } }, "Educational wellness companion"),
          ]),
          el("div", {}, [
            el("h5", {}, "JOURNEYS"),
            el("div", { class: "msc-footer-links" }, [
              el("a", { href: "#journeys" }, "I am pregnant"),
              el("a", { href: "#journeys" }, "Trying to conceive"),
              el("a", { href: "#journeys" }, "IVF & IUI treatment care"),
              el("a", { href: "#journeys" }, "Mother & newborn care"),
              el("a", { href: "#journeys" }, "Maternal wellness"),
            ]),
          ]),
          el("div", {}, [
            el("h5", {}, "COMPANY"),
            el("div", { class: "msc-footer-links" }, [
              el("a", { href: "#download" }, "Download the app"),
              el("button", { onclick: () => openPolicyModal("PRIVACY") }, "Privacy & terms"),
              el("button", { onclick: () => openPolicyModal("DPDP") }, "DPDP Act 2023 & 2027"),
              el("button", { onclick: () => openPolicyModal("TERMS") }, "PCPNDT Compliance"),
              el("button", { onclick: onOpenAdmin, style: { color: "#f48bb0", fontWeight: "700" } }, "Admin / Staff Login →"),
            ]),
          ]),
          el("div", {}, [
            el("h5", {}, "CONTACT"),
            el("div", { class: "msc-footer-links" }, [
              el("span", { style: { fontSize: "13px" } }, "Grievance / DPO: grievance@maaseecare.app"),
              el("span", { style: { fontSize: "13px" } }, statusInfo?.d1Bound ? "Storage: Cloudflare D1 + R2 Active" : "Storage: Ready for D1 + R2 binding"),
              el("span", { style: { fontSize: "12px", color: "rgba(255,242,248,0.58)", marginTop: "6px" } }, "Official helpline & address publish when confirmed in Admin Portal."),
            ]),
          ]),
        ]),
        el("div", { class: "msc-footer-bottom" }, [
          el("span", {}, "© 2026 Maa See Care. All rights reserved. Official logo in use."),
          el("span", {}, "Maa See Care does not identify or predict fetal sex, in compliance with India's PCPNDT Act. Content is educational and never replaces advice from your qualified doctor."),
        ]),
      ]),
    ]);

    root.appendChild(
      el("div", { class: "msc-site" }, [
        header,
        drawerNode,
        bannerBar,
        heroSection,
        journeysSection,
        howItWorksBand,
        pregnancySpotlight,
        fertilitySpotlight,
        bondSection,
        aiSection,
        plansSection,
        reviewsSection,
        downloadSection,
        footer,
      ])
    );
  }

  renderPage();
}
