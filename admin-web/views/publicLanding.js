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
  folder: "M3 7a2 2 0 0 1 2-2h5l2 2h7a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7zM3 10h18",
  bell: "M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9M10 21h4",
  calendar: "M4 5h16a1 1 0 0 1 1 1v14H3V6a1 1 0 0 1 1-1zM8 3v4m8-4v4M3 10h18",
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

function playLandingPreview(message, lang, btn) {
  const original = btn ? btn.textContent : "";
  const setLabel = (v) => { if (btn) btn.textContent = v; };
  if (!("speechSynthesis" in window) || !("SpeechSynthesisUtterance" in window)) {
    setLabel("Audio unavailable in this browser");
    setTimeout(() => setLabel(original), 2500);
    return;
  }
  window.speechSynthesis.cancel();
  const utterance = new SpeechSynthesisUtterance(message);
  utterance.lang = lang === "hi" ? "hi-IN" : "en-IN";
  utterance.rate = 0.96;
  setLabel("Playing preview…");
  utterance.onend = () => setLabel(original);
  utterance.onerror = () => {
    setLabel("Preview blocked by browser");
    setTimeout(() => setLabel(original), 2500);
  };
  window.speechSynthesis.speak(utterance);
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
    downloadSub: "Official Android app. Install only through our verified release channels.",
    downloadSteps: ["Use an official channel shown above", "Install the app", "Sign in with the same account — journeys, records and plans sync instantly"],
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
  let downloadDrawerOpen = false;
  let qrDownloadOpen = false;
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
  const apkLive = apk.apkDownloadEnabled === true && Boolean(safeApkHref);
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
    if (e.key === "Escape") { if (policyOverlay) closePolicy(); else if (qrDownloadOpen) { document.querySelector(".msc-qr-poster-backdrop")?.remove(); qrDownloadOpen = false; } else if (downloadDrawerOpen) { document.querySelector(".nw-download-drawer-backdrop")?.remove(); downloadDrawerOpen = false; } else if (drawerOpen) { drawerOpen = false; renderPage(); } }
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
          el("button", { type: "button", class: "nw-menu", "aria-label": "Menu", onclick: () => { drawerOpen = !drawerOpen; renderPage(); } }, "Menu"),
        ]),
      ]),
      drawerOpen ? el("nav", { class: "nw-drawer" }, [
        el("a", { href: "#journeys", onclick: (e) => { sectionLink("journeys")(e); drawerOpen = false; } }, T.nav.journeys),
        el("a", { href: "#how", onclick: (e) => { sectionLink("how")(e); drawerOpen = false; } }, T.nav.how),
        el("a", { href: "#tracking", onclick: (e) => { sectionLink("tracking")(e); drawerOpen = false; } }, T.nav.tracking),
        el("button", { type: "button", onclick: () => { drawerOpen = false; renderPage(); openPolicy("PRIVACY"); } }, T.policy),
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
          el("div", { class: "nw-hero-preview-frame" }, [
          el("div", { class: "nw-belly" }, [
            el("img", { src: "/assets/belly-3d.png", alt: "", class: "nw-belly-frame nw-f1" }),
            el("img", { src: "/assets/belly-3d-b.png", alt: "", class: "nw-belly-frame nw-f2" }),
            el("img", { src: "/assets/belly-3d-c.png", alt: "", class: "nw-belly-frame nw-f3" }),
          ]),
          el("div", { class: "nw-device-timeline", "aria-hidden": "true" }, [
            el("div", { class: "nw-device-topbar" }, [el("span", {}, "MY PREGNANCY"), el("span", {}, "WEEK 20")]),
            el("div", { class: "nw-device-progress" }, [el("span", {})]),
            el("div", { class: "nw-device-events" }, [
              el("div", { class: "nw-device-event is-done" }, [el("span", { class: "nw-device-event-dot" }), el("span", {}, "First trimester"), el("small", {}, "Completed")]),
              el("div", { class: "nw-device-event is-current" }, [el("span", { class: "nw-device-event-dot" }), el("span", {}, "Anomaly scan window"), el("small", {}, "This week")]),
              el("div", { class: "nw-device-event" }, [el("span", { class: "nw-device-event-dot" }), el("span", {}, "Glucose screening"), el("small", {}, "Weeks 24–28")]),
            ]),
          ]),
          el("div", { class: "nw-float-card nw-float-top" }, [
            el("p", { class: "nw-card-kicker" }, T.weekCard),
            el("p", { class: "nw-card-title" }, T.weekCardTitle),
            el("div", { class: "nw-progress" }, [el("div", { class: "nw-progress-fill" })]),
          ]),
          el("div", { class: "nw-float-card nw-float-bottom" }, [
            el("p", { class: "nw-card-kicker" }, T.reminderLabel),
            el("p", { class: "nw-card-title" }, T.reminderTitle),
            el("p", { class: "nw-card-sub" }, T.reminderSub),
          ]),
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
            el("span", { class: "nw-step-icon" }, `0${i + 1}`),
            el("h3", {}, [el("span", { class: "nw-step-num" }, `0${i + 1}`), s.t]),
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
        el("ul", { class: "nw-checklist" }, T.pregItems.map((x) => {
          const li = el("li", {}, [el("span", { class: "nw-list-check", "aria-hidden": "true" }), el("span", {}, x)]);
          const mark = li.querySelector(".nw-list-check");
          if (mark) mark.innerHTML = '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 13l4 4L19 7"/></svg>';
          return li;
        })),
        el("div", { class: "nw-badges" }, [el("span", { class: "nw-badge nw-badge-clinical-pending" }, [el("span", { class: "nw-badge-dot" }), T.pregBadge1]), badge(T.pregBadge2, "plum")]),
      ]),
    ]);

    /* FERTILITY */
    const fertility = el("section", { class: "nw-section nw-shell" }, [
      el("div", { class: "nw-container nw-split" }, [
        el("div", {}, [
          heading(T.fertEyebrow, T.fertTitle, T.fertSub),
          el("ul", { class: "nw-feature-grid" }, T.fertItems.map((x) => el("li", { class: "nw-feature" }, [el("span", { class: "nw-feature-bullet", "aria-hidden": "true" }, "•"), el("span", {}, x)]))),
          el("button", { type: "button", class: "nw-btn nw-btn-plum", onclick: onOpenAdmin }, [T.exploreJourney, " →"]),
        ]),
        el("div", { class: "nw-image-round" }, el("img", { src: "/assets/real-ttc.jpg", alt: "Fertility journey", loading: "lazy" })),
      ]),
    ]);

    /* AI */
    const ai = el("section", { class: "nw-section nw-container" }, [
      heading(T.aiEyebrow, T.aiTitle, T.aiSub, false, true),
      el("div", { class: "nw-cards-2" }, [
        el("div", { class: "nw-card" }, [
          el("span", { class: "nw-card-icon nw-icon-rose" }, "AI"),
          el("h3", {}, T.aiVoiceTitle),
          el("p", {}, T.aiVoiceDesc),
          el("div", { class: "nw-preview-actions" }, [el("button", { type: "button", class: "nw-preview-btn", onclick: (e) => playLandingPreview("Your weekly pregnancy update is ready. Here are your care reminders and helpful highlights.", lang, e.currentTarget) }, ["▶", " Voice preview"])]),
        ]),
        el("div", { class: "nw-card" }, [
          el("span", { class: "nw-card-icon nw-icon-plum" }, "AI"),
          el("h3", {}, T.aiChatTitle),
          el("p", {}, T.aiChatDesc),
          el("div", { class: "nw-preview-actions" }, [el("button", { type: "button", class: "nw-preview-btn nw-preview-btn-alt", onclick: (e) => playLandingPreview("Hello. You can ask about your pregnancy week, fertility journey, newborn care and reminders. This is a scripted preview.", lang, e.currentTarget) }, ["▶", " Scripted preview"])]),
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
            el("div", { class: "nw-record" }, [el("span", { class: "nw-record-icon", "aria-hidden": "true" }, [icon("folder", 30), icon("bell", 30), icon("calendar", 30)][i]), el("p", { class: "nw-record-title" }, r.t), el("p", { class: "nw-record-desc" }, r.d)]))),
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
          : null,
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

    /* DOWNLOAD — four distinct channel cards with accurate availability labels */
    const dlLive = Boolean(apkLive && safeApkHref);
    const downloadOptions = [
      { key: "play", title: "Google Play", desc: "Official Play Store listing", sub: "Coming Soon", tone: "play", icon: "play" },
      { key: "apple", title: "App Store", desc: "For iOS devices", sub: "Coming Soon", tone: "apple", icon: "apple" },
      { key: "qr", title: "Scan QR", desc: dlLive ? "Scan to install APK" : "QR available at release", sub: dlLive ? "Ready" : "Coming Soon", tone: "qr", icon: "qr" },
      { key: "apk", title: "Download APK", desc: dlLive ? "Direct Android install" : "Official Android release", sub: dlLive ? "Direct download" : "Coming Soon", tone: "apk", icon: "apk" },
    ];
    const dlNote = el("p", { class: "dl-note", role: "status" }, dlLive
      ? "Choose your verified official channel below."
      : "Official Android release is being prepared — no fake download buttons until publication.");
    const download = el("section", { id: "download", class: "nw-download-wrap dl-section" }, [
      el("div", { class: "nw-container" }, [
        heading("Get the app", "Take Maa See Care with you", "Install only through our verified official channels — every channel shows its real status.", false, true),
        el("div", { class: "dl-grid" }, []),
        dlNote,
      ]),
    ]);
    const downloadTabs = download.querySelector(".dl-grid");

    function openQrDownloadPoster() {
      if (!dlLive || !safeApkHref || qrDownloadOpen) return;
      const downloadUrl = new URL(safeApkHref);
      downloadUrl.searchParams.set("source", "qr");
      const qrImageUrl = "https://api.qrserver.com/v1/create-qr-code/?size=520x520&format=png&ecc=H&margin=10&color=171126&bgcolor=ffffff&data=" + encodeURIComponent(downloadUrl.toString());
      qrDownloadOpen = true;
      const closePoster = () => { document.querySelector(".msc-qr-poster-backdrop")?.remove(); qrDownloadOpen = false; };
      const backdrop = el("div", { class: "msc-qr-poster-backdrop", role: "dialog", "aria-modal": "true", "aria-label": "Maa See Care APK download QR code", onclick: (event) => { if (event.target === backdrop) closePoster(); } }, [
        el("button", { type: "button", class: "msc-qr-poster-close", "aria-label": "Close QR code", onclick: closePoster }, "×"),
        el("div", { class: "msc-qr-poster", onclick: (event) => event.stopPropagation() }, [
          el("div", { class: "msc-qr-poster-hero" }, [
            el("img", { class: "msc-qr-poster-logo", src: "/assets/logo-transparent.png", alt: "Maa See Care — mother and baby care logo" }),
          ]),
          el("div", { class: "msc-qr-poster-scan" }, "▣  SCAN HERE"),
          el("div", { class: "msc-qr-poster-code-frame" }, [
            el("img", { class: "msc-qr-poster-code", src: qrImageUrl, alt: "Scan to download the official Maa See Care Android APK", loading: "eager" }),
            el("span", { class: "msc-qr-poster-code-logo-wrap", "aria-hidden": "true" }, [
              el("img", { class: "msc-qr-poster-code-logo", src: "/assets/maaseecare-emblem.png", alt: "" }),
            ]),
          ]),
          el("a", { class: "msc-qr-poster-download", href: downloadUrl.toString() }, [el("span", {}, "↓"), " SCAN TO DOWNLOAD"]),
          el("div", { class: "msc-qr-poster-steps" }, [
            el("div", {}, [el("b", {}, "1"), el("span", {}, "▣"), el("strong", {}, "Open Camera")]),
            el("div", {}, [el("b", {}, "2"), el("span", {}, "▦"), el("strong", {}, "Scan QR")]),
            el("div", {}, [el("b", {}, "3"), el("span", {}, "↓"), el("strong", {}, "Tap Download")]),
          ]),
          el("p", { class: "msc-qr-poster-foot" }, "Take Maa See Care with you"),
        ]),
      ]);
      document.body.appendChild(backdrop);
      backdrop.querySelector(".msc-qr-poster-close")?.focus();
    }



    function makeDownloadIcon(kind) {
      const ns = "http://www.w3.org/2000/svg";
      const svg = document.createElementNS(ns, "svg");
      svg.setAttribute("viewBox", "0 0 48 48");
      svg.setAttribute("width", "25");
      svg.setAttribute("height", "25");
      svg.setAttribute("aria-hidden", "true");
      svg.setAttribute("focusable", "false");
      const add = (tag, attrs) => {
        const node = document.createElementNS(ns, tag);
        Object.entries(attrs).forEach(([key, value]) => node.setAttribute(key, value));
        svg.appendChild(node);
      };
      if (kind === "play") {
        add("path", { d: "M8 5.8c-.8.5-1.2 1.3-1.2 2.5v31.4c0 1.2.4 2 1.2 2.5L26 24 8 5.8Z", fill: "#20c879" });
        add("path", { d: "m8 5.8 22.1 12.8-7.1 7.1L8 5.8Z", fill: "#35a7f2" });
        add("path", { d: "m8 42.2 22.1-12.8-7.1-7.1L8 42.2Z", fill: "#f5c342" });
        add("path", { d: "m30.1 18.6 8.1 4.7c1.8 1 1.8 2.4 0 3.4l-8.1 4.7-7.1-7.4 7.1-5.4Z", fill: "#ed5565" });
      } else if (kind === "apple") {
        add("path", { d: "M33.2 25.1c0-5.1 4.2-7.6 4.4-7.7-2.4-3.5-6.1-4-7.4-4.1-3.1-.3-6 1.8-7.6 1.8-1.7 0-4.2-1.8-6.9-1.7-3.5.1-6.7 2-8.5 5.1-3.7 6.4-.9 15.8 2.7 21 1.8 2.5 3.8 5.3 6.5 5.2 2.6-.1 3.6-1.7 6.8-1.7 3.1 0 4 1.7 6.8 1.6 2.8-.1 4.6-2.5 6.3-5.1 2-2.9 2.8-5.8 2.8-5.9-.1 0-5.9-2.3-5.9-8.5ZM28.2 9.9c1.4-1.7 2.3-4.1 2.1-6.5-2.1.1-4.7 1.4-6.2 3.1-1.3 1.5-2.4 3.9-2.1 6.2 2.4.2 4.8-1.2 6.2-2.8Z", fill: "currentColor" });
      } else if (kind === "qr") {
        const cells = [[4,4,12],[32,4,12],[4,32,12],[8,8,4],[36,8,4],[8,36,4],[20,4,4],[20,12,4],[28,20,4],[20,28,4],[32,28,4],[20,36,4],[28,36,4],[36,20,4],[12,20,4],[4,20,4],[16,16,4],[24,24,4],[12,28,4],[36,36,4]];
        cells.forEach(([x,y,w]) => add("rect", { x, y, width:w, height:w, rx:"1", fill:"currentColor" }));
        [[4,4],[32,4],[4,32]].forEach(([x,y]) => {
          add("rect", { x, y, width:"12", height:"12", rx:"1", fill:"none", stroke:"currentColor", "stroke-width":"3" });
          add("rect", { x:x+4, y:y+4, width:"4", height:"4", fill:"currentColor" });
        });
      } else {
        add("path", { d: "M14 17.5 10.8 12m22.4 5.5 3.2-5.5M8 21h32v17a3 3 0 0 1-3 3H11a3 3 0 0 1-3-3V21Z", fill:"none", stroke:"#8bd34f", "stroke-width":"2.8", "stroke-linecap":"round", "stroke-linejoin":"round" });
        add("path", { d: "M13 21a11 11 0 0 1 22 0M16 27v6m16-6v6M4 24v10m40-10v10", fill:"none", stroke:"#8bd34f", "stroke-width":"2.8", "stroke-linecap":"round" });
        add("path", { d: "M24 4v9m-4-4 4 4 4-4", fill:"none", stroke:"#40d8ff", "stroke-width":"2.8", "stroke-linecap":"round", "stroke-linejoin":"round" });
      }
      svg.classList.add("msc-brand-icon", `msc-brand-icon-${kind}`);
      return svg;
    }


    downloadOptions.forEach((option) => {
      const isLive = (option.key === "apk" || option.key === "qr") && dlLive;
      const card = el("button", {
        type: "button",
        class: `dl-card dl-${option.tone} ${isLive ? "dl-live" : "dl-soon"}`,
        "data-download-key": option.key,
        "aria-label": `${option.title} — ${option.sub}`,
        onclick: () => {
          if (option.key === "apk" && isLive && safeApkHref) {
            const u = new URL(safeApkHref);
            u.searchParams.set("source", "apk");
            window.location.assign(u.toString());
          } else if (option.key === "qr" && isLive && safeApkHref) {
            const u = new URL(safeApkHref);
            u.searchParams.set("source", "qr");
            openQrDownloadPoster();
          } else {
            dlNote.textContent = `${option.title}: Coming Soon on the official ${option.key === "apple" ? "iOS" : "Android"} release channel. Please avoid unverified APKs.`;
          }
        },
      }, [
        el("span", { class: "dl-icon" }, [makeDownloadIcon(option.icon)]),
        el("span", { class: "dl-body" }, [
          el("strong", {}, option.title),
          el("small", {}, option.desc),
        ]),
        el("span", { class: "dl-status" }, option.sub),
      ]);
      downloadTabs.appendChild(card);
    });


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
