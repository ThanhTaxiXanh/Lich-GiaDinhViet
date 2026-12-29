# Implementation roadmap

Scope rule: P0 (required) → P1 (important) → P2 (later). No tab is added, removed or renamed:
**Hôm Nay · Lịch Tháng · Sự Kiện · Văn Khấn · Cài Đặt**.

| Phase | Content | Acceptance criteria | Status |
| --- | --- | --- | --- |
| 1. Audit & foundation | Repository audit, dependency check, CI check, build | Build + unit tests + lint green on CI; nothing broken | **DONE** (CI PASS on `0276568`, audit in `docs/PROJECT_AUDIT.md`) |
| 2. Calendar engine | Lunar ↔ solar, Can Chi, leap months, tiết khí, hoàng đạo, giờ hoàng đạo, Tết countdown, unified `CalendarDataProvider` | Independent test vectors pass; every surface reads one engine | **DONE** (see `docs/LUNAR_CALENDAR_VALIDATION.md`) |
| 3. Tờ lịch rebuild | Spec from reference images, in-app card + full-screen view, shared data with the wallpaper | Card and wallpaper show identical data; layout matches `docs/LOCKSCREEN_DESIGN_SPEC.md`; no stretched artwork | **CODE DONE**; device visual check pending |
| 4. Lock-screen wallpaper | Render, preview, apply, opt-in daily refresh, boot/date/time/time-zone handling | Image applied to lock screen and reflects today's date; refresh recovers when the app is reopened | **CODE DONE**; Xiaomi/Android 13 verification pending |
| 5. Five tabs | Today, Month, Events, Prayers, Settings complete | Main flows work, data persists, no crash | **CODE DONE**: all five tabs built; prayer texts need a native-speaker proofread |
| 6. Events & reminders | Moon/solar events, yearly recurrence, edit/delete, search/filter, reminders | No data loss, no wrong-day reminder, no duplicate notification | **CODE DONE**; notification timing on device pending |
| 7. QA | Unit, UI, integration tests, lint, APK inspection | No open P0/P1 defects | **PARTIAL**: unit tests extensive; UI/instrumented tests pending |
| 8. Android release | versionCode/versionName, permissions, icon, applicationId, signing, APK/AAB, release notes | Signed release artifact with checksum | **NOT STARTED** (debug APK only; signing config to be decided by owner) |
| 9. iOS | SwiftUI parity | Started only after Android acceptance | **NOT STARTED** (shell retained, CI paused) |

## Remaining P0/P1 work (ordered)

1. ~~**Văn khấn content**~~ — done: eight categories with texts, source notes and regional variants.
2. ~~**Settings utilities**~~ — done: Âm ↔ Dương converter, date distance, Can Chi lookup.
3. ~~**Widgets**~~ — done: home-screen calendar widget with on/off, add button and instructions in Settings.
4. ~~**Backup / restore**~~ — done: export/import the family event file with overwrite confirmation.
5. ~~**Good-day lookup**~~ — done: "Tra cứu ngày tốt" tool built on the shared Trực and giờ hoàng đạo rules.
6. **Instrumented tests** — navigation across the 5 tabs, event CRUD, wallpaper application.
7. **Device acceptance** — Xiaomi/Redmi/POCO Android 13: wallpaper apply, daily refresh after reboot,
   notification permission, event persistence, widget on the launcher.
8. **Asset rights** — confirm redistribution rights for the artwork in `assets.zip`.
9. **Release package** — signing config, versionCode policy, AAB, release notes.
