#!/usr/bin/env python3
"""Import the supplied calendar artwork archive into Android app assets.

Usage:
  python scripts/import_calendar_assets.py assets.zip
"""
from __future__ import annotations

import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DEST = ROOT / "app" / "src" / "main" / "assets"
ALLOWED_PREFIXES = ("assets/art/", "assets/fonts/", "assets/icons/")
ALLOWED_FILES = {"assets/paper.jpg"}


def main() -> int:
    archive = Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / "assets.zip"
    if not archive.is_file():
        print(f"Asset archive not found: {archive}", file=sys.stderr)
        return 2

    copied = 0
    with zipfile.ZipFile(archive) as bundle:
        for item in bundle.infolist():
            name = item.filename
            if item.is_dir() or name.startswith("__MACOSX/") or "/._" in name:
                continue
            if name not in ALLOWED_FILES and not name.startswith(ALLOWED_PREFIXES):
                continue
            relative = Path(name).relative_to("assets")
            target = DEST / relative
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(bundle.read(item))
            copied += 1

    art_count = len(list((DEST / "art").glob("*.jpg"))) if (DEST / "art").exists() else 0
    if art_count < 300:
        print(f"Imported {copied} files but found only {art_count} artwork images.", file=sys.stderr)
        return 1
    print(f"Imported {copied} files, including {art_count} artwork images, into {DEST}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
