import { el, clearNode, formatCurrencyInr } from "../dom.js";

/**
 * Public website — redesigned to match the official Maa See Care visual system
 * (Fraunces + Manrope, cream/plum/rose palette, 3D belly imagery, baby growth
 * illustrations). All behaviour is preserved: login, bilingual toggle, live
 * plans/reviews from config, APK link, policy modals and smooth-scroll anchors.
 */

const ICONS = {
  heart: "M12 21s-7.5-4.7-9.7-9.2C.6 8.6 2.4 5 5.9 5c2 0 3.3 1.1 4.1 2.3C10.8 6.1 12.1 5 14.1 5c3.5 0 5.3 3.6 3.6 6.8C19.5 16.3 12 21 12 21z",
  sprout: "M12 22v-8m0 0c0-4 3-7 7-7 0 4-3 7-7 7zm0 0c0-4-3-7-7-7 0 4 3 7 7 7z",
  baby: "M9 12a2 2 0 1 0 0-4 2 2 0 0 0 0 4zm6 0a2 2 0 1 0 0-4 2 2 0 0 0 0 4zM8 17c1.2 1.5 2.5 2 4 2s2.8-.5 4-2M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z",
  flask: "M9 3h6m-5 0v6l-5 9a2 2 0 0 0 1.8 3h10.4a2 2 0 0 0 1.8-3l-5-9V3M7 15h10",
};

function icon(name, size = 18) {
  const ns = "http://www.w3.org/2000/svg";
  const svg = document.createElementNS(ns, "svg");
  svg.setAttribute("viewBox", "0 0 24 24");
  svg.setAttribute("width", String(size));
  svg.setAttribute("height", String(size));
  svg.setAttribute("fill", "none");
  svg.setAttribute("stroke", "currentColor");
  svg.setAttribute("stroke-width", "1.8");
  svg.setAttribute("stroke-linecap", "round");
  svg.setAttribute("stroke-linejoin", "round");
  const path = document.createElementNS(ns, "path");
  path.setAttribute("d", ICONS[name] || ICONS.heart);
  svg.appendChild(path);
  return svg;
}

const COPY = {
  en: {
    brandTag: "Healthy Mother · Happy Baby",
    nav: { home: "Home", journeys: "Journeys", how: "How it works", tracking: "Tracking", ai: "Companions", plans: "Plans", reviews: "Stories" },
    loginBtn: "Login",
    staffLogin: "Admin / Staff Login",
    badge1: "PCPNDT Compliant",
    badge2: "Phase 1 Preview",
    heroTitleA: "Every step of motherhood, ",
    heroTitleB: "gently guided.",
    heroSub: "Maa See Care walks with you from the first hope of conception, through fertility treatment and pregnancy, into the newborn days — with week-accurate guidance, reminders and records in one calm place.",
    heroCta1: "Begin your journey",
    heroCta2: "Explore the four journeys",
    heroDisclaimer: "Educational companion, not a medical device. Never replaces your doctor's advice.",
    weekCard: "Week 20 · day 3",
    weekCardTitle: "Halfway there — anomaly scan window",
    reminderLabel: "Next reminder",
    reminderTitle: "Glucose screening · 24–28 weeks",
    reminderSub: "Discuss timing with your obstetrician",
    journeysEyebrow: "Four journeys, one companion",
    journeysTitle: "Wherever you are today, we meet you there",
    journeysSub: "Each journey opens its own dashboard, onboarding and guidance track — and you can move between them as life changes.",
    exploreJourney: "Explore journey",
    alsoIncluded: "Also included: Maternal wellness — your health beyond pregnancy, with records, reports and wellness reminders.",
    howEyebrow: "How Maa See Care works",
    howTitle: "Four gentle steps to a calmer journey",
    steps: [
      { t: "Choose your journey", d: "Pick the path that matches today — pregnancy, trying to conceive, newborn care or wellness. You can move between journeys any time." },
      { t: "Complete gentle onboarding", d: "Share only what you consent to share: dates, preferences, language and reminder settings. Everything stays editable in Settings." },
      { t: "Live personalised dashboard", d: "Your week, cycle or recovery day is calculated automatically, with the right illustration, guidance and reminders for exactly where you are." },
      { t: "Never miss what matters", d: "Appointment windows, medication times, vaccination dates and wellness check-ins arrive as reminders in your dashboard." },
    ],
    pregEyebrow: "Pregnancy tracking",
    pregTitle: "Week-accurate, illustration-matched, honest",
    pregSub: "Enter your last menstrual period once. Maa See Care calculates your current week and day, estimates your due date, and automatically shows the development illustration that matches your week.",
    pregItems: [
      "Current week & day with trimester context",
      "Baby development, approximate length & weight reference",
      "Mother's body changes, common symptoms and self-care",
      "Nutrition, hydration, rest and safe-activity guidance",
      "Appointment windows and warning signs that need a doctor",
    ],
    pregBadge1: "Clinical content: pending review",
    pregBadge2: "Never predicts fetal sex",
    babyEyebrow: "Baby development",
    babyTitle: "Week-by-week growth illustrations",
    babySub: "Illustrative reference artwork that updates automatically with your pregnancy week.",
    fertEyebrow: "Fertility & treatment management",
    fertTitle: "From hopeful cycles to IUI and IVF, one clear timeline",
    fertSub: "The Trying-to-Conceive dashboard adapts to your stage — trying naturally, evaluation, treatment, IUI, IVF or post-treatment follow-up — and keeps every test, scan, medication and expense in one place.",
    fertItems: ["Menstrual cycle & symptom logging", "Fertile-window estimate with stated uncertainty", "Ovulation education (never a prediction)", "IUI & IVF cycle milestone tracking", "Prescription-based medication reminders", "Blood test, ultrasound & expense records"],
    aiEyebrow: "Intelligent companions",
    aiTitle: "Assistance that knows its limits",
    aiSub: "Two assistants, both clearly labelled while in preview. Neither ever identifies or predicts fetal sex — that is prohibited under India's PCPNDT Act.",
    aiVoiceTitle: "AI Baby Voice Assistant",
    aiVoiceDesc: "A spoken companion that reads your week's highlights, reminders and reassurance aloud in the persona you choose. The boy/girl choice is a voice persona preference only — it has nothing to do with your baby's sex.",
    aiChatTitle: "AI Chatbot",
    aiChatDesc: "Ask about your week, fertile window, newborn care or reminders. In this preview the chatbot answers with clearly-labelled scripted guidance so you can review the conversation flow before an AI model is connected.",
    recordsEyebrow: "Health records & reminders",
    recordsTitle: "Your whole story, organised and private",
    recordsSub: "Reports, scans, prescriptions, growth charts and vaccination cards live in one secure record vault, paired with reminders that surface exactly when they matter.",
    records: [
      { t: "Secure vault", d: "Documents stored per client with signed, expiring links." },
      { t: "Smart reminders", d: "Appointments, medications, vaccines and check-ins." },
      { t: "Visit history", d: "Doctor visits and notes kept with each journey." },
    ],
    reviewsEyebrow: "Client testimonials & ratings",
    reviewsTitle: "Stories we will earn, not invent",
    reviewsEmptyTitle: "No published testimonials yet",
    reviewsEmptySub: "Maa See Care does not fabricate client stories or ratings. Verified testimonials and consented ratings will appear here once real clients choose to share them.",
    founderEyebrow: "A message from our founder",
    founderMsg: "Every mother deserves a companion who speaks her language, respects her privacy and never guesses about her baby. We built Maa See Care to make that companionship gentle, honest and always within reach — from the first hopeful cycle, through treatment and pregnancy, to the newborn nights and the years beyond.",
    founderName: "Founder — Maa See Care",
    downloadTitle: "Download Maa See Care",
    downloadSub: "Official Android app — coming soon through our verified release channel.",
    downloadSteps: ["Wait for the official Play Store listing — no fake buttons until then", "Search \"Maa See Care\" on the Play Store and install", "Sign in with the same account — journeys, records and plans sync instantly"],
    footerBlurb: "A companion for every step of the maternal journey — from trying to conceive, through pregnancy, into newborn care and lifelong wellness.",
    footerJourneys: "Journeys",
    footerCompany: "Company",
    footerContact: "Contact",
    footerContactNote: "Contact details will be published once officially confirmed by Maa See Care.",
    policy: "Privacy & terms",
    contact: "Contact",
    copyright: "© 2026 Maa See Care. All rights reserved.",
    legal: "Maa See Care does not identify or predict fetal sex, in compliance with India's PCPNDT Act. Content is educational and never replaces advice from your qualified doctor.",
    daysLabel: "Days",
  },
  hi: {
    brandTag: "स्वस्थ माँ · खुश बच्चा",
    nav: { home: "होम", journeys: "यात्राएँ", how: "कैसे काम करता है", tracking: "ट्रैकिंग", ai: "साथी", plans: "प्लान", reviews: "अनुभव" },
    loginBtn: "लॉगिन",
    staffLogin: "एडमिन / स्टाफ लॉगिन",
    badge1: "PCPNDT अनुपालन",
    badge2: "चरण 1 प्रीव्यू",
    heroTitleA: "मातृत्व के हर कदम पर, ",
    heroTitleB: "निरंतर साथ।",
    heroSub: "माँ सी केयर गर्भधारण की पहली आशा से लेकर IVF/IUI इलाज, गर्भावस्था और नवजात देखभाल तक आपके साथ — सही सप्ताह की जानकारी, रिमाइंडर और रिकॉर्ड एक ही जगह।",
    heroCta1: "अपनी यात्रा शुरू करें",
    heroCta2: "चारों यात्राएँ देखें",
    heroDisclaimer: "यह एक शैक्षिक साथी है, मेडिकल डिवाइस नहीं। यह डॉक्टर की सलाह का विकल्प नहीं है।",
    weekCard: "सप्ताह 20 · दिन 3",
    weekCardTitle: "आधा रास्ता — एनोमैली स्कैन समय",
    reminderLabel: "अगला रिमाइंडर",
    reminderTitle: "ग्लूकोज स्क्रीनिंग · 24–28 सप्ताह",
    reminderSub: "अपने डॉक्टर से समय पर चर्चा करें",
    journeysEyebrow: "चार यात्राएँ, एक साथी",
    journeysTitle: "आप जिस पड़ाव पर हैं, हम वहीं साथ देते हैं",
    journeysSub: "हर यात्रा का अपना डैशबोर्ड, ऑनबोर्डिंग और मार्गदर्शन है — और आप कभी भी यात्रा बदल सकते हैं।",
    exploreJourney: "यात्रा देखें",
    alsoIncluded: "साथ ही: मैटरनल वेलनेस — गर्भावस्था के बाद भी आपकी सेहत, रिपोर्ट और रिमाइंडर।",
    howEyebrow: "माँ सी केयर कैसे काम करता है",
    howTitle: "शांत यात्रा के लिए चार कोमल कदम",
    steps: [
      { t: "अपनी यात्रा चुनें", d: "गर्भावस्था, गर्भधारण प्रयास, नवजात देखभाल या वेलनेस — जो आज मिले चुनें।" },
      { t: "सहमति के साथ शुरुआत", d: "केवल वही जानकारी दें जिसकी अनुमति दें — तारीखें, भाषा और रिमाइंडर हमेशा बदले जा सकते हैं।" },
      { t: "व्यक्तिगत डैशबोर्ड", d: "आपका सप्ताह या चरण अपने आप निकालकर सही चित्र और मार्गदर्शन दिखाता है।" },
      { t: "ज़रूरी बात कभी न भूलें", d: "अपॉइंटमेंट, दवाई और टीकाकरण के रिमाइंडर एक ही जगह मिलते हैं।" },
    ],
    pregEyebrow: "गर्भावस्था ट्रैकिंग",
    pregTitle: "सही सप्ताह, सही चित्र, ईमानदार जानकारी",
    pregSub: "अपनी अंतिम माहवारी एक बार दर्ज करें। ऐप आपका सप्ताह, दिन और संभावित डिलीवरी तारीख निकालकर सही चित्र दिखाता है।",
    pregItems: ["तिमाही के साथ वर्तमान सप्ताह और दिन", "बच्चे का विकास, लंबाई और वज़न संदर्भ", "माँ के शरीर में बदलाव और自 देखभाल", "पोषण, पानी, आराम और सुरक्षित गतिविधि", "डॉक्टर से मिलने का समय और चेतावनी लक्षण"],
    pregBadge1: "सामग्री समीक्षाधीन",
    pregBadge2: "लिंग भविष्यवाणी कभी नहीं",
    babyEyebrow: "बच्चे का विकास",
    babyTitle: "सप्ताह-दर-सप्ताह विकास चित्र",
    babySub: "यह चित्र आपके गर्भावस्था सप्ताह के साथ अपने आप बदलता है।",
    fertEyebrow: "फर्टिलिटी और उपचार",
    fertTitle: "उम्मीद भरे साइकिल से IUI/IVF तक एक स्पष्ट टाइमलाइन",
    fertSub: "प्राकृतिक प्रयास हो या उपचार — हर टेस्ट, स्कैन, दवाई और खर्च एक जगह।",
    fertItems: ["साइकिल और लक्षण लॉग", "फर्टाइल विंडो की जानकारी", "ओव्यूलेशन शिक्षा (भविष्यवाणी नहीं)", "IUI/IVF चरण ट्रैकिंग", "दवाई रिमाइंडर", "टेस्ट, स्कैन और खर्च रिकॉर्ड"],
    aiEyebrow: "स्मार्ट साथी",
    aiTitle: "सीमाएँ जानने वाली सहायता",
    aiSub: "दो साथी, दोनों प्रीव्यू में स्पष्ट रूप से चिह्नित — कोई भी भ्रूण लिंग नहीं बताता।",
    aiVoiceTitle: "AI बेबी वॉइस असिस्टेंट",
    aiVoiceDesc: "आपके सप्ताह की जानकारी और रिमाइंडर आपकी पसंद की आवाज़ में पढ़कर सुनाएँ। लड़का/लड़की केवल आवाज़ की पसंद है।",
    aiChatTitle: "AI चैटबॉट",
    aiChatDesc: "सप्ताह, फर्टाइल विंडो, नवजात देखभाल या रिमाइंडर के बारे में पूछें।",
    recordsEyebrow: "स्वास्थ्य रिकॉर्ड और रिमाइंडर",
    recordsTitle: "आपकी पूरी कहानी, व्यवस्थित और निजी",
    recordsSub: "रिपोर्ट, स्कैन, पर्चे, ग्रोथ चार्ट और टीकाकरण कार्ड एक सुरक्षित वॉल्ट में।",
    records: [
      { t: "सुरक्षित वॉल्ट", d: "हमेशा के लिए सुरक्षित दस्तावेज़।" },
      { t: "स्मार्ट रिमाइंडर", d: "अपॉइंटमेंट, दवाई, टीकाकरण।" },
      { t: "विज़िट हिस्ट्री", d: "डॉक्टर विज़िट और नोट्स।" },
    ],
    reviewsEyebrow: "ग्राहक अनुभव",
    reviewsTitle: "कहानियाँ जो हम कमाते हैं, बनाते नहीं",
    reviewsEmptyTitle: "अभी कोई अनुभव प्रकाशित नहीं",
    reviewsEmptySub: "माँ सी केयर नकली कहानियाँ नहीं बनाता। सच्चे अनुभव यहाँ आएँगे।",
    founderEyebrow: "संस्थापक का संदेश",
    founderMsg: "हर माँ को ऐसा साथी चाहिए जो उसकी भाषा बोले, उसकी गोपनीयता सम्मान दे और बच्चे के बारे में कभी अटकल न लगाए।",
    founderName: "संस्थापक — माँ सी केयर",
    downloadTitle: "माँ सी केयर डाउनलोड करें",
    downloadSub: "आधिकारिक Android ऐप — जल्द उपलब्ध।",
    downloadSteps: ["आधिकारिक Play Store लिस्टिंग का इंतज़ार करें", "Play Store पर \"Maa See Care\" खोजें", "उसी खाते से लॉगिन करें"],
    footerBlurb: "गर्भधारण प्रयास, गर्भावस्था, नवजात देखभाल और जीवन भर की सेहत के लिए साथी।",
    footerJourneys: "यात्राएँ",
    footerCompany: "कंपनी",
    footerContact: "संपर्क",
    footerContactNote: "संपर्क विवरण आधिकारिक पुष्टि के बाद प्रकाशित होंगे।",
    policy: "गोपनीयता व नियम",
    contact: "संपर्क",
    copyright: "© 2026 माँ सी केयर। सर्वाधिकार सुरक्षित।",
    legal: "माँ सी केयर भारत के PCPNDT अधिनियम के अनुसार भ्रूण लिंग नहीं बताता। सामग्री शैक्षिक है और डॉक्टर की सलाह का विकल्प नहीं है।",
    daysLabel: "दिन",
  },
};

const JOURNEYS = [
  { key: "pregnant", icon: "heart", img: "/assets/real-pregnant.jpg", title: "I am pregnant", titleHi: "मैं गर्भवती हूँ", blurb: "A week-by-week companion from your first positive test to the day you meet your baby.", blurbHi: "पहले पॉज़िटिव टेस्ट से बच्चे के आगमन तक सप्ताह-दर-सप्ताह साथी।", points: ["LMP onboarding & due-date estimate", "Age-matched development illustrations", "Appointments, warnings & self-care"], pointsHi: ["LMP और डिलीवरी तारीख", "सप्ताह के अनुसार चित्र", "अपॉइंटमेंट और चेतावनी"] },
  { key: "ttc", icon: "sprout", img: "/assets/real-ttc.jpg", title: "Trying to conceive", titleHi: "गर्भधारण की कोशिश", blurb: "Cycle intelligence for natural trying — cycles, fertile-window education and treatment readiness.", blurbHi: "प्राकृतिक प्रयास के लिए साइकिल और फर्टाइल विंडो की जानकारी।", points: ["Cycle & fertile-window tracking", "Ovulation education", "Medication, test & expense logs"], pointsHi: ["साइकिल ट्रैकिंग", "ओव्यूलेशन शिक्षा", "दवाई और खर्च लॉग"] },
  { key: "ivf", icon: "flask", img: "/assets/real-ivf.jpg", title: "IVF & IUI treatment care", titleHi: "IVF और IUI उपचार", blurb: "A complete treatment dashboard: stimulation, retrieval, embryology, transfer/FET, IUI, tests and expenses.", blurbHi: "स्टिम्युलेशन से ट्रांसफ़र तक पूरा उपचार डैशबोर्ड।", points: ["Stage-wise IVF & IUI timeline", "Medication & monitoring reminders", "Embryology, reports & expense logs"], pointsHi: ["चरणबद्ध टाइमलाइन", "दवाई रिमाइंडर", "रिपोर्ट और खर्च"] },
  { key: "postpartum", icon: "baby", img: "/assets/real-newborn.jpg", title: "Postpartum mother & newborn", titleHi: "प्रसवोत्तर माँ और नवजात", blurb: "The fourth trimester, held gently: recovery, feeding, growth, sleep and immunisation.", blurbHi: "चौथी तिमाही: रिकवरी, आहार, विकास, नींद और टीकाकरण।", points: ["Postpartum recovery guidance", "Feeding, growth & sleep records", "Vaccination reminders"], pointsHi: ["माँ की रिकवरी", "आहार और विकास", "टीकाकरण रिमाइंडर"] },
];

const WEEKS = ["w02", "w04", "w08", "w12", "w16", "w20", "w24", "w28", "w32", "w36", "w40"];

const POLICY_DOCS = {
  DPDP: { title: "DPDP Act 2023 & May 2027 Compliance", items: ["Itemised bilingual consent notices", "Per-user isolated health records", "Data portability, erasure & grievance: grievance@maaseecare.app"] },
  PRIVACY: { title: "Privacy Policy — Maa See Care", items: ["Zero ads, zero data sale", "Purpose-limited maternal data", "Photo Picker & microphone privacy"] },
  TERMS: { title: "Terms, Medical & PCPNDT Disclaimer", items: ["Non-diagnostic educational companion", "Zero tolerance for PCPNDT violations", "Emergency: call 108 / 112"] },
};

export function renderPublicLanding({ root, remoteConfig, reviewsData, onOpenAdmin, apiBase }) {
  clearNode(root);

  let lang = "en";
  let drawerOpen = false;
  let policyTab = "DPDP";
  let policyOverlay = null;
  let lastFocused = null;
  const t = () => COPY[lang];

  const apk = remoteConfig?.apkAccess || {};
  const plans = Array.isArray(remoteConfig?.plans) && remoteConfig.plans.length
    ? remoteConfig.plans.filter((p) => p.active !== false) : [];
  // /api/reviews/public returns { ok, reviews, founder, settings, ... } — not a bare array.
  const reviewsPayload = reviewsData && typeof reviewsData === "object" && !Array.isArray(reviewsData)
    ? reviewsData : {};
  const reviews = Array.isArray(reviewsPayload.reviews)
    ? reviewsPayload.reviews
    : (Array.isArray(reviewsData) ? reviewsData : []);
  const founder = reviewsPayload.founder || {};

  const apkUrl = String(apk.apkDownloadUrl || "").trim();
  const safeApkHref = apkUrl && /^https?:\/\//i.test(apkUrl) ? apkUrl : "";
  const apkLive = apk.apkDownloadEnabled !== false && Boolean(safeApkHref);
  const comingSoonMessage = String(apk.comingSoonMessage || "").trim();

  function badge(label, tone = "plum") {
    return el("span", { class: `nw-badge nw-badge-${tone}` }, [el("span", { class: "nw-badge-dot" }), label]);
  }

  function heading(eyebrow, title, sub, light = false, center = false) {
    return el("div", { class: `nw-heading ${center ? "nw-center" : ""}` }, [
      el("p", { class: `nw-eyebrow ${light ? "nw-eyebrow-light" : ""}` }, eyebrow),
      el("h2", { class: `nw-h2 ${light ? "nw-h2-light" : ""}` }, title),
      sub ? el("p", { class: `nw-sub ${light ? "nw-sub-light" : ""}` }, sub) : null,
    ]);
  }

  function sectionLink(id) {
    return (e) => {
      e.preventDefault();
      const node = document.getElementById(id);
      if (node) node.scrollIntoView({ behavior: "smooth", block: "start" });
    };
  }

  /* ---------- policy modal ---------- */
  function closePolicy() {
    if (policyOverlay && policyOverlay.parentNode) policyOverlay.parentNode.removeChild(policyOverlay);
    policyOverlay = null;
    if (lastFocused && typeof lastFocused.focus === "function") lastFocused.focus();
    lastFocused = null;
  }
  function renderPolicyBody(box) {
    clearNode(box);
    const doc = POLICY_DOCS[policyTab] || POLICY_DOCS.DPDP;
    box.appendChild(el("div", { class: "nw-modal-tabs" }, Object.keys(POLICY_DOCS).map((k) =>
      el("button", { type: "button", class: `chip ${policyTab === k ? "active" : ""}`, onclick: () => { policyTab = k; renderPolicyBody(box); } },
        k === "DPDP" ? "DPDP & 2027" : k === "PRIVACY" ? "Privacy Policy" : "Terms & PCPNDT"))));
    box.appendChild(el("h3", { class: "nw-modal-title" }, doc.title));
    box.appendChild(el("ul", { class: "nw-modal-list" }, doc.items.map((i) => el("li", {}, i))));
    box.appendChild(el("button", { type: "button", class: "nw-btn nw-btn-plum", onclick: closePolicy }, "Close"));
  }
  function openPolicy(which) {
    lastFocused = document.activeElement;
    policyTab = which;
    const box = el("div", { class: "nw-modal-card" });
    renderPolicyBody(box);
    policyOverlay = el("div", { class: "nw-modal-backdrop", onclick: (e) => { if (e.target === policyOverlay) closePolicy(); } }, [box]);
    document.body.appendChild(policyOverlay);
  }
  function onKey(e) {
    if (e.key === "Escape") { if (policyOverlay) closePolicy(); else if (downloadDrawerOpen) closeDownloadDrawer(); else if (drawerOpen) { drawerOpen = false; renderPage(); } }
  }
  document.removeEventListener("keydown", onKey);
  document.addEventListener("keydown", onKey);

  /* ---------- page ---------- */
  function renderPage() {
    clearNode(root);
    const T = t();

    const header = el("header", { class: "nw-header" }, [
      el("div", { class: "nw-container nw-nav" }, [
        el("a", { href: "#top", class: "nw-brand", onclick: sectionLink("top") }, [
          el("img", { src: "/assets/logo-transparent.png", alt: "Maa See Care", class: "nw-logo", onerror: "this.style.display='none'" }),
          el("span", { class: "nw-brand-name" }, "Maa See Care"),
        ]),
        el("nav", { class: "nw-nav-links" }, [
          el("a", { href: "#top", onclick: sectionLink("top") }, T.nav.home),
          el("a", { href: "#journeys", onclick: sectionLink("journeys") }, T.nav.journeys),
          el("a", { href: "#how", onclick: sectionLink("how") }, T.nav.how),
          el("a", { href: "#download", onclick: sectionLink("download") }, "Get the app"),
        ]),
        el("div", { class: "nw-nav-actions" }, [
          el("button", { type: "button", class: "nw-lang", onclick: () => { lang = lang === "en" ? "hi" : "en"; renderPage(); } },
            lang === "en" ? "EN | हिं" : "हिं | EN"),
          el("button", { type: "button", class: "nw-btn nw-btn-plum nw-login", onclick: onOpenAdmin }, T.loginBtn),
          el("button", { type: "button", class: "nw-menu", "aria-label": "Menu", onclick: () => { drawerOpen = !drawerOpen; renderPage(); } }, "☰"),
        ]),
      ]),
      drawerOpen ? el("nav", { class: "nw-drawer" }, [
        el("a", { href: "#journeys", onclick: (e) => { sectionLink("journeys")(e); drawerOpen = false; } }, T.nav.journeys),
        el("a", { href: "#how", onclick: (e) => { sectionLink("how")(e); drawerOpen = false; } }, T.nav.how),
        el("a", { href: "#tracking", onclick: (e) => { sectionLink("tracking")(e); drawerOpen = false; } }, T.nav.tracking),
        el("button", { type: "button", onclick: () => { drawerOpen = false; openPolicy("PRIVACY"); } }, T.policy),
        el("button", { type: "button", onclick: () => { drawerOpen = false; onOpenAdmin(); } }, T.staffLogin),
      ]) : null,
    ]);

    /* HERO */
    const hero = el("section", { id: "top", class: "nw-hero" }, [
      el("div", { class: "nw-hero-blob nw-blob-1" }),
      el("div", { class: "nw-hero-blob nw-blob-2" }),
      el("div", { class: "nw-container nw-hero-grid" }, [
        el("div", { class: "nw-hero-copy" }, [
          el("div", { class: "nw-badges" }, [badge(T.badge1, "plum"), badge(T.badge2, "plum")]),
          el("h1", { class: "nw-h1" }, [T.heroTitleA, el("span", { class: "nw-gradient" }, T.heroTitleB)]),
          el("p", { class: "nw-hero-sub" }, T.heroSub),
          el("div", { class: "nw-hero-actions" }, [
            el("button", { type: "button", class: "nw-btn nw-btn-primary", onclick: onOpenAdmin }, [T.heroCta1, " →"]),
            el("button", { type: "button", class: "nw-btn nw-btn-ghost", onclick: sectionLink("journeys") }, T.heroCta2),
          ]),
          el("p", { class: "nw-disclaimer" }, T.heroDisclaimer),
        ]),
        el("div", { class: "nw-hero-visual" }, [
          el("div", { class: "nw-belly" }, [
            el("img", { src: "/assets/belly-3d.png", alt: "", class: "nw-belly-frame nw-f1" }),
            el("img", { src: "/assets/belly-3d-b.png", alt: "", class: "nw-belly-frame nw-f2" }),
            el("img", { src: "/assets/belly-3d-c.png", alt: "", class: "nw-belly-frame nw-f3" }),
          ]),
          el("div", { class: "nw-float-card nw-float-top" }, [
            el("p", { class: "nw-card-kicker" }, T.weekCard),
            el("p", { class: "nw-card-title" }, T.weekCardTitle),
            el("div", { class: "nw-progress" }, [el("div", { class: "nw-progress-fill" })]),
          ]),
          el("div", { class: "nw-float-card nw-float-bottom" }, [
            el("p", { class: "nw-card-kicker" }, "🔔 " + T.reminderLabel),
            el("p", { class: "nw-card-title" }, T.reminderTitle),
            el("p", { class: "nw-card-sub" }, T.reminderSub),
          ]),
        ]),
      ]),
    ]);

    /* JOURNEYS */
    const journeys = el("section", { id: "journeys", class: "nw-section nw-container" }, [
      heading(T.journeysEyebrow, T.journeysTitle, T.journeysSub, false, true),
      el("div", { class: "nw-journey-grid" }, JOURNEYS.map((j, i) =>
        el("button", { type: "button", class: `nw-journey nw-journey-${j.key}`, onclick: onOpenAdmin }, [
          el("div", { class: "nw-journey-media" }, [
            el("img", { src: j.img, alt: j.title, loading: "lazy" }),
            el("span", { class: "nw-journey-icon" }, icon(j.icon)),
          ]),
          el("div", { class: "nw-journey-body" }, [
            el("h3", {}, lang === "hi" ? j.titleHi : j.title),
            el("p", { class: "nw-journey-blurb" }, lang === "hi" ? j.blurbHi : j.blurb),
            el("ul", { class: "nw-journey-points" }, (lang === "hi" ? j.pointsHi : j.points).map((p) =>
              el("li", {}, [el("span", { class: "nw-dot" }), p]))),
            el("span", { class: "nw-journey-link" }, [T.exploreJourney, " →"]),
          ]),
        ]))),
      el("p", { class: "nw-note" }, T.alsoIncluded),
    ]);

    /* HOW IT WORKS */
    const how = el("section", { id: "how", class: "nw-dark" }, [
      el("div", { class: "nw-container nw-section" }, [
        heading(T.howEyebrow, T.howTitle, "", true, true),
        el("div", { class: "nw-steps" }, T.steps.map((s, i) =>
          el("div", { class: "nw-step" }, [
            el("span", { class: "nw-step-num" }, `0${i + 1}`),
            el("span", { class: "nw-step-icon" }, ["📋", "📅", "📈", "🔔"][i]),
            el("h3", {}, s.t),
            el("p", {}, s.d),
          ]))),
      ]),
    ]);

    /* PREGNANCY TRACKING */
    const tracking = el("section", { id: "tracking", class: "nw-section nw-container nw-split" }, [
      el("div", { class: "nw-illustration-card" }, [
        el("div", { class: "nw-baby-halo" }),
        el("img", { src: "/assets/baby/w20.png", alt: "Baby at week 20", class: "nw-baby-img" }),
      ]),
      el("div", {}, [
        heading(T.pregEyebrow, T.pregTitle, T.pregSub),
        el("ul", { class: "nw-checklist" }, T.pregItems.map((x) => el("li", {}, ["✅ ", x]))),
        el("div", { class: "nw-badges" }, [badge(T.pregBadge1, "amber"), badge(T.pregBadge2, "plum")]),
      ]),
    ]);

    /* FERTILITY */
    const fertility = el("section", { class: "nw-section nw-shell" }, [
      el("div", { class: "nw-container nw-split" }, [
        el("div", {}, [
          heading(T.fertEyebrow, T.fertTitle, T.fertSub),
          el("div", { class: "nw-feature-grid" }, T.fertItems.map((x) => el("div", { class: "nw-feature" }, x))),
          el("button", { type: "button", class: "nw-btn nw-btn-soft", onclick: onOpenAdmin }, [T.exploreJourney, " →"]),
        ]),
        el("div", { class: "nw-image-round" }, el("img", { src: "/assets/real-ttc.jpg", alt: "Fertility journey", loading: "lazy" })),
      ]),
    ]);

    /* AI */
    const ai = el("section", { class: "nw-section nw-container" }, [
      heading(T.aiEyebrow, T.aiTitle, T.aiSub, false, true),
      el("div", { class: "nw-cards-2" }, [
        el("div", { class: "nw-card" }, [
          el("span", { class: "nw-card-icon nw-icon-rose" }, "🔊"),
          el("h3", {}, T.aiVoiceTitle),
          el("p", {}, T.aiVoiceDesc),
          el("div", { class: "nw-badges" }, [badge("Voice preview", "plum")]),
        ]),
        el("div", { class: "nw-card" }, [
          el("span", { class: "nw-card-icon nw-icon-plum" }, "💬"),
          el("h3", {}, T.aiChatTitle),
          el("p", {}, T.aiChatDesc),
          el("div", { class: "nw-badges" }, [badge("Scripted preview", "plum")]),
        ]),
      ]),
    ]);

    /* RECORDS */
    const records = el("section", { class: "nw-gradient-plum" }, [
      el("div", { class: "nw-container nw-split nw-section" }, [
        el("div", { class: "nw-image-round" }, el("img", { src: "/assets/real-consult.jpg", alt: "Doctor consultation", loading: "lazy" })),
        el("div", {}, [
          heading(T.recordsEyebrow, T.recordsTitle, T.recordsSub, true),
          el("div", { class: "nw-records-grid" }, T.records.map((r, i) =>
            el("div", { class: "nw-record" }, [["📁", "🔔", "📅"][i], el("p", { class: "nw-record-title" }, r.t), el("p", { class: "nw-record-desc" }, r.d)]))),
        ]),
      ]),
    ]);

    /* REVIEWS + FOUNDER */
    const reviewsSection = el("section", { class: "nw-section nw-shell" }, [
      el("div", { class: "nw-container" }, [
        heading(T.reviewsEyebrow, T.reviewsTitle, "", false, true),
        reviews.length
          ? el("div", { class: "nw-cards-2 nw-review-grid" }, reviews.slice(0, 4).map((r) =>
              el("div", { class: "nw-card" }, [
                el("p", { class: "nw-stars" }, "⭐".repeat(Math.min(5, Number(r.rating) || 5))),
                el("p", { class: "nw-quote" }, `“${r.summaryText || r.message || r.quote || ""}”`),
                el("p", { class: "nw-reviewer" }, `${r.displayName || r.name || ""} · ${r.journey || ""}`),
              ])))
          : el("div", { class: "nw-empty" }, [el("span", {}, "⭐"), el("h3", {}, T.reviewsEmptyTitle), el("p", {}, T.reviewsEmptySub)]),
        el("div", { class: "nw-founder" }, [
          el("img", {
            src: founder.photoUrl || "/assets/founder.png",
            alt: founder.name || "Founder",
            class: "nw-founder-img",
            onerror: "this.onerror=null;this.src='/assets/founder.png'",
          }),
          el("div", {}, [
            el("p", { class: "nw-eyebrow" }, founder.title || T.founderEyebrow),
            el("p", { class: "nw-founder-msg" }, `“${founder.message || T.founderMsg}”`),
            el("p", { class: "nw-founder-name" }, founder.name || T.founderName),
          ]),
        ]),
      ]),
    ]);

    /* DOWNLOAD */
    let downloadDrawerOpen = false;
    let downloadOverlay = null;
    let downloadPanel = null;
    let selectedDownloadKind = "play";

    function closeDownloadDrawer() {
      if (downloadOverlay?.parentNode) downloadOverlay.parentNode.removeChild(downloadOverlay);
      downloadOverlay = null;
      downloadPanel = null;
      downloadDrawerOpen = false;
    }

    function renderDownloadPanel(kind) {
      selectedDownloadKind = kind;
      if (!downloadPanel) return;
      clearNode(downloadPanel);
      const panelCopy = {
        play: {
          title: "Google Play Store",
          status: "Coming Soon",
          description: "Maa See Care will be listed on Google Play after the official release and verification.",
          steps: ["The official Play Store listing is not published yet.", "Please check this page again after the launch announcement.", "Do not install unofficial copies claiming to be the Play Store version."],
        },
        apple: {
          title: "Apple App Store",
          status: "Coming Soon",
          description: "The Maa See Care iPhone app is planned. The official App Store listing will be shared here after release.",
          steps: ["The official App Store listing is not published yet.", "Please check this page again after the launch announcement.", "No external App Store link is active at this time."],
        },
      };

      if (kind === "qr" || kind === "apk") {
        const isQr = kind === "qr";
        downloadPanel.appendChild(el("p", { class: "nw-download-panel-eyebrow" }, isQr ? "SCAN & INSTALL" : "DIRECT ANDROID DOWNLOAD"));
        downloadPanel.appendChild(el("h3", { class: "nw-download-panel-title" }, isQr ? "Download using QR Code" : "Download Maa See Care APK"));
        if (!apkLive) {
          downloadPanel.appendChild(el("div", { class: "nw-download-panel-status", role: "status" }, [
            el("strong", {}, "APK Coming Soon"),
            el("p", {}, comingSoonMessage || "The official Maa See Care Android app will be available here after the Admin enables APK downloads."),
          ]));
          downloadPanel.appendChild(el("p", { class: "nw-download-panel-note" }, "QR Code and APK Download will become active together when APK Download is turned ON in the Admin Portal."));
          return;
        }
        if (isQr) {
          const qrWrap = el("div", { class: "nw-download-qr-wrap" }, [
            el("img", {
              class: "nw-download-qr",
              src: "https://api.qrserver.com/v1/create-qr-code/?size=240x240&format=png&data=" + encodeURIComponent(safeApkHref),
              alt: "QR code for the official Maa See Care APK download",
              loading: "lazy",
            }),
          ]);
          downloadPanel.appendChild(qrWrap);
          downloadPanel.appendChild(el("p", { class: "nw-download-panel-note" }, "Scan this code with your phone camera to open the same official APK download link."));
          downloadPanel.appendChild(el("a", { class: "nw-btn nw-btn-gold nw-download-panel-action", href: safeApkHref, target: "_blank", rel: "noopener noreferrer" }, "Open APK Download Link"));
        } else {
          downloadPanel.appendChild(el("p", { class: "nw-download-panel-copy" }, "The verified Android APK is available. Download it from the official Maa See Care link below."));
          downloadPanel.appendChild(el("a", { class: "nw-btn nw-btn-gold nw-download-panel-action", href: safeApkHref, target: "_blank", rel: "noopener noreferrer" }, "Download APK"));
          downloadPanel.appendChild(el("ol", { class: "nw-download-panel-steps" }, [
            el("li", {}, "Tap Download APK and wait for the file to finish downloading."),
            el("li", {}, "Open the downloaded APK file on your Android phone."),
            el("li", {}, "If Android asks, allow installation from this trusted source, then continue."),
            el("li", {}, "Open Maa See Care and sign in or create your account."),
          ]));
          downloadPanel.appendChild(el("p", { class: "nw-download-panel-note" }, "Only install APK files served through the official Maa See Care download link."));
        }
        return;
      }

      const info = panelCopy[kind] || panelCopy.play;
      downloadPanel.appendChild(el("p", { class: "nw-download-panel-eyebrow" }, "OFFICIAL STORE"));
      downloadPanel.appendChild(el("h3", { class: "nw-download-panel-title" }, info.title));
      downloadPanel.appendChild(el("span", { class: "nw-download-store-status" }, info.status));
      downloadPanel.appendChild(el("p", { class: "nw-download-panel-copy" }, info.description));
      downloadPanel.appendChild(el("ol", { class: "nw-download-panel-steps" }, info.steps.map((step) => el("li", {}, step))));
    }

    function openDownloadPanel(kind) {
      if (downloadOverlay) closeDownloadDrawer();
      downloadDrawerOpen = true;
      const closeButton = el("button", { type: "button", class: "nw-download-drawer-close", "aria-label": "Close download details", onclick: closeDownloadDrawer }, "×");
      downloadPanel = el("div", { class: "nw-download-drawer-panel", role: "dialog", "aria-modal": "true", "aria-label": "Download options" }, [
        el("div", { class: "nw-download-drawer-head" }, [
          el("div", {}, [
            el("p", { class: "nw-download-panel-eyebrow" }, "MAA SEE CARE"),
            el("h2", { class: "nw-download-drawer-heading" }, "Download options"),
          ]),
          closeButton,
        ]),
      ]);
      downloadOverlay = el("div", {
        class: "nw-download-drawer-backdrop",
        onclick: (event) => { if (event.target === downloadOverlay) closeDownloadDrawer(); },
      }, [downloadPanel]);
      renderDownloadPanel(kind);
      document.body.appendChild(downloadOverlay);
      requestAnimationFrame(() => downloadOverlay?.classList.add("is-open"));
      closeButton.focus();
    }

    const downloadOptions = [
      { key: "play", title: "Google Play", sub: "Coming Soon", icon: "play" },
      { key: "qr", title: "QR Code", sub: apkLive ? "Scan to download APK" : "Available when APK is ON", icon: "qr" },
      { key: "apk", title: "APK Download", sub: apkLive ? "Direct Android download" : "Coming Soon", icon: "apk" },
      { key: "apple", title: "Apple Store", sub: "Coming Soon", icon: "apple" },
    ];
    const download = el("section", { id: "download", class: "nw-container nw-download-wrap" }, [
      el("div", { class: "nw-download-heading" }, [
        el("div", {}, [
          el("p", { class: "nw-eyebrow" }, "OFFICIAL APP ACCESS"),
          el("h2", { class: "nw-h2" }, T.downloadTitle),
          el("p", { class: "nw-sub" }, "Choose how you want to get Maa See Care. Android APK and QR access are controlled together from the Admin Portal."),
        ]),
      ]),
      el("div", { class: "nw-download-options" }, downloadOptions.map((option) =>
        el("button", {
          type: "button",
          class: "nw-download-option",
          onclick: () => openDownloadPanel(option.key),
          "aria-label": option.title + " — " + option.sub,
        }, [
          el("span", { class: "nw-download-option-icon nw-download-icon-" + option.icon }, [
            option.icon === "play"
              ? el("svg", { viewBox: "0 0 24 24", width: "34", height: "34", "aria-hidden": "true" }, [
                  el("path", { fill: "#00A0FF", d: "M3.6 2.2c-.3.3-.5.8-.5 1.4v16.8c0 .6.2 1.1.5 1.4l.1.1L13 12.1v-.2L3.7 2.1l-.1.1z" }),
                  el("path", { fill: "#FFBC00", d: "M16.1 15.2 13 12.1v-.2l3.1-3.1.1.1 3.7 2.1c1 .6 1 1.6 0 2.2l-3.8 2z" }),
                  el("path", { fill: "#00F076", d: "m16.2 15.1-3.2-3.2L3.6 21.8c.4.4 1 .4 1.7 0l10.9-6.7z" }),
                  el("path", { fill: "#FF3A44", d: "M16.2 8.7 5.3 2C4.6 1.6 4 1.7 3.6 2l9.4 9.9 3.2-3.2z" }),
                ])
              : option.icon === "apple"
                ? el("span", { class: "nw-download-apple-mark", "aria-hidden": "true" }, "●")
                : option.icon === "qr"
                  ? el("span", { class: "nw-download-symbol", "aria-hidden": "true" }, "▦")
                  : el("span", { class: "nw-download-symbol", "aria-hidden": "true" }, "↓"),
          ]),
          el("strong", { class: "nw-download-option-title" }, option.title),
          el("span", { class: "nw-download-option-sub" }, option.sub),
          (option.key === "play" || option.key === "apple") ? el("span", { class: "nw-download-coming-pill" }, "Coming Soon") : null,
        ])
      )),
      el("p", { class: "nw-download-control-note" }, apkLive
        ? "APK Download and QR Code are live because APK downloads are enabled in the Admin Portal."
        : "APK Download and QR Code will both go live automatically when the Admin enables APK downloads."),
    ]);
    
    /* FOOTER */
    const footer = el("footer", { class: "nw-footer" }, [
      el("div", { class: "nw-container nw-footer-grid" }, [
        el("div", {}, [
          el("img", { src: "/assets/logo-transparent.png", alt: "Maa See Care", class: "nw-logo nw-footer-logo" }),
          el("p", { class: "nw-footer-blurb" }, T.footerBlurb),
          badge("Preview build", "plum"),
        ]),
        el("nav", {}, [el("h3", {}, T.footerJourneys), el("div", { class: "nw-footer-links" }, JOURNEYS.map((j) => el("button", { type: "button", onclick: onOpenAdmin }, lang === "hi" ? j.titleHi : j.title)))]),
        el("nav", {}, [el("h3", {}, T.footerCompany), el("div", { class: "nw-footer-links" }, [
          el("a", { href: "#download", onclick: sectionLink("download") }, "Download the app"),
          el("button", { type: "button", onclick: () => openPolicy("PRIVACY") }, T.policy),
          el("button", { type: "button", onclick: () => openPolicy("DPDP") }, "DPDP & 2027"),
          el("button", { type: "button", onclick: onOpenAdmin }, T.staffLogin + " →"),
        ])]),
        el("div", {}, [el("h3", {}, T.footerContact), el("p", { class: "nw-footer-note" }, "grievance@maaseecare.app"), el("p", { class: "nw-footer-note" }, T.footerContactNote)]),
      ]),
      el("div", { class: "nw-container nw-footer-bottom" }, [el("span", {}, T.copyright), el("span", {}, T.legal)]),
    ]);

    root.appendChild(el("div", { class: "nw-site" }, [
      el("a", { class: "nw-skip", href: "#main" }, "Skip to main content"),
      header,
      el("main", { id: "main" }, [hero, journeys, how, tracking, fertility, ai, records, reviewsSection, download]),
      footer,
    ]));
  }

  // Live sync: poll the worker every 8s so any change an admin saves in the
  // portal (founder, reviews, plans, APK config, banner, etc.) appears on the
  // public website automatically — without a manual reload.
  const API_BASE = String(apiBase || "https://maaseecare-payment-gateway.drvermasingod.workers.dev").replace(/\/+$/, "");
  const makeKey = (rc, rv) => {
    const payload = rv && typeof rv === "object" && !Array.isArray(rv) ? rv : { reviews: rv };
    return JSON.stringify({ apk: rc?.apkAccess, plans: rc?.plans, reviews: payload.reviews, founder: payload.founder });
  };
  let lastKey = makeKey(remoteConfig, reviewsData);
  if (window.__mscLiveSyncTimer) {
    clearInterval(window.__mscLiveSyncTimer);
    window.__mscLiveSyncTimer = null;
  }
  window.__mscLiveSyncTimer = setInterval(async () => {
    if (document.hidden) return;
    try {
      const [rc, rv] = await Promise.all([
        fetch(`${API_BASE}/api/app/remote-config`, { cache: "no-store" }).then((r) => (r.ok ? r.json() : null)).catch(() => null),
        fetch(`${API_BASE}/api/reviews/public`, { cache: "no-store" }).then((r) => (r.ok ? r.json() : null)).catch(() => null),
      ]);
      const nextKey = makeKey(rc || remoteConfig, rv || reviewsData);
      if (nextKey === lastKey) return;
      lastKey = nextKey;
      const savedScroll = window.scrollY;
      renderPublicLanding({ root, remoteConfig: rc || remoteConfig, reviewsData: rv || reviewsData, onOpenAdmin, apiBase });
      window.scrollTo(0, savedScroll);
    } catch (_) { /* transient network issue — keep current page */ }
  }, 8000);

  renderPage();
}
