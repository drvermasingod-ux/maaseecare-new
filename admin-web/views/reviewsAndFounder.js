import { el, clearNode, formatShortDate } from "../dom.js";

const JOURNEY_LABELS = {
  PREGNANT: "Pregnant",
  CONCEIVE: "TTC",
  IVF_IUI: "IVF/IUI",
  POSTPARTUM: "Postpartum",
};

function renderStars(count) {
  const n = Math.min(5, Math.max(1, Number(count || 0)));
  return "★".repeat(n) + "☆".repeat(5 - n);
}

function fileToBase64(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result || ""));
    reader.onerror = () => reject(new Error("Could not read image file."));
    reader.readAsDataURL(file);
  });
}

export function renderReviewsAndFounderView(ctx) {
  const { state, apiFetch, showToast, reloadData } = ctx;
  const data = state.reviewsAdmin || { summary: {}, settings: { autoPublishMinStars: 1, allowPhotoUpload: true }, founder: {}, reviews: [] };
  const summary = data.summary || { totalCount: 0, avgRating: 0, ratingCounts: {} };
  const settings = { ...(data.settings || { autoPublishMinStars: 1, allowPhotoUpload: true }) };
  const founder = { ...(data.founder || {}) };
  const allReviews = Array.isArray(data.reviews) ? data.reviews : [];

  let filterStar = "ALL"; // ALL | LOW (1-3) | HIGH (4-5) | PENDING

  const wrap = el("div", { style: { display: "flex", flexDirection: "column", gap: "18px" } });

  // 1. Founder Message Editor (Image, Name, Title, Message)
  const fNameIn = el("input", { type: "text", value: founder.name || "Dr. Verma", placeholder: "Founder Name" });
  const fTitleIn = el("input", { type: "text", value: founder.title || "Founder — Maa See Care", placeholder: "Role / Title" });
  const fMsgIn = el("textarea", { rows: 4, placeholder: "Write founder message shown under website reviews..." });
  fMsgIn.value = founder.message || "";

  const fPhotoPreview = founder.photoUrl
    ? el("img", { src: founder.photoUrl, alt: founder.name || "Founder", class: "founder-avatar-lg" })
    : el("div", { class: "founder-avatar-fallback-lg" }, (founder.name || "MSC").slice(0, 2).toUpperCase());

  const fFileInput = el("input", { type: "file", accept: "image/jpeg,image/png,image/webp", style: { display: "none" } });
  fFileInput.onchange = async () => {
    const file = fFileInput.files?.[0];
    if (!file) return;
    if (file.size > 1.5 * 1024 * 1024) {
      showToast("Founder image must be under 1.5 MB (JPG/PNG/WEBP).", "error");
      return;
    }
    try {
      const b64 = await fileToBase64(file);
      await apiFetch("/api/admin/founder-message/photo", {
        method: "POST",
        body: JSON.stringify({ photoBase64: b64, mimeType: file.type || "image/jpeg" }),
      });
      showToast("Founder photo uploaded to R2 & live on website!", "success");
      await reloadData();
    } catch (err) {
      showToast(err.message, "error");
    }
  };

  wrap.appendChild(
    el("div", { class: "card card-3d" }, [
      el("div", { class: "card-header" }, [
        el("div", {}, [
          el("h3", { class: "card-title" }, "Founder Message (Shown Below Website Reviews)"),
          el("p", { class: "card-sub" }, "Appears directly below client feedback cards with Founder photo, name, role, and personal note."),
        ]),
        el("button", {
          class: "btn btn-primary btn-sm",
          onclick: async () => {
            try {
              await apiFetch("/api/admin/founder-message", {
                method: "PUT",
                body: JSON.stringify({
                  name: fNameIn.value.trim(),
                  title: fTitleIn.value.trim(),
                  message: fMsgIn.value.trim(),
                }),
              });
              showToast("Founder message saved & published live!", "success");
              await reloadData();
            } catch (err) {
              showToast(err.message, "error");
            }
          },
        }, "Save Founder Message"),
      ]),
      el("div", { class: "founder-editor-grid" }, [
        el("div", { style: { display: "flex", flexDirection: "column", alignItems: "center", gap: "10px" } }, [
          fPhotoPreview,
          fFileInput,
          el("div", { class: "btn-row" }, [
            el("button", { class: "btn btn-secondary btn-sm", onclick: () => fFileInput.click() }, "Upload Photo (R2)"),
            founder.photoUrl
              ? el("button", {
                  class: "btn btn-danger btn-sm",
                  onclick: async () => {
                    try {
                      await apiFetch("/api/admin/founder-message", { method: "PUT", body: JSON.stringify({ clearPhoto: true }) });
                      showToast("Founder photo cleared.", "info");
                      await reloadData();
                    } catch (err) {
                      showToast(err.message, "error");
                    }
                  },
                }, "Remove")
              : null,
          ]),
        ]),
        el("div", { style: { display: "flex", flexDirection: "column", gap: "10px" } }, [
          el("div", { class: "form-grid" }, [
            el("div", { class: "field" }, [el("label", {}, "Founder Name"), fNameIn]),
            el("div", { class: "field" }, [el("label", {}, "Title / Designation"), fTitleIn]),
          ]),
          el("div", { class: "field" }, [el("label", {}, "Founder Message (Hindi / English / Hinglish)"), fMsgIn]),
        ]),
      ]),
    ])
  );

  // 2. KPI Summary & Auto-Publish Rules
  const minStarSel = el("select", {}, [
    el("option", { value: "1" }, "Auto-publish ALL consented reviews (1–5★)"),
    el("option", { value: "3" }, "Auto-publish 3–5★ (Hold 1–2★ for resolution)"),
    el("option", { value: "4" }, "Auto-publish 4–5★ (Hold 1–3★ for resolution)"),
    el("option", { value: "5" }, "Auto-publish only 5★ (Manual review rest)"),
  ]);
  minStarSel.value = String(settings.autoPublishMinStars || 1);

  const allowPhotoChk = el("input", { type: "checkbox", checked: settings.allowPhotoUpload !== false });

  wrap.appendChild(
    el("div", { class: "card card-3d" }, [
      el("div", { class: "card-header" }, [
        el("div", {}, [
          el("h3", { class: "card-title" }, "Client Ratings Summary & Website Auto-Publish Rule"),
          el("p", { class: "card-sub" }, "Reviews from Android app sync to Cloudflare D1 + R2 and update the public website automatically."),
        ]),
        el("button", {
          class: "btn btn-primary btn-sm",
          onclick: async () => {
            try {
              await apiFetch("/api/admin/reviews/settings", {
                method: "PUT",
                body: JSON.stringify({
                  autoPublishMinStars: Number(minStarSel.value || 1),
                  allowPhotoUpload: Boolean(allowPhotoChk.checked),
                }),
              });
              showToast("Review publish rule updated!", "success");
              await reloadData();
            } catch (err) {
              showToast(err.message, "error");
            }
          },
        }, "Save Rule"),
      ]),
      el("div", { class: "kpi-grid", style: { marginBottom: "14px" } }, [
        el("div", { class: "kpi-card" }, [el("div", { class: "kpi-label" }, "Average Rating"), el("div", { class: "kpi-value" }, `${summary.avgRating || 0} ★`)]),
        el("div", { class: "kpi-card" }, [el("div", { class: "kpi-label" }, "Total Reviews"), el("div", { class: "kpi-value" }, String(summary.totalCount || 0))]),
        el("div", { class: "kpi-card" }, [el("div", { class: "kpi-label" }, "Happy (4–5★)"), el("div", { class: "kpi-value" }, String((summary.ratingCounts?.[4] || 0) + (summary.ratingCounts?.[5] || 0)))]),
        el("div", { class: "kpi-card" }, [el("div", { class: "kpi-label" }, "Action Needed (1–3★)"), el("div", { class: "kpi-value" }, String((summary.ratingCounts?.[1] || 0) + (summary.ratingCounts?.[2] || 0) + (summary.ratingCounts?.[3] || 0)))]),
      ]),
      el("div", { class: "form-grid" }, [
        el("div", { class: "field" }, [el("label", {}, "Auto-Publish Minimum Stars"), minStarSel]),
        el("label", { style: { display: "flex", alignItems: "center", gap: "8px", marginTop: "22px", fontWeight: "600", fontSize: "13px" } }, [
          allowPhotoChk,
          "Allow clients to attach profile photo with review",
        ]),
      ]),
    ])
  );

  // 3. Reviews Moderation List
  const filterHost = el("div", { class: "chip-row", style: { marginBottom: "14px" } });
  const listHost = el("div", { style: { display: "flex", flexDirection: "column", gap: "12px" } });

  function drawFiltered() {
    clearNode(listHost);
    const items = allReviews.filter((r) => {
      if (filterStar === "LOW") return r.rating <= 3;
      if (filterStar === "HIGH") return r.rating >= 4;
      if (filterStar === "PENDING") return r.status === "PENDING";
      return true;
    });
    if (!items.length) {
      listHost.appendChild(el("div", { class: "empty-state" }, "No client reviews match this filter yet."));
      return;
    }

    items.forEach((r) => {
      const replyIn = el("input", { type: "text", value: r.adminReply || "", placeholder: "Reply shown publicly (e.g. Issue fixed in v1.0.2!)" });
      const avatar = r.photoUrl
        ? el("img", { src: r.photoUrl, alt: r.displayName, class: "review-avatar" })
        : el("div", { class: "review-avatar-fallback" }, (r.displayName || "M").slice(0, 1).toUpperCase());

      const structuredRows = [];
      if (r.problemFaced) structuredRows.push(el("div", { class: "review-qa" }, [el("strong", {}, "Problem Faced: "), r.problemFaced]));
      if (r.expectedWhat) structuredRows.push(el("div", { class: "review-qa" }, [el("strong", {}, "Expected / Needed: "), r.expectedWhat]));
      if (r.whatToFixNext) structuredRows.push(el("div", { class: "review-qa" }, [el("strong", {}, "Fix Immediately: "), r.whatToFixNext]));
      if (r.whatWorkedWell) structuredRows.push(el("div", { class: "review-qa" }, [el("strong", {}, "Liked Most: "), r.whatWorkedWell]));
      if (r.howItHelped) structuredRows.push(el("div", { class: "review-qa" }, [el("strong", {}, "How It Helped: "), r.howItHelped]));
      if (r.whatToImprove) structuredRows.push(el("div", { class: "review-qa" }, [el("strong", {}, "Improvement Tip: "), r.whatToImprove]));
      if (r.message) structuredRows.push(el("div", { class: "review-qa" }, [el("strong", {}, "Message: "), r.message]));

      listHost.appendChild(
        el("div", { class: "card", style: { background: "var(--surface-alt)", marginBottom: 0 } }, [
          el("div", { class: "review-card-top" }, [
            el("div", { style: { display: "flex", alignItems: "center", gap: "12px" } }, [
              avatar,
              el("div", {}, [
                el("strong", {}, r.displayName),
                el("div", { style: { fontSize: "12px", color: "var(--text-muted)" } },
                  `${r.district}, ${r.state} • ${JOURNEY_LABELS[r.journey] || r.journey} • ${formatShortDate(r.createdAt)}`
                ),
              ]),
            ]),
            el("div", { class: "btn-row" }, [
              el("span", { class: `badge ${r.rating >= 4 ? "badge-success" : r.rating === 3 ? "badge-warning" : "badge-danger"}` },
                `${renderStars(r.rating)} (${r.rating}/5)`
              ),
              el("span", { class: `badge ${r.status === "PUBLISHED" ? "badge-success" : r.status === "HIDDEN" ? "badge-muted" : "badge-warning"}` }, r.status),
              r.featured ? el("span", { class: "badge badge-accent" }, "Featured") : null,
            ]),
          ]),
          el("div", { style: { display: "flex", flexDirection: "column", gap: "4px", margin: "10px 0" } }, structuredRows),
          el("div", { class: "btn-row", style: { alignItems: "center", flexWrap: "wrap", gap: "8px" } }, [
            el("div", { style: { flex: "1", minWidth: "220px" } }, replyIn),
            el("button", {
              class: "btn btn-primary btn-sm",
              onclick: async () => {
                try {
                  await apiFetch(`/api/admin/reviews/${encodeURIComponent(r.id)}`, {
                    method: "PUT",
                    body: JSON.stringify({ adminReply: replyIn.value.trim(), status: "PUBLISHED" }),
                  });
                  showToast("Reply saved & review published!", "success");
                  await reloadData();
                } catch (err) {
                  showToast(err.message, "error");
                }
              },
            }, "Save Reply & Publish"),
            el("button", {
              class: "btn btn-secondary btn-sm",
              onclick: async () => {
                try {
                  await apiFetch(`/api/admin/reviews/${encodeURIComponent(r.id)}`, {
                    method: "PUT",
                    body: JSON.stringify({ featured: !r.featured }),
                  });
                  await reloadData();
                } catch (err) {
                  showToast(err.message, "error");
                }
              },
            }, r.featured ? "Unpin" : "Pin Top"),
            el("button", {
              class: "btn btn-secondary btn-sm",
              onclick: async () => {
                try {
                  await apiFetch(`/api/admin/reviews/${encodeURIComponent(r.id)}`, {
                    method: "PUT",
                    body: JSON.stringify({ status: r.status === "HIDDEN" ? "PUBLISHED" : "HIDDEN" }),
                  });
                  await reloadData();
                } catch (err) {
                  showToast(err.message, "error");
                }
              },
            }, r.status === "HIDDEN" ? "Unhide" : "Hide"),
            el("button", {
              class: "btn btn-danger btn-sm",
              onclick: async () => {
                try {
                  await apiFetch(`/api/admin/reviews/${encodeURIComponent(r.id)}`, { method: "DELETE" });
                  showToast("Review & R2 photo deleted (DPDP).", "info");
                  await reloadData();
                } catch (err) {
                  showToast(err.message, "error");
                }
              },
            }, "Delete"),
          ]),
        ])
      );
    });
  }

  [
    { id: "ALL", label: `All (${allReviews.length})` },
    { id: "LOW", label: `Action Needed 1–3★ (${allReviews.filter((r) => r.rating <= 3).length})` },
    { id: "HIGH", label: `Happy 4–5★ (${allReviews.filter((r) => r.rating >= 4).length})` },
    { id: "PENDING", label: `Pending (${allReviews.filter((r) => r.status === "PENDING").length})` },
  ].forEach((f) => {
    const btn = el("button", {
      class: `chip ${filterStar === f.id ? "active" : ""}`,
      onclick: () => {
        filterStar = f.id;
        filterHost.querySelectorAll(".chip").forEach((n) => n.classList.remove("active"));
        btn.classList.add("active");
        drawFiltered();
      },
    }, f.label);
    filterHost.appendChild(btn);
  });
  drawFiltered();

  wrap.appendChild(
    el("div", { class: "card card-3d" }, [
      el("div", { class: "card-header" }, [
        el("h3", { class: "card-title" }, "Client Feedback Moderation Inbox"),
      ]),
      filterHost,
      listHost,
    ])
  );

  return wrap;
}
