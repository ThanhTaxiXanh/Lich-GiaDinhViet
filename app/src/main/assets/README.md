# Calendar artwork asset pack

The renderer looks for these optional files under Android assets:

```
app/src/main/assets/
├── paper.jpg
├── fonts/
│   ├── Playfair.ttf
│   ├── Playfair-Italic.ttf
│   └── BeVietnamPro-Bold.ttf
└── art/
    ├── ngay_<month>_<day>.jpg
    ├── gia_dinh.jpg
    ├── tet_1.jpg
    ├── trung_thu_1.jpg
    ├── giang_sinh_1.jpg
    └── other source artwork...
```

## Source archive

The supplied `assets.zip` contains 372 artwork images, a paper texture, and three font files. The font directory includes OFL license texts for Be Vietnam Pro and Playfair; retain both license files alongside the fonts when importing them.

The archive is not yet committed to this repository. Do not assume the renderer has access to those files until the asset pack is added under this directory. Until then, it uses a safe parchment fallback.

## Import checklist

1. Extract only `assets/paper.jpg`, `assets/art/*`, `assets/fonts/*`, and the two OFL license texts.
2. Keep the original image filenames because the renderer resolves daily images using `ngay_<month>_<day>.jpg`.
3. Verify that all 372 artwork files are present and that no macOS `__MACOSX` metadata files are copied.
4. Run Android unit tests, lint, and debug APK build.
5. Preview the lock-screen image on a Xiaomi/Redmi/POCO Android 13+ device before enabling automatic updates.

No artwork is fetched from the network at runtime.
