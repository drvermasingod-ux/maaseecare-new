import { el, clearNode, formatCurrencyInr } from "../dom.js";
import { createScenePreviewSvg } from "../watermark3d.js";

const COPY = {
  en: {
    skipLink: "Skip to main content",
    brandTag: "Maternal & Fertility Care",
    nav: {
      journeys: "Journeys",
      how: "How it works",
      tracking: "Tracking",
      ai: "Companions",
      plans: "Plans",
      reviews: "Stories",
    },
    navLabel: "Primary navigation",
    drawerLabel: "Mobile menu",
    loginBtn: "Login",
    staffLogin: "Admin / Staff Login",
    pcpndtBadge: "PCPNDT Compliant",
    bilingualBadge: "Hindi & English",
    heroTitleA: "Every journey to motherhood deserves ",
    heroTitleEm: "care, confidence and support.",
    heroDesc:
      "From your first hopeful cycle to your baby's early milestones — calm, structured maternal and fertility guidance built for Indian families.",
    exploreCta: "Explore Our Care",
    downloadCta: "Download App",
    comingSoonCta: "APK Coming Soon",
    heroDisclaimer:
      "Educational wellness companion, not a medical device. Maa See Care never predicts fetal sex and never replaces your qualified doctor's advice.",
    heroAlt:
      "Smiling Indian woman relaxing in a bright, calm maternal and fertility clinic lounge",
    previewKicker: "Real Feature Preview",
    previewTitle: "LMP-based Week & Day Tracking",
    previewSub: "Calculates your current week, trimester and estimated due date",
    journeysEyebrow: "Four Healthcare Journeys",
    journeysTitle: "Wherever you are today, we meet you there",
    journeysSub:
      "Each care track opens its own dashboard, timeline and reminders — and you can transition between stages whenever life moves forward.",
    exploreJourney: "Explore journey",
    alsoIncluded:
      "Also included: Maternal wellness beyond pregnancy — organized health records, reports and routine care reminders.",
    journeys: [
      {
        key: "pregnant",
        modClass: "msc-j-featured",
        tag: "Pregnancy Care",
        title: "I am pregnant",
        desc: "A week-by-week educational companion from your first positive test to welcoming your newborn, built around calm preparation and timely doctor visits.",
        img: "/assets/womb-sphere.jpg",
        alt: "Serene illustrative translucent womb sphere showing a peacefully resting fetus",
        bullets: [
          "LMP onboarding with week, day and estimated due date",
          "Week-matched educational illustrations and milestones",
          "Nutrition, rest, appointment windows and warning signs",
        ],
      },
      {
        key: "ttc",
        modClass: "msc-j-ttc",
        tag: "Natural Conception",
        title: "Trying to conceive",
        desc: "Clear cycle awareness, fertile-window education and symptom logs without overwhelming jargon.",
        img: "/assets/journey-ttc.jpg",
        alt: "Watercolor lotus bloom symbolizing calm cycle wellness and renewal",
        bullets: [
          "Cycle & symptom logging",
          "Fertile-window education",
          "Clinic test & note records",
        ],
      },
      {
        key: "ivf",
        modClass: "msc-j-ivf",
        tag: "Clinical Treatment",
        title: "IVF & IUI treatment",
        desc: "Structured stage tracking from evaluation and stimulation through retrieval, transfer, scans and expenses.",
        img: "/assets/journey-ivf.jpg",
        alt: "Smiling Indian woman seated comfortably inside a sunlit fertility clinic",
        bullets: [
          "Stage-wise IUI & IVF timeline",
          "Prescription-based reminders",
          "Reports, scans & expense logs",
        ],
      },
      {
        key: "postpartum",
        modClass: "msc-j-postpartum",
        tag: "Fourth Trimester",
        title: "Postpartum & newborn",
        desc: "Gentle recovery guidance alongside baby feeding, sleep, growth and vaccination tracking.",
        img: "/assets/journey-postpartum.jpg",
        alt: "Warm watercolor illustration of a mother cradling a swaddled newborn",
        bullets: [
          "Mother's recovery check-ins",
          "Feeding, sleep & growth logs",
          "Immunisation reminder dates",
        ],
      },
    ],
    howEyebrow: "How Maa See Care Works",
    howTitle: "Four calm steps to organized care",
    howSub: "Simple onboarding designed so you stay informed without feeling overwhelmed.",
    steps: [
      { num: "01", title: "Choose your journey", desc: "Select pregnancy, trying to conceive, IVF/IUI, newborn care or wellness. Switch tracks anytime." },
      { num: "02", title: "Set your preferences", desc: "Enter only what you consent to share — language, dates and reminder preferences stay editable." },
      { num: "03", title: "Follow your timeline", desc: "Your week, cycle day or recovery stage updates automatically with matched guidance and visuals." },
      { num: "04", title: "Stay on schedule", desc: "Receive appointment, medication and vaccination reminders in one private, reassuring space." },
    ],
    pregEyebrow: "Pregnancy Tracking",
    pregTitle: "Week-accurate, clearly illustrated, medically honest",
    pregSub:
      "Enter your last menstrual period once. Maa See Care calculates your week, day and estimated due date, pairing educational context with practical preparation.",
    pregCaption: "Illustrative educational artwork — not a diagnostic scan.",
    pregItems: [
      "Current week & day with trimester context",
      "Estimated due date derived from your LMP entry",
      "Week-matched educational baby development overview",
      "Common body changes, nutrition and rest guidance",
      "Appointment windows and symptoms requiring a doctor",
    ],
    pregBadge1: "Educational guidance",
    pregBadge2: "Never predicts fetal sex",
    fertEyebrow: "Fertility & IVF / IUI",
    fertTitle: "From hopeful cycles to treatment milestones, one clear record",
    fertSub:
      "Whether trying naturally or working with a fertility specialist, keep every cycle, scan, medication reminder and expense organized without implying guaranteed outcomes.",
    fertItems: [
      "Natural cycle & symptom tracking",
      "Fertility evaluation & report storage",
      "Scans, blood tests & doctor notes",
      "IUI & IVF stage-based timeline",
      "Prescription-aligned medication alerts",
      "Clear treatment expense logs",
    ],
    fertTimelineTitle: "Typical treatment journey view",
    fertStages: [
      { n: "1", t: "Natural trying & evaluation", d: "Cycle history, baseline blood work and consultation notes." },
      { n: "2", t: "Monitoring & scans", d: "Ultrasound dates, lab reports and prescription schedules." },
      { n: "3", t: "IUI / IVF procedures", d: "Stimulation, retrieval, transfer/FET or IUI visit milestones." },
      { n: "4", t: "Follow-up & expense log", d: "Post-procedure reminders and transparent cost tracking." },
    ],
    bondEyebrow: "Mother & Baby Experience",
    bondTitle: "Gentle brand moments celebrating motherhood",
    bondSub:
      "Inspired by the official Maa See Care emblem — restrained animated scenes designed to honor warmth and connection without distracting from your care information.",
    bondScenes: [
      { id: "feeding", title: "Nurturing & Feeding", desc: "A calm moment celebrating early bonding and attentive care." },
      { id: "tossing", title: "Joyful Laughter", desc: "Warm playful connection honoring happiness across early childhood." },
      { id: "chasing", title: "Growing Together", desc: "Gentle movement illustrating milestone steps and shared smiles." },
    ],
    aiEyebrow: "AI Companions",
    aiTitle: "Thoughtful assistance that respects medical limits",
    aiSub:
      "Bilingual voice and text companions designed for clear everyday education and reminders — never replacing a qualified clinician.",
    aiVoiceTitle: "Baby Voice Assistant",
    aiVoiceDesc:
      "Listen to spoken summaries of your current week, gentle self-care reminders and milestones in Hindi or English. Voice persona options relate strictly to tone — never fetal sex.",
    aiVoiceTags: ["Hindi & English audio", "Reminder read-aloud"],
    aiChatTitle: "Care Chatbot & Guidance",
    aiChatDesc:
      "Ask everyday pregnancy, cycle, IVF/IUI or newborn-care questions. Built with clear safety guardrails that escalate concerning symptoms directly to a doctor.",
    aiChatTags: ["Doctor escalation prompts", "PCPNDT-safe responses"],
    aiSafetyNote:
      "Medical safety notice: AI guidance is informational only and may not reflect your unique clinical history. For bleeding, severe pain, fever, reduced fetal movement or emergencies, contact your doctor immediately or call 108 / 112.",
    plansEyebrow: "Subscription Plans",
    plansTitle: "Transparent plans synced from our Admin Portal",
    plansSub:
      "Active pricing and family-sharing limits load directly from live configuration. No hardcoded prices or hidden charges.",
    daysLabel: "Days",
    seatSingular: "Family Seat",
    seatPlural: "Family Seats",
    reviewsEyebrow: "Client Reviews",
    reviewsTitle: "Real stories we earn, never invent",
    reviewsEmptyTitle: "No published reviews yet",
    reviewsEmptySub:
      "Maa See Care never fabricates testimonials or ratings. Verified, consented reviews submitted by real clients will appear here automatically.",
    reviewsEmptyBadge: "Awaiting consented client stories",
    founderEyebrow: "Message From Our Founder",
    founderFallbackMsg:
      "Maa See Care was built from a simple commitment — every woman deserves clear, empathetic and respectful support across every stage of motherhood.",
    downloadTitle: "Take Maa See Care with you",
    downloadSub:
      "Install the official Android app when available to keep your journeys, reminders and records organized privately.",
    downloadSteps: [
      "Download only through our verified official release channel.",
      "Sign in securely to sync your journeys and reminders.",
      "Control privacy, consents and family sharing in Settings.",
    ],
    footerBlurb:
      "A calm, clinician-aligned companion for trying to conceive, pregnancy, IVF/IUI treatment, postpartum recovery and newborn care.",
    footerBadge: "Educational wellness companion",
    footerCols: {
      journeys: "Journeys",
      company: "Company",
      contact: "Contact & Trust",
    },
    footerLinks: {
      download: "Download the app",
      privacy: "Privacy Policy",
      dpdp: "DPDP Act & May 2027",
      terms: "Terms & PCPNDT",
    },
    footerContactNote:
      "Verified helpline numbers and registered address will be published here once officially confirmed.",
    footerCopyright: "© 2026 Maa See Care. Official brand logo preserved.",
    footerLegal:
      "Maa See Care does not identify or predict fetal sex, in strict compliance with India's PCPNDT Act, 1994. Content is educational and never replaces advice from a qualified doctor.",
  },
  hi: {
    skipLink: "मुख्य सामग्री पर जाएँ",
    brandTag: "मातृत्व और फ़र्टिलिटी देखभाल",
    nav: {
      journeys: "यात्राएँ",
      how: "कैसे काम करता है",
      tracking: "ट्रैकिंग",
      ai: "स्मार्ट साथी",
      plans: "प्लान",
      reviews: "अनुभव",
    },
    navLabel: "मुख्य नेविगेशन",
    drawerLabel: "मोबाइल मेनू",
    loginBtn: "लॉगिन",
    staffLogin: "एडमिन / स्टाफ लॉगिन",
    pcpndtBadge: "PCPNDT सुरक्षित",
    bilingualBadge: "हिंदी व अंग्रेज़ी",
    heroTitleA: "मातृत्व की हर यात्रा को मिले ",
    heroTitleEm: "देखभाल, भरोसा और सच्चा साथ।",
    heroDesc:
      "पहले साइकिल से लेकर बच्चे के शुरुआती पड़ावों तक — भारतीय परिवारों के लिए शांत, स्पष्ट और भरोसेमंद मातृत्व व फ़र्टिलिटी मार्गदर्शन।",
    exploreCta: "हमारी देखभाल देखें",
    downloadCta: "ऐप डाउनलोड करें",
    comingSoonCta: "APK Coming Soon",
    heroDisclaimer:
      "यह एक शैक्षिक वेलनेस साथी है, मेडिकल डिवाइस नहीं। Maa See Care भ्रूण लिंग भविष्यवाणी कभी नहीं करता और डॉक्टर की सलाह का विकल्प नहीं है।",
    heroAlt:
      "उजले और शांत मातृत्व व फ़र्टिलिटी क्लिनिक लाउंज में मुस्कुराती हुई भारतीय महिला",
    previewKicker: "ऐप फ़ीचर झलक",
    previewTitle: "LMP आधारित सप्ताह और दिन ट्रैकिंग",
    previewSub: "आपका वर्तमान सप्ताह, तिमाही और संभावित डिलीवरी तारीख दिखाता है",
    journeysEyebrow: "चार मुख्य स्वास्थ्य यात्राएँ",
    journeysTitle: "आप आज जहाँ भी हैं, हम आपके साथ हैं",
    journeysSub:
      "हर यात्रा का अपना डैशबोर्ड, टाइमलाइन और रिमाइंडर है — और जीवन के अगले चरण में आप आसानी से स्विच कर सकती हैं।",
    exploreJourney: "यात्रा देखें",
    alsoIncluded:
      "साथ ही शामिल: मैटरनल वेलनेस — गर्भावस्था के बाद भी आपकी सेहत, रिपोर्ट और रिमाइंडर की व्यवस्थित देखभाल।",
    journeys: [
      {
        key: "pregnant",
        modClass: "msc-j-featured",
        tag: "गर्भावस्था देखभाल",
        title: "मैं गर्भवती हूँ",
        desc: "पहले पॉज़िटिव टेस्ट से लेकर नवजात के आगमन तक सप्ताह-दर-सप्ताह स्पष्ट जानकारी, शांत तैयारी और समय पर डॉक्टर विज़िट।",
        img: "/assets/womb-sphere.jpg",
        alt: "शांत पारदर्शी गर्भ के अंदर आराम करते हुए बेबी का शैक्षिक चित्र",
        bullets: [
          "LMP के आधार पर सही सप्ताह, दिन और संभावित डिलीवरी तारीख",
          "सप्ताह के अनुसार शैक्षिक चित्र और विकास की जानकारी",
          "पोषण, आराम, अपॉइंटमेंट समय और चेतावनी लक्षण",
        ],
      },
      {
        key: "ttc",
        modClass: "msc-j-ttc",
        tag: "प्राकृतिक गर्भधारण",
        title: "गर्भधारण की कोशिश",
        desc: "बिना उलझन के साइकिल की समझ, फ़र्टाइल विंडो की शिक्षा और लक्षण लॉग।",
        img: "/assets/journey-ttc.jpg",
        alt: "साइकिल स्वास्थ्य और नई उम्मीद का प्रतीक कमल का जलरंग चित्र",
        bullets: [
          "साइकिल और लक्षण ट्रैकिंग",
          "फ़र्टाइल विंडो की जानकारी",
          "टेस्ट और क्लिनिक नोट्स",
        ],
      },
      {
        key: "ivf",
        modClass: "msc-j-ivf",
        tag: "क्लिनिकल ट्रीटमेंट",
        title: "IVF और IUI ट्रीटमेंट",
        desc: "जाँच और स्टिम्युलेशन से लेकर रिट्रीवल, ट्रांसफ़र, स्कैन और खर्चों का व्यवस्थित रिकॉर्ड।",
        img: "/assets/journey-ivf.jpg",
        alt: "धूप से भरे शांत फ़र्टिलिटी क्लिनिक में बैठी मुस्कुराती हुई भारतीय महिला",
        bullets: [
          "चरणबद्ध IUI व IVF टाइमलाइन",
          "दवाइयों व अपॉइंटमेंट के अलर्ट",
          "रिपोर्ट, स्कैन और खर्च लॉग",
        ],
      },
      {
        key: "postpartum",
        modClass: "msc-j-postpartum",
        tag: "चौथी तिमाही",
        title: "प्रसवोत्तर माँ और नवजात",
        desc: "माँ की रिकवरी के साथ बच्चे के आहार, नींद, विकास और टीकाकरण की सरल देखभाल।",
        img: "/assets/journey-postpartum.jpg",
        alt: "कपड़े में लिपटे नवजात शिशु को प्यार से थामे माँ का जलरंग चित्र",
        bullets: [
          "माँ की रिकवरी चेक-इन",
          "फीडिंग, नींद और विकास लॉग",
          "टीकाकरण रिमाइंडर तारीखें",
        ],
      },
    ],
    howEyebrow: "Maa See Care कैसे काम करता है",
    howTitle: "व्यवस्थित देखभाल के चार शांत कदम",
    howSub: "सरल शुरुआत ताकि बिना किसी तनाव के हर ज़रूरी बात एक जगह रहे।",
    steps: [
      { num: "01", title: "अपनी यात्रा चुनें", desc: "प्रेगनेंसी, गर्भधारण प्रयास, IVF/IUI, नवजात देखभाल या वेलनेस चुनें — कभी भी बदलें।" },
      { num: "02", title: "पसंद और सहमति सेट करें", desc: "केवल वही जानकारी दें जिसकी आप अनुमति दें — भाषा, तारीखें और अलर्ट हमेशा बदले जा सकते हैं।" },
      { num: "03", title: "अपनी टाइमलाइन देखें", desc: "सप्ताह, साइकिल दिन या रिकवरी चरण अपने आप अपडेट होकर सही मार्गदर्शन दिखाते हैं।" },
      { num: "04", title: "समय पर याद रखें", desc: "अपॉइंटमेंट, दवाई और टीकाकरण रिमाइंडर एक निजी व सुरक्षित स्थान पर पाएं।" },
    ],
    pregEyebrow: "प्रेगनेंसी ट्रैकिंग",
    pregTitle: "सप्ताह-दर-सप्ताह सही, सरल और भरोसेमंद जानकारी",
    pregSub:
      "अपनी अंतिम माहवारी (LMP) तारीख एक बार दर्ज करें। ऐप आपका सप्ताह, दिन और संभावित डिलीवरी तारीख निकालकर व्यावहारिक तैयारी में मदद करता है।",
    pregCaption: "शैक्षिक संदर्भ चित्र — यह मेडिकल स्कैन नहीं है।",
    pregItems: [
      "तिमाही के अनुसार वर्तमान सप्ताह और दिन",
      "LMP तारीख के आधार पर संभावित डिलीवरी तिथि",
      "सप्ताह के अनुसार बेबी विकास का शैक्षिक सारांश",
      "शरीर में बदलाव, पोषण और आराम से जुड़ी सलाह",
      "डॉक्टर से मिलने का समय और चेतावनी लक्षण",
    ],
    pregBadge1: "शैक्षिक मार्गदर्शन",
    pregBadge2: "लिंग भविष्यवाणी कभी नहीं",
    fertEyebrow: "फ़र्टिलिटी और IVF / IUI",
    fertTitle: "उम्मीद भरे साइकिल से ट्रीटमेंट चरणों तक एक स्पष्ट रिकॉर्ड",
    fertSub:
      "प्राकृतिक प्रयास हो या फ़र्टिलिटी विशेषज्ञ के साथ उपचार — बिना किसी गारंटी दावे के हर रिपोर्ट, दवाई और खर्च व्यवस्थित रखें।",
    fertItems: [
      "प्राकृतिक साइकिल और लक्षण ट्रैकिंग",
      "फ़र्टिलिटी जाँच और रिपोर्ट संग्रह",
      "स्कैन, ब्लड टेस्ट व डॉक्टर नोट्स",
      "IUI व IVF चरणबद्ध टाइमलाइन",
      "पर्चे के अनुसार दवाई रिमाइंडर",
      "पारदर्शी ट्रीटमेंट खर्च लॉग",
    ],
    fertTimelineTitle: "ट्रीटमेंट यात्रा का व्यवस्थित दृश्य",
    fertStages: [
      { n: "1", t: "प्राकृतिक प्रयास व जाँच", d: "साइकिल इतिहास, शुरुआती रिपोर्ट और डॉक्टर परामर्श नोट्स।" },
      { n: "2", t: "मॉनिटरिंग और स्कैन", d: "अल्ट्रासाउंड तारीखें, लैब रिपोर्ट और दवा समय।" },
      { n: "3", t: "IUI / IVF प्रक्रियाएँ", d: "स्टिम्युलेशन, रिट्रीवल, ट्रांसफ़र/FET या IUI विज़िट चरण।" },
      { n: "4", t: "फ़ॉलो-अप व खर्च लॉग", d: "प्रक्रिया के बाद के रिमाइंडर और पारदर्शी खर्च विवरण।" },
    ],
    bondEyebrow: "माँ और बेबी का दृश्य अनुभव",
    bondTitle: "मातृत्व की गर्माहट दर्शाते कोमल एनीमेशन",
    bondSub:
      "Maa See Care के आधिकारिक लोगो से प्रेरित — शांत दृश्य जो पढ़ाई या नेविगेशन में रुकावट डाले बिना माँ और बच्चे के रिश्ते का सम्मान करते हैं।",
    bondScenes: [
      { id: "feeding", title: "दुलार और देखभाल", desc: "माँ और बच्चे के शुरुआती जुड़ाव को दर्शाता शांत दृश्य।" },
      { id: "tossing", title: "खिलखिलाती मुस्कान", desc: "बचपन की खुशी और अपनापन दिखाता कोमल एनीमेशन।" },
      { id: "chasing", title: "साथ-साथ बढ़ते कदम", desc: "बच्चे के नन्हे कदमों और माँ के प्यार की झलक।" },
    ],
    aiEyebrow: "AI केयर साथी",
    aiTitle: "समझदार सहायता, सुरक्षित चिकित्सीय सीमाओं के साथ",
    aiSub:
      "हिंदी और अंग्रेज़ी में रोज़मर्रा की जानकारी और रिमाइंडर के लिए तैयार — लेकिन यह कभी भी डॉक्टर की जगह नहीं लेता।",
    aiVoiceTitle: "बेबी वॉइस असिस्टेंट",
    aiVoiceDesc:
      "अपने वर्तमान सप्ताह का सारांश, देखभाल के टिप्स और रिमाइंडर हिंदी या अंग्रेज़ी में बोलकर सुनें। आवाज़ का चुनाव केवल सुनने की पसंद है — बच्चे के लिंग से इसका कोई संबंध नहीं।",
    aiVoiceTags: ["हिंदी व अंग्रेज़ी ऑडियो", "रिमाइंडर वॉइस रीड"],
    aiChatTitle: "केयर चैटबॉट और मार्गदर्शन",
    aiChatDesc:
      "गर्भावस्था, साइकिल, IVF/IUI या नवजात देखभाल के सामान्य सवाल पूछें। चिंताजनक लक्षण होने पर यह तुरंत डॉक्टर से संपर्क करने की सलाह देता है।",
    aiChatTags: ["डॉक्टर परामर्श चेतावनी", "PCPNDT सुरक्षित उत्तर"],
    aiSafetyNote:
      "चिकित्सीय सुरक्षा सूचना: AI मार्गदर्शन केवल सामान्य जानकारी के लिए है। रक्तस्राव, तेज़ दर्द, बुख़ार, बेबी की हलचल कम होने या आपात स्थिति में तुरंत अपने डॉक्टर से मिलें या 108 / 112 पर कॉल करें।",
    plansEyebrow: "सब्सक्रिप्शन प्लान",
    plansTitle: "एडमिन पोर्टल से लाइव सिंक पारदर्शी प्लान",
    plansSub:
      "वर्तमान कीमतें और फैमिली-शेयरिंग सीमाएँ सीधे लाइव कॉन्फ़िगरेशन से आती हैं — कोई नकली या छिपा शुल्क नहीं।",
    daysLabel: "दिन",
    seatSingular: "फैमिली सीट",
    seatPlural: "फैमिली सीटें",
    reviewsEyebrow: "ग्राहक अनुभव",
    reviewsTitle: "सच्ची कहानियाँ जो हम कमाते हैं, बनाते नहीं",
    reviewsEmptyTitle: "अभी कोई प्रकाशित रिव्यू नहीं है",
    reviewsEmptySub:
      "Maa See Care नकली रिव्यू या रेटिंग कभी नहीं बनाता। जैसे ही असली क्लाइंट सहमति से अपना अनुभव साझा करेंगी, वे यहाँ अपने आप दिखेंगे।",
    reviewsEmptyBadge: "सच्चे अनुभवों की प्रतीक्षा",
    founderEyebrow: "फाउंडर का संदेश",
    founderFallbackMsg:
      "Maa See Care एक सरल संकल्प से शुरू हुआ है — हर महिला को मातृत्व के हर चरण में स्पष्ट, संवेदनशील और सम्मानजनक साथ मिले।",
    downloadTitle: "Maa See Care को अपने साथ रखें",
    downloadSub:
      "उपलब्ध होने पर आधिकारिक Android ऐप इंस्टॉल करें ताकि आपकी यात्राएँ, रिमाइंडर और रिपोर्ट सुरक्षित रूप से साथ रहें।",
    downloadSteps: [
      "ऐप केवल हमारे सत्यापित आधिकारिक रिलीज़ माध्यम से डाउनलोड करें।",
      "अपनी यात्राएँ और रिमाइंडर सिंक करने के लिए सुरक्षित लॉगिन करें।",
      "सेटिंग्स में अपनी गोपनीयता, सहमति और फैमिली शेयरिंग नियंत्रित करें।",
    ],
    footerBlurb:
      "गर्भधारण प्रयास, गर्भावस्था, IVF/IUI उपचार, प्रसवोत्तर रिकवरी और नवजात देखभाल के लिए शांत और व्यवस्थित साथी।",
    footerBadge: "शैक्षिक वेलनेस साथी",
    footerCols: {
      journeys: "यात्राएँ",
      company: "कंपनी",
      contact: "संपर्क और भरोसा",
    },
    footerLinks: {
      download: "ऐप डाउनलोड करें",
      privacy: "गोपनीयता नीति",
      dpdp: "DPDP कानून व मई 2027",
      terms: "नियम व PCPNDT",
    },
    footerContactNote:
      "सत्यापित हेल्पलाइन नंबर और पंजीकृत पता आधिकारिक पुष्टि के बाद यहाँ प्रकाशित किए जाएँगे।",
    footerCopyright: "© 2026 Maa See Care. आधिकारिक ब्रांड लोगो सुरक्षित।",
    footerLegal:
      "भारत के PCPNDT अधिनियम, 1994 के सख़्त पालन में Maa See Care भ्रूण लिंग पहचान या भविष्यवाणी नहीं करता। सामग्री शैक्षिक है और योग्य डॉक्टर की सलाह का विकल्प नहीं है।",
  },
};

const POLICY_DOCS = {
  DPDP: {
    title: "DPDP Act 2023, DPDP Rules 2025 & May 13, 2027 Compliance",
    subtitle: "Privacy-first architecture • Bilingual consent readiness",
    items: [
      {
        h: "1. Phased Indian Law Compliance (Rules 2025 → May 13, 2027)",
        b: "Maa See Care is designed with itemized bilingual consent notices, unbundled AI & Family Sharing consent, and May 13, 2027 data fiduciary readiness.",
      },
      {
        h: "2. Per-User Isolated Health Records",
        b: "Account data and uploaded medical reports are scoped strictly per authenticated user over HTTPS/TLS with zero third-party ad tracking.",
      },
      {
        h: "3. Data Portability, Erasure & Grievance Contact",
        b: "Clients may request record export or account erasure through in-app Settings. Grievance / DPO contact: grievance@maaseecare.app",
      },
    ],
  },
  PRIVACY: {
    title: "Privacy Policy — Maa See Care",
    subtitle: "Zero Ads • Zero Data Sale • User-Controlled Sharing",
    items: [
      {
        h: "1. Purpose-Limited Maternal Data",
        b: "Only voluntarily entered cycle, pregnancy, IVF/IUI, newborn, and consented review records are stored. Public reviews never display email, phone, or Account ID.",
      },
      {
        h: "2. Photo Picker & Microphone Privacy",
        b: "Document uploads use the system Photo Picker without broad gallery access. Microphone input activates only when explicitly tapped.",
      },
    ],
  },
  TERMS: {
    title: "Terms & Conditions, Medical & PCPNDT Disclaimer",
    subtitle: "Educational Companion • Indian Regulatory Alignment",
    items: [
      {
        h: "1. Non-Diagnostic Companion",
        b: "Maa See Care does not diagnose, treat, or replace qualified OB/GYN, fertility specialist, or pediatrician advice. Call 108 / 112 in emergencies.",
      },
      {
        h: "2. Zero Tolerance for PCPNDT Violations",
        b: "Requests asking for fetal sex determination or prediction are strictly blocked under India's PCPNDT Act, 1994.",
      },
    ],
  },
};

export function renderPublicLanding({ root, remoteConfig, reviewsData, onOpenAdmin }) {
  clearNode(root);

  let activeLang = "en";
  let activeSceneIdx = 0;
  let drawerOpen = false;
  let policyOverlay = null;
  let activePolicyTab = "DPDP";
  let lastFocusedEl = null;

  const apk = remoteConfig?.apkAccess || {};
  const banner = remoteConfig?.uiBanner || {};
  const plans =
    Array.isArray(remoteConfig?.plans) && remoteConfig.plans.length
      ? remoteConfig.plans.filter((p) => p.active !== false)
      : [];

  const apkUrl = String(apk.apkDownloadUrl || "").trim();
  const safeApkHref = apkUrl && /^https?:\/\//i.test(apkUrl) ? apkUrl : "";
  const apkDownloadLive = apk.apkDownloadEnabled !== false && Boolean(safeApkHref);
  const comingSoonText = String(
    apk.comingSoonMessage ||
      "Official Android APK release is currently being prepared. Check back soon."
  ).trim();

  function onPolicyKeyDown(e) {
    if (e.key === "Escape") {
      if (policyOverlay) {
        closePolicyModal();
      } else if (drawerOpen) {
        drawerOpen = false;
        renderPage();
      }
    }
  }

  function closePolicyModal() {
    if (policyOverlay && policyOverlay.parentNode) {
      policyOverlay.parentNode.removeChild(policyOverlay);
    }
    policyOverlay = null;
    if (lastFocusedEl && typeof lastFocusedEl.focus === "function") {
      lastFocusedEl.focus();
      lastFocusedEl = null;
    }
  }

  function renderPolicyModalBody(container) {
    clearNode(container);
    const doc = POLICY_DOCS[activePolicyTab] || POLICY_DOCS.DPDP;
    const closeBtn = el(
      "button",
      { type: "button", class: "msc-btn-secondary", style: { minHeight: "38px", padding: "0 14px", fontSize: "13px" }, onclick: closePolicyModal },
      "Close"
    );
    container.appendChild(
      el("div", { class: "card-header" }, [
        el("div", {}, [
          el("h3", { class: "card-title", id: "mscPolicyTitle" }, doc.title),
          el("p", { class: "card-sub" }, doc.subtitle),
        ]),
        closeBtn,
      ])
    );
    container.appendChild(
      el("div", { class: "chip-row", style: { marginBottom: "14px" } }, [
        el("button", { type: "button", class: `chip ${activePolicyTab === "DPDP" ? "active" : ""}`, onclick: () => { activePolicyTab = "DPDP"; renderPolicyModalBody(container); } }, "DPDP Act & May 2027"),
        el("button", { type: "button", class: `chip ${activePolicyTab === "PRIVACY" ? "active" : ""}`, onclick: () => { activePolicyTab = "PRIVACY"; renderPolicyModalBody(container); } }, "Privacy Policy"),
        el("button", { type: "button", class: `chip ${activePolicyTab === "TERMS" ? "active" : ""}`, onclick: () => { activePolicyTab = "TERMS"; renderPolicyModalBody(container); } }, "Terms & PCPNDT"),
      ])
    );
    doc.items.forEach((sec) => {
      container.appendChild(
        el("div", { style: { marginBottom: "10px", padding: "12px 14px", borderRadius: "12px", background: "#fcf9f7", border: "1px solid #e3dae2" } }, [
          el("strong", { style: { display: "block", marginBottom: "4px", color: "#2e0f29", fontSize: "14px" } }, sec.h),
          el("p", { style: { margin: 0, fontSize: "13.5px", lineHeight: "1.55", color: "#574252" } }, sec.b),
        ])
      );
    });
    return closeBtn;
  }

  function openPolicyModal(tabKey = "DPDP") {
    lastFocusedEl = document.activeElement;
    activePolicyTab = tabKey;
    if (policyOverlay && policyOverlay.parentNode) {
      policyOverlay.parentNode.removeChild(policyOverlay);
    }
    const card = el("div", {
      class: "modal-card msc-modal-card",
      role: "dialog",
      "aria-modal": "true",
      "aria-labelledby": "mscPolicyTitle",
    });
    const closeBtn = renderPolicyModalBody(card);
    policyOverlay = el(
      "div",
      {
        class: "modal-host",
        onclick: (e) => {
          if (e.target === policyOverlay) closePolicyModal();
        },
      },
      [card]
    );
    document.body.appendChild(policyOverlay);
    closeBtn.focus();
  }

  if (!window.__mscEscBound) {
    window.addEventListener("keydown", onPolicyKeyDown);
    window.__mscEscBound = true;
  }

  function renderPage() {
    clearNode(root);
    document.documentElement.lang = activeLang;
    const t = COPY[activeLang];

    // Mobile drawer + backdrop
    const closeDrawer = () => {
      if (!drawerOpen) return;
      drawerOpen = false;
      renderPage();
    };

    const drawerBackdrop = drawerOpen
      ? el("div", { class: "msc-drawer-backdrop", "aria-hidden": "true", onclick: closeDrawer })
      : null;

    const drawerNode = drawerOpen
      ? el("nav", { id: "mscMobileDrawer", class: "msc-drawer", "aria-label": t.drawerLabel }, [
          el("a", { href: "#journeys", onclick: closeDrawer }, t.nav.journeys),
          el("a", { href: "#how-it-works", onclick: closeDrawer }, t.nav.how),
          el("a", { href: "#pregnancy-tracking", onclick: closeDrawer }, t.nav.tracking),
          el("a", { href: "#ai-companions", onclick: closeDrawer }, t.nav.ai),
          plans.length ? el("a", { href: "#plans", onclick: closeDrawer }, t.nav.plans) : null,
          el("a", { href: "#reviews", onclick: closeDrawer }, t.nav.reviews),
          el("div", { class: "msc-drawer-divider" }),
          el("button", { type: "button", onclick: () => { closeDrawer(); openPolicyModal("DPDP"); } }, t.footerLinks.dpdp),
          el("button", { type: "button", style: { color: "#b52354" }, onclick: () => { closeDrawer(); onOpenAdmin(); } }, t.staffLogin),
        ])
      : null;

    // A. Header
    const header = el("header", { class: "msc-header" }, [
      el("div", { class: "msc-header-inner" }, [
        el("button", {
          type: "button",
          class: "msc-brand",
          "aria-label": "Maa See Care home",
          onclick: () => window.scrollTo({ top: 0, behavior: "smooth" }),
        }, [
          el("span", { class: "msc-logo-badge" }, [
            el("img", { src: "/assets/maaseecare-emblem.png", alt: "Maa See Care official emblem", width: "44", height: "44" }),
          ]),
          el("span", { class: "msc-brand-text" }, [
            el("span", { class: "msc-brand-name" }, "Maa See Care"),
            el("span", { class: "msc-brand-tag" }, t.brandTag),
          ]),
        ]),
        el("nav", { class: "msc-nav-links", "aria-label": t.navLabel }, [
          el("a", { href: "#journeys" }, t.nav.journeys),
          el("a", { href: "#how-it-works" }, t.nav.how),
          el("a", { href: "#pregnancy-tracking" }, t.nav.tracking),
          el("a", { href: "#ai-companions" }, t.nav.ai),
          plans.length ? el("a", { href: "#plans" }, t.nav.plans) : null,
          el("a", { href: "#reviews" }, t.nav.reviews),
        ]),
        el("div", { class: "msc-header-actions" }, [
          el("button", {
            type: "button",
            class: "msc-lang-btn",
            "aria-pressed": activeLang === "hi" ? "true" : "false",
            "aria-label": activeLang === "en" ? "Switch language to Hindi" : "भाषा अंग्रेज़ी में बदलें",
            onclick: () => {
              activeLang = activeLang === "en" ? "hi" : "en";
              renderPage();
            },
          }, activeLang === "en" ? "हिंदी" : "English"),
          el("button", { type: "button", class: "msc-login-btn", onclick: onOpenAdmin }, t.loginBtn),
          el("button", {
            type: "button",
            class: "msc-menu-btn",
            "aria-label": drawerOpen ? "Close menu" : "Open menu",
            "aria-expanded": drawerOpen ? "true" : "false",
            "aria-controls": "mscMobileDrawer",
            onclick: () => {
              drawerOpen = !drawerOpen;
              renderPage();
            },
          }, drawerOpen ? "✕" : "☰"),
        ]),
      ]),
    ]);

    // Optional Admin Banner (when explicitly enabled in Admin Portal)
    const bannerBar =
      banner?.enabled && banner?.title
        ? el("div", { class: "msc-announcement", role: "status" }, [
            banner.badge ? el("span", { class: "msc-badge msc-badge-rose", style: { marginRight: "8px" } }, banner.badge) : null,
            el("strong", {}, banner.title),
            banner.subtitle ? ` — ${banner.subtitle}` : "",
          ])
        : null;

    // B. Hero Section — One dominant authentic visual + one real LMP preview
    const heroSection = el("section", { class: "msc-hero" }, [
      el("div", { class: "msc-container" }, [
        el("div", { class: "msc-hero-grid" }, [
          el("div", {}, [
            el("div", { class: "msc-hero-meta" }, [
              el("span", { class: "msc-badge msc-badge-sage" }, t.pcpndtBadge),
              el("span", { class: "msc-badge msc-badge-neutral" }, t.bilingualBadge),
            ]),
            el("h1", { class: "msc-hero-h1" }, [
              t.heroTitleA,
              el("em", {}, t.heroTitleEm),
            ]),
            el("p", { class: "msc-hero-desc" }, t.heroDesc),
            el("div", { class: "msc-hero-actions" }, [
              el("a", { class: "msc-btn-primary", href: "#journeys" }, t.exploreCta),
              apkDownloadLive
                ? el("a", { class: "msc-btn-secondary", href: safeApkHref, target: "_blank", rel: "noopener noreferrer" }, t.downloadCta)
                : el("a", { class: "msc-btn-secondary", href: "#download" }, t.comingSoonCta),
            ]),
            el("p", { class: "msc-hero-disclaimer" }, t.heroDisclaimer),
          ]),
          el("div", { class: "msc-hero-media" }, [
            el("div", { class: "msc-hero-photo-frame" }, [
              el("img", {
                src: "/assets/journey-ivf.jpg",
                alt: t.heroAlt,
                width: "1200",
                height: "896",
                fetchpriority: "high",
              }),
            ]),
            el("div", { class: "msc-hero-preview" }, [
              el("div", {}, [
                el("div", { class: "msc-preview-kicker" }, t.previewKicker),
                el("div", { class: "msc-preview-title" }, t.previewTitle),
                el("div", { class: "msc-preview-sub" }, t.previewSub),
              ]),
              el("div", { class: "msc-preview-bar", "aria-hidden": "true" }, [
                el("div", { class: "msc-preview-track" }, [
                  el("div", { class: "msc-preview-fill" }),
                ]),
              ]),
            ]),
          ]),
        ]),
      ]),
    ]);

    // C. Four Differentiated Healthcare Journeys
    const journeysSection = el("section", { id: "journeys", class: "msc-section" }, [
      el("div", { class: "msc-container" }, [
        el("div", { class: "msc-section-head msc-section-head-center" }, [
          el("p", { class: "msc-eyebrow" }, t.journeysEyebrow),
          el("h2", { class: "msc-h2" }, t.journeysTitle),
          el("p", { class: "msc-lead" }, t.journeysSub),
        ]),
        el(
          "div",
          { class: "msc-journeys-bento" },
          t.journeys.map((j) =>
            el("article", { class: `msc-j-card ${j.modClass}` }, [
              el("div", { class: "msc-j-media" }, [
                el("img", {
                  src: j.img,
                  alt: j.alt,
                  loading: "lazy",
                  decoding: "async",
                }),
              ]),
              el("div", { class: "msc-j-body" }, [
                el("span", { class: "msc-j-tag" }, j.tag),
                el("h3", {}, j.title),
                el("p", {}, j.desc),
                el("ul", { class: "msc-j-list" }, j.bullets.map((b) => el("li", {}, b))),
                el("a", { class: "msc-text-link", href: "#download" }, `${t.exploreJourney} →`),
              ]),
            ])
          )
        ),
        el("p", { class: "msc-wellness-note" }, t.alsoIncluded),
      ]),
    ]);

    // D. How Maa See Care Works (Dark Plum Contrast Band)
    const howSection = el("section", { id: "how-it-works", class: "msc-dark-section" }, [
      el("div", { class: "msc-container" }, [
        el("div", { class: "msc-section-head" }, [
          el("p", { class: "msc-eyebrow" }, t.howEyebrow),
          el("h2", { class: "msc-h2" }, t.howTitle),
          el("p", { class: "msc-lead" }, t.howSub),
        ]),
        el(
          "div",
          { class: "msc-steps-grid" },
          t.steps.map((s) =>
            el("article", { class: "msc-step-card" }, [
              el("div", { class: "msc-step-num", "aria-hidden": "true" }, s.num),
              el("h3", {}, s.title),
              el("p", {}, s.desc),
            ])
          )
        ),
      ]),
    ]);

    // E. Pregnancy Tracking
    const pregnancySection = el("section", { id: "pregnancy-tracking", class: "msc-section" }, [
      el("div", { class: "msc-container" }, [
        el("div", { class: "msc-split" }, [
          el("figure", { class: "msc-art-frame", style: { margin: 0 } }, [
            el("img", {
              src: "/assets/womb-sphere.jpg",
              alt: t.journeys[0].alt,
              width: "1024",
              height: "1024",
              loading: "lazy",
              decoding: "async",
            }),
            el("figcaption", { class: "msc-art-caption" }, t.pregCaption),
          ]),
          el("div", {}, [
            el("p", { class: "msc-eyebrow" }, t.pregEyebrow),
            el("h2", { class: "msc-h2" }, t.pregTitle),
            el("p", { class: "msc-lead" }, t.pregSub),
            el(
              "ul",
              { class: "msc-feature-list" },
              t.pregItems.map((item) =>
                el("li", { class: "msc-feature-item" }, [
                  el("span", { class: "msc-check-mark", "aria-hidden": "true" }, "✓"),
                  el("span", {}, item),
                ])
              )
            ),
            el("div", { class: "msc-badge-row" }, [
              el("span", { class: "msc-badge msc-badge-ochre" }, t.pregBadge1),
              el("span", { class: "msc-badge msc-badge-sage" }, t.pregBadge2),
            ]),
          ]),
        ]),
      ]),
    ]);

    // F. Fertility & IVF / IUI
    const fertilitySection = el("section", { id: "fertility", class: "msc-section msc-section-tint" }, [
      el("div", { class: "msc-container" }, [
        el("div", { class: "msc-split msc-split-reverse" }, [
          el("div", {}, [
            el("p", { class: "msc-eyebrow" }, t.fertEyebrow),
            el("h2", { class: "msc-h2" }, t.fertTitle),
            el("p", { class: "msc-lead" }, t.fertSub),
            el(
              "ul",
              { class: "msc-feature-list two-col" },
              t.fertItems.map((item) =>
                el("li", { class: "msc-feature-item" }, [
                  el("span", { class: "msc-check-mark", "aria-hidden": "true" }, "✓"),
                  el("span", {}, item),
                ])
              )
            ),
          ]),
          el("div", { class: "msc-timeline-panel" }, [
            el("p", { class: "msc-eyebrow", style: { marginBottom: "6px" } }, t.fertTimelineTitle),
            ...t.fertStages.map((st) =>
              el("div", { class: "msc-timeline-step" }, [
                el("div", { class: "msc-timeline-dot", "aria-hidden": "true" }, st.n),
                el("div", {}, [
                  el("strong", {}, st.t),
                  el("span", {}, st.d),
                ]),
              ])
            ),
          ]),
        ]),
      ]),
    ]);

    // G. Mother & Baby Interactive Visual Experience
    const bondStage = el("div", { class: "msc-bond-stage", "aria-live": "polite" });
    bondStage.appendChild(createScenePreviewSvg(t.bondScenes[activeSceneIdx].id));
    const sceneTabNodes = t.bondScenes.map((sc, idx) =>
      el(
        "button",
        {
          type: "button",
          class: `msc-scene-tab ${idx === activeSceneIdx ? "active" : ""}`,
          "aria-pressed": idx === activeSceneIdx ? "true" : "false",
          onclick: () => {
            activeSceneIdx = idx;
            clearNode(bondStage);
            bondStage.appendChild(createScenePreviewSvg(sc.id));
            sceneTabNodes.forEach((btn, i) => {
              btn.classList.toggle("active", i === idx);
              btn.setAttribute("aria-pressed", i === idx ? "true" : "false");
            });
          },
        },
        [el("strong", {}, sc.title), el("span", {}, sc.desc)]
      )
    );

    const bondSection = el("section", { id: "mother-baby-art", class: "msc-section" }, [
      el("div", { class: "msc-container" }, [
        el("div", { class: "msc-bond-box" }, [
          bondStage,
          el("div", {}, [
            el("p", { class: "msc-eyebrow" }, t.bondEyebrow),
            el("h2", { class: "msc-h2" }, t.bondTitle),
            el("p", { class: "msc-lead" }, t.bondSub),
            el("div", { class: "msc-scene-tabs" }, sceneTabNodes),
          ]),
        ]),
      ]),
    ]);

    // H. AI Companions
    const aiSection = el("section", { id: "ai-companions", class: "msc-section msc-section-tint" }, [
      el("div", { class: "msc-container" }, [
        el("div", { class: "msc-section-head msc-section-head-center" }, [
          el("p", { class: "msc-eyebrow" }, t.aiEyebrow),
          el("h2", { class: "msc-h2" }, t.aiTitle),
          el("p", { class: "msc-lead" }, t.aiSub),
        ]),
        el("div", { class: "msc-ai-grid" }, [
          el("article", { class: "msc-ai-card" }, [
            el("div", { class: "msc-ai-icon rose", "aria-hidden": "true" }, "♪"),
            el("h3", {}, t.aiVoiceTitle),
            el("p", {}, t.aiVoiceDesc),
            el("div", { class: "msc-badge-row", style: { marginTop: "auto" } },
              t.aiVoiceTags.map((tag) => el("span", { class: "msc-badge msc-badge-rose" }, tag))
            ),
          ]),
          el("article", { class: "msc-ai-card" }, [
            el("div", { class: "msc-ai-icon plum", "aria-hidden": "true" }, "✦"),
            el("h3", {}, t.aiChatTitle),
            el("p", {}, t.aiChatDesc),
            el("div", { class: "msc-badge-row", style: { marginTop: "auto" } },
              t.aiChatTags.map((tag) => el("span", { class: "msc-badge msc-badge-neutral" }, tag))
            ),
          ]),
        ]),
        el("div", { class: "msc-safety-note", role: "note" }, t.aiSafetyNote),
      ]),
    ]);

    // I. Live Subscription Plans (rendered strictly from live API config)
    const plansSection = plans.length
      ? el("section", { id: "plans", class: "msc-section" }, [
          el("div", { class: "msc-container" }, [
            el("div", { class: "msc-section-head msc-section-head-center" }, [
              el("p", { class: "msc-eyebrow" }, t.plansEyebrow),
              el("h2", { class: "msc-h2" }, t.plansTitle),
              el("p", { class: "msc-lead" }, t.plansSub),
            ]),
            el(
              "div",
              { class: "msc-plans-grid" },
              plans.map((p) => {
                const seats = Number(p.shareMemberLimit || 0);
                return el("article", { class: "msc-plan-card" }, [
                  el("div", { class: "msc-plan-scope" }, `${p.journeyScope || "Care"} · ${p.durationDays} ${t.daysLabel}`),
                  el("h3", {}, p.title),
                  el("div", { class: "msc-plan-price" }, [
                    formatCurrencyInr(p.amountInr),
                    el("small", {}, ` / ${p.durationDays} ${t.daysLabel}`),
                  ]),
                  p.tagline
                    ? el("p", { style: { fontSize: "14px", color: "#574252", margin: "4px 0 14px", lineHeight: "1.55" } }, p.tagline)
                    : null,
                  el(
                    "span",
                    { class: "msc-badge msc-badge-neutral", style: { marginTop: "auto", width: "fit-content" } },
                    `${seats} ${seats === 1 ? t.seatSingular : t.seatPlural}`
                  ),
                ]);
              })
            ),
          ]),
        ])
      : null;

    // J & K. Client Reviews (Real Consented API Only) + Founder Message
    const pubReviews = Array.isArray(reviewsData?.reviews) ? reviewsData.reviews : [];
    const revSummary = reviewsData?.summary || { avgRating: 0, totalCount: 0 };
    const founder = reviewsData?.founder || {};
    const founderName = String(founder.name || "D.R. Verma").trim();
    const founderTitle = String(founder.title || "Founder, Maa See Care").trim();
    const founderMessage = String(founder.message || t.founderFallbackMsg).trim();
    const safeFounderPhoto =
      founder.photoUrl &&
      (/^https?:\/\//i.test(founder.photoUrl) ||
        founder.photoUrl.startsWith("/") ||
        founder.photoUrl.startsWith("data:image/"))
        ? founder.photoUrl
        : "";

    const founderFallback = () =>
      el("div", { class: "msc-founder-fallback" }, [
        el("img", { src: "/assets/maaseecare-emblem.png", alt: "Maa See Care", width: "72", height: "72" }),
      ]);

    const founderMedia = safeFounderPhoto
      ? el("img", {
          src: safeFounderPhoto,
          alt: founderName,
          class: "msc-founder-photo",
          width: "96",
          height: "96",
          loading: "lazy",
          onerror: (e) => {
            if (e.target && e.target.parentNode) {
              e.target.parentNode.replaceChild(founderFallback(), e.target);
            }
          },
        })
      : founderFallback();

    const reviewsSection = el("section", { id: "reviews", class: "msc-section msc-section-tint" }, [
      el("div", { class: "msc-container" }, [
        el("div", { class: "msc-section-head msc-section-head-center" }, [
          el("p", { class: "msc-eyebrow" }, t.reviewsEyebrow),
          el("h2", { class: "msc-h2" }, t.reviewsTitle),
          revSummary.totalCount > 0
            ? el("span", { class: "msc-badge msc-badge-sage", style: { marginTop: "6px" } }, `${revSummary.avgRating} ★ · ${revSummary.totalCount} Reviews`)
            : null,
        ]),
        pubReviews.length
          ? el(
              "div",
              { class: "msc-reviews-grid" },
              pubReviews.map((r) => {
                const safePhoto =
                  r.photoUrl &&
                  (/^https?:\/\//i.test(r.photoUrl) ||
                    r.photoUrl.startsWith("/") ||
                    r.photoUrl.startsWith("data:image/"))
                    ? r.photoUrl
                    : "";
                const avatar = safePhoto
                  ? el("img", { src: safePhoto, alt: r.displayName || "Mother", class: "review-avatar", loading: "lazy" })
                  : el("div", { class: "review-avatar-fallback" }, String(r.displayName || "M").slice(0, 1).toUpperCase());
                const ratingNum = Math.min(5, Math.max(1, Number(r.rating || 5)));
                const stars = "★".repeat(ratingNum) + "☆".repeat(5 - ratingNum);
                return el("article", { class: "msc-review-card" }, [
                  el("div", { class: "review-card-top" }, [
                    el("div", { style: { display: "flex", alignItems: "center", gap: "10px" } }, [
                      avatar,
                      el("div", {}, [
                        el("strong", { style: { color: "#2e0f29", fontSize: "14.5px" } }, r.displayName || "Verified Client"),
                        el("div", { style: { fontSize: "12.5px", color: "#574252" } }, `${r.district || ""}${r.district && r.state ? ", " : ""}${r.state || ""}`),
                      ]),
                    ]),
                    el("span", { class: `msc-badge ${ratingNum >= 4 ? "msc-badge-sage" : ratingNum === 3 ? "msc-badge-ochre" : "msc-badge-rose"}`, "aria-label": `${ratingNum} out of 5 stars` }, stars),
                  ]),
                  r.summaryText
                    ? el("p", { style: { margin: "12px 0 0", fontSize: "14px", lineHeight: "1.6", color: "#281425" } }, r.summaryText)
                    : null,
                  r.adminReply
                    ? el("div", { style: { marginTop: "10px", padding: "8px 12px", borderLeft: "3px solid #b52354", borderRadius: "6px", background: "#fcf9f7", fontSize: "13px", color: "#2e0f29" } }, [
                        el("strong", {}, "Founder Reply: "),
                        r.adminReply,
                      ])
                    : null,
                ]);
              })
            )
          : el("div", { class: "msc-reviews-empty" }, [
              el("h3", {}, t.reviewsEmptyTitle),
              el("p", {}, t.reviewsEmptySub),
              el("span", { class: "msc-badge msc-badge-ochre" }, t.reviewsEmptyBadge),
            ]),
        el("article", { class: "msc-founder-card" }, [
          founderMedia,
          el("div", { style: { flex: "1", minWidth: "220px" } }, [
            el("p", { class: "msc-eyebrow", style: { marginBottom: "4px" } }, t.founderEyebrow),
            el("blockquote", { class: "msc-founder-quote" }, `“${founderMessage}”`),
            el("div", { style: { fontSize: "14px", color: "#574252" } }, [
              el("strong", { style: { color: "#2e0f29" } }, founderName),
              ` · ${founderTitle}`,
            ]),
          ]),
        ]),
      ]),
    ]);

    // Download Banner
    const downloadSection = el("section", { id: "download", class: "msc-section", style: { paddingBottom: "20px" } }, [
      el("div", { class: "msc-container" }, [
        el("div", { class: "msc-download-banner" }, [
          el("div", { style: { maxWidth: "640px" } }, [
            el("h2", {}, t.downloadTitle),
            el("p", { style: { margin: "0" } }, apkDownloadLive ? t.downloadSub : comingSoonText),
            el("ol", {}, t.downloadSteps.map((st) => el("li", {}, st))),
          ]),
          apkDownloadLive
            ? el(
                "a",
                { class: "msc-btn-primary", href: safeApkHref, target: "_blank", rel: "noopener noreferrer" },
                `Download APK v${apk.latestVersionName || "1.0.0"}`
              )
            : el("span", { class: "msc-badge msc-badge-ochre", style: { padding: "10px 18px", fontSize: "13px" } }, t.comingSoonCta),
        ]),
      ]),
    ]);

    // L. Footer & Trust
    const footer = el("footer", { class: "msc-footer" }, [
      el("div", { class: "msc-container" }, [
        el("div", { class: "msc-footer-grid" }, [
          el("div", {}, [
            el("div", { class: "msc-logo-badge", style: { marginBottom: "14px" } }, [
              el("img", { src: "/assets/maaseecare-emblem.png", alt: "Maa See Care", width: "44", height: "44", loading: "lazy" }),
            ]),
            el("p", { style: { margin: "0 0 14px", fontSize: "14px", lineHeight: "1.6", maxWidth: "30ch" } }, t.footerBlurb),
            el("span", { class: "msc-badge", style: { background: "rgba(255,255,255,0.12)", color: "#f8dce6" } }, t.footerBadge),
          ]),
          el("div", {}, [
            el("h3", {}, t.footerCols.journeys),
            el("div", { class: "msc-footer-links" }, t.journeys.map((j) => el("a", { href: "#journeys" }, j.title))),
          ]),
          el("div", {}, [
            el("h3", {}, t.footerCols.company),
            el("div", { class: "msc-footer-links" }, [
              el("a", { href: "#download" }, t.footerLinks.download),
              el("button", { type: "button", onclick: () => openPolicyModal("PRIVACY") }, t.footerLinks.privacy),
              el("button", { type: "button", onclick: () => openPolicyModal("DPDP") }, t.footerLinks.dpdp),
              el("button", { type: "button", onclick: () => openPolicyModal("TERMS") }, t.footerLinks.terms),
              el("button", { type: "button", onclick: onOpenAdmin, style: { color: "#f6a1bf", fontWeight: "600" } }, `${t.staffLogin} →`),
            ]),
          ]),
          el("div", {}, [
            el("h3", {}, t.footerCols.contact),
            el("div", { class: "msc-footer-links" }, [
              el("span", { style: { fontSize: "13.5px" } }, "DPO / Grievance: grievance@maaseecare.app"),
              el("span", { style: { fontSize: "13px", color: "rgba(255,242,248,0.72)", lineHeight: "1.55", marginTop: "6px" } }, t.footerContactNote),
            ]),
          ]),
        ]),
        el("div", { class: "msc-footer-bottom" }, [
          el("span", {}, t.footerCopyright),
          el("span", {}, t.footerLegal),
        ]),
      ]),
    ]);

    root.appendChild(
      el("div", { class: "msc-site" }, [
        el("a", { class: "msc-skip-link", href: "#mainContent" }, t.skipLink),
        header,
        drawerBackdrop,
        drawerNode,
        bannerBar,
        el("main", { id: "mainContent", tabindex: "-1" }, [
          heroSection,
          journeysSection,
          howSection,
          pregnancySection,
          fertilitySection,
          bondSection,
          aiSection,
          plansSection,
          reviewsSection,
          downloadSection,
        ]),
        footer,
      ])
    );
  }

  renderPage();
}
