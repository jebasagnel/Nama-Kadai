#!/usr/bin/env python3
"""Read-only preflight validator for KadaiOrder Google Play App Signing readiness.

Verifies upload keystore environment variables, keystore alias, and confirms the
Play upload certificate is distinct from the direct-install GitHub APK certificate
(debug.keystore) without printing any passwords or modifying project files.
"""

from __future__ import annotations

import os
import re
import shutil
import subprocess
import sys
from pathlib import Path

DEBUG_CERT_SHA256 = (
    "99:42:A6:4A:EB:B5:B2:C7:0B:47:FC:0A:1C:10:BD:B8:"
    "4F:22:8E:72:37:12:3F:E3:26:7F:19:41:1A:3D:34:64"
)
UPLOAD_ALIAS = "upload"


def extract_sha256(keytool_output: str) -> str | None:
    match = re.search(r"SHA256:\s*([0-9A-Fa-f:]{95})", keytool_output)
    return match.group(1).upper() if match else None


def main() -> int:
    root = Path(__file__).resolve().parent.parent
    keystore_path = Path(os.environ.get("KEYSTORE_PATH") or (root / "my-upload-key.jks"))
    store_password = os.environ.get("STORE_PASSWORD", "")
    key_password = os.environ.get("KEY_PASSWORD", "")

    print("=== KadaiOrder Play Store Signing Preflight (Read-Only) ===")
    print(f"Direct GitHub APK cert SHA-256 (preserved): {DEBUG_CERT_SHA256}")
    print(f"Expected Play upload keystore path:         {keystore_path}")
    print(f"Expected Play upload alias:                 {UPLOAD_ALIAS}")

    missing: list[str] = []
    if not keystore_path.is_file():
        missing.append(f"Upload keystore file missing: {keystore_path}")
    if not store_password:
        missing.append("Environment variable STORE_PASSWORD is not set")
    if not key_password:
        missing.append("Environment variable KEY_PASSWORD is not set")

    if missing:
        print("\nSTATUS: NOT READY FOR PLAY STORE AAB UPLOAD")
        for item in missing:
            print(f"  - {item}")
        print("\nDirect GitHub APK updates remain intact (signed with debug.keystore via injected props).")
        print("Next manual steps (never commit keystore or passwords):")
        print("  1. Generate a dedicated upload key:")
        print("     keytool -genkeypair -v -keystore my-upload-key.jks -alias upload \\")
        print("       -keyalg RSA -keysize 2048 -validity 10000")
        print("  2. Store STORE_PASSWORD and KEY_PASSWORD in AI Studio Secrets / CI secrets.")
        print("  3. Run: KEYSTORE_PATH=... STORE_PASSWORD=... KEY_PASSWORD=... python3 scripts/verify_play_signing.py")
        print("  4. Build Play AAB: ./gradlew :app:bundleRelease")
        return 2

    keytool = shutil.which("keytool")
    if not keytool:
        print("\nSTATUS: BLOCKED — `keytool` not found on PATH.")
        return 3

    env = os.environ.copy()
    env["KADAI_CHECK_STOREPASS"] = store_password
    proc = subprocess.run(
        [
            keytool,
            "-list",
            "-v",
            "-keystore",
            str(keystore_path),
            "-alias",
            UPLOAD_ALIAS,
            "-storepass:env",
            "KADAI_CHECK_STOREPASS",
        ],
        env=env,
        capture_output=True,
        text=True,
        check=False,
    )
    if proc.returncode != 0:
        print("\nSTATUS: FAILED — Could not read alias `upload` from keystore.")
        print("Verify STORE_PASSWORD and that the keystore contains alias `upload`.")
        return 4

    upload_sha256 = extract_sha256(proc.stdout)
    if not upload_sha256:
        print("\nSTATUS: FAILED — Could not parse SHA-256 fingerprint from keytool output.")
        return 5

    if upload_sha256 == DEBUG_CERT_SHA256:
        print("\nSTATUS: FAILED — Upload keystore matches debug.keystore!")
        print("Refusing Play readiness: generate a distinct upload key for Play App Signing.")
        return 6

    print(f"Upload keystore SHA-256 (verified distinct): {upload_sha256}")
    print("STATUS: READY FOR `./gradlew :app:bundleRelease` (Play App Signing upload AAB)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
