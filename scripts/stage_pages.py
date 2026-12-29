#!/usr/bin/env python3
"""Build the public website using a strict allowlist; never publish Android source or credentials."""
import argparse
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ROOT_FILES = (
    "index.html", "contact.html", "privacy.html", "terms.html",
    "style.css", "script.js", "site-ui.css", "theme.js", "readme-banner.svg", "announcement.json",
    "shizu_store.json", "CNAME", ".nojekyll", "LICENSE", "README.md", "README.ar.md", "SECURITY.md",
)
DOC_FILES = ("index.html", "builder.html", "app.js", "style.css", "schema.json",
             "shizu_store.json", "README.md", "builder-validation.js")
ASSET_TYPES = {".png", ".jpg", ".jpeg", ".webp", ".svg", ".ico"}

def stage(destination):
    destination = Path(destination).resolve()
    if destination.exists():
        raise ValueError("Destination must not exist (use a fresh staging directory)")
    destination.mkdir(parents=True)
    def copy(relative):
        source = ROOT / relative
        if not source.is_file() or source.is_symlink():
            raise ValueError(f"Missing or unsafe website file: {relative}")
        target = destination / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(source, target)
    for name in ROOT_FILES:
        copy(Path(name))
    for name in DOC_FILES:
        copy(Path("doc") / name)
    for directory, allowed in [("assets", ASSET_TYPES), ("doc/assets", ASSET_TYPES), ("doc/local", {".json"})]:
        for path in sorted((ROOT / directory).rglob("*")):
            if path.is_file() and path.suffix.lower() in allowed:
                copy(path.relative_to(ROOT))
    print(f"Public site staged: {sum(p.is_file() for p in destination.rglob('*'))} approved files")

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("destination")
    stage(parser.parse_args().destination)
