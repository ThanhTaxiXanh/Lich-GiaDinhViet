# Lock-screen calendar design specification

Derived from `docs/IMG_4805.png` and `docs/IMG_4807.png` (1284 × 2778 mockups) and implemented in
`WallpaperRenderer.kt` (lock screen) and `CalendarCard.kt` (in-app tờ lịch). Both surfaces read the
same `CalendarDateData` from `CalendarDataProvider`; neither computes a date on its own.

## 1. Canvas and safe areas

- Output image: **1080 × 2400** ARGB_8888, portrait.
- **Top safe band (0 – 26 %):** left empty for the system clock, date and status bar. Only the
  parchment background is drawn here.
- **Content band (26 % – 84 %):** all calendar content.
- **Bottom safe band (84 % – 100 %):** empty parchment; the system lock-screen shortcuts (flashlight,
  camera) and the home bar live here. The app never draws them.
- The illustration and the parchment extend edge to edge so the image never looks letterboxed on
  different aspect ratios.

## 2. Visual system

| Token | Value | Use |
| --- | --- | --- |
| Parchment | `paper.jpg` supplied texture; fallback `#D3B98E` | background |
| Vignette | radial, transparent centre → `#35200A` at 33 % alpha at the edges (radius 66 % H, centre 50 % W / 42 % H) | keeps the clock readable, frames the sheet |
| Ink (navy) | `#1E3A5F` | solar day number, weekday, month, verse, tiết khí, giờ tốt, crescent, cloud curls |
| Seal red | `#9F2A1E` | lunar line, brush underline, Can Chi seal, Tết countdown, event countdown, pin |
| Muted brown | `#5E4A33` | lunar year, hoàng đạo label |
| Rule | `#5A4C3A` at 75 % alpha, 2.5 px | dividers |
| Gold | `#E6C469` | moon ornament disc |
| Sticky note | `#F4E3A3` | family-event note |
| Note ink | `#3A2D19` | day note and event titles |
| Seal paper | `#F6E9CB` with 5 px red border | Can Chi seal |

Type: Playfair (regular and italic) for everything; bold headings are drawn as fake bold (fill + stroke of
3.2 % of the text size, 2.6 % in the sticky note, 1.2 % for the semi-bold verse). Fallback is the system
serif family when the asset pack is absent. Nothing uses a modern sans display or a coloured card.

## 3. Layout (fractions of width × height)

| Element | Position | Notes |
| --- | --- | --- |
| Illustration | x 4.5–95.5 %, y 25.8–55.3 % | bundled art is first trimmed of its white ground (content bounding box of non-white pixels, 1.2 % padding), then centre-cropped, **multiplied** over an off-screen copy of the parchment (vignette included) and alpha-faded at the edges (10 % horizontally, 15 % top, 22 % bottom) so the texture shows through — **no white block, no frame** |
| Ornament divider | y 55.65 % | rules 8.3–34.5 % and 62.5–91.7 %; gold moon disc (radius 2.3 % W) at x 48.6 % with a navy crescent at its right and two navy cloud curls on each side |
| Solar day number | centre x 21.1 %, baseline y 66.5 %, size 23.5 % W | auto-shrinks to 36 % W; Playfair bold, ink |
| Weekday | left x 42.4 %, baseline y 60.0 %, 5.2 % W | bold ink |
| "Tháng M năm Y" | same column, baseline y 62.35 %, 3.9 % W | ink |
| "Âm lịch D/M" | same column, baseline y 65.05 %, 5.6 % W | bold red, with a red brush underline at y 66.05 % sweeping under the line |
| "Năm CanChi" | same column, baseline y 67.6 %, 3.4 % W | brown |
| Can Chi seal | x 78.2–89.9 %, y 58.8–66.4 % | two lines (can on top, chi below), red border, red bold text at 3.5 % W, auto-fit |
| "Hoàng đạo" / "Hắc đạo" | under the seal, baseline y 68.15 %, 2.1 % W | italic brown, centred on the seal |
| Divider | y 69.56 % | 8.3–91.7 % |
| Verse | baselines y 72.0 % and 74.15 %, 3.7 % W | italic semi-bold ink, centred, max 82 % W |
| Divider | y 75.5 % | 8.3–91.7 % |
| Sticky note | x 8.3–55.8 %, top y 75.6 %, bottom ≤ 84 % | `#F4E3A3` with a soft drop shadow and a glossy red pin at the top centre; 0.6 % H top padding, 1.9 % H per row, max 3 rows (the day note takes up to 2 lines, events fill the rest); note and event titles at 2.9 % W bold note ink, countdowns at 2.5 % W bold red right-aligned |
| "Tiết <tiết khí>" | centre x 74.5 %, baseline y 78.0 %, 4.1 % W | bold ink |
| "Còn N ngày tới Tết" | baseline y 80.15 %, 4.0 % W | bold red; hidden when not computable; "Hôm nay là Tết" on Tết |
| "Giờ tốt: …" | baselines y 82.3 % and 84.4 %, 2.6 % W | up to 6 hours, three per line |

## 4. Data binding

Every field comes from `CalendarDateData`:

- solar day, month, year, weekday → primary block
- `lunar.day/month/year`, `lunar.canChiDay`, `lunar.canChiYear` → lunar line and seal
- `isHoangDao` → label under the seal
- `solarTerm` → tiết khí
- `goodHours` → giờ tốt
- `daysToTet` → Tết countdown
- `quote` → verse
- `upcomingEvents` → sticky note
- `artwork` → illustration (selector: exact `ngay_<m>_<d>`, then `thang_<m>_<i>`, else deterministic fallback)

## 5. In-app tờ lịch (Today and Month tabs)

Same hierarchy and palette, laid out as a Compose card instead of a canvas:

1. artwork (aspect 1.45, cropped, rounded 14 dp)
2. row: big solar day (serif) · weekday / month / "Âm lịch" / lunar year · red bordered Can Chi seal + hoàng đạo label
3. divider
4. two-line verse (italic serif)
5. divider
6. sticky note with up to three countdowns · right column with tiết khí, Tết countdown, giờ tốt
7. "Hôm nay: …" line when an event occurs that day

The Today tab provides "Toàn màn hình" (full-screen view) and "Ảnh khóa" (render → preview → apply to the
lock screen). The Month tab shows the same card for the selected day.

## 6. Wallpaper behaviour

- Applied to `WallpaperManager.FLAG_LOCK` only, after a preview dialog; the user confirms.
- Automatic refresh is opt-in (Settings). WorkManager runs a daily worker with a 3-hour flex window and
  persists across reboots; a broadcast receiver re-requests an immediate refresh on boot, date change,
  time change and time-zone change. The worker re-checks the opt-in flag and the current date before
  rendering, so a delayed run still draws the correct day.
- The app never draws system UI (clock, date, buttons, status bar) into the bitmap.

## 7. Preview renders and verification checklist

The `.github/workflows/wallpaper-preview.yml` workflow runs `WallpaperPreviewTest`, which renders the
lock-screen image with the real Android graphics stack (Robolectric native graphics) for 29 and 30 Dec
2026 and commits the PNGs to `docs/preview/`, so every change to `WallpaperRenderer.kt` can be compared
with `docs/IMG_4805.png` and `docs/IMG_4807.png` before it ships.

- [x] Layout, colours, type hierarchy and data binding implemented (code review + unit tests on data).
- [x] No stretching: illustration is centre-cropped, never scaled non-uniformly.
- [x] Text auto-fits its column (no overflow on long event titles or hour lists).
- [x] Rendered image compared with the mockups through `docs/preview/wallpaper_2026-12-29.png` and
  `wallpaper_2026-12-30.png`.
- [ ] Rendered image reviewed on a physical Xiaomi/Redmi/POCO Android 13 device — **NOT TESTED**.
- [ ] MIUI clock/notification overlap check — **NOT TESTED**.
