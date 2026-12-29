# Implementation status

- Repository: ThanhTaxiXanh/Lich-GiaDinhViet
- Working branch: build/initial-app-foundation
- IDs: vn.lich.giadinhviet
- Version: 0.2.0 (versionCode 2)

## Delivered

- Android Compose app with the fixed five tabs (Hôm Nay · Lịch Tháng · Sự Kiện · Văn Khấn · Cài Đặt).
- Vietnamese lunar calendar engine: solar ↔ lunar, Can Chi, leap months, tiết khí, hoàng đạo, giờ hoàng đạo,
  Tết countdown, one `CalendarDataProvider` used by every calendar surface.
- In-app tờ lịch card + full-screen view (Today and Month tabs).
- Lock-screen calendar image built to `docs/LOCKSCREEN_DESIGN_SPEC.md`, with preview and apply.
- Opt-in automatic daily lock-screen refresh (WorkManager + boot/date/time/time-zone handling).
- Family events: types, solar or lunar dates, yearly recurrence, reminder lead days, notes,
  add/edit/delete, search, filter, sorting, local JSON storage (backward compatible with v0.1 data).
- Opt-in event reminders with Android 13 notification permission flow and per-occurrence deduplication.
- Unit tests for the calendar engine, almanac values, data provider, event recurrence and storage codec.
- Documentation: project audit, reference analysis, lock-screen design spec, lunar validation, roadmap.

## Not verified / pending

- CI result for this change set (see the workflow run for the pushed commit).
- Physical Xiaomi/Redmi/POCO Android 13 checks: wallpaper apply, MIUI background restrictions,
  automatic refresh after reboot, notification delivery, overall visual match of the lock-screen image.
- Rendering of `paper.jpg`, artwork and fonts is exercised with the asset pack committed under
  `app/src/main/assets/` (372 JPEG illustrations, 3 typefaces, paper texture); no artwork is fetched at runtime.
- In-app interface tests (Compose UI) and instrumented tests are not written yet.
- Prayer texts are now bundled with source notes and regional variants; the outline of each category
  still needs a native-speaker proofread before release.
- Settings utilities now working: solar ↔ lunar conversion with the numeric keypad, day distance between
  two dates, and Can Chi lookup for a date and for a birth year, all through the same calendar engine.
- Home-screen calendar widget (appwidget) showing solar date, lunar date, Can Chi and the nearest family
  event; refreshed by the system periodically (30 min) and immediately on date, time, time-zone, boot and
  event changes; on/off switch, one-tap add and manual instructions live in the Settings tab.
- Backup and restore of the family-event book through the system file picker (JSON file with format and
  version header): import asks before overwriting and leaves existing events untouched when the file is
  invalid. Reached from the "Sao lưu và quyền riêng tư" card in the Settings tab.
- Settings utilities still to build: "Tra cứu ngày tốt", "Lịch đỏ và ngày lễ", "Mốc kỷ niệm gia đình".
- Release signing remains for a later phase.
- `docs/DemoGiaoDienj.mp4` has not been analysed (no video tool in this environment).
- iOS shell retained, iOS CI paused.
