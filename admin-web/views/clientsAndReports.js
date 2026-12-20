import { el, formatShortDate } from "../dom.js";
import { downloadServerReport, openPrintablePdfReport } from "../reports.js";

function expiryBadge(client) {
  if (!client.isPremium) {
    return el("span", { class: "badge badge-muted" }, "Free Tier");
  }
  const d = client.daysRemaining;
  if (d === null || d === undefined) {
    return el("span", { class: "badge badge-accent" }, "Active");
  }
  if (d <= 0) {
    return el("span", { class: "badge badge-danger" }, `Expired (${Math.abs(d)}d ago)`);
  }
  if (d <= 3) {
    return el("span", { class: "badge badge-danger" }, `${d} days left (Critical)`);
  }
  if (d <= 7) {
    return el("span", { class: "badge badge-warning" }, `${d} days left`);
  }
  if (d <= 30) {
    return el("span", { class: "badge badge-accent" }, `${d} days left`);
  }
  return el("span", { class: "badge badge-success" }, `${d} days left`);
}

export function renderClientsView(ctx) {
  const { state, apiFetch, showToast, openModal, closeModal, reloadData } = ctx;
  const canManage = ctx.hasPerm("manage_memberships");
  const canExport = ctx.hasPerm("download_reports");

  const wrap = el("div", { style: { display: "flex", flexDirection: "column", gap: "16px" } });

  const filterState = state.clientFilter || { search: "", filter: "ALL", planId: "ALL" };
  state.clientFilter = filterState;

  const filterChips = [
    ["ALL", "All Clients"],
    ["LIVE", "Live Now"],
    ["PREMIUM", "Premium"],
    ["EXPIRING_7D", "Expiring <= 7d"],
    ["EXPIRING_30D", "Expiring <= 30d"],
    ["EXPIRED", "Expired"],
    ["BLOCKED", "3-Strike Blocked"],
  ];

  const searchInput = el("input", {
    type: "text",
    placeholder: "Search by Name, MSC27xxxxx Account ID, Email, Mobile...",
    value: filterState.search,
    style: { maxWidth: "360px" },
  });

  const activePlanCatalog = Array.isArray(state.plans) && state.plans.length
    ? state.plans
    : [
        { id: "PREGNANT_CARE", title: "Pregnant Care", amountInr: 399, durationDays: 90 },
        { id: "CONCEIVE_CARE", title: "Conceive Care", amountInr: 299, durationDays: 90 },
        { id: "IVF_CARE", title: "IVF / IUI Care", amountInr: 499, durationDays: 90 },
        { id: "POSTPARTUM_CARE", title: "Postpartum Care", amountInr: 349, durationDays: 90 },
        { id: "ALL_JOURNEYS_BUNDLE", title: "All 4 Bundle", amountInr: 1299, durationDays: 365 },
      ];

  const planSelect = el("select", { style: { maxWidth: "240px" } }, [
    el("option", { value: "ALL" }, "All Plans"),
    ...activePlanCatalog.map((p) => el("option", { value: p.id }, `${p.title || p.id} (₹${p.amountInr})`)),
  ]);
  planSelect.value = filterState.planId;

  const tableHost = el("div", { class: "table-wrap" });

  function applyFilterAndDraw() {
    const q = filterState.search.trim().toLowerCase();
    const list = (state.clients || []).filter((c) => {
      if (q) {
        const hay = `${c.fullName} ${c.email} ${c.accountId} ${c.mobileNumber} ${c.spouseName}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      if (filterState.planId !== "ALL" && c.activePlanId !== filterState.planId) return false;
      if (filterState.filter === "LIVE" && !c.isLive) return false;
      if (filterState.filter === "PREMIUM" && !c.isPremium) return false;
      if (filterState.filter === "EXPIRING_7D" && !(c.isPremium && c.daysRemaining !== null && c.daysRemaining > 0 && c.daysRemaining <= 7)) return false;
      if (filterState.filter === "EXPIRING_30D" && !(c.isPremium && c.daysRemaining !== null && c.daysRemaining > 0 && c.daysRemaining <= 30)) return false;
      if (filterState.filter === "EXPIRED" && c.expiryBucket !== "EXPIRED") return false;
      if (filterState.filter === "BLOCKED" && !c.blocked) return false;
      return true;
    });

    while (tableHost.firstChild) tableHost.removeChild(tableHost.firstChild);

    if (list.length === 0) {
      tableHost.appendChild(
        el("div", { class: "empty-state" }, "No client records match the selected filter yet. Real APK signups & heartbeats appear here automatically.")
      );
      return;
    }

    const tbody = el("tbody");
    list.forEach((c) => {
      const actionCell = el("td");
      const rowBtns = el("div", { class: "btn-row" });
      if (canManage) {
        rowBtns.appendChild(
          el("button", {
            class: "btn btn-secondary btn-sm",
            onclick: () => openMembershipModal(c),
          }, c.isPremium ? "Extend / Edit Plan" : "Activate Plan")
        );
      }
      if (c.isPremium && c.daysRemaining !== null && c.daysRemaining <= 30) {
        rowBtns.appendChild(
          el("button", {
            class: "btn btn-primary btn-sm",
            onclick: () => openRenewalNoticeModal(c),
          }, "Renewal Notice")
        );
      }
      if (canManage && c.blocked && c.email) {
        rowBtns.appendChild(
          el("button", {
            class: "btn btn-danger btn-sm",
            onclick: async () => {
              try {
                await apiFetch(`/api/admin/clients/${encodeURIComponent(c.email)}/unblock`, { method: "POST" });
                showToast(`Unblocked ${c.email}`, "success");
                await reloadData();
              } catch (err) {
                showToast(err.message, "error");
              }
            },
          }, "Unblock Login")
        );
      }
      if (rowBtns.children.length > 0) {
        actionCell.appendChild(rowBtns);
      } else {
        actionCell.textContent = "Read-only";
      }

      tbody.appendChild(
        el("tr", {}, [
          el("td", {}, [
            el("strong", {}, c.accountId || "Pending"),
            el("div", { style: { fontSize: "11px", color: "var(--text-muted)" } }, c.isLive ? "LIVE NOW" : formatShortDate(c.lastSeenAt)),
          ]),
          el("td", {}, [
            el("strong", {}, c.fullName || "Registered Member"),
            el("div", { style: { fontSize: "12px", color: "var(--text-muted)" } }, c.email || c.uid),
            c.referredByCode || c.referredByName
              ? el("div", { style: { fontSize: "11px", color: "var(--accent, #5b46c6)", marginTop: "2px", fontWeight: "600" } },
                  `Invited by: ${c.referredByName || "Member"}${c.referredByCode ? ` (${c.referredByCode})` : ""}`)
              : null,
          ]),
          el("td", {}, [
            el("span", { class: "badge badge-accent" }, c.activeJourney || "PREGNANT"),
            c.unlockedJourneys ? el("div", { style: { fontSize: "11px", color: "var(--text-muted)", marginTop: "3px" } }, `Scope: ${c.unlockedJourneys}`) : null,
          ]),
          el("td", {}, c.isPremium ? c.activePlanId : "STANDARD"),
          el("td", {}, [
            el("strong", {}, `${Number(c.totalSignupsReferred || 0)} joined`),
            el("div", { style: { fontSize: "11px", color: "var(--text-muted)" } }, `${Number(c.qualifiedReferrals || 0)} active paid`),
          ]),
          el("td", {}, [
            el("strong", { style: { color: Number(c.totalEarnedInr || 0) > 0 ? "var(--success, #16a34a)" : "inherit" } }, `₹${Number(c.totalEarnedInr || 0)}`),
            el("div", { style: { fontSize: "11px", color: "var(--text-muted)" } }, `Bal: ₹${Number(c.walletBalanceInr || 0)}`),
          ]),
          el("td", {}, [
            expiryBadge(c),
            c.expiresAt ? el("div", { style: { fontSize: "11px", color: "var(--text-muted)", marginTop: "3px" } }, `Ends: ${formatShortDate(c.expiresAt)}`) : null,
          ]),
          el("td", {}, [
            c.blocked
              ? el("span", { class: "badge badge-danger" }, "Blocked (3/3)")
              : c.isLive
                ? el("span", { class: "badge badge-success" }, "Online")
                : el("span", { class: "badge badge-muted" }, "Offline"),
          ]),
          actionCell,
        ])
      );
    });

    tableHost.appendChild(
      el("table", {}, [
        el("thead", {}, el("tr", {}, [
          el("th", {}, "Account ID"),
          el("th", {}, "Client"),
          el("th", {}, "Journey"),
          el("th", {}, "Plan"),
          el("th", {}, "Referred"),
          el("th", {}, "Refer Earned"),
          el("th", {}, "Expiry Countdown"),
          el("th", {}, "Status"),
          el("th", {}, "Actions"),
        ])),
        tbody,
      ])
    );
  }

  function openMembershipModal(client) {
    const planSel = el("select", {}, activePlanCatalog.map((p) =>
      el("option", { value: p.id }, `${p.id} — ${p.title || p.id} (₹${p.amountInr} / ${p.durationDays || 90}d)`)
    ));
    if (client.activePlanId && activePlanCatalog.some((p) => p.id === client.activePlanId)) {
      planSel.value = client.activePlanId;
    } else if (activePlanCatalog.length) {
      planSel.value = activePlanCatalog[0].id;
    }
    const daysInput = el("input", { type: "number", value: client.daysRemaining > 0 ? client.daysRemaining + 30 : 90, min: 1, max: 730 });

    openModal("Manage Client Membership", el("div", {}, [
      el("p", { style: { fontSize: "13px", color: "var(--text-muted)", marginTop: 0 } }, `${client.fullName || client.email} (${client.accountId || client.uid})`),
      el("div", { class: "field" }, [el("label", {}, "Plan"), planSel]),
      el("div", { class: "field" }, [el("label", {}, "Validity Days From Today"), daysInput]),
      el("div", { class: "btn-row", style: { marginTop: "14px" } }, [
        el("button", {
          class: "btn btn-primary",
          onclick: async () => {
            try {
              await apiFetch(`/api/admin/clients/${encodeURIComponent(client.uid)}/membership`, {
                method: "POST",
                body: JSON.stringify({ action: "ACTIVATE", planId: planSel.value, days: Number(daysInput.value || 90) }),
              });
              closeModal();
              showToast("Client membership updated!", "success");
              await reloadData();
            } catch (err) {
              showToast(err.message, "error");
            }
          },
        }, "Save & Activate Plan"),
        client.isPremium ? el("button", {
          class: "btn btn-danger",
          onclick: async () => {
            try {
              await apiFetch(`/api/admin/clients/${encodeURIComponent(client.uid)}/membership`, {
                method: "POST",
                body: JSON.stringify({ action: "REVOKE" }),
              });
              closeModal();
              showToast("Membership revoked to Standard", "success");
              await reloadData();
            } catch (err) {
              showToast(err.message, "error");
            }
          },
        }, "Revoke Plan") : null,
        el("button", { class: "btn btn-secondary", onclick: closeModal }, "Cancel"),
      ]),
    ]));
  }

  function openRenewalNoticeModal(client) {
    const daysText = client.daysRemaining <= 0
      ? "aaj expire ho chuka hai"
      : `${client.daysRemaining} din me expire hone wala hai`;
    const msg =
      `Namaste ${client.fullName || "Member"} ji (ID: ${client.accountId || "MSC"}),\n` +
      `Aapka Maa See Care "${client.activePlanId || "PREMIUM"}" plan ${daysText}.\n` +
      `Apne AI Baby Voice Companion, Medical Report OCR aur Daily Care Alerts ko bina rukawat jaari rakhne ke liye kripya Maa See Care app ke Subscription section se plan renew karein.\n\n` +
      `Hello ${client.fullName || "Member"}, your Maa See Care "${client.activePlanId || "PREMIUM"}" plan (${client.accountId || "MSC"}) is ${client.daysRemaining <= 0 ? "expired" : `expiring in ${client.daysRemaining} day(s)`}. Renew directly inside the app to continue uninterrupted maternal care.`;

    const msgArea = el("textarea", { rows: 6 }, msg);
    msgArea.value = msg;
    const cleanDigits = String(client.mobileNumber || "").replace(/\D/g, "");
    const waHref = cleanDigits.length >= 10
      ? `https://wa.me/${cleanDigits}?text=${encodeURIComponent(msgArea.value)}`
      : `https://wa.me/?text=${encodeURIComponent(msgArea.value)}`;

    openModal("Bilingual Renewal Reminder", el("div", {}, [
      el("p", { style: { fontSize: "13px", color: "var(--text-muted)", marginTop: 0 } },
        `${client.fullName || "Client"} • ${client.accountId || client.uid} • ${client.mobileNumber || client.email || "No phone saved"}`),
      el("div", { class: "field" }, [el("label", {}, "Ready-to-Send Hindi + English Notice"), msgArea]),
      el("div", { class: "btn-row", style: { marginTop: "12px" } }, [
        el("button", {
          class: "btn btn-primary",
          onclick: async () => {
            try {
              await navigator.clipboard.writeText(msgArea.value);
              showToast("Renewal reminder copied!", "success");
            } catch {
              showToast("Please select & copy the text manually.", "error");
            }
          },
        }, "Copy Message"),
        el("a", {
          class: "btn btn-success",
          href: waHref,
          target: "_blank",
          rel: "noopener noreferrer",
        }, "Open in WhatsApp"),
        el("button", { class: "btn btn-secondary", onclick: closeModal }, "Close"),
      ]),
    ]));
  }

  searchInput.addEventListener("input", () => {
    filterState.search = searchInput.value;
    applyFilterAndDraw();
  });
  planSelect.addEventListener("change", () => {
    filterState.planId = planSelect.value;
    applyFilterAndDraw();
  });

  const chipsWrap = el("div", { class: "chip-row" });
  filterChips.forEach(([key, label]) => {
    const chip = el("button", {
      class: `chip ${filterState.filter === key ? "active" : ""}`,
      onclick: () => {
        filterState.filter = key;
        chipsWrap.querySelectorAll(".chip").forEach((n) => n.classList.remove("active"));
        chip.classList.add("active");
        applyFilterAndDraw();
      },
    }, label);
    chipsWrap.appendChild(chip);
  });

  const topControls = el("div", { class: "card card-3d" }, [
    el("div", { class: "card-header" }, [
      el("div", {}, [
        el("h3", { class: "card-title" }, "Client Directory, Live Status & Plan Expiry Monitor"),
        el("p", { class: "card-sub" }, "Track exact remaining validity days, active APK sessions, and manage plans or unlock blocked accounts."),
      ]),
      canExport ? el("button", {
        class: "btn btn-secondary btn-sm",
        onclick: () => downloadServerReport({ apiBase: ctx.apiBase, token: ctx.token, type: "expiring", format: "csv", onToast: showToast }),
      }, "Export Expiring CSV") : null,
    ]),
    el("div", { class: "btn-row", style: { marginBottom: "12px" } }, [searchInput, planSelect]),
    chipsWrap,
  ]);

  wrap.appendChild(topControls);
  wrap.appendChild(el("div", { class: "card card-3d" }, [tableHost]));
  applyFilterAndDraw();
  return wrap;
}

export function renderReportsView(ctx) {
  const { state, apiBase, token, showToast } = ctx;
  const wrap = el("div", { style: { display: "flex", flexDirection: "column", gap: "16px" } });

  const reportCards = [
    {
      type: "clients",
      title: "Total Downloads & Registered Clients Report",
      desc: "Complete roster of APK downloads, MSC27xxxxx account IDs, journeys, last seen timestamps & device versions.",
      count: `${(state.clients || []).length} clients`,
    },
    {
      type: "premium",
      title: "Premium Subscribers & Revenue Report",
      desc: "All paid & voucher-activated members across Pregnancy ₹399, Conceive ₹299, IVF ₹499, Postpartum ₹349 & Annual ₹1299.",
      count: `${state.analytics?.kpis?.premiumClients || 0} premium`,
    },
    {
      type: "expiring",
      title: "Expiring Plans Alert Report (<= 30 Days)",
      desc: "Priority renewal list sorted by exact remaining days (`daysRemaining`) so staff can contact expiring members.",
      count: `${state.analytics?.kpis?.expiringWithin30Days || 0} expiring soon`,
    },
    {
      type: "live",
      title: "Live Active Clients Snapshot",
      desc: "Users actively online inside the Android APK in the last 5 minutes with active section & version.",
      count: `${state.analytics?.kpis?.liveClientsNow || 0} live now`,
    },
    {
      type: "audit",
      title: "Admin & Staff Security Audit Trail",
      desc: "Logins, permission updates, APK toggles, voucher edits, report exports & membership changes.",
      count: `${(state.auditLogs || []).length} events`,
    },
  ];

  const grid = el("div", { class: "charts-grid" });
  reportCards.forEach((rc) => {
    grid.appendChild(
      el("div", { class: "card card-3d" }, [
        el("div", { class: "card-header" }, [
          el("div", {}, [
            el("h3", { class: "card-title" }, rc.title),
            el("p", { class: "card-sub" }, rc.desc),
          ]),
          el("span", { class: "badge badge-accent" }, rc.count),
        ]),
        el("div", { class: "btn-row", style: { marginTop: "12px" } }, [
          el("button", {
            class: "btn btn-primary btn-sm",
            onclick: () => downloadServerReport({ apiBase, token, type: rc.type, format: "csv", onToast }),
          }, "Download CSV (Excel)"),
          el("button", {
            class: "btn btn-secondary btn-sm",
            onclick: () => downloadServerReport({ apiBase, token, type: rc.type, format: "json", onToast }),
          }, "Download JSON"),
        ]),
      ])
    );
  });

  wrap.appendChild(
    el("div", { class: "card card-3d" }, [
      el("div", { class: "card-header" }, [
        el("div", {}, [
          el("h3", { class: "card-title" }, "Executive Report Center"),
          el("p", { class: "card-sub" }, "Download real-time audited reports in CSV, JSON, or print-ready PDF format."),
        ]),
        el("button", {
          class: "btn btn-primary",
          onclick: () => {
            const ok = openPrintablePdfReport({ analytics: state.analytics, clients: state.clients });
            if (!ok) showToast("Please allow pop-ups to open the PDF print view.", "error");
          },
        }, "Print / Save Full PDF Report"),
      ]),
    ])
  );
  wrap.appendChild(grid);
  return wrap;
}
