#!/usr/bin/env python3
"""Generate localized Fastlane listing metadata from the repository's public manifest."""
import argparse
import json
import re
import shutil
from pathlib import Path
from urllib.parse import urlsplit

ROOT = Path(__file__).resolve().parents[1]
BASE = ROOT / "fastlane" / "metadata" / "android"
HOST = "shizucorefetch.siwane.xyz"

def gradle_version():
    text = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
    # The FOSS flavor has an independent versionName before defaultConfig.
    # Standard listing metadata must follow defaultConfig, not the first
    # versionName assignment anywhere in the Android build script.
    default = re.search(r'^\s*defaultConfig\s*\{(.*?)(?=^\s*\})', text, re.M | re.S)
    if not default:
        raise ValueError("Cannot find Android defaultConfig")
    code = re.search(r'^\s*versionCode\s*=\s*(\d+)\s*$', default.group(1), re.M)
    name = re.search(r'^\s*versionName\s*=\s*"([^"]+)"\s*$', default.group(1), re.M)
    if not code or not name:
        raise ValueError("Cannot determine Android version")
    return int(code.group(1)), name.group(1)

def write_text(p, value):
    if not isinstance(value, str) or not value.strip():
        raise ValueError(f"Missing text for {p.name}")
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(value.strip() + "\n", encoding="utf-8")

def local_asset(url):
    u = urlsplit(url)
    if (u.scheme != "https" or u.hostname != HOST or u.port is not None
            or not u.path.startswith("/assets/") or u.query or u.fragment):
        raise ValueError("Artwork must point to a repository asset on the project site")
    p = (ROOT / u.path.lstrip("/")).resolve()
    if not p.is_relative_to(ROOT / "assets") or not p.is_file():
        raise ValueError(f"Missing local artwork: {u.path}")
    return p

def copy_asset(url, target):
    p = local_asset(url)
    # Existing project artwork is PNG; do not silently rename another image type.
    if p.suffix.lower() != ".png" or target.suffix.lower() != ".png":
        raise ValueError(f"Expected PNG artwork: {p.name}")
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(p, target)

def generate(data, write_changelog=False):
    # The source may be a development version ahead of the published manifest.
    # Never label an old release note with the new source version.
    code, name = gradle_version()
    if write_changelog:
        if data.get("version_code") != code or data.get("version_name") != name:
            raise ValueError("Changelog generation requires manifest version_code and version_name to match Gradle")
        if not data.get("changelog", "").strip():
            raise ValueError("Missing version-specific English changelog")
        if not re.match(r"^#+\s+v?" + re.escape(name) + r"(?:\s|$)", data["changelog"].strip()):
            raise ValueError("English changelog must begin with the version heading")
    locales = data.get("locales", {})
    for lang in locales:
        if not re.fullmatch(r"[a-z]{2,3}(?:-[A-Za-z0-9]{2,8})?", lang):
            raise ValueError(f"Invalid locale: {lang}")
    # Fail before writing anything if artwork is missing.
    for url in [data["icon_url"], data["banner_url"], *data.get("screenshots", [])]:
        local_asset(url)
    for info in locales.values():
        if info.get("banner_url"):
            local_asset(info["banner_url"])
    entries = {"en-US": data, **{k: v for k, v in locales.items() if k != "en-US"}}
    for lang, info in entries.items():
        target = BASE / lang
        for file, key in [("title.txt", "app_name"), ("short_description.txt", "short_description"),
                          ("full_description.txt", "detailed_description")]:
            write_text(target / file, info.get(key) or data[key])
        if write_changelog and info.get("changelog"):
            note = info["changelog"].strip()
            if re.match(r"^#+\s+v?" + re.escape(name) + r"(?:\s|$)", note):
                write_text(target / "changelogs" / f"{code}.txt", note)
            elif lang == "en-US":
                raise ValueError("English changelog version mismatch")
            else:
                print(f"Skipping stale localized changelog for {lang}")
        if lang == "en-US":
            copy_asset(data["icon_url"], target / "images/icon.png")
            copy_asset(data["banner_url"], target / "images/featureGraphic.png")
            for i, url in enumerate(data.get("screenshots", []), 1):
                copy_asset(url, target / f"images/phoneScreenshots/{i}.png")
            # Existing metadata may be used independently; avoid removing historical assets.
        elif info.get("banner_url") and info["banner_url"] != data["banner_url"]:
            copy_asset(info["banner_url"], target / "images/featureGraphic.png")
    print(f"Generated {len(entries)} locales; Android source version {name} ({code}).")

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--write-changelog", action="store_true",
                        help="Only generate release changelogs when the manifest and Gradle versions match.")
    args = parser.parse_args()
    data = json.loads((ROOT / "shizu_store.json").read_text(encoding="utf-8"))
    generate(data, args.write_changelog)
    # Keep the reference example synchronized with the public metadata.
    shutil.copyfile(ROOT / "shizu_store.json", ROOT / "doc/shizu_store.json")

if __name__ == "__main__":
    main()
