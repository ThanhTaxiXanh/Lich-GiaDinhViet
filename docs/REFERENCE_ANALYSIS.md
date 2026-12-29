# Reference analysis — supplied design material

Sources in `docs/`:

- `IMG_4805.png` — 1284 × 2778, lock-screen mockup for **Thứ Hai, 28 tháng 12 năm 2026** (lunar 20/11, Bính Ngọ, day Can Chi **Bính Tý**).
- `IMG_4807.png` — 1284 × 2778, lock-screen mockup for **Thứ Ba, 29 tháng 12 năm 2026** (lunar 21/11, Bính Ngọ, day Can Chi **Đinh Sửu**).
- `DemoGiaoDienj.mp4` — demo video. **NOT TESTED**: the file is present but this environment has no
  video decoding tool, so no frame-by-frame analysis was possible. Do not treat the notes below as
  covering the video.
- `assets.zip` — design archive (372 artwork JPEGs, paper texture, 3 fonts, icons, sounds); see `docs/asset-inventory.md`.

> The master brief calls image 1 "current app" and image 2 "target". In the repository both supplied
> images are lock-screen mockups of the *same* target design (consecutive days). The app's previous
> wallpaper did **not** match either, so both images are used as the visual target.

## 1. Screen structure (both images, identical layout)

From top to bottom, in fractions of the screen height (measured on the 724 × 1567 rendering):

| Band | Position | Content | Drawn by |
| --- | --- | --- | --- |
| 0 – 27 % | top | Carrier, status icons, date line "Thứ 2, 28 thg 12", large clock | OS lock screen — **not** in the image |
| 27 – 53 % | upper middle | Hand-drawn illustration, edges fading into the parchment | app image |
| 54 – 56 % | divider | Horizontal rule with a small crescent moon and cloud curls in the centre | app image |
| 58 – 68 % | info block | Two columns: huge solar day number (left), weekday / "Tháng 12 năm 2026" / "Âm lịch 20/11" / "Năm Bính Ngọ" (centre), red Can Chi seal + "Hoàng đạo" (right) | app image |
| 68 – 69 % | divider | Thin rule under the info block | app image |
| 69 – 73 % | verse | Two-line italic folk verse, centred | app image |
| 73 % | divider | Thin gradient rule | app image |
| 75 – 81 % | bottom block | Left: pale-yellow sticky note with a red pin, up to three family events ("Thôi nôi Lê Thực… 146 ngày"). Right: "Tiết Đông chí", "Còn 40 ngày tới Tết" (red), "Giờ tốt: Tý, Sửu, Mão / Ngọ, Thân, Dậu" | app image |
| 82 – 100 % | bottom | Empty parchment, OS flashlight / camera buttons and home bar | OS lock screen |

## 2. Navigation flows

The two images are lock-screen states, not app screens; no navigation is visible. The calendar card in
the app mirrors the same hierarchy (see `docs/LOCKSCREEN_DESIGN_SPEC.md` §5).

## 3. Observable behaviour and data

The values printed in the mockups are consistent with real Vietnamese almanac calculations, which is
why they are used as reference vectors:

| Value | 28/12/2026 | 29/12/2026 | Verified against |
| --- | --- | --- | --- |
| Weekday | Thứ Hai | Thứ Ba | `LocalDate.dayOfWeek` |
| Lunar date | 20/11 | 21/11 | `VietnameseLunarCalendar` |
| Lunar year | Bính Ngọ | Bính Ngọ | Can Chi cycle |
| Day Can Chi | Bính Tý | Đinh Sửu | JDN cycle (matches existing unit test) |
| Tiết khí | Đông chí | Đông chí | Sun longitude 270°–285° |
| Tết countdown | Còn 40 ngày | Còn 39 ngày | Next Tết = 6/2/2027 |
| Giờ tốt | Tý, Sửu, Mão, Ngọ, Thân, Dậu | Dần, Mão, Tỵ, Thân, Tuất, Hợi | Vietnamese giờ hoàng đạo table |

Two points where the mockup is decorative rather than computable:

- **"Hoàng đạo"** is printed on both days. Under the 12 Trực cycle, 29/12 (Trực Trừ) is hoàng đạo but
  28/12 (Trực Kiến) is hắc đạo. The app therefore computes the label instead of hard-coding it.
- The verse lines ("Gác bếp có cửa để dành, mùa đông thong thả.", "Bản nhạc cũ nghe đúng lúc như gặp lại
  người quen.") are literary quotes of unknown provenance, so the app uses public-domain ca dao / tục ngữ
  instead of reproducing them.

## 4. Assets referenced by the mockups

| Mockup element | Asset used by the app |
| --- | --- |
| Parchment background | `assets/paper.jpg` (supplied archive) |
| Daily illustration | `assets/art/ngay_<month>_<day>.jpg`, fallback `thang_<month>_<i>.jpg` (bundled files are drawn on a white ground, so the renderer derives alpha from brightness to blend them into the parchment) |
| Title / verse typeface | `fonts/Playfair.ttf`, `fonts/Playfair-Italic.ttf` |
| Bold sans labels | `fonts/BeVietnamPro-Bold.ttf` |

## 5. Open points (NOT TESTED / unknown)

- `DemoGiaoDienj.mp4` has not been inspected.
- System clock and notification overlays of MIUI (Xiaomi/Redmi/POCO, Android 13) must be checked on a
  real device; the reserved top band (0–26 %) is an estimate from the iOS mockup.
- The mockup uses an iOS lock-screen bottom bar; the Android equivalent is verified by keeping the
  area below 84 % of the height free of important content.
