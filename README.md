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

1. Verify Vietnamese lunar conversion against authoritative test vectors, including leap months and solar terms.
2. Rebuild the lock-screen calendar renderer to match the supplied parchment layout, typography, lunar information, and family countdowns.
3. Add user-controlled wallpaper preview/apply and opt-in daily refresh with WorkManager plus boot/date/time/time-zone handling (implemented in the current Android branch; OEM background restrictions still require device validation).
4. Build the five-tab experience and complete local family-event persistence and reminders.
5. Add Android home-screen widgets and notification controls inside **Cài Đặt**.
6. Run Xiaomi/Redmi/POCO Android 13+ device acceptance tests.

## Wallpaper

Android uses `WallpaperManager`; lock-screen-only support and behavior depend on Android version and OEM. The app must preview the rendered image before applying it and must not use Accessibility overlays or hidden system APIs.

## Automatic lock-screen calendar refresh (Android)

The feature is opt-in and defaults to off. Enable it from Settings. WorkManager performs a periodic refresh and a one-time refresh is requested after boot, date, clock, or time-zone changes. The worker re-checks the opt-in preference before applying the lock-screen image. Xiaomi/Redmi/POCO battery-management policies may delay background work; validate behavior on the target device and explain battery/background settings only if needed.

## iOS (deferred)

The iOS project is retained but not actively developed in this phase. When resumed, iOS will need its own calendar core, persistence, image export, and platform-appropriate user workflow; iOS does not provide a general public API for apps to silently set the lock-screen wallpaper.
