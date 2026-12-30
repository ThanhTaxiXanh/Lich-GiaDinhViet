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
- Prayer library: eight categories with full texts, source notes and regional variants; detail screen with
  font size, copy, share and favourite; search by name and content.
- Settings utilities: solar ↔ lunar conversion with the numeric keypad (including leap month), day distance
  between two dates, Can Chi lookup for a date and for a birth year.
- Home-screen calendar widget showing solar date, lunar date, Can Chi and the nearest family event;
  refreshed by the system periodically (30 min) and immediately on date, time, time-zone, boot and event
  changes; on/off switch, one-tap add and manual instructions live in the Settings tab.
- Backup and restore of the family-event book through the system file picker (JSON file with format and
  version header): import asks before overwriting and leaves existing events untouched when the file is
  invalid. Reached from the "Sao lưu và quyền riêng tư" card in the Settings tab.
- Share the calendar card of the viewed day (Today tab and the selected day in the Month tab) as a
  1080×2400 PNG rendered from the same data as the lock-screen image, with a preview dialog before the
  Android share sheet opens (image shared through a FileProvider cache URI, no storage permission needed).
- Per-day illustration override: the "Đổi ảnh" button on the tờ lịch in the Today tab opens the "Ảnh minh
  họa của ngày" screen (three-column grid of bundled artwork with the current one in a red frame, a
  "Chọn ảnh trong máy" card using the system picker, and "Dùng ảnh này" / "Trả về ảnh mặc định" buttons).
  The chosen picture is stored locally per day and used by the in-app card (Today and Month), the
  lock-screen image and the shared image; pictures from the device are downscaled by powers of two so
  their proportions stay unchanged and are centre-cropped when drawn.
- "Lịch đỏ và ngày lễ" screen in Settings: year selector with left/right arrows and one card per month
  listing solar holidays (Tết Dương lịch, 30/4, 1/5, 2/9, 20/11, …) and lunar observances (Tết Nguyên Đán,
  Rằm tháng Giêng, Giỗ Tổ Hùng Vương 10/3, Phật Đản, Tết Đoan Ngọ, Vu lan, Trung thu, Ông Táo 23/12) with
  the solar day, the lunar date computed by the shared engine and the holiday name; tapping a line opens
  that day's tờ lịch in the Month tab.
- Event reminders at several milestones per event: the add/edit dialog offers selectable milestones
  ("Đúng ngày", "Trước 1/3/7/14/30 ngày", plus any milestone an older event carried); the daily check sends
  at most one notification per event, occurrence and milestone, for solar and lunar events and yearly
  repeats alike. Events saved by older versions keep their single reminder day (on the day itself by
  default), and the checkbox-free migration leaves the rest of their data untouched.
- Family note per day: a short note (up to 300 characters) saved locally for a solar day, shown as a pinned
  paper note on the tờ lịch in the Today and Month tabs and inside the sticky note of the lock-screen image
  and the shared image; the note area is hidden on days without a note, and the dialog opens from the note
  card or from the "Ghi chú" buttons of those tabs.
- Rằm and mùng Một reminders: an off-by-default switch in Settings posts one notification on the 15th and
  the 1st lunar day of every month, with the lunar date and the solar term of the day, using the same daily
  worker and the same no-duplicate key per day; turning it on asks for the notification permission.
- Photos attached to family events: pictures picked from the device are scaled down by powers of two so
  their proportions stay intact, kept in a folder per event inside the app, shown as a thumbnail strip on
  the event card in the Events tab and inside the add/edit dialog, opened larger on tap with a delete
  button, and removed together with the event when the event is deleted.
- Reminder time of day: a "Giờ nhắc trong ngày" card in Settings opens a 24-hour picker (07:00 by default).
  The daily check defers itself to that hour when it wakes up earlier, then sends the day's event and
  Rằm/mùng Một reminders in one pass; changing the time reschedules immediately, and every return to the
  app runs the check again so a reminder missed while the phone was off is caught up for that day.
- Lunar day-30 observances: a giỗ on the 30th lunar day is kept on the 29th (the last day of the month)
  in years where that lunar month has only 29 days, both for the countdown, the daily marker and reminders.
- Tiết khí now changes on the day the sun enters the term, as printed almanacs show it, instead of one day
  later: the term of a date is decided from the longitude at local midnight at both ends of that date.
- "Tra cứu ngày tốt" tool in Settings: enter a solar date to read its lunar date, Can Chi, Trực, hoàng đạo
  or hắc đạo, tiết khí and giờ hoàng đạo, plus a short list of the next hoàng đạo days. It is built on the
  same Trực and giờ hoàng đạo rules as the tờ lịch, so the tool and the calendar never disagree.
- The "Mốc kỷ niệm gia đình" card now opens the Events tab instead of doing nothing.
- Responsiveness and freshness pass: the app rolls "today" over at midnight (and after returning to the app
  the next day) instead of keeping the launch date; the lock-screen and shared calendar images are rendered
  off the main thread with a progress indicator and an error fallback; artwork, thumbnail and event-photo
  decoding runs on a background dispatcher so scrolling and opening the calendar no longer blocks the UI.
- Sharing one event as text from the event card and the edit dialog (name, type, solar and lunar dates,
  countdown and note) through the Android share sheet.
- Photo edit sessions now clean up after themselves: pictures added then cancelled are removed from the
  app files, and pictures removed by the user are deleted only when the change is saved.
- The Events tab now uses the app's rolling "today" (passed down from the main screen) instead of the day
  the tab was first opened, so its countdown, ordering and shared text stay right on an app left open past
  midnight; the main screen also listens for the system date, time and time-zone broadcasts and recomputes
  today when the device clock changes while the app is open.
- Lunar day-30 events can be created and edited in a year whose month is short: the stored anchor is taken
  from the nearest lunar year whose that month has 30 days, the editor explains this, and the anniversary
  keeps its 30th lunar day with the day-29 rule for short months.
- Picked pictures (per-day illustration and event photos) are decoded and re-encoded on a background
  dispatcher with an "Đang đọc ảnh…" note instead of on the UI thread, and the shared calendar PNG is
  compressed and written off the main thread with a ClipData grant on the share intent.
- Lock-screen image rebuilt from the approved mockups (`docs/IMG_4805.png`, `docs/IMG_4807.png`),
  iterated against rendered previews: all-Playfair type with drawn bold, bundled artwork auto-trimmed of
  its white ground and multiplied into the parchment with soft feathered edges (no white block or frame),
  cloud-and-moon ornament, left-aligned day block with the red Can Chi seal and the red brush underline
  under the lunar line, and the sticky note, verse and almanac column at the sizes of the mockup (see
  `docs/LOCKSCREEN_DESIGN_SPEC.md`).
- Wallpaper preview pipeline: `WallpaperPreviewTest` renders the lock-screen image with the real Android
  graphics stack under Robolectric, and `.github/workflows/wallpaper-preview.yml` commits the PNGs to
  `docs/preview/` on every change to `WallpaperRenderer.kt` so the result can be compared with the mockups
  before building the APK. The render test is excluded from the main CI test job (it downloads a large
  Robolectric runtime) and the preview workflow retries once when Maven Central rate-limits.
- Material theme mapped onto the parchment palette (ink primary, seal-red tertiary, paper/card surfaces,
  outline in gold-brown) and serif display/headline type, so switches, dialogs, text fields, chips, the
  navigation bar and the progress bar use the same colours as the tờ lịch instead of the default purple.
- "Cỡ chữ" setting at the top of the Settings tab (Chuẩn · Lớn · Rất lớn, multipliers 1 · 1.15 · 1.3): the
  choice is stored on the device, applied on top of the system font scale to every screen at once, and the
  month grid cells and the big solar day number of the tờ lịch resize with it so nothing clips; the
  lock-screen and shared images keep their fixed design layout.
- Unit tests for the calendar engine, almanac values, data provider, event recurrence, storage codec,
  prayer library, date tools, widget texts, backup format, share labels, artwork override rules, the
  holiday calendar, the reminder planner, day notes, lunar-day reminders, event photos, the good-day tool and
  the text-size choices.
- Documentation: project audit, reference analysis, lock-screen design spec, lunar validation, roadmap.

## Not verified / pending

- Physical Xiaomi/Redmi/POCO Android 13 checks: wallpaper apply, MIUI background restrictions,
  automatic refresh after reboot, notification delivery, widget on the launcher, overall visual match of
  the lock-screen image.
- In-app interface tests (Compose UI) and instrumented tests are not written yet.
- Prayer texts still need a native-speaker proofread before release.
- Settings cards still to build: none (all cards in the Settings tab open a working tool or switch).
- Release signing remains for a later phase.
- `docs/DemoGiaoDienj.mp4` has not been analysed (no video tool in this environment).
- iOS shell retained, iOS CI paused.
