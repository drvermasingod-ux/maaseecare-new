import { el } from "../dom.js";

export function renderErrorIntelligenceView(ctx) {
  const { apiFetch, showToast } = ctx;
  const root = el("div", { style: { display: "flex", flexDirection: "column", gap: "16px" } });
  const header = el("div", { class: "card card-3d" }, [
    el("div", { class: "card-header" }, [
      el("div", {}, [
        el("h2", { class: "card-title" }, "AI Error Intelligence & Resolution Center"),
        el("p", { class: "card-sub" }, "Background client diagnostics, grouped incidents and AI root-cause analysis."),
      ]),
      el("button", { class: "btn btn-secondary", onclick: () => { loadNotifications(); loadIncidents(); } }, "Refresh"),
    ]),
    el("p", { class: "card-sub" }, "Client diagnostics run in the background. This panel reports detected errors and AI findings; it has no fix approval controls."),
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
  root.append(header, alertHost, listHost, detailHost);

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
      const summary = el("div", { class: "kpi-grid" }, [
        ...[
          ["Open incidents", incidents.filter((x) => !["RESOLVED", "CLOSED"].includes(x.status)).length],
          ["Critical", incidents.filter((x) => x.severity === "CRITICAL").length],
          ["Affected clients", incidents.reduce((sum, x) => sum + Number(x.affected_client_count || 0), 0)],
        ].map(([label, value]) => el("div", { class: "kpi-card card" }, [
          el("div", { class: "kpi-label" }, label),
          el("div", { class: "kpi-value" }, String(value)),
        ])),
      ]);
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
      ])) : [el("div", { class: "empty-state" }, "No diagnostic incidents received yet. Install the diagnostics-enabled APK and reproduce an error while signed in.")];
      listHost.replaceChildren(el("h3", { class: "card-title" }, "Detected Incidents"), summary, ...rows);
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

  loadNotifications();
  loadIncidents();
  return root;
}
