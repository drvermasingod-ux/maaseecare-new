import { el } from "../dom.js";

export function renderErrorIntelligenceView(ctx) {
  const { apiFetch, showToast } = ctx;
  const root = el("div", { style: { display: "flex", flexDirection: "column", gap: "16px" } });
  let captureEnabled = true;
  const captureStatus = el("span", { class: "badge badge-accent" }, "Checking…");
  const captureToggle = el("button", { class: "btn btn-secondary", type: "button", onclick: toggleCapture }, "Loading setting…");
  const header = el("div", { class: "card card-3d" }, [
    el("div", { class: "card-header" }, [
      el("div", {}, [
        el("h2", { class: "card-title" }, "Error Detection & Resolution"),
        el("p", { class: "card-sub" }, "Live diagnostics from Maa See Care clients, grouped errors, repeat occurrences and AI root-cause analysis."),
      ]),
      el("button", { class: "btn btn-secondary", onclick: refreshAll }, "Refresh"),
      captureStatus,
      captureToggle,
    ]),
    el("p", { class: "card-sub" }, "Diagnostics are grouped by error fingerprint. Repeated reports increase occurrence counts instead of creating a new incident each time. AI diagnosis is advisory; no untested source change is deployed automatically."),
  ]);
  const summaryHost = el("div", { class: "card card-3d" }, [
    el("h3", { class: "card-title" }, "Error Overview"),
    el("div", { class: "empty-state" }, "Loading error metrics…"),
  ]);
  const alertHost = el("div", { class: "card card-3d" }, [
    el("h3", { class: "card-title" }, "Admin Alerts"),
    el("div", { class: "empty-state" }, "Loading alerts…"),
  ]);
  const listHost = el("div", { class: "card card-3d" }, [
    el("h3", { class: "card-title" }, "Detected Incidents"),
    el("div", { class: "empty-state" }, "Loading incidents…"),
  ]);
  const detailHost = el("div", { class: "card card-3d" }, [
    el("h3", { class: "card-title" }, "Incident Details"),
    el("div", { class: "empty-state" }, "Select an incident to inspect its evidence and AI findings."),
  ]);
  root.append(header, summaryHost, alertHost, listHost, detailHost);

  function kpi(label, value, hint) {
    return el("div", { class: "kpi-card card" }, [
      el("div", { class: "kpi-label" }, label),
      el("div", { class: "kpi-value" }, String(value ?? 0)),
      hint ? el("div", { class: "kpi-meta" }, hint) : null,
    ]);
  }

  async function loadCaptureSetting() {
    try {
      const data = await apiFetch("/api/admin/error-intelligence/settings");
      captureEnabled = data.enabled !== false;
      captureStatus.textContent = captureEnabled ? "Capture enabled" : "Capture disabled";
      captureStatus.className = captureEnabled ? "badge badge-success" : "badge badge-warning";
      captureToggle.textContent = captureEnabled ? "Turn Error Capture OFF" : "Turn Error Capture ON";
    } catch (error) {
      captureStatus.textContent = "Setting unavailable";
      captureStatus.className = "badge badge-warning";
      captureToggle.textContent = "Retry setting";
    }
  }

  async function toggleCapture() {
    captureToggle.disabled = true;
    try {
      const next = !captureEnabled;
      const data = await apiFetch("/api/admin/error-intelligence/settings", {
        method: "PUT",
        body: JSON.stringify({ enabled: next }),
      });
      captureEnabled = data.enabled === true;
      showToast(captureEnabled ? "Background error capture enabled." : "Background error capture disabled.", "success");
      await loadCaptureSetting();
    } catch (error) {
      showToast(error.message || "Could not update error capture setting. Check Error Intelligence Settings permission.", "error");
      await loadCaptureSetting();
    } finally {
      captureToggle.disabled = false;
    }
  }

  async function loadSummary() {
    summaryHost.replaceChildren(el("h3", { class: "card-title" }, "Error Overview"), el("p", { class: "card-sub" }, "Loading…"));
    try {
      const data = await apiFetch("/api/admin/error-intelligence/summary");
      const s = data.summary || {};
      const cards = el("div", { class: "kpi-grid" }, [
        kpi("Total Error Types", s.totalIncidents, "Unique grouped incidents"),
        kpi("Total Error Reports", s.totalOccurrences, "All captured occurrences"),
        kpi("Repeated Reports", s.duplicateOccurrences, "Occurrences beyond first report"),
        kpi("Resolved Incidents", s.resolvedIncidents, "Marked resolved or closed"),
        kpi("Open Incidents", s.openIncidents, "Still requiring investigation"),
        kpi("Critical Incidents", s.criticalIncidents, "Highest severity"),
      ]);
      const statusRows = (data.statuses || []).map((item) => el("div", { class: "cmd-item" }, [
        el("strong", {}, item.status || "Unknown"),
        el("span", { class: "badge badge-accent" }, String(item.count || 0)),
      ]));
      const moduleRows = (data.modules || []).map((item) => el("div", { style: { display: "grid", gridTemplateColumns: "minmax(90px, 1fr) 3fr auto", alignItems: "center", gap: "10px", padding: "8px 0" } }, [
        el("strong", {}, item.module || "OTHER"),
        el("div", { style: { height: "9px", borderRadius: "99px", background: "var(--surface-2, rgba(120,120,140,.16))", overflow: "hidden" } }, [
          el("div", { style: { height: "100%", width: `${Math.max(3, Number(item.incidents || 0) / Math.max(1, ...(data.modules || []).map((x) => Number(x.incidents || 0))) * 100)}%`, borderRadius: "99px", background: "var(--accent)" } }),
        ]),
        el("span", { class: "badge badge-accent" }, `${item.incidents || 0} types · ${item.occurrences || 0} reports`),
      ]));
      const recent = data.recent || [];
      const maxRecent = Math.max(1, ...recent.map((x) => Number(x.occurrences || 0)));
      const trend = recent.length ? el("div", { style: { display: "flex", alignItems: "end", gap: "6px", minHeight: "112px", padding: "12px 0" } },
        recent.map((item) => el("div", { title: `${item.day}: ${item.occurrences} reports`, style: { flex: "1", display: "flex", flexDirection: "column", alignItems: "center", gap: "5px", minWidth: "0" } }, [
          el("span", { class: "card-sub" }, String(item.occurrences || 0)),
          el("div", { style: { width: "100%", maxWidth: "30px", height: `${Math.max(5, Number(item.occurrences || 0) / maxRecent * 76)}px`, borderRadius: "6px 6px 2px 2px", background: "var(--accent)" } }),
          el("small", { class: "card-sub" }, String(item.day || "").slice(5)),
        ]))
      ) : el("div", { class: "empty-state" }, "No error trend data yet.");
      summaryHost.replaceChildren(
        el("h3", { class: "card-title" }, "Error Overview"),
        cards,
        el("div", { class: "charts-grid", style: { marginTop: "14px" } }, [
          el("div", { class: "card" }, [
            el("h3", { class: "card-title" }, "Status Breakdown"),
            ...(statusRows.length ? statusRows : [el("div", { class: "empty-state" }, "No status data yet.")]),
          ]),
          el("div", { class: "card" }, [
            el("h3", { class: "card-title" }, "Errors by App Module"),
            ...(moduleRows.length ? moduleRows : [el("div", { class: "empty-state" }, "No module data yet.")]),
          ]),
        ]),
        el("div", { class: "card", style: { marginTop: "14px" } }, [
          el("h3", { class: "card-title" }, "Error Reports — Last 14 Days"),
          trend,
        ]),
      );
    } catch (error) {
      summaryHost.replaceChildren(el("h3", { class: "card-title" }, "Error Overview"), el("div", { class: "empty-state" }, error.message || "Unable to load error metrics."));
    }
  }

  async function loadNotifications() {
    try {
      const data = await apiFetch("/api/admin/error-intelligence/notifications");
      const items = data.notifications || [];
      const rows = items.length ? items.map((item) => el("div", { class: "table-row" }, [
        el("strong", {}, item.title),
        el("p", { class: "card-sub" }, item.message),
        el("small", { class: "card-sub" }, `${item.created_at} · Email: ${item.email_status}${item.email_provider ? ` (${item.email_provider})` : ""}`),
      ])) : [el("div", { class: "empty-state" }, "No Error Intelligence alerts yet.")];
      alertHost.replaceChildren(el("h3", { class: "card-title" }, "Admin Alerts"), ...rows);
    } catch (error) {
      alertHost.replaceChildren(el("h3", { class: "card-title" }, "Admin Alerts"), el("div", { class: "empty-state" }, error.message || "Unable to load alerts."));
    }
  }

  async function loadIncidents() {
    listHost.replaceChildren(el("h3", { class: "card-title" }, "Detected Incidents"), el("p", { class: "card-sub" }, "Loading…"));
    try {
      const data = await apiFetch("/api/admin/error-intelligence/incidents?limit=100");
      const incidents = data.incidents || [];
      const rows = incidents.length ? incidents.map((incident) => el("button", {
        type: "button",
        class: "table-row",
        style: { width: "100%", textAlign: "left", cursor: "pointer", background: "transparent", border: "0", padding: "12px 8px" },
        onclick: () => loadIncident(incident.id),
      }, [
        el("div", { style: { display: "flex", justifyContent: "space-between", gap: "12px", flexWrap: "wrap" } }, [
          el("strong", {}, `${incident.module} · ${incident.error_code}`),
          el("span", { class: `badge ${incident.severity === "CRITICAL" ? "badge-danger" : incident.severity === "HIGH" ? "badge-warning" : "badge-accent"}` }, incident.severity),
        ]),
        el("p", { class: "card-sub" }, incident.message),
        el("small", { class: "card-sub" }, `${incident.status} · ${incident.affected_client_count} clients · ${incident.occurrence_count} occurrences · APK ${incident.app_version}`),
      ])) : [el("div", { class: "empty-state" }, "No diagnostic incidents received yet. Install the updated APK, sign in and reproduce an error to verify event intake.")];
      listHost.replaceChildren(el("h3", { class: "card-title" }, "Detected Incidents"), ...rows);
    } catch (error) {
      listHost.replaceChildren(el("h3", { class: "card-title" }, "Detected Incidents"), el("div", { class: "empty-state" }, error.message || "Unable to load incidents."));
    }
  }

  async function loadIncident(id) {
    detailHost.replaceChildren(el("h3", { class: "card-title" }, "Incident Details"), el("p", { class: "card-sub" }, "Loading incident…"));
    try {
      const data = await apiFetch(`/api/admin/error-intelligence/incidents/${encodeURIComponent(id)}`);
      const incident = data.incident;
      const evidence = el("div", { class: "detail-grid" }, [
        ...[
          ["Incident ID", incident.id],
          ["Client ID (latest event)", incident.last_client_id],
          ["Masked Email", incident.last_client_email_masked || "Not supplied"],
          ["Module / Error", `${incident.module} / ${incident.error_code}`],
          ["Severity / Status", `${incident.severity} / ${incident.status}`],
          ["APK Version / Build", `${incident.app_version} / ${incident.build_number}`],
          ["Occurrences", String(incident.occurrence_count)],
          ["Affected clients", String(incident.affected_client_count)],
          ["Source file", incident.source_file || "Not present in captured stack"],
          ["Source line", incident.source_line ? String(incident.source_line) : "Not available"],
          ["AI diagnosis", incident.diagnosis_provider || "Not analyzed"],
        ].map(([label, value]) => el("div", { class: "card" }, [
          el("div", { class: "kpi-label" }, label),
          el("div", { style: { overflowWrap: "anywhere" } }, value || "—"),
        ])),
      ]);
      const stackCard = el("div", { class: "card" }, [
        el("h3", { class: "card-title" }, "Captured Code Stack"),
        el("pre", { class: "code-block", style: { whiteSpace: "pre-wrap", overflowWrap: "anywhere", maxHeight: "260px", overflow: "auto" } }, incident.sample_stack || "No source stack frames were captured."),
      ]);
      const diagnosisCard = el("div", { class: "card" }, [
        el("h3", { class: "card-title" }, "AI Root-Cause Analysis"),
        el("p", {}, incident.root_cause || "AI analysis has not been run yet."),
        el("p", { class: "card-sub" }, incident.suggested_fix || "No suggested fix is available yet."),
        el("small", { class: "card-sub" }, incident.diagnosis_confidence != null ? `AI confidence: ${Math.round(Number(incident.diagnosis_confidence) * 100)}%` : "AI confidence: not assessed"),
        el("button", { class: "btn btn-secondary", onclick: async () => {
          try {
            showToast("Running AI analysis…", "info");
            await apiFetch(`/api/admin/error-intelligence/incidents/${encodeURIComponent(id)}/analyze`, { method: "POST" });
            showToast("AI analysis completed.", "success");
            await loadIncident(id);
          } catch (error) { showToast(error.message || "AI analysis is unavailable.", "error"); }
        } }, "Analyze with AI"),
      ]);
      detailHost.replaceChildren(
        el("h3", { class: "card-title" }, "Incident Details"),
        el("p", { class: "card-sub" }, incident.message),
        evidence,
        stackCard,
        diagnosisCard
      );
    } catch (error) {
      detailHost.replaceChildren(el("h3", { class: "card-title" }, "Incident Details"), el("div", { class: "empty-state" }, error.message || "Unable to load incident."));
    }
  }

  async function refreshAll() {
    await Promise.allSettled([loadCaptureSetting(), loadSummary(), loadNotifications(), loadIncidents()]);
  }

  refreshAll();
  return root;
}
