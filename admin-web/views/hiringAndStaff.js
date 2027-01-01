import { el, formatShortDate, makeToggleRow } from "../dom.js";
import { renderWatermarkPreviewCard } from "../watermark3d.js";

const STAGES = ["APPLIED", "SCREENING", "INTERVIEW", "OFFERED", "HIRED", "REJECTED"];

export function renderHiringView(ctx) {
  const { state, apiFetch, showToast, openModal, closeModal, reloadData } = ctx;
  const canOnboardStaff = ctx.hasPerm("manage_staff_access");
  const jobs = state.hiring?.jobs || [];
  const applicants = state.hiring?.applicants || [];

  const wrap = el("div", { style: { display: "flex", flexDirection: "column", gap: "18px" } });

  function openNewJobModal() {
    const titleIn = el("input", { type: "text", placeholder: "e.g. Maternal Support Executive" });
    const deptIn = el("input", { type: "text", value: "Patient Care & Support" });
    const roleSel = el("select", {}, Object.keys(state.rolePresets || { SUPPORT_STAFF: [] }).map((r) => el("option", { value: r }, r)));
    const modeIn = el("input", { type: "text", value: "Remote / Hybrid" });
    const salIn = el("input", { type: "text", placeholder: "₹18,000 - ₹28,000 / mo" });
    const openIn = el("input", { type: "number", value: 2, min: 1 });
    const descIn = el("textarea", { rows: 3, placeholder: "Responsibilities, shift timing, Hindi/English communication..." });

    openModal("Create New Staff Job Opening", el("div", {}, [
      el("div", { class: "form-grid" }, [
        el("div", { class: "field" }, [el("label", {}, "Job Title"), titleIn]),
        el("div", { class: "field" }, [el("label", {}, "Department"), deptIn]),
        el("div", { class: "field" }, [el("label", {}, "Default Staff Role"), roleSel]),
        el("div", { class: "field" }, [el("label", {}, "Work Mode"), modeIn]),
        el("div", { class: "field" }, [el("label", {}, "Salary / Stipend"), salIn]),
        el("div", { class: "field" }, [el("label", {}, "Openings"), openIn]),
      ]),
      el("div", { class: "field" }, [el("label", {}, "Role Description"), descIn]),
      el("div", { class: "btn-row" }, [
        el("button", {
          class: "btn btn-primary",
          onclick: async () => {
            try {
              await apiFetch("/api/admin/hiring/jobs", {
                method: "POST",
                body: JSON.stringify({
                  title: titleIn.value,
                  department: deptIn.value,
                  rolePreset: roleSel.value,
                  workMode: modeIn.value,
                  salaryRange: salIn.value,
                  openings: Number(openIn.value || 1),
                  description: descIn.value,
                }),
              });
              closeModal();
              showToast("Job opening posted!", "success");
              await reloadData();
            } catch (err) {
              showToast(err.message, "error");
            }
          },
        }, "Publish Job"),
        el("button", { class: "btn btn-secondary", onclick: closeModal }, "Cancel"),
      ]),
    ]));
  }

  function openNewApplicantModal() {
    const nameIn = el("input", { type: "text", placeholder: "Full Name" });
    const emailIn = el("input", { type: "email", placeholder: "candidate@example.com" });
    const phoneIn = el("input", { type: "text", placeholder: "+91 98XXXXXXXX" });
    const jobSel = el("select", {}, [
      el("option", { value: "" }, "General Staff Pool"),
      ...jobs.map((j) => el("option", { value: j.id }, j.title)),
    ]);
    const expIn = el("input", { type: "text", placeholder: "e.g. 2 years" });
    const intIn = el("input", { type: "date" });
    const notesIn = el("textarea", { rows: 2, placeholder: "Interview feedback or resume summary..." });

    openModal("Add Candidate to Hiring Pipeline", el("div", {}, [
      el("div", { class: "form-grid" }, [
        el("div", { class: "field" }, [el("label", {}, "Candidate Name"), nameIn]),
        el("div", { class: "field" }, [el("label", {}, "Email"), emailIn]),
        el("div", { class: "field" }, [el("label", {}, "Phone"), phoneIn]),
        el("div", { class: "field" }, [el("label", {}, "Applying For Role"), jobSel]),
        el("div", { class: "field" }, [el("label", {}, "Experience"), expIn]),
        el("div", { class: "field" }, [el("label", {}, "Interview Date"), intIn]),
      ]),
      el("div", { class: "field" }, [el("label", {}, "Notes"), notesIn]),
      el("div", { class: "btn-row" }, [
        el("button", {
          class: "btn btn-primary",
          onclick: async () => {
            try {
              const selectedJob = jobs.find((j) => j.id === jobSel.value);
              await apiFetch("/api/admin/hiring/applicants", {
                method: "POST",
                body: JSON.stringify({
                  fullName: nameIn.value,
                  email: emailIn.value,
                  phone: phoneIn.value,
                  jobId: jobSel.value,
                  jobTitle: selectedJob?.title || "Care Operations",
                  experienceYears: expIn.value,
                  interviewDate: intIn.value,
                  notes: notesIn.value,
                }),
              });
              closeModal();
              showToast("Candidate added to pipeline!", "success");
              await reloadData();
            } catch (err) {
              showToast(err.message, "error");
            }
          },
        }, "Add Candidate"),
        el("button", { class: "btn btn-secondary", onclick: closeModal }, "Cancel"),
      ]),
    ]));
  }

  function openOnboardModal(applicant) {
    const roleSel = el("select", {}, Object.keys(state.rolePresets || {}).map((r) => el("option", { value: r }, r)));
    roleSel.value = "SUPPORT_STAFF";
    const passIn = el("input", { type: "password", placeholder: "Set initial staff password (min 8 chars)" });
    const selectedPerms = new Set(state.rolePresets?.SUPPORT_STAFF || ["view_analytics", "view_clients"]);
    const permHost = el("div", { class: "perm-grid" });

    function drawPermBoxes() {
      while (permHost.firstChild) permHost.removeChild(permHost.firstChild);
      (state.permissionCatalog || []).forEach((perm) => {
        const cb = el("input", {
          type: "checkbox",
          checked: selectedPerms.has(perm.id),
          onchange: (e) => {
            if (e.target.checked) selectedPerms.add(perm.id);
            else selectedPerms.delete(perm.id);
          },
        });
        permHost.appendChild(el("label", { class: "perm-box" }, [
          cb,
          el("div", {}, [
            el("div", { style: { fontWeight: "700", fontSize: "12.5px" } }, perm.label),
            el("div", { style: { fontSize: "11px", color: "var(--text-muted)" } }, perm.description),
          ]),
        ]));
      });
    }

    roleSel.onchange = () => {
      selectedPerms.clear();
      (state.rolePresets?.[roleSel.value] || []).forEach((p) => selectedPerms.add(p));
      drawPermBoxes();
    };
    drawPermBoxes();

    openModal(`Hire & Onboard ${applicant.fullName}`, el("div", {}, [
      el("p", { style: { fontSize: "13px", color: "var(--text-muted)", marginTop: 0 } }, `Creates an active Staff login for ${applicant.email} with the selected access rights.`),
      el("div", { class: "form-grid" }, [
        el("div", { class: "field" }, [el("label", {}, "Staff Role"), roleSel]),
        el("div", { class: "field" }, [el("label", {}, "Temporary Login Password"), passIn]),
      ]),
      el("label", { style: { fontSize: "12px", fontWeight: "700", color: "var(--text-muted)" } }, "Assign Exact Portal Access Permissions"),
      permHost,
      el("div", { class: "btn-row", style: { marginTop: "16px" } }, [
        el("button", {
          class: "btn btn-success",
          onclick: async () => {
            try {
              await apiFetch(`/api/admin/hiring/applicants/${encodeURIComponent(applicant.id)}/onboard`, {
                method: "POST",
                body: JSON.stringify({
                  role: roleSel.value,
                  password: passIn.value,
                  permissions: Array.from(selectedPerms),
                  department: applicant.jobTitle || "Care Operations",
                }),
              });
              closeModal();
              showToast(`${applicant.fullName} hired & onboarded as Staff!`, "success");
              await reloadData();
            } catch (err) {
              showToast(err.message, "error");
            }
          },
        }, "Confirm Hire & Create Staff Account"),
        el("button", { class: "btn btn-secondary", onclick: closeModal }, "Cancel"),
      ]),
    ]));
  }

  // Jobs Card
  const jobsList = jobs.length
    ? el("div", { class: "table-wrap" }, [
        el("table", {}, [
          el("thead", {}, el("tr", {}, [
            el("th", {}, "Position"),
            el("th", {}, "Department"),
            el("th", {}, "Work Mode / Salary"),
            el("th", {}, "Openings"),
            el("th", {}, "Status"),
            el("th", {}, "Action"),
          ])),
          el("tbody", {}, jobs.map((j) => el("tr", {}, [
            el("td", {}, [el("strong", {}, j.title), el("div", { style: { fontSize: "11px", color: "var(--text-muted)" } }, j.rolePreset)]),
            el("td", {}, j.department),
            el("td", {}, `${j.workMode}${j.salaryRange ? ` • ${j.salaryRange}` : ""}`),
            el("td", {}, String(j.openings || 1)),
            el("td", {}, el("span", { class: `badge ${j.status === "OPEN" ? "badge-success" : "badge-muted"}` }, j.status)),
            el("td", {}, el("div", { class: "btn-row" }, [
              el("button", {
                class: "btn btn-secondary btn-sm",
                onclick: async () => {
                  const next = j.status === "OPEN" ? "CLOSED" : "OPEN";
                  await apiFetch(`/api/admin/hiring/jobs/${encodeURIComponent(j.id)}`, { method: "PUT", body: JSON.stringify({ status: next }) });
                  await reloadData();
                },
              }, j.status === "OPEN" ? "Close" : "Reopen"),
              el("button", {
                class: "btn btn-danger btn-sm",
                onclick: async () => {
                  await apiFetch(`/api/admin/hiring/jobs/${encodeURIComponent(j.id)}`, { method: "DELETE" });
                  await reloadData();
                },
              }, "Remove"),
            ])),
          ]))),
        ]),
      ])
    : el("div", { class: "empty-state" }, "No job postings created yet. Click 'Post Staff Opening' to start hiring.");

  wrap.appendChild(el("div", { class: "card card-3d" }, [
    el("div", { class: "card-header" }, [
      el("div", {}, [
        el("h3", { class: "card-title" }, "Staff Hiring Portal — Open Roles"),
        el("p", { class: "card-sub" }, "Create staff openings for Clinical Coordinators, Customer Support, Finance & Operations."),
      ]),
      el("button", { class: "btn btn-primary btn-sm", onclick: openNewJobModal }, "+ Post Staff Opening"),
    ]),
    jobsList,
  ]));

  // Applicants Pipeline Card
  const appList = applicants.length
    ? el("div", { class: "table-wrap" }, [
        el("table", {}, [
          el("thead", {}, el("tr", {}, [
            el("th", {}, "Candidate"),
            el("th", {}, "Role"),
            el("th", {}, "Interview"),
            el("th", {}, "Pipeline Stage"),
            el("th", {}, "Actions"),
          ])),
          el("tbody", {}, applicants.map((a) => {
            const stageSel = el("select", { style: { minWidth: "130px" } }, STAGES.map((s) => el("option", { value: s }, s)));
            stageSel.value = a.stage;
            stageSel.onchange = async () => {
              await apiFetch(`/api/admin/hiring/applicants/${encodeURIComponent(a.id)}`, {
                method: "PUT",
                body: JSON.stringify({ stage: stageSel.value }),
              });
              showToast(`Updated ${a.fullName} -> ${stageSel.value}`, "success");
              await reloadData();
            };

            return el("tr", {}, [
              el("td", {}, [
                el("strong", {}, a.fullName),
                el("div", { style: { fontSize: "12px", color: "var(--text-muted)" } }, `${a.email}${a.phone ? ` • ${a.phone}` : ""}`),
              ]),
              el("td", {}, [a.jobTitle || "General", a.experienceYears ? el("div", { style: { fontSize: "11px", color: "var(--text-muted)" } }, `Exp: ${a.experienceYears}`) : null]),
              el("td", {}, a.interviewDate ? formatShortDate(a.interviewDate) : "Not scheduled"),
              el("td", {}, stageSel),
              el("td", {}, el("div", { class: "btn-row" }, [
                canOnboardStaff && !a.onboardedStaffId
                  ? el("button", { class: "btn btn-success btn-sm", onclick: () => openOnboardModal(a) }, "Hire & Give Access")
                  : a.onboardedStaffId
                    ? el("span", { class: "badge badge-success" }, "Onboarded")
                    : null,
                el("button", {
                  class: "btn btn-danger btn-sm",
                  onclick: async () => {
                    await apiFetch(`/api/admin/hiring/applicants/${encodeURIComponent(a.id)}`, { method: "DELETE" });
                    await reloadData();
                  },
                }, "Remove"),
              ])),
            ]);
          })),
        ]),
      ])
    : el("div", { class: "empty-state" }, "No candidates in hiring pipeline yet. Add applicants to schedule interviews and onboard them.");

  wrap.appendChild(el("div", { class: "card card-3d" }, [
    el("div", { class: "card-header" }, [
      el("div", {}, [
        el("h3", { class: "card-title" }, "Applicant Tracking & One-Click Onboarding"),
        el("p", { class: "card-sub" }, "Move applicants through Screening, Interview, Offered & convert directly into Staff accounts."),
      ]),
      el("button", { class: "btn btn-primary btn-sm", onclick: openNewApplicantModal }, "+ Add Candidate"),
    ]),
    appList,
  ]));

  return wrap;
}

export function renderStaffAccessView(ctx) {
  const { state, apiFetch, showToast, openModal, closeModal, reloadData } = ctx;
  const staffList = state.staffDirectory || [];
  const wrap = el("div", { style: { display: "flex", flexDirection: "column", gap: "18px" } });

  function openStaffFormModal(existing = null) {
    const isEdit = Boolean(existing);
    const nameIn = el("input", { type: "text", value: existing?.fullName || "", placeholder: "Staff Member Name" });
    const emailIn = el("input", { type: "email", value: existing?.email || "", placeholder: "staff@maaseecare.app", disabled: isEdit });
    const deptIn = el("input", { type: "text", value: existing?.department || "Operations" });
    const passIn = el("input", { type: "password", placeholder: isEdit ? "Leave blank to keep current password" : "Min 8 characters" });
    const roleSel = el("select", {}, Object.keys(state.rolePresets || {}).map((r) => el("option", { value: r }, r)));
    roleSel.value = existing?.role || "SUPPORT_STAFF";

    const selectedPerms = new Set(existing ? existing.permissions : (state.rolePresets?.SUPPORT_STAFF || []));
    const permHost = el("div", { class: "perm-grid" });

    function drawPerms() {
      while (permHost.firstChild) permHost.removeChild(permHost.firstChild);
      (state.permissionCatalog || []).forEach((perm) => {
        const disabled = roleSel.value === "SUPER_ADMIN";
        const checked = disabled || selectedPerms.has(perm.id);
        const cb = el("input", {
          type: "checkbox",
          checked,
          disabled,
          onchange: (e) => {
            if (e.target.checked) selectedPerms.add(perm.id);
            else selectedPerms.delete(perm.id);
          },
        });
        permHost.appendChild(el("label", { class: "perm-box" }, [
          cb,
          el("div", {}, [
            el("div", { style: { fontWeight: "700", fontSize: "12.5px" } }, perm.label),
            el("div", { style: { fontSize: "11px", color: "var(--text-muted)" } }, perm.description),
          ]),
        ]));
      });
    }

    roleSel.onchange = () => {
      selectedPerms.clear();
      (state.rolePresets?.[roleSel.value] || []).forEach((p) => selectedPerms.add(p));
      drawPerms();
    };
    drawPerms();

    openModal(isEdit ? `Edit Staff Access: ${existing.fullName}` : "Create New Staff Account", el("div", {}, [
      el("div", { class: "form-grid" }, [
        el("div", { class: "field" }, [el("label", {}, "Full Name"), nameIn]),
        el("div", { class: "field" }, [el("label", {}, "Staff Email"), emailIn]),
        el("div", { class: "field" }, [el("label", {}, "Role Preset"), roleSel]),
        el("div", { class: "field" }, [el("label", {}, "Department"), deptIn]),
      ]),
      el("div", { class: "field" }, [el("label", {}, isEdit ? "Reset Password (Optional)" : "Staff Login Password"), passIn]),
      el("label", { style: { fontSize: "12px", fontWeight: "700", color: "var(--text-muted)" } }, "Granular Module Permissions (Enforced Server-Side)"),
      permHost,
      el("div", { class: "btn-row", style: { marginTop: "16px" } }, [
        el("button", {
          class: "btn btn-primary",
          onclick: async () => {
            try {
              const permsArr = roleSel.value === "SUPER_ADMIN"
                ? (state.permissionCatalog || []).map((p) => p.id)
                : Array.from(selectedPerms);
              if (isEdit) {
                await apiFetch(`/api/admin/staff/${encodeURIComponent(existing.email)}`, {
                  method: "PUT",
                  body: JSON.stringify({
                    fullName: nameIn.value,
                    department: deptIn.value,
                    role: roleSel.value,
                    permissions: permsArr,
                    newPassword: passIn.value || undefined,
                    unblock: true,
                  }),
                });
                showToast("Staff permissions updated!", "success");
              } else {
                await apiFetch("/api/admin/staff", {
                  method: "POST",
                  body: JSON.stringify({
                    fullName: nameIn.value,
                    email: emailIn.value,
                    department: deptIn.value,
                    role: roleSel.value,
                    password: passIn.value,
                    permissions: permsArr,
                  }),
                });
                showToast("New staff account created!", "success");
              }
              closeModal();
              await reloadData();
            } catch (err) {
              showToast(err.message, "error");
            }
          },
        }, isEdit ? "Save Access Changes" : "Create Staff Login"),
        el("button", { class: "btn btn-secondary", onclick: closeModal }, "Cancel"),
      ]),
    ]));
  }

  wrap.appendChild(el("div", { class: "card card-3d" }, [
    el("div", { class: "card-header" }, [
      el("div", {}, [
        el("h3", { class: "card-title" }, "Staff Accounts & Role Access Matrix"),
        el("p", { class: "card-sub" }, "Decide exactly which modules each staff member can access: Graphs, Client Plans, APK Controls, Payments, Reports or Hiring."),
      ]),
      el("button", { class: "btn btn-primary btn-sm", onclick: () => openStaffFormModal(null) }, "+ Add Staff Member"),
    ]),
    staffList.length
      ? el("div", { class: "table-wrap" }, [
          el("table", {}, [
            el("thead", {}, el("tr", {}, [
              el("th", {}, "Staff Member"),
              el("th", {}, "Role"),
              el("th", {}, "Granted Access"),
              el("th", {}, "Status"),
              el("th", {}, "Actions"),
            ])),
            el("tbody", {}, staffList.map((s) => el("tr", {}, [
              el("td", {}, [
                el("strong", {}, s.fullName),
                el("div", { style: { fontSize: "12px", color: "var(--text-muted)" } }, `${s.email} • ${s.department || ""}`),
              ]),
              el("td", {}, el("span", { class: "badge badge-accent" }, s.role)),
              el("td", {}, el("div", { class: "btn-row" }, (s.permissions || []).map((p) => el("span", { class: "badge badge-muted" }, p.replace(/_/g, " "))))),
              el("td", {}, s.blocked
                ? el("span", { class: "badge badge-danger" }, "Locked (3/3)")
                : el("span", { class: `badge ${s.active !== false ? "badge-success" : "badge-muted"}` }, s.active !== false ? "Active" : "Suspended")),
              el("td", {}, el("div", { class: "btn-row" }, [
                ctx.startRolePreview
                  ? el("button", { class: "btn btn-primary btn-sm", onclick: () => ctx.startRolePreview(s) }, "Preview Role")
                  : null,
                el("button", { class: "btn btn-secondary btn-sm", onclick: () => openStaffFormModal(s) }, "Edit Access"),
                el("button", {
                  class: "btn btn-secondary btn-sm",
                  onclick: async () => {
                    await apiFetch(`/api/admin/staff/${encodeURIComponent(s.email)}`, {
                      method: "PUT",
                      body: JSON.stringify({ active: s.active === false, unblock: true }),
                    });
                    await reloadData();
                  },
                }, s.active === false ? "Activate" : "Suspend"),
                s.email !== state.staff?.email
                  ? el("button", {
                      class: "btn btn-danger btn-sm",
                      onclick: async () => {
                        await apiFetch(`/api/admin/staff/${encodeURIComponent(s.email)}`, { method: "DELETE" });
                        await reloadData();
                      },
                    }, "Remove")
                  : null,
              ])),
            ]))),
          ]),
        ])
      : el("div", { class: "empty-state" }, "No additional staff accounts created yet."),
  ]));

  return wrap;
}

export function renderUiStudioView(ctx) {
  const { state, apiFetch, showToast, applyThemeToDocument, reloadData } = ctx;
  const draft = JSON.parse(JSON.stringify(state.uiTheme || {}));
  draft.apkBanner = draft.apkBanner || { enabled: false, title: "", subtitle: "", badge: "NEW", accentColorHex: "#B52354" };

  const presets = [
    { id: "ivory-plum", name: "Ivory Plum (default)", accent: "#B52354", secondary: "#2E0F29" },
    { id: "royal-lavender", name: "Royal Lavender", accent: "#5b46c6", secondary: "#d81b60" },
    { id: "clinical-emerald", name: "Clinical Emerald", accent: "#0d7c5f", secondary: "#2e278e" },
    { id: "midnight-indigo", name: "Midnight Indigo", accent: "#3949ab", secondary: "#00897b" },
    { id: "rose-velvet", name: "Maternal Rose Velvet", accent: "#c2185b", secondary: "#5b46c6" },
  ];

  const wrap = el("div", { style: { display: "flex", flexDirection: "column", gap: "18px" } });

  const portalTitleIn = el("input", { type: "text", value: draft.portalTitle || "Maa See Care Operations" });
  portalTitleIn.oninput = () => { draft.portalTitle = portalTitleIn.value; };

  const portalSubIn = el("input", { type: "text", value: draft.portalSubtitle || "Admin & Clinical Operations Portal" });
  portalSubIn.oninput = () => { draft.portalSubtitle = portalSubIn.value; };

  const colorIn = el("input", { type: "text", value: draft.accentColor || "#B52354" });
  colorIn.oninput = () => {
    draft.accentColor = colorIn.value;
    applyThemeToDocument(draft);
  };

  const radiusIn = el("input", { type: "number", min: 6, max: 28, value: draft.borderRadiusPx || 16 });
  radiusIn.oninput = () => {
    draft.borderRadiusPx = Number(radiusIn.value || 16);
    applyThemeToDocument(draft);
  };

  const densitySel = el("select", {}, [
    el("option", { value: "comfortable" }, "Comfortable Spacious"),
    el("option", { value: "compact" }, "Compact High-Density"),
  ]);
  densitySel.value = draft.density || "comfortable";
  densitySel.onchange = () => {
    draft.density = densitySel.value;
    applyThemeToDocument(draft);
  };

  const bannerTitleIn = el("input", { type: "text", value: draft.apkBanner.title || "", placeholder: "e.g. Free Pregnancy Diet Guide Updated!" });
  const bannerSubIn = el("input", { type: "text", value: draft.apkBanner.subtitle || "", placeholder: "Displayed inside Android APK Home & Settings" });
  const previewBox = el("div", { class: "banner-preview", style: { background: `linear-gradient(135deg, ${draft.accentColor || "#5b46c6"}, ${draft.secondaryAccent || "#d81b60"})` } }, [
    el("div", {}, [
      el("strong", {}, draft.apkBanner.title || "Maa See Care Announcement Preview"),
      el("div", { style: { fontSize: "12px", opacity: 0.9 } }, draft.apkBanner.subtitle || "Customize title & subtitle to broadcast inside the APK."),
    ]),
    el("span", { class: "badge", style: { background: "rgba(255,255,255,0.22)", color: "#fff" } }, draft.apkBanner.badge || "LIVE"),
  ]);

  bannerTitleIn.oninput = () => {
    draft.apkBanner.title = bannerTitleIn.value;
    previewBox.querySelector("strong").textContent = draft.apkBanner.title || "Maa See Care Announcement Preview";
  };
  bannerSubIn.oninput = () => {
    draft.apkBanner.subtitle = bannerSubIn.value;
    previewBox.querySelector("div > div").textContent = draft.apkBanner.subtitle || "Customize title & subtitle to broadcast inside the APK.";
  };

  const presetRow = el("div", { class: "chip-row", style: { marginBottom: "14px" } });
  presets.forEach((p) => {
    const chip = el("button", {
      class: `chip ${draft.preset === p.id ? "active" : ""}`,
      onclick: () => {
        draft.preset = p.id;
        draft.accentColor = p.accent;
        draft.secondaryAccent = p.secondary;
        colorIn.value = p.accent;
        presetRow.querySelectorAll(".chip").forEach((n) => n.classList.remove("active"));
        chip.classList.add("active");
        applyThemeToDocument(draft);
      },
    }, p.name);
    presetRow.appendChild(chip);
  });

  const motionSel = el("select", {}, [
    el("option", { value: "ultra" }, "Ultra 3D (Interactive Cursor Tilt + Floating Depth)"),
    el("option", { value: "balanced" }, "Balanced 3D (Smooth Subtle Perspective)"),
    el("option", { value: "calm" }, "Calm Clinical (Minimal Motion / High Contrast)"),
  ]);
  motionSel.value = draft.motionProfile || state.motionProfile || "ultra";
  motionSel.onchange = () => {
    draft.motionProfile = motionSel.value;
    state.motionProfile = motionSel.value;
    ctx.setMotionProfile?.(motionSel.value);
    applyThemeToDocument(draft);
  };

  if (draft.watermarkEnabled === undefined) {
    draft.watermarkEnabled = state.watermarkEnabled !== false;
  }

  wrap.appendChild(el("div", { class: "split-grid" }, [
    el("div", { class: "card card-3d" }, [
      el("div", { class: "card-header" }, [
        el("div", {}, [
          el("h3", { class: "card-title" }, "Website UI/UX & 3D Motion Studio"),
          el("p", { class: "card-sub" }, "Personalize brand palette, 3D tilt depth, dark mode, card radius, density & portal header."),
        ]),
      ]),
      el("label", { style: { fontSize: "12px", fontWeight: "700", color: "var(--text-muted)", display: "block", marginBottom: "8px" } }, "Theme Preset"),
      presetRow,
      makeToggleRow({
        title: "Dark Mode Theme",
        subtitle: "Switch between luminous pastel & deep clinical midnight",
        checked: Boolean(draft.darkMode),
        onChange: (v) => {
          draft.darkMode = v;
          applyThemeToDocument(draft);
        },
      }),
      makeToggleRow({
        title: "Living Mother & Baby 3D Watermark",
        subtitle: "4-scene animated Maa & Baby watermark in background corner",
        checked: draft.watermarkEnabled !== false,
        onChange: (v) => {
          draft.watermarkEnabled = v;
          state.watermarkEnabled = v;
          ctx.wmController?.setVisible(v);
        },
      }),
      el("div", { class: "field", style: { marginTop: "10px" } }, [el("label", {}, "3D Perspective & Motion Intensity"), motionSel]),
      el("div", { class: "form-grid", style: { marginTop: "10px" } }, [
        el("div", { class: "field" }, [el("label", {}, "Portal Display Title"), portalTitleIn]),
        el("div", { class: "field" }, [el("label", {}, "Portal Subtitle"), portalSubIn]),
        el("div", { class: "field" }, [el("label", {}, "Primary Accent Hex"), colorIn]),
        el("div", { class: "field" }, [el("label", {}, "Layout Density"), densitySel]),
      ]),
      el("div", { class: "field" }, [el("label", {}, "Card Corner Radius (px)"), radiusIn]),
    ]),

    el("div", { style: { display: "flex", flexDirection: "column", gap: "18px" } }, [
      el("div", { class: "card card-3d" }, [
        el("div", { class: "card-header" }, [
          el("div", {}, [
            el("h3", { class: "card-title" }, "Remote APK Announcement Banner"),
            el("p", { class: "card-sub" }, "Push a customized notice banner directly into the Maa See Care Android app."),
          ]),
          el("button", {
            class: "btn btn-primary btn-sm",
            onclick: async () => {
              try {
                draft.apkBanner.accentColorHex = draft.accentColor;
                await apiFetch("/api/admin/ui-theme", { method: "PUT", body: JSON.stringify(draft) });
                showToast("Custom UI Theme & APK Banner saved!", "success");
                await reloadData();
              } catch (err) {
                showToast(err.message, "error");
              }
            },
          }, "Save & Publish Theme"),
        ]),
        makeToggleRow({
          title: "Show Announcement Banner Inside APK",
          checked: Boolean(draft.apkBanner.enabled),
          onChange: (v) => { draft.apkBanner.enabled = v; },
        }),
        el("div", { class: "field" }, [el("label", {}, "Banner Title"), bannerTitleIn]),
        el("div", { class: "field" }, [el("label", {}, "Banner Message"), bannerSubIn]),
        el("label", { style: { fontSize: "12px", fontWeight: "700", color: "var(--text-muted)", display: "block", marginBottom: "8px" } }, "Live Preview"),
        previewBox,
      ]),
      el("div", { class: "card card-3d" }, [
        el("div", { class: "card-header" }, [
          el("div", {}, [
            el("h3", { class: "card-title" }, "4-Scene Mother & Baby Watermark Choreography"),
            el("p", { class: "card-sub" }, "Inspired by the official Maa See Care emblem — preview each animated bond below."),
          ]),
        ]),
        renderWatermarkPreviewCard(0),
      ]),
    ]),
  ]));

  return wrap;
}
