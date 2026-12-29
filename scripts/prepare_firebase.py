#!/usr/bin/env python3
"""Prepare Android's client configuration without logging its contents."""
import argparse
import json
import os
from pathlib import Path
import re
import shutil

ROOT = Path(__file__).resolve().parents[1]
PACKAGE = "xyz.siwane.shizucorefetch"

def valid_release_config(data):
    if not isinstance(data, dict) or "private_key" in data:
        return False
    project = data.get("project_info", {})
    if not isinstance(project, dict) or not project.get("project_id") or not project.get("project_number"):
        return False
    def real(value):
        return (isinstance(value, str) and bool(value.strip()) and
                not re.search(r"(?i)(placeholder|replace[_ -]?me|your[_ -]|dummy|example|xxxx|000000000)", value))
    if not real(str(project["project_id"])) or not real(str(project["project_number"])):
        return False
    clients = data.get("client", [])
    if not isinstance(clients, list):
        return False
    for client in clients:
        if client.get("client_info", {}).get("android_client_info", {}).get("package_name") != PACKAGE:
            continue
        if not real(client.get("client_info", {}).get("mobilesdk_app_id")):
            continue
        if any(real(key.get("current_key")) and
               re.fullmatch(r"AIza[A-Za-z0-9_-]{35}", key["current_key"])
               for key in client.get("api_key", [])):
            return True
    return False

def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--release", action="store_true")
    args = p.parse_args()
    value = os.environ.get("GOOGLE_SERVICES_JSON", "")
    target = ROOT / "app/google-services.json"
    if value:
        try:
            data = json.loads(value)
            valid = valid_release_config(data)
        except (ValueError, TypeError, AttributeError, KeyError):
            valid = False
        if not valid:
            raise SystemExit("Firebase secret is invalid or does not match the Android application.")
        target.write_text(value, encoding="utf-8")
        target.chmod(0o600)
        print("Firebase client configuration prepared.")
    elif args.release:
        raise SystemExit("Release builds require the GOOGLE_SERVICES_JSON repository secret.")
    else:
        shutil.copyfile(ROOT / "app/google-services.json.example", target)
        print("Debug build using the example configuration; Firebase services will not work.")
if __name__ == "__main__":
    main()
