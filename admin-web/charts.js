/**
 * Pure Interactive SVG Charts for Maa See Care Admin Analytics (Zero CDN Dependencies)
 */
import { el, svgEl, formatCurrencyInr } from "./dom.js";

function attachTooltip(container, target, labelText) {
  let tip = null;
  target.addEventListener("mouseenter", () => {
    tip = el("div", { class: "chart-tooltip" }, labelText);
    container.appendChild(tip);
  });
  target.addEventListener("mousemove", (e) => {
    if (!tip) return;
    const rect = container.getBoundingClientRect();
    tip.style.left = Math.min(rect.width - 140, Math.max(8, e.clientX - rect.left + 10)) + "px";
    tip.style.top = Math.max(4, e.clientY - rect.top - 34) + "px";
  });
  target.addEventListener("mouseleave", () => {
    if (tip) {
      tip.remove();
      tip = null;
    }
  });
}

/**
 * 1. Dual-Line / Area Chart: 14-Day APK Downloads vs Peak Live Clients
 */
export function renderDownloadsTrendChart(timeline = []) {
  const container = el("div", { class: "chart-box" });
  const width = 560;
  const height = 220;
  const padL = 36;
  const padR = 16;
  const padT = 18;
  const padB = 30;
  const innerW = width - padL - padR;
  const innerH = height - padT - padB;

  const data = timeline.length ? timeline : [{ label: "Today", installs: 0, livePeak: 0 }];
  const maxVal = Math.max(5, ...data.map((d) => Math.max(d.installs || 0, d.livePeak || 0)));

  const svg = svgEl("svg", {
    viewBox: `0 0 ${width} ${height}`,
    style: "width:100%;height:auto;display:block;",
  });

  // Grid lines
  for (let i = 0; i <= 4; i++) {
    const y = padT + (innerH * i) / 4;
    const v = Math.round(maxVal - (maxVal * i) / 4);
    svg.appendChild(svgEl("line", { x1: padL, x2: width - padR, y1: y, y2: y, stroke: "var(--border)", "stroke-dasharray": "3 4" }));
    svg.appendChild(svgEl("text", { x: padL - 6, y: y + 4, "text-anchor": "end", fill: "var(--text-muted)", "font-size": "10" }, String(v)));
  }

  const ptsInstalls = [];
  const ptsLive = [];
  const stepX = data.length > 1 ? innerW / (data.length - 1) : innerW / 2;

  data.forEach((d, idx) => {
    const x = data.length > 1 ? padL + idx * stepX : padL + innerW / 2;
    const yInst = padT + innerH - ((d.installs || 0) / maxVal) * innerH;
    const yLive = padT + innerH - ((d.livePeak || 0) / maxVal) * innerH;
    ptsInstalls.push(`${x.toFixed(1)},${yInst.toFixed(1)}`);
    ptsLive.push(`${x.toFixed(1)},${yLive.toFixed(1)}`);

    if (idx % 2 === 0 || idx === data.length - 1) {
      svg.appendChild(svgEl("text", { x, y: height - 8, "text-anchor": "middle", fill: "var(--text-muted)", "font-size": "10" }, d.label));
    }
  });

  if (ptsInstalls.length > 1) {
    const areaD = `M ${padL},${padT + innerH} L ${ptsInstalls.join(" L ")} L ${(padL + (data.length - 1) * stepX).toFixed(1)},${padT + innerH} Z`;
    svg.appendChild(svgEl("path", { d: areaD, fill: "var(--accent)", opacity: "0.14" }));
    svg.appendChild(svgEl("polyline", { points: ptsInstalls.join(" "), fill: "none", stroke: "var(--accent)", "stroke-width": "2.8", "stroke-linecap": "round" }));
    svg.appendChild(svgEl("polyline", { points: ptsLive.join(" "), fill: "none", stroke: "var(--success)", "stroke-width": "2.4", "stroke-dasharray": "5 3" }));
  }

  data.forEach((d, idx) => {
    const x = data.length > 1 ? padL + idx * stepX : padL + innerW / 2;
    const yInst = padT + innerH - ((d.installs || 0) / maxVal) * innerH;
    const dot = svgEl("circle", { cx: x, cy: yInst, r: 4.5, fill: "var(--accent)", stroke: "var(--surface)", "stroke-width": "1.5" });
    attachTooltip(container, dot, `${d.date || d.label}: ${d.installs} installs, ${d.livePeak} live peak`);
    svg.appendChild(dot);

    const yLive = padT + innerH - ((d.livePeak || 0) / maxVal) * innerH;
    const dotLive = svgEl("circle", { cx: x, cy: yLive, r: 4, fill: "var(--success)", stroke: "var(--surface)", "stroke-width": "1.5" });
    attachTooltip(container, dotLive, `${d.date || d.label}: ${d.livePeak} live clients`);
    svg.appendChild(dotLive);
  });

  container.appendChild(svg);
  container.appendChild(
    el("div", { class: "btn-row", style: { marginTop: "8px", fontSize: "12px", color: "var(--text-muted)" } }, [
      el("span", { class: "badge badge-accent" }, "New APK Downloads / Day"),
      el("span", { class: "badge badge-success" }, "Peak Live Clients / Day"),
    ])
  );
  return container;
}

/**
 * 2. Premium Plan Distribution Donut + Revenue Bars
 */
export function renderPlansBreakdownChart(planBreakdown = []) {
  const colors = ["#5b46c6", "#00897b", "#d81b60", "#f57c00", "#2e278e"];
  const totalCount = planBreakdown.reduce((acc, p) => acc + (p.count || 0), 0);

  const container = el("div", { class: "chart-box" });
  const row = el("div", { style: { display: "flex", gap: "18px", alignItems: "center", flexWrap: "wrap" } });

  const size = 166;
  const r = 56;
  const cx = size / 2;
  const cy = size / 2;
  const circ = 2 * Math.PI * r;
  const svg = svgEl("svg", { width: size, height: size, viewBox: `0 0 ${size} ${size}`, style: "flex-shrink:0;" });

  if (totalCount === 0) {
    svg.appendChild(svgEl("circle", { cx, cy, r, fill: "none", stroke: "var(--border)", "stroke-width": "20" }));
  } else {
    let offset = 0;
    planBreakdown.forEach((p, idx) => {
      const val = p.count || 0;
      if (val <= 0) return;
      const frac = val / totalCount;
      const dash = frac * circ;
      const seg = svgEl("circle", {
        cx,
        cy,
        r,
        fill: "none",
        stroke: colors[idx % colors.length],
        "stroke-width": "20",
        "stroke-dasharray": `${dash.toFixed(2)} ${(circ - dash).toFixed(2)}`,
        "stroke-dashoffset": (-offset).toFixed(2),
        transform: `rotate(-90 ${cx} ${cy})`,
      });
      attachTooltip(container, seg, `${p.title}: ${val} active (${formatCurrencyInr(p.revenueInr)})`);
      svg.appendChild(seg);
      offset += dash;
    });
  }

  svg.appendChild(svgEl("text", { x: cx, y: cy - 2, "text-anchor": "middle", fill: "var(--text)", "font-size": "22", "font-weight": "800" }, String(totalCount)));
  svg.appendChild(svgEl("text", { x: cx, y: cy + 16, "text-anchor": "middle", fill: "var(--text-muted)", "font-size": "11" }, "Premium"));
  row.appendChild(svg);

  const legend = el("div", { style: { flex: "1", minWidth: "210px", display: "flex", flexDirection: "column", gap: "8px" } });
  planBreakdown.forEach((p, idx) => {
    const pct = totalCount ? Math.round(((p.count || 0) / totalCount) * 100) : 0;
    legend.appendChild(
      el("div", { style: { display: "flex", alignItems: "center", justifyContent: "space-between", fontSize: "12.5px", gap: "8px" } }, [
        el("div", { style: { display: "flex", alignItems: "center", gap: "8px" } }, [
          el("span", { style: { width: "10px", height: "10px", borderRadius: "50%", background: colors[idx % colors.length], display: "inline-block" } }),
          el("span", {}, `${p.title} (₹${p.priceInr})`),
        ]),
        el("strong", {}, `${p.count || 0} (${pct}%)`),
      ])
    );
  });
  row.appendChild(legend);
  container.appendChild(row);
  return container;
}

/**
 * 3. Plan Expiry Countdown Bar Chart (Days Remaining Buckets)
 */
export function renderExpiryBucketsChart(expiryBuckets = {}) {
  const buckets = [
    { key: "CRITICAL_0_3", label: "0–3 Days Left (Critical)", color: "#c62828" },
    { key: "WARNING_4_7", label: "4–7 Days Left (Renew Soon)", color: "#e65100" },
    { key: "SOON_8_15", label: "8–15 Days Left", color: "#f9a825" },
    { key: "UPCOMING_16_30", label: "16–30 Days Left", color: "#5b46c6" },
    { key: "HEALTHY_30_PLUS", label: "30+ Days Remaining", color: "#168049" },
    { key: "EXPIRED", label: "Expired Plans", color: "#6e6889" },
  ];
  const maxVal = Math.max(1, ...buckets.map((b) => Number(expiryBuckets[b.key] || 0)));
  const container = el("div", { class: "chart-box", style: { display: "flex", flexDirection: "column", gap: "10px" } });

  buckets.forEach((b) => {
    const val = Number(expiryBuckets[b.key] || 0);
    const pct = Math.round((val / maxVal) * 100);
    const barRow = el("div", {}, [
      el("div", { style: { display: "flex", justifyContent: "space-between", fontSize: "12.5px", marginBottom: "4px" } }, [
        el("span", {}, b.label),
        el("strong", {}, `${val} clients`),
      ]),
      el("div", { style: { width: "100%", height: "11px", borderRadius: "999px", background: "var(--surface-alt)", overflow: "hidden" } }, [
        el("div", { style: { width: `${val > 0 ? Math.max(4, pct) : 0}%`, height: "100%", background: b.color, borderRadius: "999px", transition: "width 0.35s ease" } }),
      ]),
    ]);
    container.appendChild(barRow);
  });
  return container;
}

/**
 * 4. APK Feature & Clinical Safety Usage Graph
 */
export function renderTelemetryBarChart(telemetry = {}) {
  const items = [
    { label: "Pregnant AI", value: telemetry.turnsPregnant || 0, color: "#5b46c6" },
    { label: "Conceive AI", value: telemetry.turnsConceive || 0, color: "#00897b" },
    { label: "IVF / IUI AI", value: telemetry.turnsIvf || 0, color: "#d81b60" },
    { label: "Postpartum AI", value: telemetry.turnsPostpartum || 0, color: "#8e24aa" },
    { label: "OCR Reports", value: telemetry.ocrReportsAnalyzed || 0, color: "#1e88e5" },
    { label: "Safety Guards", value: (telemetry.safetyInterceptions || 0) + (telemetry.emergencyEscalations || 0), color: "#c62828" },
  ];

  const container = el("div", { class: "chart-box" });
  const width = 560;
  const height = 210;
  const padL = 34;
  const padR = 14;
  const padT = 18;
  const padB = 38;
  const innerW = width - padL - padR;
  const innerH = height - padT - padB;
  const maxVal = Math.max(5, ...items.map((i) => i.value));

  const svg = svgEl("svg", { viewBox: `0 0 ${width} ${height}`, style: "width:100%;height:auto;display:block;" });
  for (let i = 0; i <= 4; i++) {
    const y = padT + (innerH * i) / 4;
    const v = Math.round(maxVal - (maxVal * i) / 4);
    svg.appendChild(svgEl("line", { x1: padL, x2: width - padR, y1: y, y2: y, stroke: "var(--border)", "stroke-dasharray": "3 4" }));
    svg.appendChild(svgEl("text", { x: padL - 6, y: y + 4, "text-anchor": "end", fill: "var(--text-muted)", "font-size": "10" }, String(v)));
  }

  const slotW = innerW / items.length;
  const barW = Math.min(44, slotW * 0.56);
  items.forEach((item, idx) => {
    const x = padL + idx * slotW + (slotW - barW) / 2;
    const barH = (item.value / maxVal) * innerH;
    const y = padT + innerH - barH;
    const rect = svgEl("rect", { x, y, width: barW, height: Math.max(2, barH), rx: 7, fill: item.color });
    attachTooltip(container, rect, `${item.label}: ${item.value} events`);
    svg.appendChild(rect);
    svg.appendChild(svgEl("text", { x: x + barW / 2, y: Math.max(12, y - 5), "text-anchor": "middle", fill: "var(--text)", "font-size": "10.5", "font-weight": "700" }, String(item.value)));
    svg.appendChild(svgEl("text", { x: x + barW / 2, y: height - 10, "text-anchor": "middle", fill: "var(--text-muted)", "font-size": "10" }, item.label));
  });

  container.appendChild(svg);
  return container;
}
