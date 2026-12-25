/**
 * Report Export Engine (CSV, JSON & Printable PDF Summary)
 * Fetches strictly using the in-memory Bearer token without leaking credentials in query strings.
 */
import { el, formatCurrencyInr } from "./dom.js";

export async function downloadServerReport({ apiBase, token, type, format, onToast }) {
  try {
    const res = await fetch(`${apiBase}/api/admin/reports/export?type=${encodeURIComponent(type)}&format=${encodeURIComponent(format)}`, {
      headers: { Authorization: `Bearer ${token}` },
    });
    if (!res.ok) {
      const err = await res.json().catch(() => ({}));
      throw new Error(err.error || `Export failed (${res.status})`);
    }
    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `maaseecare-${type}-report.${format}`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    onToast?.(`Downloaded ${type} (${format.toUpperCase()}) report.`, "success");
  } catch (err) {
    onToast?.(err.message || "Report download failed", "error");
  }
}

export function openPrintablePdfReport({ analytics, clients = [], title = "Maa See Care Executive Report" }) {
  const win = window.open("", "_blank", "width=960,height=780");
  if (!win) return false;

  const doc = win.document;
  doc.title = title;

  const style = doc.createElement("style");
  style.textContent = `
    body { font-family: system-ui, -apple-system, sans-serif; color: #1c1635; padding: 28px; }
    h1 { color: #2e278e; margin: 0 0 6px; font-size: 22px; }
    p.meta { color: #625b7d; font-size: 12px; margin: 0 0 18px; }
    .grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; margin-bottom: 18px; }
    .box { border: 1px solid #d9cef3; border-radius: 10px; padding: 12px; background: #faf8ff; }
    .box .k { font-size: 11px; color: #625b7d; font-weight: 700; }
    .box .v { font-size: 20px; font-weight: 800; color: #2e278e; margin-top: 4px; }
    table { width: 100%; border-collapse: collapse; font-size: 12px; margin-top: 12px; }
    th, td { border: 1px solid #e3dcf4; padding: 7px 9px; text-align: left; }
    th { background: #f0ecf9; }
    @media print { button.no-print { display: none; } }
  `;
  doc.head.appendChild(style);

  const kpis = analytics?.kpis || {};
  const add = (parent, node) => parent.appendChild(node);

  const printBtn = doc.createElement("button");
  printBtn.className = "no-print";
  printBtn.textContent = "Print / Save as PDF";
  printBtn.style.cssText = "padding:9px 16px;background:#5b46c6;color:#fff;border:none;border-radius:8px;font-weight:700;cursor:pointer;float:right;";
  printBtn.onclick = () => win.print();
  add(doc.body, printBtn);

  const h1 = doc.createElement("h1");
  h1.textContent = title;
  add(doc.body, h1);

  const meta = doc.createElement("p");
  meta.className = "meta";
  meta.textContent = `Generated: ${new Date().toLocaleString()} | Maa See Care Operations`;
  add(doc.body, meta);

  const grid = doc.createElement("div");
  grid.className = "grid";
  const summaryCards = [
    ["Total APK Downloads", kpis.totalDownloads ?? 0],
    ["Live Clients Now", kpis.liveClientsNow ?? 0],
    ["Premium Members", kpis.premiumClients ?? 0],
    ["Expiring <= 30 Days", kpis.expiringWithin30Days ?? 0],
    ["Expiring <= 7 Days", kpis.expiringWithin7Days ?? 0],
    ["Expired Plans", kpis.expiredPlansCount ?? 0],
    ["Est. Plan Revenue", formatCurrencyInr(kpis.estimatedRevenueInr || 0)],
    ["Registered Accounts", kpis.registeredAccounts ?? clients.length],
  ];
  summaryCards.forEach(([k, v]) => {
    const b = doc.createElement("div");
    b.className = "box";
    const kd = doc.createElement("div");
    kd.className = "k";
    kd.textContent = k;
    const vd = doc.createElement("div");
    vd.className = "v";
    vd.textContent = String(v);
    b.appendChild(kd);
    b.appendChild(vd);
    grid.appendChild(b);
  });
  add(doc.body, grid);

  const table = doc.createElement("table");
  const thead = doc.createElement("thead");
  const headTr = doc.createElement("tr");
  ["Account ID", "Name", "Email", "Journey", "Tier / Plan", "Days Left", "Status"].forEach((col) => {
    const th = doc.createElement("th");
    th.textContent = col;
    headTr.appendChild(th);
  });
  thead.appendChild(headTr);
  table.appendChild(thead);

  const tbody = doc.createElement("tbody");
  clients.slice(0, 150).forEach((c) => {
    const tr = doc.createElement("tr");
    const daysText = c.daysRemaining === null || c.daysRemaining === undefined ? "Free" : `${c.daysRemaining} days`;
    const cells = [
      c.accountId || "—",
      c.fullName || "—",
      c.email || "—",
      c.activeJourney || "—",
      c.activePlanId || c.membershipTier || "STANDARD",
      daysText,
      c.blocked ? "BLOCKED" : c.isLive ? "LIVE" : "Active",
    ];
    cells.forEach((txt) => {
      const td = doc.createElement("td");
      td.textContent = String(txt);
      tr.appendChild(td);
    });
    tbody.appendChild(tr);
  });
  table.appendChild(tbody);
  add(doc.body, table);

  return true;
}
