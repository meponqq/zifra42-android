# Zifra 42 Promo Video & Showcase Assets

Built by reusing the existing Remotion workspace at `D:\zifra42bot\video_studio\remotion` (React 19, Remotion 4, TypeScript strict, deterministic `useCurrentFrame` / `interpolate` / `spring`).

## 1. Deliverables (`docs/media/`)

| File | Composition | Spec | Purpose |
|---|---|---|---|
| `zifra42-promo-9x16.mp4` | `ZifraVertical9x16` | `1080x1920`, `30fps`, `28s` (`840f`), H.264 | Vertical master reel |
| `zifra42-promo-16x9.mp4` | `ZifraHorizontal16x9` | `1920x1080`, `30fps`, `28s` (`840f`), H.264 | Wide showcase |
| `zifra42-teaser-8s.mp4` | `ZifraTeaser8s` | `1920x1080`, `30fps`, `8s` (`240f`), H.264 | Short loop teaser |
| `zifra42-showcase.gif` | From `ZifraTeaser8s` | `840px` wide, `12fps`, 128-color palette | Lightweight README preview |
| `hero-banner.png` | `ZifraHeroBanner` | `1920x720`, PNG | Repository hero artwork |
| `social-preview.png` | `ZifraSocialPreview` | `1280x640`, PNG | GitHub social preview |

## 2. Authenticity & Visual System

- Every phone screen and widget object displays real PNG captures rendered by `ShowcaseCaptureTest` and `WidgetRenderTest` on `emulator-5556` (Android 16 SDK 36) using synthetic demo data only (`DemoData.kt`).
- No fake React recreations of Android UI, no real student data, no tokens, no private backend endpoints.
- Palette matches Zifra 42 **Графит** (`#09090B`, `#131317`, `#F4F4F5`, real `home-dark.png` capture), with local `Onest` static Cyrillic TTF fonts (OFL-1.1, copied from `app/src/main/res/font/onest_*.ttf`). Zero blue Obsidian accents and zero `"Демо"` badges.

## 3. Reproduce Locally

```powershell
# 1. Stage v11 screenshots and Onest fonts
$pub = "d:\zifra42bot\video_studio\remotion\public\zifra"
New-Item -ItemType Directory -Force -Path "$pub\fonts" | Out-Null
Copy-Item -Force "d:\zifra42bot\android_app\docs\screenshots\*.png" $pub
Copy-Item -Force "d:\zifra42bot\android_app\app\src\main\res\font\onest_*.ttf" "$pub\fonts"

# 2. Type-check and render (custom TEMP avoids transient Windows Temp locks)
$env:TEMP = "d:\zifra42bot\video_studio\.remotion_tmp"
$env:TMP = $env:TEMP
New-Item -ItemType Directory -Force -Path $env:TEMP | Out-Null
Set-Location "d:\zifra42bot\video_studio\remotion"
npm run check
npx remotion still src/index.ts ZifraHeroBanner "d:\zifra42bot\android_app\docs\media\hero-banner.png" --overwrite
npx remotion still src/index.ts ZifraSocialPreview "d:\zifra42bot\android_app\docs\media\social-preview.png" --overwrite
npx remotion render src/index.ts ZifraTeaser8s "d:\zifra42bot\android_app\docs\media\zifra42-teaser-8s.mp4" --codec=h264 --crf=20 --concurrency=2 --overwrite
npx remotion render src/index.ts ZifraVertical9x16 "d:\zifra42bot\android_app\docs\media\zifra42-promo-9x16.mp4" --codec=h264 --crf=20 --concurrency=2 --overwrite
npx remotion render src/index.ts ZifraHorizontal16x9 "d:\zifra42bot\android_app\docs\media\zifra42-promo-16x9.mp4" --codec=h264 --crf=20 --concurrency=2 --overwrite
```
