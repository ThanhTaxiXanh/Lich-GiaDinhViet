# Architecture Decision Record 001

**Status:** Native-first initial architecture; review after CI builds.

- Android: Kotlin + Jetpack Compose.
- iOS: SwiftUI.
- IDs: `vn.lich.giadinhviet` on both platforms.
- Android minSdk 26, compile/target 35; iOS deployment target 16.
- Calendar conversion is isolated from UI. Consider Kotlin Multiplatform extraction only after reviewed Vietnamese calendar fixtures are established and passing on multiple years and leap months.
- Android wallpaper uses public WallpaperManager APIs. iOS offers image export/manual setting only; no unsupported automatic-wallpaper claim.

Native-first is selected because wallpaper, widgets and notifications require platform-specific capabilities.
