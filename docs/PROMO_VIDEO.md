# Zifra 42 Media Assets

Каталог готовых визуальных материалов (`docs/media/`) для презентации проекта **Zifra 42 Graphite**.

## 1. Deliverables (`docs/media/`)

| File | Spec | Purpose |
|---|---|---|
| `zifra42-promo-9x16.mp4` | `1080x1920`, H.264 | Vertical master reel |
| `zifra42-promo-16x9.mp4` | `1920x1080`, H.264 | Wide showcase |
| `zifra42-teaser-8s.mp4` | `1920x1080`, H.264 | Short loop teaser |
| `zifra42-showcase.gif` | `860px` wide, `10fps`, 128-color palette | Lightweight README preview |
| `hero-banner.png` | `1600x540`, PNG | Repository hero artwork |
| `social-preview.png` | `1280x640`, PNG | GitHub social preview |

## 2. Authenticity & Visual System

- Every phone screen and widget object displays real PNG captures rendered by `ShowcaseCaptureTest` and `WidgetRenderTest` using synthetic demo data only (`DemoData.kt`).
- No real student data, no tokens, and no private backend endpoints.
- Palette matches Zifra 42 **Графит** (`#09090B`, `#131317`, `#F4F4F5`) with static Cyrillic fonts (`third_party/fonts/`, OFL-1.1).
