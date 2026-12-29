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
| Parchment | `paper.jpg` supplied texture; fallback `#D8C2A0` | background |
| Vignette | `#A08560` at 20 % alpha, top and bottom | depth, keeps the clock readable |
| Ink (navy) | `#17324E` | solar day number, weekday, month, verse, hours |
| Seal red | `#9F2B21` | lunar line, Can Chi seal, Tết countdown, event countdown, pin |
| Muted brown | `#6B563E` | lunar year, hoàng đạo label |
| Rule | `#8A6E4A` at 2.5 px | dividers |
| Sticky note | `#F2E3B6` | family-event note |
| Seal paper | `#EADFC6` with 5 px red border | Can Chi seal |

Type: Playfair (regular/italic) for display and verse, Be Vietnam Pro Bold for labels; fallback to the
system serif families when the asset pack is absent. Nothing uses a modern sans display or a coloured card.

## 3. Layout (fractions of width × height)

| Element | Position | Notes |
| --- | --- | --- |
| Illustration | x 5–95 %, y 26.8–53.0 % | centre-cropped (aspect preserved); the white ground of the bundled illustrations is turned transparent by a brightness-derived alpha matrix, then all four edges are alpha-faded (14 % horizontally, 12 % vertically) so the drawing dissolves into the paper — **no white frame** |
| Ornament divider | y 55.2 % | rule 8–40 % and 60–92 %, crescent moon + two cloud curls at centre |
| Solar day number | centre x 21 %, baseline y 66.2 %, size 18.5 % W | auto-shrinks to 34 % W; Playfair bold, ink |
| Weekday | centre x 54.5 %, baseline y 60.6 %, 3.7 % W | bold ink |
| "Tháng M năm Y" | same column, y 62.8 %, 2.6 % W | ink |
| "Âm lịch D/M" | same column, y 65.2 %, 3.7 % W | bold red |
| "Năm CanChi" | same column, y 67.4 %, 2.5 % W | muted |
| Can Chi seal | x 75.5–92.5 %, y 58.3–65.5 % | two lines (can on top, chi below), red border, red bold text, auto-fit |
| "Hoàng đạo" / "Hắc đạo" | under the seal, y 67.8 %, 2.2 % W | italic muted |
| Divider | y 68.2 % | 10–90 % |
| Verse | y 70.4 % and 72.7 %, 3.3 % W | italic, centred, max 80 % W |
| Divider | y 74.4 % | 6–94 % |
| Sticky note | x 7–54.5 %, top y 75.2 % | height = 2.0 % H + 2.35 % H per row (max 3 rows); red pin at top centre; event title (bold ink, ellipsized) left, countdown (bold red, right-aligned) |
| "Tiết <tiết khí>" | centre x 79 %, y 77.2 %, 2.6 % W | bold ink |
| "Còn N ngày tới Tết" | y 79.5 %, 2.6 % W | bold red; hidden when not computable; "Hôm nay là Tết" on Tết |
| "Giờ tốt: …" | y 81.8 % and 83.6 %, 2.05 % W | up to 6 hours, three per line |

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
