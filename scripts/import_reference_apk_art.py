#!/usr/bin/env python3
"""Import artwork files from a user-supplied reference APK or APK-split ZIP.

Usage:
  python scripts/import_reference_apk_art.py --input /path/to/reference.zip

The script only extracts artwork bytes. It does not grant or assert redistribution
rights. Review the source app's asset licenses and obtain permission before release.
"""
from __future__ import annotations

import argparse
import hashlib
import io
import json
import zipfile
from pathlib import Path

SOURCE_PREFIX = "assets/public/assets/art/"
SUPPORTED = {".jpg", ".jpeg", ".png", ".webp"}


def open_apk(path: Path) -> tuple[zipfile.ZipFile, io.BytesIO | None]:
    outer = zipfile.ZipFile(path)
    names = outer.namelist()
    if "base.apk" in names:
        buffer = io.BytesIO(outer.read("base.apk"))
        return zipfile.ZipFile(buffer), buffer
    # A plain APK is itself a ZIP archive.
    outer.close()
    return zipfile.ZipFile(path), None


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--input", required=True, type=Path, help="Reference APK or APK-split ZIP")
    parser.add_argument("--output", type=Path, default=Path("app/src/main/assets/art"))
    args = parser.parse_args()

    apk, buffer = open_apk(args.input)
    args.output.mkdir(parents=True, exist_ok=True)
    manifest = []
    try:
        for info in apk.infolist():
            if not info.filename.startswith(SOURCE_PREFIX):
                continue
            name = Path(info.filename).name
            if Path(name).suffix.lower() not in SUPPORTED:
                continue
            data = apk.read(info)
            target = args.output / name
            target.write_bytes(data)
            manifest.append({
                "file": name,
                "size_bytes": len(data),
                "sha256": hashlib.sha256(data).hexdigest(),
                "source_path": info.filename,
            })
    finally:
        apk.close()
        if buffer is not None:
            buffer.close()

    manifest.sort(key=lambda item: item["file"])
    (args.output / "manifest.json").write_text(
        json.dumps(manifest, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    (args.output / "ASSET_PROVENANCE.md").write_text(
        "# Artwork provenance and release gate\n\n"
        "Artwork was extracted from a reference APK supplied for this project. "
        "The copyright owner and redistribution license have not been independently verified. "
        "These files are for private development evaluation only until the project owner "
        "confirms the rights or replaces them with licensed/original artwork.\n",
        encoding="utf-8",
    )
    print(f"Imported {len(manifest)} artwork files into {args.output}")
    print("Do not ship these files until redistribution rights are confirmed.")


if __name__ == "__main__":
    main()
