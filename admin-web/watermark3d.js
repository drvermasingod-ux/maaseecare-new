/**
 * Maa See Care — Living 4-Scene 3D Mother & Baby Animated Watermark Engine
 * Styled after the official Maa See Care Logo (Pink top, wavy brown hair, pearl earring,
 * Baby in heart-print white onesie, purple cradling hands & pink ECG heartbeat).
 */
import { el, svgEl } from "./dom.js";

export const WATERMARK_SCENES = [
  {
    id: "feeding",
    title: "Maa Baby ko Khila Rahi Hai",
    subtitle: "Gentle Feeding & Playtime",
  },
  {
    id: "tossing",
    title: "Maa Baby ko Upar Uchal Rahi Hai",
    subtitle: "Joyful Playful Toss",
  },
  {
    id: "smiling",
    title: "Maa Baby ko Dekh Kar Muskura Rahi Hai",
    subtitle: "Signature Heart-Arch Bond",
  },
  {
    id: "chasing",
    title: "Maa Baby ke Piche Bhaag Rahi Hai",
    subtitle: "Playful Toddler Chase",
  },
];

function buildDefs() {
  const defs = svgEl("defs");

  const heartGrad = svgEl("linearGradient", { id: "mscHeartGrad", x1: "0%", y1: "0%", x2: "100%", y2: "100%" }, [
    svgEl("stop", { offset: "0%", "stop-color": "#e03a70" }),
    svgEl("stop", { offset: "55%", "stop-color": "#c82a5d" }),
    svgEl("stop", { offset: "100%", "stop-color": "#4a1540" }),
  ]);
  const handsGrad = svgEl("linearGradient", { id: "mscHandsGrad", x1: "0%", y1: "0%", x2: "100%", y2: "0%" }, [
    svgEl("stop", { offset: "0%", "stop-color": "#2d0e29" }),
    svgEl("stop", { offset: "50%", "stop-color": "#621d56" }),
    svgEl("stop", { offset: "100%", "stop-color": "#2d0e29" }),
  ]);
  const pinkTop = svgEl("linearGradient", { id: "mscPinkTop", x1: "0%", y1: "0%", x2: "100%", y2: "100%" }, [
    svgEl("stop", { offset: "0%", "stop-color": "#f05f8d" }),
    svgEl("stop", { offset: "100%", "stop-color": "#c82a5d" }),
  ]);
  const skinGrad = svgEl("linearGradient", { id: "mscSkinGrad", x1: "0%", y1: "0%", x2: "0%", y2: "100%" }, [
    svgEl("stop", { offset: "0%", "stop-color": "#ffd9c2" }),
    svgEl("stop", { offset: "100%", "stop-color": "#f3b592" }),
  ]);
  const hairGrad = svgEl("linearGradient", { id: "mscHairGrad", x1: "0%", y1: "0%", x2: "100%", y2: "100%" }, [
    svgEl("stop", { offset: "0%", "stop-color": "#5a2d1b" }),
    svgEl("stop", { offset: "100%", "stop-color": "#2d140a" }),
  ]);

  defs.append(heartGrad, handsGrad, pinkTop, skinGrad, hairGrad);
  return defs;
}

function drawMotherHead(cx, cy, tiltDeg = 0, smileOpen = false) {
  const g = svgEl("g", { transform: `translate(${cx}, ${cy}) rotate(${tiltDeg})` });
  // Wavy back hair
  g.appendChild(svgEl("path", {
    d: "M-26,-4 C-34,14 -30,36 -18,46 C-10,36 -10,20 -8,10 Z",
    fill: "url(#mscHairGrad)",
  }));
  // Face
  g.appendChild(svgEl("ellipse", { cx: 0, cy: 0, rx: 19, ry: 22, fill: "url(#mscSkinGrad)" }));
  // Hair top wave
  g.appendChild(svgEl("path", {
    d: "M-20,-4 C-22,-26 8,-30 20,-14 C16,-20 2,-16 -8,-8 C-14,-2 -16,4 -18,12 Z",
    fill: "url(#mscHairGrad)",
  }));
  // Pearl earring (from official Maa See Care logo!)
  g.appendChild(svgEl("circle", { cx: -15, cy: 8, r: 2.7, fill: "#ffffff", stroke: "#e4d8f8", "stroke-width": "0.8" }));
  // Gentle loving closed/smiling eye & brow
  g.appendChild(svgEl("path", { d: "M4,-5 Q9,-9 14,-5", fill: "none", stroke: "#3b1c12", "stroke-width": "2.2", "stroke-linecap": "round" }));
  g.appendChild(svgEl("path", { d: "M4,-12 Q9,-16 15,-12", fill: "none", stroke: "#3b1c12", "stroke-width": "1.7", "stroke-linecap": "round" }));
  // Rosy cheek
  g.appendChild(svgEl("ellipse", { cx: 7, cy: 6, rx: 4.2, ry: 2.6, fill: "#ff85a8", opacity: "0.45" }));
  // Warm loving smile
  g.appendChild(svgEl("path", {
    d: smileOpen ? "M6,11 Q12,17 17,11" : "M7,12 Q12,16 17,11",
    fill: smileOpen ? "#ff6b98" : "none",
    stroke: "#b93b5d",
    "stroke-width": "2.2",
    "stroke-linecap": "round",
  }));
  return g;
}

function drawBaby(cx, cy, { scale = 1, rotate = 0, onesieColor = "#fff6fa", giggling = false } = {}) {
  const g = svgEl("g", { transform: `translate(${cx}, ${cy}) rotate(${rotate}) scale(${scale})` });
  // Onesie torso with heart dots
  g.appendChild(svgEl("rect", { x: -16, y: 8, width: 32, height: 28, rx: 14, fill: onesieColor, stroke: "#f3c1d8", "stroke-width": "1.4" }));
  g.appendChild(svgEl("circle", { cx: -6, cy: 19, r: 2.3, fill: "#ff4f93", opacity: "0.7" }));
  g.appendChild(svgEl("circle", { cx: 6, cy: 25, r: 2.1, fill: "#ff4f93", opacity: "0.7" }));
  // Head
  g.appendChild(svgEl("circle", { cx: 0, cy: -3, r: 15, fill: "url(#mscSkinGrad)" }));
  // Soft baby hair tuft
  g.appendChild(svgEl("path", { d: "M-12,-11 C-6,-22 10,-21 13,-9 C6,-15 -5,-15 -12,-11 Z", fill: "url(#mscHairGrad)" }));
  // Cheeks & eyes
  g.appendChild(svgEl("circle", { cx: -6, cy: 1, r: 2.6, fill: "#ff86aa", opacity: "0.45" }));
  g.appendChild(svgEl("circle", { cx: 6, cy: 1, r: 2.6, fill: "#ff86aa", opacity: "0.45" }));
  g.appendChild(svgEl("path", { d: "M-8,-4 Q-5,-7 -2,-4 M3,-4 Q6,-7 9,-4", fill: "none", stroke: "#3b1c12", "stroke-width": "1.8", "stroke-linecap": "round" }));
  g.appendChild(svgEl("path", {
    d: giggling ? "M-4,4 Q0,10 4,4 Z" : "M-4,4 Q0,8 4,4",
    fill: giggling ? "#ff5b8d" : "none",
    stroke: "#b93b5d",
    "stroke-width": "1.8",
    "stroke-linecap": "round",
  }));
  // Arms
  g.appendChild(svgEl("path", { d: "M-14,13 Q-24,6 -20,-1", fill: "none", stroke: "url(#mscSkinGrad)", "stroke-width": "6", "stroke-linecap": "round" }));
  g.appendChild(svgEl("path", { d: "M14,13 Q24,6 20,-1", fill: "none", stroke: "url(#mscSkinGrad)", "stroke-width": "6", "stroke-linecap": "round" }));
  return g;
}

function drawFloatingHearts(coords) {
  const g = svgEl("g", { class: "wm-hearts" });
  coords.forEach(([x, y, s, delay]) => {
    const h = svgEl("path", {
      d: `M ${x} ${y} C ${x} ${y - 4 * s}, ${x - 6 * s} ${y - 4 * s}, ${x - 6 * s} ${y} C ${x - 6 * s} ${y + 4 * s}, ${x} ${y + 7 * s}, ${x} ${y + 9 * s} C ${x} ${y + 7 * s}, ${x + 6 * s} ${y + 4 * s}, ${x + 6 * s} ${y} C ${x + 6 * s} ${y - 4 * s}, ${x} ${y - 4 * s}, ${x} ${y} Z`,
      fill: "#ff3385",
      opacity: "0.75",
      class: "wm-heart-float",
      style: `animation-delay:${delay}s`,
    });
    g.appendChild(h);
  });
  return g;
}

function renderLegacySceneSvg(sceneId) {
  const svg = svgEl("svg", {
    viewBox: "0 0 320 260",
    class: `wm-scene-svg wm-scene-${sceneId}`,
    "aria-hidden": "true",
  });
  svg.appendChild(buildDefs());

  // Soft outer aura ring from Maa See Care branding
  svg.appendChild(svgEl("circle", { cx: 160, cy: 132, r: 108, fill: "url(#mscHeartGrad)", opacity: "0.08" }));

  if (sceneId === "feeding") {
    // Scene 1: Maa Baby ko Khila Rahi Hai (Cradling & Feeding/Playing)
    svg.appendChild(svgEl("path", {
      d: "M70,196 C46,136 86,62 158,68 C236,62 276,136 250,196",
      fill: "none",
      stroke: "url(#mscHeartGrad)",
      "stroke-width": "7",
      "stroke-linecap": "round",
      opacity: "0.55",
    }));
    const momGroup = svgEl("g", { class: "wm-anim-rock" });
    momGroup.appendChild(svgEl("path", { d: "M82,198 C86,142 114,126 146,140 L166,198 Z", fill: "url(#mscPinkTop)" }));
    momGroup.appendChild(drawMotherHead(112, 108, 12, true));
    // Mother holding feeding bottle / toy
    const arm = svgEl("g", { class: "wm-anim-feed-arm" });
    arm.appendChild(svgEl("path", { d: "M130,154 Q158,158 176,144", fill: "none", stroke: "url(#mscSkinGrad)", "stroke-width": "9", "stroke-linecap": "round" }));
    arm.appendChild(svgEl("rect", { x: 168, y: 126, width: 14, height: 24, rx: 5, transform: "rotate(-35 175 138)", fill: "#fff", stroke: "#5b46c6", "stroke-width": "1.6" }));
    arm.appendChild(svgEl("circle", { cx: 166, cy: 126, r: 4, fill: "#ff5d9e" }));
    momGroup.appendChild(arm);
    svg.appendChild(momGroup);

    const babyGroup = svgEl("g", { class: "wm-anim-baby-bob" });
    babyGroup.appendChild(drawBaby(196, 152, { scale: 0.96, rotate: -14, giggling: true }));
    svg.appendChild(babyGroup);
    svg.appendChild(drawFloatingHearts([[156, 84, 1.1, 0], [218, 96, 0.9, 0.7], [134, 62, 0.8, 1.3]]));
  } else if (sceneId === "tossing") {
    // Scene 2: Maa Baby ko Upar Uchal Rahi Hai (Playfully lifting/tossing baby upward)
    const momGroup = svgEl("g", { class: "wm-anim-mom-lift" });
    momGroup.appendChild(svgEl("path", { d: "M124,228 C126,170 144,148 164,148 C184,148 200,170 202,228 Z", fill: "url(#mscPinkTop)" }));
    momGroup.appendChild(drawMotherHead(162, 128, -8, true));
    // Raised open joyful arms
    momGroup.appendChild(svgEl("path", { d: "M138,162 Q122,126 136,102", fill: "none", stroke: "url(#mscSkinGrad)", "stroke-width": "9", "stroke-linecap": "round" }));
    momGroup.appendChild(svgEl("path", { d: "M186,162 Q202,126 188,102", fill: "none", stroke: "url(#mscSkinGrad)", "stroke-width": "9", "stroke-linecap": "round" }));
    svg.appendChild(momGroup);

    // Baby bouncing smoothly high in the air!
    const tossedBaby = svgEl("g", { class: "wm-anim-toss-arc" });
    tossedBaby.appendChild(drawBaby(162, 72, { scale: 0.94, rotate: 6, giggling: true }));
    svg.appendChild(tossedBaby);

    // Joy motion arc lines
    svg.appendChild(svgEl("path", { d: "M112,86 Q104,64 116,46", fill: "none", stroke: "#ff3385", "stroke-width": "2.4", "stroke-dasharray": "4 4", "stroke-linecap": "round" }));
    svg.appendChild(svgEl("path", { d: "M212,86 Q220,64 208,46", fill: "none", stroke: "#5b46c6", "stroke-width": "2.4", "stroke-dasharray": "4 4", "stroke-linecap": "round" }));
    svg.appendChild(drawFloatingHearts([[96, 56, 1.0, 0.2], [226, 52, 1.15, 0.9]]));
  } else if (sceneId === "smiling") {
    // Scene 3: Signature Maa See Care Logo Bond — Loving Gaze, Cradling Purple Hands & Heart Arch
    svg.appendChild(svgEl("path", {
      d: "M160,188 C94,148 64,96 96,60 C124,30 156,56 160,72 C164,56 196,30 224,60 C256,96 226,148 160,188",
      fill: "none",
      stroke: "url(#mscHeartGrad)",
      "stroke-width": "9",
      "stroke-linecap": "round",
      class: "wm-anim-pulse-soft",
    }));
    // Mother & Baby nestled together
    const pair = svgEl("g", { class: "wm-anim-rock" });
    pair.appendChild(svgEl("path", { d: "M108,186 C112,138 140,126 168,144 L178,186 Z", fill: "url(#mscPinkTop)" }));
    pair.appendChild(drawMotherHead(136, 102, 14, false));
    pair.appendChild(drawBaby(184, 134, { scale: 0.92, rotate: -18, giggling: false }));
    svg.appendChild(pair);

    // Signature Purple Cradling Hands from Maa See Care Logo!
    svg.appendChild(svgEl("path", {
      d: "M58,148 C66,192 114,206 160,214 C206,206 254,192 262,148 C242,172 204,186 160,192 C116,186 78,172 58,148 Z",
      fill: "url(#mscHandsGrad)",
    }));
    // ECG Heartbeat line under hands
    svg.appendChild(svgEl("path", {
      d: "M54,228 L122,228 L134,214 L146,240 L156,222 L164,228 L176,240 L188,214 L200,228 L266,228",
      fill: "none",
      stroke: "#ff2e83",
      "stroke-width": "3",
      "stroke-linecap": "round",
      "stroke-linejoin": "round",
      class: "wm-anim-ecg",
    }));
    svg.appendChild(drawFloatingHearts([[216, 78, 1.0, 0.3], [160, 42, 0.9, 1.1]]));
  } else {
    // Scene 4: Maa Baby ke Piche Bhaag Rahi Hai (Playful Chase across stage)
    // Motion dust / speed ribbons
    svg.appendChild(svgEl("path", {
      d: "M38,214 Q160,226 284,212",
      fill: "none",
      stroke: "url(#mscHandsGrad)",
      "stroke-width": "4",
      "stroke-dasharray": "8 6",
      opacity: "0.45",
    }));

    // Mother playfully stepping/running behind with outstretched caring hands
    const momRun = svgEl("g", { class: "wm-anim-chase-mom" });
    momRun.appendChild(svgEl("path", { d: "M78,194 L94,132 L124,142 L114,196 Z", fill: "url(#mscPinkTop)" }));
    momRun.appendChild(svgEl("path", { d: "M84,194 L70,218 M108,194 L126,216", fill: "none", stroke: "url(#mscHandsGrad)", "stroke-width": "8", "stroke-linecap": "round" }));
    momRun.appendChild(svgEl("path", { d: "M118,144 Q146,136 164,144", fill: "none", stroke: "url(#mscSkinGrad)", "stroke-width": "8", "stroke-linecap": "round" }));
    momRun.appendChild(drawMotherHead(108, 108, 15, true));
    svg.appendChild(momRun);

    // Little crawling/toddling Baby giggling & scooting ahead!
    const babyScoot = svgEl("g", { class: "wm-anim-chase-baby" });
    babyScoot.appendChild(drawBaby(224, 174, { scale: 0.86, rotate: 14, giggling: true }));
    svg.appendChild(babyScoot);

    svg.appendChild(drawFloatingHearts([[162, 110, 0.9, 0], [238, 126, 1.0, 0.6]]));
  }

  return svg;
}

/**
 * Mounts the fixed full-viewport Living 3D Watermark Layer + subtle Scene HUD badge
 */
export function mountLivingWatermarkLayer() {
  const existing = document.getElementById("livingWatermarkLayer");
  if (existing) existing.remove();

  let activeIdx = 0;
  let visible = true;

  const stage = el("div", { class: "wm-stage-3d" });
  const bgEmblem = el("img", {
    src: "/assets/maaseecare-emblem.png",
    alt: "",
    class: "wm-emblem-ghost",
  });
  const svgHost = el("div", { class: "wm-svg-host" });
  const pill = el("button", {
    type: "button",
    class: "wm-scene-pill",
    title: "Click to switch Maa & Baby 3D Watermark Animation",
  });

  function drawCurrentScene() {
    while (svgHost.firstChild) svgHost.removeChild(svgHost.firstChild);
    const sc = WATERMARK_SCENES[activeIdx];
    svgHost.appendChild(renderSceneSvg(sc.id));
    pill.textContent = `Maa & Baby Scene ${activeIdx + 1}/4: ${sc.title}`;
  }

  pill.onclick = () => {
    activeIdx = (activeIdx + 1) % WATERMARK_SCENES.length;
    drawCurrentScene();
  };

  stage.appendChild(bgEmblem);
  stage.appendChild(svgHost);

  const layer = el("div", { id: "livingWatermarkLayer", class: "wm-layer", "aria-hidden": "true" }, [
    stage,
  ]);

  document.body.appendChild(layer);
  document.body.appendChild(pill);
  drawCurrentScene();

  const timer = setInterval(() => {
    if (!visible) return;
    activeIdx = (activeIdx + 1) % WATERMARK_SCENES.length;
    drawCurrentScene();
  }, 6500);

  return {
    setVisible(show) {
      visible = Boolean(show);
      layer.style.display = visible ? "" : "none";
      pill.style.display = visible ? "" : "none";
    },
    setScene(idx) {
      activeIdx = Math.abs(Number(idx)) % WATERMARK_SCENES.length;
      drawCurrentScene();
    },
    destroy() {
      clearInterval(timer);
      layer.remove();
      pill.remove();
    },
  };
}

/**
 * Interactive 4-Scene Preview Card for Custom UI Studio & Login Showcase
 */
export function renderWatermarkPreviewCard(initialIdx = 0) {
  let idx = initialIdx;
  const host = el("div", { class: "wm-preview-stage" });
  const label = el("div", { style: { fontWeight: "700", fontSize: "13px", marginTop: "8px", color: "var(--accent)" } });
  const btns = el("div", { class: "chip-row", style: { marginTop: "10px" } });

  function draw() {
    while (host.firstChild) host.removeChild(host.firstChild);
    const sc = WATERMARK_SCENES[idx];
    host.appendChild(renderSceneSvg(sc.id));
    label.textContent = `${sc.title} — ${sc.subtitle}`;
    btns.querySelectorAll(".chip").forEach((n, i) => n.classList.toggle("active", i === idx));
  }

  WATERMARK_SCENES.forEach((sc, i) => {
    btns.appendChild(el("button", {
      type: "button",
      class: `chip ${i === idx ? "active" : ""}`,
      onclick: () => {
        idx = i;
        draw();
      },
    }, `${i + 1}. ${sc.subtitle}`));
  });

  draw();
  return el("div", {}, [host, label, btns]);
}

/**
 * Renders a standalone 3D animated Mother & Baby scene SVG for embedding in editorial cards.
 */
/**
 * Real brand artwork (from the official Maa See Care asset folder) replaces the
 * earlier hand-drawn SVG scenes. Same scene ids, same callers, purely visual.
 */
const SCENE_IMAGES = {
  feeding: "/assets/wm-2.png",
  tossing: "/assets/wm-3.png",
  smiling: "/assets/wm-1.png",
  chasing: "/assets/wm-4.png",
};

function renderSceneSvg(sceneId) {
  return el("img", {
    src: SCENE_IMAGES[sceneId] || SCENE_IMAGES.feeding,
    alt: "",
    class: "wm-real-scene",
  });
}

export function createScenePreviewSvg(sceneId = "feeding") {
  return renderSceneSvg(sceneId);
}
