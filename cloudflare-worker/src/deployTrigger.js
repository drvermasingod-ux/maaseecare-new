/**
 * Maa See Care — GitHub Actions Cloud Build & Deploy Trigger Module
 *
 * Allows Super Admin (or staff with `apk_distribution`) to trigger:
 * 1. `POST /api/admin/deploy/trigger-apk`  -> dispatches `.github/workflows/build-android-apk.yml`
 * 2. `POST /api/admin/deploy/trigger-web`  -> dispatches `.github/workflows/deploy-cloudflare.yml`
 * 3. `GET  /api/admin/deploy/status`       -> returns latest APK release in D1/R2 + GitHub run status
 *
 * Required Cloudflare Secrets (no secrets ever committed to repo):
 * - GITHUB_DISPATCH_TOKEN (fine-grained PAT with `actions:write` + `contents:read`)
 * - GITHUB_REPO           (e.g. "username/maaseecare")
 * - GITHUB_BRANCH         (optional, defaults to "main")
 * - APK_UPLOAD_SHARED_SECRET (matching GitHub Secret so CI uploads APK straight to R2)
 */

function cleanText(val, max = 300) {
  return String(val ?? "").trim().slice(0, max);
}

function getGithubConfig(env) {
  const token = String(env?.GITHUB_DISPATCH_TOKEN || "").trim();
  const repo = String(env?.GITHUB_REPO || "").trim();
  const branch = String(env?.GITHUB_BRANCH || "main").trim() || "main";
  const uploadSecretReady = Boolean(String(env?.APK_UPLOAD_SHARED_SECRET || "").trim());
  return {
    configured: Boolean(token && /^[^/\s]+\/[^/\s]+$/.test(repo)),
    token,
    repo,
    branch,
    uploadSecretReady,
  };
}

async function callGithubDispatch(cfg, workflowFile, inputs = {}) {
  const endpoint = `https://api.github.com/repos/${cfg.repo}/actions/workflows/${workflowFile}/dispatches`;
  const resp = await fetch(endpoint, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${cfg.token}`,
      Accept: "application/vnd.github+json",
      "X-GitHub-Api-Version": "2022-11-28",
      "User-Agent": "MaaSeeCare-Admin-Worker",
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      ref: cfg.branch,
      inputs,
    }),
  });
  if (!resp.ok && resp.status !== 204) {
    const errText = await resp.text().catch(() => "");
    return {
      ok: false,
      status: resp.status,
      error: `GitHub API returned HTTP ${resp.status}: ${errText.slice(0, 220) || "Dispatch rejected."}`,
    };
  }
  return { ok: true, status: 204 };
}

async function fetchRecentRuns(cfg, workflowFile) {
  if (!cfg.configured) return [];
  try {
    const endpoint = `https://api.github.com/repos/${cfg.repo}/actions/workflows/${workflowFile}/runs?per_page=5`;
    const resp = await fetch(endpoint, {
      headers: {
        Authorization: `Bearer ${cfg.token}`,
        Accept: "application/vnd.github+json",
        "X-GitHub-Api-Version": "2022-11-28",
        "User-Agent": "MaaSeeCare-Admin-Worker",
      },
    });
    if (!resp.ok) return [];
    const json = await resp.json();
    return (json?.workflow_runs || []).slice(0, 5).map((r) => ({
      id: r.id,
      status: r.status,
      conclusion: r.conclusion,
      htmlUrl: r.html_url,
      displayTitle: r.display_title || r.name,
      createdAt: r.created_at,
      updatedAt: r.updated_at,
    }));
  } catch {
    return [];
  }
}

export async function handleAdminDeployRoutes(request, path, env, helpers, ctx) {
  const { adminJson, authenticateAdminRequest, readJsonKv, appendAuditLog } = ctx;
  const payStore = helpers.getPaymentsStore(env);

  if (request.method === "GET" && path === "/api/admin/deploy/status") {
    const auth = await authenticateAdminRequest(request, env, helpers, "apk_distribution");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const cfg = getGithubConfig(env);
    const latestApk = await readJsonKv(payStore, "latest_apk_release", null);
    const lastDispatch = await readJsonKv(payStore, "last_build_dispatch", null);
    const [apkRuns, webRuns] = cfg.configured
      ? await Promise.all([
          fetchRecentRuns(cfg, "build-android-apk.yml"),
          fetchRecentRuns(cfg, "deploy-cloudflare.yml"),
        ])
      : [[], []];

    return adminJson(request, env, {
      ok: true,
      githubConfigured: cfg.configured,
      githubRepo: cfg.configured ? cfg.repo : "",
      githubBranch: cfg.branch,
      uploadSecretReady: cfg.uploadSecretReady,
      r2Bound: Boolean(env?.R2_BUCKET),
      d1Bound: Boolean(env?.DB),
      latestApk,
      lastDispatch,
      apkRuns,
      webRuns,
    });
  }

  if (request.method === "POST" && path === "/api/admin/deploy/trigger-apk") {
    const auth = await authenticateAdminRequest(request, env, helpers, "apk_distribution");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const cfg = getGithubConfig(env);
    if (!cfg.configured) {
      return adminJson(
        request,
        env,
        {
          ok: false,
          error:
            "GitHub Cloud Build is not configured yet. Add GITHUB_DISPATCH_TOKEN (actions:write) and GITHUB_REPO (e.g. owner/repo) in Cloudflare Secrets.",
        },
        400
      );
    }

    const body = await request.json().catch(() => ({}));
    const versionName = cleanText(body.versionName || "1.0.1", 32).replace(/[^a-zA-Z0-9._-]/g, "") || "1.0.1";
    const versionCode = cleanText(body.versionCode || "", 12).replace(/[^0-9]/g, "");
    const releaseNotes = cleanText(body.releaseNotes || `Release v${versionName} triggered from Admin Portal.`, 280);

    const dispatched = await callGithubDispatch(cfg, "build-android-apk.yml", {
      version_name: versionName,
      version_code: versionCode,
      release_notes: releaseNotes,
      triggered_by: auth.staff.email,
    });

    if (!dispatched.ok) {
      return adminJson(request, env, { ok: false, error: dispatched.error }, dispatched.status >= 400 ? dispatched.status : 502);
    }

    const record = {
      type: "APK_BUILD",
      versionName,
      versionCode,
      releaseNotes,
      triggeredBy: auth.staff.email,
      triggeredAt: new Date().toISOString(),
      actionsUrl: `https://github.com/${cfg.repo}/actions/workflows/build-android-apk.yml`,
    };
    await payStore.put("last_build_dispatch", JSON.stringify(record));
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "TRIGGER_APK_CLOUD_BUILD",
      detail: `v${versionName} (${releaseNotes.slice(0, 60)})`,
    });

    return adminJson(request, env, {
      ok: true,
      message: `Cloud APK build v${versionName} queued on GitHub Actions! Once compiled (~3–6 min), it auto-uploads to R2.`,
      dispatch: record,
    });
  }

  if (request.method === "POST" && path === "/api/admin/deploy/trigger-web") {
    const auth = await authenticateAdminRequest(request, env, helpers, "apk_distribution");
    if (!auth.ok) return adminJson(request, env, { ok: false, error: auth.error }, auth.status);

    const cfg = getGithubConfig(env);
    if (!cfg.configured) {
      return adminJson(
        request,
        env,
        {
          ok: false,
          error: "Add GITHUB_DISPATCH_TOKEN and GITHUB_REPO in Cloudflare Secrets to enable 1-click website redeploy.",
        },
        400
      );
    }

    const dispatched = await callGithubDispatch(cfg, "deploy-cloudflare.yml", {});
    if (!dispatched.ok) {
      return adminJson(request, env, { ok: false, error: dispatched.error }, dispatched.status >= 400 ? dispatched.status : 502);
    }

    const record = {
      type: "WEB_DEPLOY",
      triggeredBy: auth.staff.email,
      triggeredAt: new Date().toISOString(),
      actionsUrl: `https://github.com/${cfg.repo}/actions/workflows/deploy-cloudflare.yml`,
    };
    await payStore.put("last_build_dispatch", JSON.stringify(record));
    await appendAuditLog(payStore, {
      actorEmail: auth.staff.email,
      actorRole: auth.staff.role,
      action: "TRIGGER_WEB_CLOUD_DEPLOY",
      detail: `Branch ${cfg.branch}`,
    });

    return adminJson(request, env, {
      ok: true,
      message: "Website & Worker redeploy queued on GitHub Actions!",
      dispatch: record,
    });
  }

  return null;
}
