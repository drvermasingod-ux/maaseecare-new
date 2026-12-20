/**
 * Maa See Care — 3D Perspective Tilt, Dynamic Glare & Motion Choreography Engine
 */

export function setMotionProfile(profile = "ultra") {
  const valid = ["ultra", "balanced", "calm"].includes(profile) ? profile : "ultra";
  document.documentElement.setAttribute("data-motion", valid);
  return valid;
}

export function attach3DTiltEffects(rootNode = document) {
  const motion = document.documentElement.getAttribute("data-motion") || "ultra";
  if (motion === "calm" || window.matchMedia?.("(prefers-reduced-motion: reduce)")?.matches) {
    return;
  }
  const maxDeg = motion === "ultra" ? 6.5 : 3.2;

  const cards = rootNode.querySelectorAll(".card-3d");
  cards.forEach((card, idx) => {
    // Stagger entrance motion
    card.style.setProperty("--stagger", String(Math.min(idx, 10)));
    if (card.dataset.tiltBound === "1") return;
    card.dataset.tiltBound = "1";

    card.addEventListener("pointermove", (e) => {
      if (e.pointerType === "touch") return;
      const rect = card.getBoundingClientRect();
      if (!rect.width || !rect.height) return;
      const px = (e.clientX - rect.left) / rect.width;
      const py = (e.clientY - rect.top) / rect.height;
      const rotY = (px - 0.5) * maxDeg * 2;
      const rotX = (0.5 - py) * maxDeg * 2;
      card.style.setProperty("--rx", `${rotX.toFixed(2)}deg`);
      card.style.setProperty("--ry", `${rotY.toFixed(2)}deg`);
      card.style.setProperty("--mx", `${(px * 100).toFixed(1)}%`);
      card.style.setProperty("--my", `${(py * 100).toFixed(1)}%`);
      card.classList.add("tilting");
    });

    card.addEventListener("pointerleave", () => {
      card.style.setProperty("--rx", "0deg");
      card.style.setProperty("--ry", "0deg");
      card.classList.remove("tilting");
    });
  });
}

export function animateKpiCounters(rootNode = document) {
  const motion = document.documentElement.getAttribute("data-motion") || "ultra";
  if (motion === "calm") return;

  rootNode.querySelectorAll("[data-count-to]").forEach((node) => {
    if (node.dataset.animated === "1") return;
    node.dataset.animated = "1";
    const target = Number(node.dataset.countTo || 0);
    if (!Number.isFinite(target) || target <= 0) return;

    const prefix = node.dataset.countPrefix || "";
    const duration = 520;
    const start = performance.now();

    function tick(now) {
      const t = Math.min(1, (now - start) / duration);
      const eased = 1 - Math.pow(1 - t, 3);
      const cur = Math.round(target * eased);
      node.textContent = prefix + cur.toLocaleString("en-IN");
      if (t < 1) requestAnimationFrame(tick);
    }
    requestAnimationFrame(tick);
  });
}
