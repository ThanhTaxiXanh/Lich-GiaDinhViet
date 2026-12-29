# Asset inventory — supplied assets.zip and reference APK

## Original design asset archive
The original design archive was inventoried as:
- 392 non-metadata files, approximately 54.96 MB uncompressed.
- 373 JPEG, 10 PNG, 3 TTF, 2 M4A, 1 WAV and 2 text/license files.
- Includes paper background, illustration collection, utility icons, Be Vietnam Pro and Playfair fonts, OFL license texts and sound effects.

That archive has not yet been copied into this repository. When supplied as `assets.zip` at the repository root, Android CI imports its `assets/art/`, `assets/fonts/` and `assets/paper.jpg` entries.

## Reference APK archive inspected on 2026-12-29
The separately supplied APK-split ZIP contains a `base.apk` with **90 JPEG artwork files** under `assets/public/assets/art/`. The images cover seasonal, Vietnamese landscape, folk-art, festival, plant and worship themes. No TTF/OTF fonts were found in this APK.

The Android renderer uses `CalendarArtworkSelector` to choose a deterministic seasonal image from files present in `app/src/main/assets/art/`. When the APK-split archive is added to the repository root as `reference-apk.zip`, Android CI imports the 90 images using:

```bash
python3 scripts/import_reference_apk_art.py --input reference-apk.zip
```

The script writes a SHA-256 manifest and provenance notice.

## Copyright and distribution gate
The images were extracted from a reference application. Their copyright owner and redistribution rights have not been independently verified. Treat them as private development references only. Do not publish, distribute or ship them in a production APK until permission is confirmed or the assets are replaced with original/licensed artwork.

## Committed asset pack (current state)

The design archive is now committed under `app/src/main/assets/`, imported from `docs/assets.zip`
by `scripts/import_calendar_assets.py`:

| Asset | Count | Location | Used by |
| --- | --- | --- | --- |
| Daily illustrations `ngay_<month>_<day>.jpg` | 296 | `assets/art/` | `CalendarArtworkSelector` (exact day first) |
| Month fallbacks `thang_<month>_<index>.jpg` | 48 | `assets/art/` | `CalendarArtworkSelector` (month fallback) |
| Occasion illustrations (`tet_*`, `trung_thu_*`, `ram_*`, `vu_lan`, `ong_tao`, …) | 28 | `assets/art/` | deterministic fallback pool |
| Paper texture | 1 | `assets/paper.jpg` | background of the lock-screen image |
| Typefaces + licence texts | 3 + 2 | `assets/fonts/` | Playfair (regular/italic), Be Vietnam Pro Bold; OFL texts retained |
| Utility icons | 9 | `assets/icons/` | reserved for the Settings utilities (not shown yet) |

Unused today: the nine utility icons; no duplicate artwork filenames were found. The archive's
`.DS_Store` / `__MACOSX` entries were skipped by the importer.

## Validation checklist
- Confirm image count and SHA-256 manifest.
- Visually inspect representative images on the 1080×2400 wallpaper canvas.
- Check memory use and decode performance on Android 13 devices.
- Confirm all text remains legible over bright and dark artwork.
- Verify redistribution rights and retain applicable license notices.
