#!/usr/bin/env python3
"""
Publishes a staged KadaiOrder APK + release-manifest.json to the isolated
GitHub Releases repository configured in `.env`.

Security:
  - Reads RELEASE_PUBLISH_TOKEN from `.env` (or environment variables) at runtime.
  - Never prints or logs any token values.
  - RELEASE_PUBLISH_TOKEN is excluded from Android BuildConfig via app/build.gradle.kts.
"""

import argparse
import hashlib
import json
import os
import sys
import urllib.error
import urllib.request
import zipfile


def load_env(path: str = ".env") -> dict[str, str]:
    env: dict[str, str] = {}
    if os.path.exists(path):
        with open(path, "r", encoding="utf-8") as f:
            for raw in f:
                line = raw.strip()
                if not line or line.startswith("#") or "=" not in line:
                    continue
                k, v = line.split("=", 1)
                env[k.strip()] = v.strip()
    for key in (
        "RELEASE_REPO_OWNER",
        "RELEASE_REPO_NAME",
        "RELEASE_PUBLISH_TOKEN",
        "RELEASE_READ_TOKEN",
    ):
        if os.environ.get(key):
            env[key] = os.environ[key].strip()
    return env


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
    token: str,
    method: str = "GET",
    data: bytes | None = None,
    content_type: str | None = "application/json",
) -> tuple[int, dict]:
    headers = {
        "Authorization": f"Bearer {token}",
        "Accept": "application/vnd.github+json",
        "X-GitHub-Api-Version": "2022-11-28",
        "User-Agent": "KadaiOrder-Release-Publisher",
    }
    if content_type:
        headers["Content-Type"] = content_type
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    with urllib.request.urlopen(req, timeout=120) as resp:
        raw = resp.read().decode("utf-8") if resp.length != 0 else ""
        return resp.status, (json.loads(raw) if raw else {})


def main() -> int:
    parser = argparse.ArgumentParser(description="Publish staged APK release to GitHub.")
    parser.add_argument("--apk", default="build/release-staging/kadaiorder-v1.2.1.apk")
    parser.add_argument("--manifest", default="build/release-staging/release-manifest.json")
    parser.add_argument("--tag", default="")
    parser.add_argument("--title", default="")
    args = parser.parse_args()

    env = load_env(".env")
    owner = env.get("RELEASE_REPO_OWNER", "")
    repo = env.get("RELEASE_REPO_NAME", "")
    pub_token = env.get("RELEASE_PUBLISH_TOKEN", "")
    read_token = env.get("RELEASE_READ_TOKEN", "")

    if not owner or not repo:
        print("ERROR: Missing RELEASE_REPO_OWNER or RELEASE_REPO_NAME in .env", file=sys.stderr)
        return 1
    if not pub_token:
        print("ERROR: Missing RELEASE_PUBLISH_TOKEN in .env", file=sys.stderr)
        return 1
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

    if read_token and read_token == pub_token:
        print(
            "WARNING: RELEASE_READ_TOKEN matches RELEASE_PUBLISH_TOKEN in .env. "
            "Use a blank or read-only token for RELEASE_READ_TOKEN and rotate the exposed token in GitHub.",
            file=sys.stderr,
        )

    leaked_entries = find_leaked_token_entries(args.apk, [pub_token])
    if leaked_entries:
        print(
            f"ERROR: Refusing to publish APK — RELEASE_PUBLISH_TOKEN bytes detected inside {leaked_entries}",
            file=sys.stderr,
        )
        return 1

    apk_sha = sha256_file(args.apk)
    if manifest.get("sha256") != apk_sha:
        manifest["sha256"] = apk_sha
        with open(args.manifest, "w", encoding="utf-8") as f:
            json.dump(manifest, f, indent=2)

    tag = args.tag or f"v{version_name}"
    title = args.title or f"KadaiOrder v{version_name}"
    apk_asset_name = os.path.basename(args.apk)
    body = f"{release_notes}\n\nlatestVersionCode: {version_code}\nsha256: {apk_sha}\n".strip()

    try:
        release = None
        try:
            _, release = api_request(
                f"https://api.github.com/repos/{owner}/{repo}/releases/tags/{tag}",
                pub_token,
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
            _, release = api_request(
                f"https://api.github.com/repos/{owner}/{repo}/releases/{release['id']}",
                pub_token,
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
            status, release = api_request(
                f"https://api.github.com/repos/{owner}/{repo}/releases",
                pub_token,
                method="POST",
                data=create_data,
            )
            print(f"Created release {tag} (HTTP {status}, id={release['id']})")

        upload_base = release["upload_url"].split("{")[0]
        for asset in release.get("assets", []):
            if asset.get("name") in (apk_asset_name, "release-manifest.json"):
                api_request(
                    f"https://api.github.com/repos/{owner}/{repo}/releases/assets/{asset['id']}",
                    pub_token,
                    method="DELETE",
                    content_type=None,
                )
                print(f"Replaced existing asset: {asset['name']}")

        with open(args.apk, "rb") as f:
            apk_bytes = f.read()
        st_apk, res_apk = api_request(
            f"{upload_base}?name={apk_asset_name}",
            pub_token,
            method="POST",
            data=apk_bytes,
            content_type="application/vnd.android.package-archive",
        )
        print(f"Uploaded APK (HTTP {st_apk}): {res_apk['name']} ({res_apk['size']} bytes)")

        with open(args.manifest, "rb") as f:
            man_bytes = f.read()
        st_man, res_man = api_request(
            f"{upload_base}?name=release-manifest.json",
            pub_token,
            method="POST",
            data=man_bytes,
            content_type="application/json",
        )
        print(f"Uploaded manifest (HTTP {st_man}): {res_man['name']} ({res_man['size']} bytes)")

        verify_token = read_token or pub_token
        st_latest, latest = api_request(
            f"https://api.github.com/repos/{owner}/{repo}/releases/latest",
            verify_token,
        )
        assets_summary = [(a.get("name"), a.get("size")) for a in latest.get("assets", [])]
        print(
            f"Verified /releases/latest (HTTP {st_latest}): "
            f"tag={latest.get('tag_name')}, name={latest.get('name')}, "
            f"draft={latest.get('draft')}, prerelease={latest.get('prerelease')}, assets={assets_summary}"
        )
        return 0
    except urllib.error.HTTPError as e:
        err_body = e.read().decode("utf-8", errors="replace")
        print(f"GitHub API error HTTP {e.code}: {err_body}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
