# Lịch - Gia Đình Việt

- Android applicationId: `vn.lich.giadinhviet`
- Android: Kotlin + Jetpack Compose, minSdk 26, targetSdk 35
- Android is the active development and release target.
- iOS source is retained for later; automatic iOS CI is paused until Android reaches the agreed acceptance criteria.

Đúng 5 tab: **Hôm Nay · Lịch Tháng · Sự Kiện · Văn Khấn · Cài Đặt**. Tiện ích nằm trong tab Cài Đặt, không có tab thứ sáu.

## Android build

Dùng JDK 17 và Gradle 8.9:

```bash
gradle testDebugUnitTest
gradle lintDebug
gradle assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Android-first roadmap

1. Vietnamese lunar conversion verified against reference vectors, including leap months, solar terms, hoàng đạo/giờ hoàng đạo and the day-29 rule for a 30th lunar day in a short month (see `docs/LUNAR_CALENDAR_VALIDATION.md`).
2. Lock-screen calendar renderer rebuilt to the supplied parchment layout, typography, lunar information and family countdowns (`docs/LOCKSCREEN_DESIGN_SPEC.md`).
3. Lock-screen wallpaper preview/apply and opt-in daily refresh with WorkManager plus boot/date/time/time-zone handling (OEM background restrictions still require device validation).
4. Five-tab experience: Today and Month show the shared tờ lịch card, Events manage typed/lunar/repeating family events with photos and text sharing, Prayers hold the written văn khấn library, Settings holds wallpaper, reminder and utility controls.
5. Event reminders: opt-in daily check with a chosen time of day, multiple milestones per event, Rằm/mùng Một reminders, Android 13 notification permission, one notification per occurrence and milestone, and catch-up when the app is reopened.
6. Utilities delivered: Âm ↔ Dương conversion, day distance, Can Chi lookup, good-day lookup, holiday calendar, home-screen widget, backup/restore of the event book, per-day illustration, day notes and calendar image sharing.
7. Next: device acceptance on Xiaomi/Redmi/POCO Android 13, instrumented tests, asset rights check and the signed release package.

## Documentation

- `docs/PROJECT_AUDIT.md` — repository audit and gap list
- `docs/REFERENCE_ANALYSIS.md` — analysis of the supplied reference images
- `docs/LOCKSCREEN_DESIGN_SPEC.md` — lock-screen and tờ lịch design specification
- `docs/LUNAR_CALENDAR_VALIDATION.md` — lunar engine validation vectors and limits
- `docs/IMPLEMENTATION_ROADMAP.md` — phased plan with acceptance criteria
- `docs/implementation-status.md` — current status, verified and pending items

## Wallpaper

Android uses `WallpaperManager`; lock-screen-only support and behavior depend on Android version and OEM. The app must preview the rendered image before applying it and must not use Accessibility overlays or hidden system APIs.

## Automatic lock-screen calendar refresh (Android)

The feature is opt-in and defaults to off. Enable it from Settings. WorkManager performs a periodic refresh and a one-time refresh is requested after boot, date, clock, or time-zone changes. The worker re-checks the opt-in preference before applying the lock-screen image. Xiaomi/Redmi/POCO battery-management policies may delay background work; validate behavior on the target device and explain battery/background settings only if needed.

## iOS (deferred)

The iOS project is retained but not actively developed in this phase. When resumed, iOS will need its own calendar core, persistence, image export, and platform-appropriate user workflow; iOS does not provide a general public API for apps to silently set the lock-screen wallpaper.
