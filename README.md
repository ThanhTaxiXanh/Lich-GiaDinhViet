# Lịch - Gia Đình Việt

- Android applicationId: `vn.lich.giadinhviet`
- iOS bundle identifier: `vn.lich.giadinhviet`
- Android: Kotlin + Jetpack Compose, minSdk 26, targetSdk 35
- iOS: SwiftUI, deployment target iOS 16

Đúng 5 tab: **Hôm Nay · Lịch Tháng · Sự Kiện · Văn Khấn · Cài Đặt**. Tiện ích nằm trong tab Cài Đặt, không có tab thứ sáu.

## Android
Dùng JDK 17 và Gradle 8.9:
```bash
gradle testDebugUnitTest
gradle lintDebug
gradle assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`.

## iOS
Mở `ios/LichGiaDinhViet.xcodeproj` bằng Xcode hoặc chạy iOS CI trên macOS.

## Wallpaper
Android dùng WallpaperManager; kết quả phụ thuộc phiên bản Android và OEM. iOS không có API công khai chung để app tự đổi wallpaper màn hình khóa; app chỉ tạo/lưu ảnh cho người dùng đặt thủ công.
