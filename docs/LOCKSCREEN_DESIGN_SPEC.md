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
| Warm wash | `#E7C27D` at 9 % alpha over the paper | unifies the texture |
| Vignette | radial, transparent centre → `#33200C` at 30 % alpha at the edges (radius 62 % H, centre 50 % W / 44 % H) | keeps the clock readable, frames the sheet |
| Ink (navy) | `#1E3A5F` | solar day number, weekday, month, verse, tiết khí, giờ tốt, crescent |
| Seal red | `#9F2A1E` | lunar line, Can Chi seal, Tết countdown, event countdown, pin |
| Muted brown | `#5E4A33` | lunar year, hoàng đạo label, note text |
| Rule | `#6A5439` at 2.5 px | dividers |
| Gold | `#E6C469` | moon ornament disc |
| Sticky note | `#F3E1A4` | family-event note |
| Seal paper | `#F0E4C6` with 5 px red border | Can Chi seal |

Type: Playfair (regular and italic) for everything; bold headings are drawn as fake bold (fill + stroke of
3.2 % of the text size). Fallback is the system serif family when the asset pack is absent. Nothing uses a
modern sans display or a coloured card.

## 3. Layout (fractions of width × height)

| Element | Position | Notes |
| --- | --- | --- |
| Illustration | x 5.5–94.5 %, y 27.2–52.8 % | centre-cropped (aspect preserved), composited in **multiply** over the parchment so the paper texture shows through, then alpha-faded at the edges (18 % horizontally, 15 % vertically) — **no white frame** |
| Ornament divider | y 55.2 % | rule 8.3–35.2 % and 59.8–91.5 %; gold moon disc (3 % W) at x 47.5 % with a navy crescent and two navy cloud curls |
| Solar day number | centre x 21.2 %, baseline y 65.7 %, size 23.5 % W | auto-shrinks to 36 % W; Playfair bold, ink |
| Weekday | left x 42.2 %, baseline y 60.4 %, 5.8 % W | bold ink |
| "Tháng M năm Y" | same column, baseline y 62.9 %, 3.8 % W | ink |
| "Âm lịch D/M" | same column, baseline y 65.4 %, 4.2 % W | bold red |
| "Năm CanChi" | same column, baseline y 67.8 %, 3.0 % W | brown |
| Can Chi seal | x 76.6–90.6 %, y 59.4–66.0 % | two lines (can on top, chi below), red border, red bold text at 3.0 % W |
| "Hoàng đạo" / "Hắc đạo" | under the seal, baseline y 68.6 %, 2.3 % W | italic brown, centred on the seal |
| Divider | y 69.4 % | 8.3–91.5 % |
| Verse | baselines y 71.6 % and 73.9 %, 3.6 % W | italic, centred, max 82 % W |
| Divider | y 75.2 % | 8.3–91.5 % |
| Sticky note | x 8.3–58.0 %, top y 75.7 %, bottom ≤ 84.2 % | `#F3E1A4` with a soft drop shadow and a red pin at the top centre; 1.4 % H top padding, 2.2 % H per row, max 3 rows (the day note takes up to 2 lines, events fill the rest); note and event titles in bold brown, countdowns in bold red right-aligned |
| "Tiết <tiết khí>" | centre x 79 %, baseline y 77.6 %, 3.4 % W | bold ink |
| "Còn N ngày tới Tết" | baseline y 79.9 %, 3.4 % W | bold red; hidden when not computable; "Hôm nay là Tết" on Tết |
| "Giờ tốt: …" | baselines y 82.1 % and 84.0 %, 2.5 % W | up to 6 hours, three per line |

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

## 7. Verification checklist

- [x] Layout, colours, type hierarchy and data binding implemented (code review + unit tests on data).
- [x] No stretching: illustration is centre-cropped, never scaled non-uniformly.
- [x] Text auto-fits its column (no overflow on long event titles or hour lists).
- [ ] Rendered image reviewed on a physical Xiaomi/Redmi/POCO Android 13 device — **NOT TESTED**.
- [ ] MIUI clock/notification overlap check — **NOT TESTED**.
