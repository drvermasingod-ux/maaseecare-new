import { el } from "../dom.js";

export function renderErrorIntelligenceView(ctx) {
  const { apiFetch, showToast } = ctx;
  const root = el("div", { style: { display: "flex", flexDirection: "column", gap: "16px" } });
  const header = el("div", { class: "card card-3d" }, [
    el("div", { class: "card-header" }, [
      el("div", {}, [
        el("h2", { class: "card-title" }, "AI Error Intelligence & Resolution Center"),
        el("p", { class: "card-sub" }, "Client diagnostics, incident grouping and admin-controlled fix proposals."),
      ]),
      el("button", { class: "btn btn-secondary", onclick: () => { loadNotifications(); loadIncidents(); } }, "Refresh"),
    ]),
    el("p", { class: "card-sub" }, "Every proposed fix requires an explicit Admin decision. Approval only queues isolated testing; it does not deploy to production."),
  ]);
  const listHost = el("div", { class: "card card-3d" }, [
    el("h3", { class: "card-title" }, "Detected Incidents"),
    el("div", { class: "empty-state" }, "Loading incidents…"),
  ]);
  const alertHost = el("div", { class: "card card-3d" }, [
    el("h3", { class: "card-title" }, "Admin Alerts"),
    el("div", { class: "empty-state" }, "Loading alerts…"),
  ]);
  const detailHost = el("div", { class: "card card-3d" }, [
    el("h3", { class: "card-title" }, "Incident Details"),
    el("div", { class: "empty-state" }, "Select an incident to inspect its evidence and fix proposals."),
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
      const counts = {
        open: incidents.filter((x) => !["RESOLVED", "REJECTED"].includes(x.status)).length,
        critical: incidents.filter((x) => x.severity === "CRITICAL").length,
        clients: incidents.reduce((sum, x) => sum + Number(x.affected_client_count || 0), 0),
      };
      const summary = el("div", { class: "kpi-grid" }, [
        ...[
          ["Open incidents", counts.open],
          ["Critical", counts.critical],
          ["Affected-client observations", counts.clients],
        ].map(([label, value]) => el("div", { class: "kpi-card card" }, [
          el("div", { class: "kpi-label" }, label),
          el("div", { class: "kpi-value" }, String(value)),
        ])),
      ]);
      const rows = incidents.length
        ? incidents.map((incident) => el("button", {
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
          ]))
        : [el("div", { class: "empty-state" }, "No diagnostic incidents received yet. APK event reporting must be enabled in a consented client build.")];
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
      const proposals = data.proposals || [];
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
        el("pre", { class: "code-block", style: { whiteSpace: "pre-wrap", overflowWrap: "anywhere", maxHeight: "260px", overflow: "auto" } }, incident.sample_stack || "No source stack frames were captured for this event."),
      ]);
      const diagnosisCard = el("div", { class: "card" }, [
        el("h3", { class: "card-title" }, "AI Root-Cause Analysis"),
        el("p", {}, incident.root_cause || "No AI diagnosis has been run for this incident."),
        el("p", { class: "card-sub" }, incident.suggested_fix || "Suggested fix will appear here after analysis."),
        incident.diagnosis_confidence != null ? el("small", { class: "card-sub" }, `AI confidence: ${Math.round(Number(incident.diagnosis_confidence) * 100)}%`) : el("small", { class: "card-sub" }, "AI confidence: not assessed"),
        el("button", { class: "btn btn-secondary", onclick: () => analyzeIncident(id) }, "Analyze with AI"),
      ]);
      const proposalCards = proposals.length
        ? proposals.map((p) => el("div", { class: "card" }, [
            el("strong", {}, `Proposal v${p.version} · ${p.status}`),
            el("p", {}, p.summary),
            el("p", { class: "card-sub" }, p.proposed_change),
            el("small", { class: "card-sub" }, `Immutable proposal hash: ${p.proposal_hash}`),
            p.status === "AWAITING_ADMIN_APPROVAL"
              ? el("div", { class: "button-row" }, [
                  el("button", { class: "btn btn-primary", onclick: () => decide(p.id, "APPROVE") }, "Approve Fix"),
                  el("button", { class: "btn btn-danger", onclick: () => decide(p.id, "REJECT") }, "Reject Fix"),
                ])
              : el("p", { class: "card-sub" }, "No decision action available for this proposal state."),
          ]))
        : [el("div", { class: "empty-state" }, "No fix proposal has been created for this incident.")];

      const summaryInput = el("input", { class: "form-input", placeholder: "Fix summary" });
      const changeInput = el("textarea", { class: "form-input", rows: "4", placeholder: "Proposed code change / patch plan based on the AI findings" });
      const protectedInput = el("input", { class: "form-input", type: "number", min: "0", value: String(incident.affected_client_count || 0) });
      const exposureInput = el("input", { class: "form-input", type: "number", min: "0", value: "0" });
      const assumptionsInput = el("textarea", { class: "form-input", rows: "2", placeholder: "Impact assumptions and confidence basis" });
      const proposalForm = el("div", { class: "card" }, [
        el("h3", { class: "card-title" }, "Create Fix Proposal"),
        el("p", { class: "card-sub" }, "This records a reviewable proposal. It does not edit source code or deploy a fix."),
        summaryInput, changeInput,
        el("label", {}, "Likely protected clients (estimate)"), protectedInput,
        el("label", {}, "Potential regression exposure (estimate)"), exposureInput,
        assumptionsInput,
        el("button", { class: "btn btn-primary", onclick: async () => {
          try {
            await apiFetch(`/api/admin/error-intelligence/incidents/${encodeURIComponent(id)}/proposals`, {
              method: "POST",
              body: JSON.stringify({
                summary: summaryInput.value,
                proposedChange: changeInput.value,
                impact: {
                  measuredAffectedClients: Number(incident.affected_client_count || 0),
                  likelyProtectedEstimate: Number(protectedInput.value || 0),
                  regressionExposureEstimate: Number(exposureInput.value || 0),
                  assumptions: assumptionsInput.value,
                },
              }),
            });
            showToast("Fix proposal submitted for Admin approval.", "success");
            await loadIncident(id);
          } catch (error) { showToast(error.message || "Proposal could not be saved.", "error"); }
        } }, "Submit Fix Proposal"),
      ]);
      detailHost.replaceChildren(
        el("h3", { class: "card-title" }, "Incident Details"),
        el("p", { class: "card-sub" }, incident.message),
        evidence,
        diagnosisCard,
        el("h3", { class: "card-title" }, "Fix Proposals & Admin Decisions"),
        ...proposalCards,
        proposalForm,
      );
    } catch (error) {
      detailHost.replaceChildren(el("h3", { class: "card-title" }, "Incident Details"), el("div", { class: "empty-state" }, error.message || "Unable to load incident."));
    }
  }

  async function analyzeIncident(id) {
    try {
      showToast("Running AI analysis on sanitized technical diagnostics…", "info");
      await apiFetch(`/api/admin/error-intelligence/incidents/${encodeURIComponent(id)}/analyze`, { method: "POST" });
      showToast("AI diagnosis completed. Review its confidence and evidence before creating a fix.", "success");
      await loadIncident(id);
    } catch (error) { showToast(error.message || "AI analysis is unavailable; check the Workers AI binding.", "error"); }
  }

  async function decide(proposalId, decision) {
    const reason = window.prompt(`Enter mandatory Admin reason for ${decision.toLowerCase()}:`);
    if (!reason || !reason.trim()) return;
    try {
      const result = await apiFetch(`/api/admin/error-intelligence/proposals/${encodeURIComponent(proposalId)}/decision`, {
        method: "POST",
        body: JSON.stringify({ decision, reason }),
      });
      showToast(result.nextStep || result.status, "success");
      await loadIncidents();
    } catch (error) { showToast(error.message || "Decision could not be submitted.", "error"); }
  }

  loadNotifications();
  loadIncidents();
  return root;
}
