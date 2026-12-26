#!/usr/bin/env python3
"""
[DEPRECATED / FALLBACK-ONLY] Local PAT-based GitHub Release uploader for KadaiOrder.

PRIMARY PUBLISHER: Use `.github/workflows/release.yml` on `jebasagnel/kadaiorder-releases`
with zero-rotation `GITHUB_TOKEN` (see `docs/release-runbook-github-actions.md`).
Long-lived PATs (`RELEASE_PUBLISH_TOKEN` / `RELEASE_READ_TOKEN`) are deprecated and
should only be used as an emergency manual fallback if GitHub Actions is unavailable.

Hard single-purpose token-routing rules (when running this fallback):
  - Publishing / release edits / asset writes: ONLY `RELEASE_PUBLISH_TOKEN`.
    Never falls back to `RELEASE_READ_TOKEN`, `GITHUB_TOKEN`, or `GH_TOKEN`.
    Fails fast (exit code 2) if `RELEASE_PUBLISH_TOKEN` is unset or blank.
  - Reading releases (metadata, `/releases/latest`, public downloads): defaults
    to UNAUTHENTICATED requests first. Uses `RELEASE_READ_TOKEN` ONLY if an
    unauthenticated read returns HTTP 401/403/404 (private repo/asset), and
    NEVER sends `RELEASE_READ_TOKEN` to any write/publish endpoint.
  - Repo coordinates: resolves `RELEASE_REPO_OWNER` / `RELEASE_REPO_NAME`
    (defaulting to `jebasagnel` / `kadaiorder-releases` only when unset/blank).
  - Never prints, echoes, or logs any token values, prefixes, or hashes.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import sys
import urllib.error
import urllib.request
import zipfile
from dataclasses import dataclass, field
from pathlib import Path

DEFAULT_REPO_OWNER = "jebasagnel"
DEFAULT_REPO_NAME = "kadaiorder-releases"

WRITE_METHODS = frozenset({"POST", "PUT", "PATCH", "DELETE"})

ALLOWLISTED_ENV_KEYS = (
    "RELEASE_REPO_OWNER",
    "RELEASE_REPO_NAME",
    "RELEASE_PUBLISH_TOKEN",
    "RELEASE_READ_TOKEN",
)


@dataclass
class EnvAudit:
    values: dict[str, str] = field(default_factory=dict)
    had_bom: bool = False
    had_crlf: bool = False
    had_quotes: bool = False
    duplicate_keys: list[str] = field(default_factory=list)
    stale_keys: list[str] = field(default_factory=list)
    read_token_present: bool = False
    read_matches_publish: bool = False
    publish_source: str = "missing"
    read_source: str = "missing"
    repo_source: str = "default"
    publish_env_shadowed_by_blank: bool = False


def strip_matching_quotes(value: str) -> tuple[str, bool]:
    v = value.strip()
    if len(v) >= 2 and v[0] in ("'", '"') and v[-1] == v[0]:
        return v[1:-1].strip(), True
    return v, False


def token_changed_from_baseline(token: str, prior_sha12: str) -> bool | None:
    """Compare token SHA-256 prefix in memory only; never prints or logs the hash."""
    clean_prior = prior_sha12.strip().lower()
    if not token or len(clean_prior) < 8:
        return None
    current_digest = hashlib.sha256(token.encode("utf-8")).hexdigest()
    return not current_digest.startswith(clean_prior)


def load_env_with_audit(path: str = ".env") -> EnvAudit:
    audit = EnvAudit()
    file_values: dict[str, str] = {}
    seen_keys: set[str] = set()

    env_path = Path(path)
    if env_path.is_file():
        raw_bytes = env_path.read_bytes()
        audit.had_bom = raw_bytes.startswith(b"\xef\xbb\xbf")
        audit.had_crlf = b"\r" in raw_bytes
        text = raw_bytes.decode("utf-8-sig", errors="replace")
        for line in text.splitlines():
            stripped = line.strip()
            if not stripped or stripped.startswith("#") or "=" not in stripped:
                continue
            raw_k, raw_v = stripped.split("=", 1)
            k = raw_k.strip()
            if not k:
                continue
            if k in seen_keys and k not in audit.duplicate_keys:
                audit.duplicate_keys.append(k)
            seen_keys.add(k)
            v, was_quoted = strip_matching_quotes(raw_v)
            if was_quoted:
                audit.had_quotes = True
            if k not in ALLOWLISTED_ENV_KEYS:
                if k not in audit.stale_keys:
                    audit.stale_keys.append(k)
                continue
            file_values[k] = v

    # Resolve keys strictly by name (no cross-key fallbacks).
    # Non-blank OS env overrides `.env`; blank OS env never masks a valid `.env` value.
    for key in ALLOWLISTED_ENV_KEYS:
        os_raw = os.environ.get(key)
        file_val = file_values.get(key, "")
        resolved = ""
        source = "missing"
        if os_raw is not None:
            os_val, was_quoted = strip_matching_quotes(os_raw)
            if was_quoted:
                audit.had_quotes = True
            if os_val:
                resolved = os_val
                source = "os.environ"
            elif key == "RELEASE_PUBLISH_TOKEN" and file_val:
                audit.publish_env_shadowed_by_blank = True
        if not resolved and file_val:
            resolved = file_val
            source = ".env"
        audit.values[key] = resolved
        if key == "RELEASE_PUBLISH_TOKEN":
            audit.publish_source = source
        elif key == "RELEASE_READ_TOKEN":
            audit.read_source = source
            audit.read_token_present = bool(resolved)

    owner = audit.values.get("RELEASE_REPO_OWNER", "")
    repo = audit.values.get("RELEASE_REPO_NAME", "")
    if owner and repo:
        audit.repo_source = "env"
    else:
        if not owner:
            audit.values["RELEASE_REPO_OWNER"] = DEFAULT_REPO_OWNER
        if not repo:
            audit.values["RELEASE_REPO_NAME"] = DEFAULT_REPO_NAME
        audit.repo_source = "default_fallback"

    pub_val = audit.values.get("RELEASE_PUBLISH_TOKEN", "")
    read_val = audit.values.get("RELEASE_READ_TOKEN", "")
    if pub_val and read_val and pub_val == read_val:
        audit.read_matches_publish = True

    return audit


def normalize_env_file(path: str = ".env") -> tuple[bool, list[str]]:
    """
    Rewrite `.env` cleanly using LF line endings, no BOM, no surrounding quotes,
    and no duplicate keys. Preserves configured allowlisted keys.
    """
    audit = load_env_with_audit(path)
    removed = list(audit.stale_keys)
    lines: list[str] = []
    for key in ("RELEASE_REPO_OWNER", "RELEASE_REPO_NAME", "RELEASE_PUBLISH_TOKEN"):
        val = audit.values.get(key, "").strip()
        if val:
            lines.append(f"{key}={val}")
    if audit.read_token_present:
        removed.append("RELEASE_READ_TOKEN")
    if not lines:
        return False, removed
    Path(path).write_bytes(("\n".join(lines) + "\n").encode("utf-8"))
    return True, removed


def print_env_diagnostics(audit: EnvAudit, prior_sha12: str = "") -> None:
    pub = audit.values.get("RELEASE_PUBLISH_TOKEN", "")
    changed = token_changed_from_baseline(pub, prior_sha12) if prior_sha12 else None
    changed_text = "unknown" if changed is None else str(changed)
    print(
        f"Env routing: owner={audit.values.get('RELEASE_REPO_OWNER')}, "
        f"repo={audit.values.get('RELEASE_REPO_NAME')} (source={audit.repo_source}), "
        f"publish_token_present={bool(pub)} (source={audit.publish_source}), "
        f"read_token_present={audit.read_token_present} (source={audit.read_source}), "
        f"publish_token_changed_from_prior={changed_text}, "
        f"had_bom={audit.had_bom}, had_crlf={audit.had_crlf}, had_quotes={audit.had_quotes}"
    )
    if audit.duplicate_keys:
        print(f"WARNING: Duplicate keys found in .env: {audit.duplicate_keys}", file=sys.stderr)
    if audit.stale_keys:
        print(f"WARNING: Unused/extra keys found in .env (ignored): {audit.stale_keys}", file=sys.stderr)
    if audit.publish_env_shadowed_by_blank:
        print("NOTE: Blank OS env RELEASE_PUBLISH_TOKEN was ignored so it could not mask .env.", file=sys.stderr)
    if audit.read_matches_publish:
        print(
            "WARNING: RELEASE_READ_TOKEN currently holds the same value as RELEASE_PUBLISH_TOKEN. "
            "Keep secrets single-purpose (RELEASE_READ_TOKEN is never used for writes or public reads).",
            file=sys.stderr,
        )


def sha256_file(path: str) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def find_leaked_token_entries(apk_path: str, secret_values: list[str]) -> list[str]:
    """Scan APK contents for any accidental secret token bytes (returns entry names only)."""
    encoded = [s.encode("utf-8") for s in secret_values if s and len(s) >= 12]
    if not encoded:
        return []
    hits: list[str] = []
    with zipfile.ZipFile(apk_path, "r") as zf:
        for name in zf.namelist():
            if name.endswith((".dex", ".xml", ".json", ".properties", ".txt")) or name == "AndroidManifest.xml":
                data = zf.read(name)
                if any(tok in data for tok in encoded):
                    hits.append(name)
    return hits


def api_request(
    url: str,
    token: str | None = None,
    token_purpose: str = "none",
    method: str = "GET",
    data: bytes | None = None,
    content_type: str | None = "application/json",
) -> tuple[int, dict, dict[str, str]]:
    upper_method = method.upper()
    if upper_method in WRITE_METHODS and token_purpose != "publish":
        raise RuntimeError(
            f"Hard token-routing violation: {upper_method} requires token_purpose='publish', got {token_purpose!r}"
        )
    if token_purpose == "read" and upper_method != "GET":
        raise RuntimeError("Hard token-routing violation: RELEASE_READ_TOKEN is restricted to GET reads.")

    headers = {
        "Accept": "application/vnd.github+json",
        "X-GitHub-Api-Version": "2022-11-28",
        "User-Agent": "KadaiOrder-Release-Publisher",
    }
    if token:
        headers["Authorization"] = f"Bearer {token}"
    if content_type:
        headers["Content-Type"] = content_type
    req = urllib.request.Request(url, data=data, headers=headers, method=upper_method)
    with urllib.request.urlopen(req, timeout=120) as resp:
        raw = resp.read().decode("utf-8") if resp.length != 0 else ""
        resp_headers = {k.lower(): v for k, v in resp.headers.items()}
        return resp.status, (json.loads(raw) if raw else {}), resp_headers


def public_first_get(url: str, read_token: str) -> tuple[int, dict, dict[str, str], str]:
    """Read unauthenticated first; only use RELEASE_READ_TOKEN on 401/403/404 for private repos/assets."""
    try:
        st, data, hdrs = api_request(url, token=None, token_purpose="none", method="GET")
        return st, data, hdrs, "unauthenticated"
    except urllib.error.HTTPError as e:
        if e.code not in (401, 403, 404) or not read_token:
            raise
        print(
            f"Public GET returned HTTP {e.code} (req_id={e.headers.get('X-GitHub-Request-Id')}); "
            "retrying read-only with RELEASE_READ_TOKEN."
        )
        st, data, hdrs = api_request(url, token=read_token, token_purpose="read", method="GET")
        return st, data, hdrs, "read_token"


def run_preflight(owner: str, repo: str, pub_token: str, read_token: str) -> tuple[bool, bool]:
    """
    Validate repo reachability (unauthenticated first) and RELEASE_PUBLISH_TOKEN
    write credentials BEFORE any release mutation or asset upload.
    Returns (ok, is_public_repo).
    """
    repo_url = f"https://api.github.com/repos/{owner}/{repo}"
    is_public = False

    try:
        st_read, read_data, read_hdrs, mode = public_first_get(repo_url, read_token)
        is_public = (mode == "unauthenticated" and st_read == 200 and read_data.get("private") is False)
        print(
            f"Preflight (read:{mode}) GET {repo_url}: HTTP {st_read} "
            f"private={read_data.get('private')} req_id={read_hdrs.get('x-github-request-id')}"
        )
    except urllib.error.HTTPError as e:
        print(
            f"Preflight (read) GET {repo_url}: HTTP {e.code} "
            f"req_id={e.headers.get('X-GitHub-Request-Id')}"
        )

    try:
        st_pub, pub_data, pub_hdrs = api_request(
            repo_url, token=pub_token, token_purpose="publish", method="GET"
        )
        perms = pub_data.get("permissions") or {}
        print(
            f"Preflight (publish) GET {repo_url}: HTTP {st_pub} "
            f"req_id={pub_hdrs.get('x-github-request-id')} "
            f"accepted_perms={pub_hdrs.get('x-accepted-github-permissions')} "
            f"permissions={perms}"
        )
        if perms and not perms.get("push") and not perms.get("admin"):
            print(
                f"ERROR: RELEASE_PUBLISH_TOKEN lacks write/push permission on {owner}/{repo}. "
                "Grant 'Contents: Read and write' on this repository.",
                file=sys.stderr,
            )
            return False, is_public
        return True, (pub_data.get("private") is False) or is_public
    except urllib.error.HTTPError as e:
        req_id = e.headers.get("X-GitHub-Request-Id")
        print(
            f"ERROR: Preflight publish auth failed on GET {repo_url} "
            f"(HTTP {e.code}, req_id={req_id}). Stopping immediately — will NOT retry with RELEASE_READ_TOKEN.",
            file=sys.stderr,
        )
        if e.code == 401:
            print(
                "DIAGNOSIS: The secret value stored in RELEASE_PUBLISH_TOKEN is invalid, revoked, or expired. "
                "Generate a new fine-grained PAT with 'Contents: Read and write' on "
                f"{owner}/{repo} and save it specifically to RELEASE_PUBLISH_TOKEN in AI Studio Secrets.",
                file=sys.stderr,
            )
        elif e.code == 403:
            print(
                f"DIAGNOSIS: RELEASE_PUBLISH_TOKEN lacks permission for {owner}/{repo} "
                "(check 'Contents: Read and write' repository scope).",
                file=sys.stderr,
            )
        return False, is_public


def main() -> int:
    parser = argparse.ArgumentParser(description="Publish staged APK release to GitHub.")
    parser.add_argument("--apk", default="build/release-staging/kadaiorder-v1.4.2.apk")
    parser.add_argument("--manifest", default="build/release-staging/release-manifest.json")
    parser.add_argument("--tag", default="")
    parser.add_argument("--title", default="")
    parser.add_argument("--expected-sha256", default="")
    parser.add_argument("--prior-sha12", default="")
    parser.add_argument("--env-file", default=".env")
    parser.add_argument("--preflight-only", action="store_true")
    parser.add_argument("--normalize-env", action="store_true")
    args = parser.parse_args()

    if args.normalize_env:
        wrote, removed = normalize_env_file(args.env_file)
        if wrote:
            print(f"Normalized {args.env_file} (LF, no BOM/quotes/duplicates). Removed keys: {removed}")
        else:
            print(f"Skipped normalizing {args.env_file}: no allowlisted non-empty keys found.")

    audit = load_env_with_audit(args.env_file)
    prior_sha12 = args.prior_sha12 or os.environ.get("PRIOR_PUBLISH_SHA12", "")
    print_env_diagnostics(audit, prior_sha12=prior_sha12)

    owner = audit.values.get("RELEASE_REPO_OWNER", "")
    repo = audit.values.get("RELEASE_REPO_NAME", "")
    pub_token = audit.values.get("RELEASE_PUBLISH_TOKEN", "")
    read_token = audit.values.get("RELEASE_READ_TOKEN", "")

    if not pub_token:
        print(
            "ERROR: RELEASE_PUBLISH_TOKEN is missing or blank after trimming whitespace. "
            "Refusing to fall back to RELEASE_READ_TOKEN, GITHUB_TOKEN, or GH_TOKEN.",
            file=sys.stderr,
        )
        return 2

    preflight_ok, is_public = run_preflight(owner, repo, pub_token, read_token)
    if not preflight_ok:
        return 3
    if args.preflight_only:
        print("Preflight auth check PASSED.")
        return 0

    if not os.path.isfile(args.apk):
        print(f"ERROR: APK file not found: {args.apk}", file=sys.stderr)
        return 1
    if not os.path.isfile(args.manifest):
        print(f"ERROR: Manifest file not found: {args.manifest}", file=sys.stderr)
        return 1

    with open(args.manifest, "r", encoding="utf-8") as f:
        manifest = json.load(f)

    version_code = int(manifest.get("latestVersionCode") or manifest.get("versionCode") or 0)
    version_name = str(manifest.get("latestVersionName") or manifest.get("versionName") or "").lstrip("vV")
    release_notes = str(manifest.get("releaseNotes") or "").strip()
    if version_code <= 0 or not version_name:
        print("ERROR: Invalid manifest versionCode/versionName", file=sys.stderr)
        return 1

    leaked_entries = find_leaked_token_entries(args.apk, [pub_token, read_token])
    if leaked_entries:
        print(
            f"ERROR: Refusing to publish APK — token bytes detected inside {leaked_entries}",
            file=sys.stderr,
        )
        return 1

    apk_sha = sha256_file(args.apk)
    if args.expected_sha256 and apk_sha.lower() != args.expected_sha256.strip().lower():
        print(
            f"ERROR: APK SHA-256 mismatch: actual={apk_sha} expected={args.expected_sha256.strip()}",
            file=sys.stderr,
        )
        return 1
    if manifest.get("sha256") != apk_sha:
        manifest["sha256"] = apk_sha
        with open(args.manifest, "w", encoding="utf-8") as f:
            json.dump(manifest, f, indent=2)
            f.write("\n")

    tag = args.tag or f"v{version_name}"
    title = args.title or f"KadaiOrder v{version_name}"
    apk_asset_name = os.path.basename(args.apk)
    body = f"{release_notes}\n\nlatestVersionCode: {version_code}\nsha256: {apk_sha}\n".strip()

    try:
        release = None
        try:
            _, release, _ = api_request(
                f"https://api.github.com/repos/{owner}/{repo}/releases/tags/{tag}",
                token=pub_token,
                token_purpose="publish",
                method="GET",
            )
            print(f"Updating existing release {tag} (id={release['id']})")
            patch_data = json.dumps({
                "tag_name": tag,
                "name": title,
                "body": body,
                "draft": False,
                "prerelease": False,
                "make_latest": "true",
            }).encode("utf-8")
            _, release, _ = api_request(
                f"https://api.github.com/repos/{owner}/{repo}/releases/{release['id']}",
                token=pub_token,
                token_purpose="publish",
                method="PATCH",
                data=patch_data,
            )
        except urllib.error.HTTPError as e:
            if e.code != 404:
                raise

        if release is None:
            create_data = json.dumps({
                "tag_name": tag,
                "name": title,
                "body": body,
                "draft": False,
                "prerelease": False,
                "make_latest": "true",
            }).encode("utf-8")
            status, release, _ = api_request(
                f"https://api.github.com/repos/{owner}/{repo}/releases",
                token=pub_token,
                token_purpose="publish",
                method="POST",
                data=create_data,
            )
            print(f"Created release {tag} (HTTP {status}, id={release['id']})")

        upload_base = release["upload_url"].split("{")[0]
        for asset in release.get("assets", []):
            if asset.get("name") in (apk_asset_name, "release-manifest.json"):
                api_request(
                    f"https://api.github.com/repos/{owner}/{repo}/releases/assets/{asset['id']}",
                    token=pub_token,
                    token_purpose="publish",
                    method="DELETE",
                    content_type=None,
                )
                print(f"Replaced existing asset: {asset['name']}")

        with open(args.apk, "rb") as f:
            apk_bytes = f.read()
        st_apk, res_apk, _ = api_request(
            f"{upload_base}?name={apk_asset_name}",
            token=pub_token,
            token_purpose="publish",
            method="POST",
            data=apk_bytes,
            content_type="application/vnd.android.package-archive",
        )
        print(f"Uploaded APK (HTTP {st_apk}): {res_apk['name']} ({res_apk['size']} bytes)")

        with open(args.manifest, "rb") as f:
            man_bytes = f.read()
        st_man, res_man, _ = api_request(
            f"{upload_base}?name=release-manifest.json",
            token=pub_token,
            token_purpose="publish",
            method="POST",
            data=man_bytes,
            content_type="application/json",
        )
        print(f"Uploaded manifest (HTTP {st_man}): {res_man['name']} ({res_man['size']} bytes)")

        # Read-only verification: unauthenticated first for public repos; read token only on 401/403/404.
        st_latest, latest, _, verify_mode = public_first_get(
            f"https://api.github.com/repos/{owner}/{repo}/releases/latest",
            read_token=read_token,
        )
        assets_summary = [(a.get("name"), a.get("size")) for a in latest.get("assets", [])]
        print(
            f"Verified /releases/latest (HTTP {st_latest}, auth={verify_mode}): "
            f"tag={latest.get('tag_name')}, name={latest.get('name')}, "
            f"draft={latest.get('draft')}, prerelease={latest.get('prerelease')}, assets={assets_summary}"
        )

        # Download the live public APK asset and verify SHA-256 matches local build.
        if is_public:
            for a in latest.get("assets", []):
                if a.get("name") == apk_asset_name:
                    dl_req = urllib.request.Request(
                        a["browser_download_url"],
                        headers={"User-Agent": "KadaiOrder-Release-Publisher"},
                    )
                    with urllib.request.urlopen(dl_req, timeout=120) as dl_resp:
                        h = hashlib.sha256()
                        magic = dl_resp.read(4)
                        h.update(magic)
                        total = len(magic)
                        while True:
                            chunk = dl_resp.read(65536)
                            if not chunk:
                                break
                            h.update(chunk)
                            total += len(chunk)
                        live_sha = h.hexdigest()
                        magic_ok = magic == b"PK\x03\x04"
                        print(f"Live asset verified: magic_ok={magic_ok} size={total} sha256_match={live_sha == apk_sha}")
                        if live_sha != apk_sha or not magic_ok:
                            print("ERROR: Live asset checksum or APK magic-byte mismatch!", file=sys.stderr)
                            return 4
        return 0
    except urllib.error.HTTPError as e:
        req_id = e.headers.get("X-GitHub-Request-Id")
        print(f"GitHub API error HTTP {e.code} (req_id={req_id}).", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
