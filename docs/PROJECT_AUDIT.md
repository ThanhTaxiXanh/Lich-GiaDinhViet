# Project audit — Lịch - Gia Đình Việt (Android)

- Repository: `ThanhTaxiXanh/Lich-GiaDinhViet`
- Branch audited: `build/initial-app-foundation`
- Commit audited: `0276568` ("Add supplied assets.zip archive at repository root")
- Audit date: 2026-12-29 (device clock)
- CI state at audit time: **PASS** (2 checks, job `162244196969` — unit tests, lint, debug APK)

## 1. What the repository contains

| Area | Files | Verdict |
| --- | --- | --- |
| Android app (Kotlin + Compose) | `app/src/main/java/vn/lich/giadinhviet/*` | Compiles, unit tests pass |
| Lunar calendar core | `VietnameseLunarCalendar.kt` | Solar → lunar correct (verified vectors), no lunar → solar |
| Wallpaper | `WallpaperRenderer.kt`, `CalendarWallpaperWorker.kt` | Prototype; layout does not follow the reference design |
| Artwork selection | `CalendarArtworkSelector.kt` | Working, tested (`ngay_<m>_<d>` / `thang_<m>_<i>`) |
| Event store | `CalendarModels.kt` | SharedPreferences JSON; add-only; no type, no lunar, no recurrence, no edit/delete |
| UI | `MainActivity.kt` (single file, 379 lines) | 5 tabs present; Today/Month/Settings are placeholders; Prayers has no content |
| Tests | `VietnameseLunarCalendarTest`, `CalendarArtworkSelectorTest` | 7 tests, all passing |
| CI | `.github/workflows/android-ci.yml` | Imports `assets.zip`, runs unit tests, lint, `assembleDebug`, uploads APK + reports + sha256 |
| iOS shell | `ios/` | Retained, CI paused (`ios-ci.yml` disabled by design) |
| Docs | `docs/*.md`, reference images, demo video, `docs/assets.zip` | Partial; audit documents were missing |

`assets.zip` is tracked at the repository root in commit `0276568`; in the working tree it
has been moved to `docs/assets.zip` (uncommitted). The workflow imports it from the root
when present, which is why the last CI run had the full artwork pack available.

## 2. Gaps found against the product requirements

Priority scale from the master brief: P0 (required to work), P1 (important), P2 (later).

**P0**

- No lunar → solar conversion, so lunar family events (ngày giỗ) cannot be resolved per year.
- No single calendar data provider: the wallpaper and the in-app card each computed their own data.
- The lock-screen wallpaper did not follow the supplied reference layout (no illustration blend, no
  two-column solar/lunar block, no Can Chi seal, no sticky-note events, no tiết khí / giờ tốt / Tết countdown).
- Events: no edit, delete, type, lunar date, yearly recurrence, search or filter.
- The Today tab had no calendar card (only a day counter and a placeholder card).

**P1**

- No event reminders (notification channel, permission flow, deduplication).
- No tiết khí, giờ hoàng đạo, hoàng đạo/hắc đạo label or Tết countdown.
- Văn khấn has category names only, no text.
- Settings utilities are labelled cards without behaviour.

**P2 / out of scope**

- Home-screen widgets, backup/restore, Am ↔ Dương utility screens, iOS feature parity.

## 3. Work done in this pass

- **Calendar engine**: added `toSolar`, `jdToDate`, day can/chi indexes and solar longitude;
  new `VietnameseAlmanac` (tiết khí, Trực/hoàng đạo, giờ hoàng đạo, Tết countdown);
  new `CalendarDataProvider` + `CalendarDateData` as the single data source for every calendar surface.
- **Lock-screen renderer** rebuilt against `docs/LOCKSCREEN_DESIGN_SPEC.md`, sharing the same data,
  blending the artwork into the parchment, keeping the top band free for the system clock and the
  bottom band free for the system lock-screen controls.
- **In-app tờ lịch card** (`CalendarCard`) with full-screen view, artwork, lunar block, Can Chi seal,
  quote, sticky-note event countdowns, tiết khí, Tết countdown, giờ tốt.
- **Events**: typed events (sinh nhật, ngày giỗ, ngày cưới, kỷ niệm, ngày lễ, khác), solar or lunar dates,
  yearly recurrence with correct lunar-per-year resolution, reminder lead days, notes; add/edit/delete,
  search, type filter, sorting by next occurrence; JSON schema stays backward compatible with v0.1.
- **Reminders**: opt-in daily WorkManager check, notification channel, Android 13 permission request,
  one notification per event occurrence (deduplicated), reboot-safe because the work is periodic and persisted.
- **Tests**: 40+ assertions added covering lunar/solar round trips over 2015–2040, Tết vectors,
  leap months (2023 month 2, 2025 month 6), Can Chi, tiết khí, giờ hoàng đạo, Tết countdown, event
  recurrence (solar, lunar, leap-day, one-off) and JSON codec backward compatibility.

## 4. Risks and known limits

- Artwork provenance (extracted reference images) still requires a rights decision before a commercial release
  (see `docs/asset-inventory.md`).
- The design reference is an iOS lock-screen mockup; the Android renderer reproduces its layout, font hierarchy
  and colour direction, but Android lock-screen clock/notification geometry differs per OEM (Xiaomi/MIUI).
  Device verification on Android 13 is still required.
- The artwork pack is now committed under `app/src/main/assets/` (372 JPEGs, 3 typefaces, `paper.jpg`),
  so the release APK no longer depends on a CI import step; rotation/downsizing is handled at decode time.
- Hoàng đạo/hắc đạo follows the 12 Trực cycle; almanacs using another school may differ on individual days.
- The demo video `docs/DemoGiaoDienj.mp4` could not be decoded with the tools available in this chat
  (no video player) — it is marked **NOT TESTED** in `docs/REFERENCE_ANALYSIS.md`.
