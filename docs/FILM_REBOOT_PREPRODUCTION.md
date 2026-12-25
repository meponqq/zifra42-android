# ZIFRA 42 - Product Film Reboot Preproduction Bible

Status: **Preproduction Gate (Awaiting Approval Before Final 60 FPS Render)**
Concept title: **ZIFRA 42 - Учебный ритм**
Target master runtime: **42.0 seconds** (116 BPM, 81.2 beats, ~20.3 bars, 2520 frames at 60 FPS)
Preproduction animatic: **42.0 seconds** (1260 frames at 30 FPS)
Audio target: **-14.0 LUFS integrated**, **max -1.0 dBTP true peak**

---

## 1. Audit of Rejected V2, V3, and V4 Promos

Previous promotional builds (`out/v4-archive/`) were rejected at the art-direction level because they read like animated slide decks rather than product launch films:

1. **Slideshow pacing**: repeated static screenshots entering with generic fade/slide transforms instead of purposeful camera choreography and match cuts.
2. **Template repetition**: recurring `text-left / phone-right` framing across consecutive scenes destroyed visual momentum and narrative arc.
3. **Weak tonal separation**: matte-dark hardware and dark UI surfaces collapsed into `#0A0A0C` backgrounds with insufficient rim lighting or ground contact shadows.
4. **Generic filler visuals**: decorative wireframe geometry, random floating particles, and repeated centered title cards distracted from the real application.
5. **Widget presentation flaw**: showing widgets inside a single tall preview-host gallery screenshot reduced four distinct native Android RemoteViews layouts to a flat poster.
6. **Audio mismatch**: stock-style impacts, whooshes, and disconnected synth hits lacked harmonic cohesion, intentional silence, and a beat-locked sonic signature.

### Eliminated Patterns Checklist

- [x] No static screenshots with simple fade-in animations
- [x] No repeated text-left / phone-right compositions
- [x] No black objects disappearing into black backgrounds
- [x] No generic wireframe spheres
- [x] No random particle clouds
- [x] No repeated centered title cards (only opening beat `SF-01` and closing signature `SF-14` resolve cleanly)
- [x] No five overlapping phones as the hero composition
- [x] No widgets displayed as a tall gallery screenshot
- [x] No visible emulator or screenshot capture backgrounds
- [x] No arbitrarily cropped UI panels (only intentional architectural macros focused on real product features)
- [x] No generic bento grids containing full-screen screenshots
- [x] No random stock sound effects
- [x] No excessive whooshes, beeps, or cinematic boom impacts

---

## 2. Three Distinct Art-Direction Concepts

### Concept 1 - Architectural Swiss Studio (Recommended)
- **Visual polarity**: bold alternation between gallery off-white (`#F3F3F6` / `#E9E9EE` architectural stone plinths) and calibrated matte slate (`#16181E` / `#1C1E24`). Never pure `#000000` behind dark titanium hardware.
- **Lighting rig**: directional 3-point studio lighting with crisp cool silver rim light (`#DCE3F2`), restrained warm-neutral fill, and soft grounded contact shadows on matte architectural planes.
- **Typography**: `Onest` (Russian display/titles) + `Inter` tabular numerals (`08:15`, `10:15:22`, `1418`, `42`), tight tracking, minimal copy (1 to 4 words per shot), communicates completely when muted.
- **Strength**: closest alignment with Apple hardware photography, Linear spatial clarity, Nothing industrial restraint, and OpenAI tonal discipline.

### Concept 2 - Daylight-to-Dusk Chronometer
- **Visual polarity**: continuous color-temperature progression across the student's day (`08:15` cool morning daylight -> `10:15` crisp neutral studio -> `13:15` warm afternoon concrete -> `17:30` matte dusk slate).
- **Lighting rig**: drifting key-light azimuth tied to college bell timestamps; long architectural shadows sweep smoothly across the stage.
- **Typography**: razor-thin timeline index rail anchored consistently to a single coordinate while camera focal length shifts between 24mm wide and 85mm macro.
- **Strength**: strongest literal storytelling for the "Учебный ритм" concept.

### Concept 3 - Industrial Mono-Craft
- **Visual polarity**: high-contrast Swiss print polarity (`#F7F7F9` paper white vs `#0E0F12` anodized graphite), zero ambient color tint outside semantic app accents (`#22C55E` / `#EAB308` / `#F59E0B` inside real UI).
- **Lighting rig**: hard architectural side-key, machined specular rim highlights along `cockpit.glb` chamfers, sharp graphic shadows.
- **Typography**: oversized poster numerals (`08:30`, `2`, `1204`, `42`) interacting physically with 3D device planes in orthographic space.
- **Strength**: boldest graphic identity for GitHub README hero and static posters.

---

## 3. 14-Shot Storyboard (42.0s, 116 BPM)

Beat duration = `0.51724s` (`60 / 116`). Bar duration = `2.06897s` (4 beats).
All shots are built as deterministic, frame-driven TypeScript compositions using real Demo Mode Android screenshots and the real Apache-2.0 `cockpit.glb` chassis.

| Shot | Time (s) | Dur (s) | Stage / Palette | Camera & Composition | Real Asset / Object | Copy (RU, minimal) | Audio Stem Cue |
|---|---|---|---|---|---|---|---|
| SF-01 | 0.0-3.0 | 3.0 | Off-white gallery `#F3F3F6` | Wide architectural establishing shot, raking shadow across floor plinth | `BrandMark3D` beveled `Ц42` monolith on plinth | `08:15 · Учебный ритм` | Soft Rhodes bed enters + quiet floor-tone air |
| SF-02 | 3.0-5.5 | 2.5 | Warm stone `#E9E9EE` | 85mm macro study of titanium-graphite bevel and chamfer specular highlight | `BrandMark3D` tight crop (`flip` lighting sweep) | `ЦИФРА 42` (micro index) | Subtle crystalline click on cut |
| SF-03 | 5.5-8.5 | 3.0 | Light plinth `#EFEFF3` | Isometric hardware wake, low-angle shadow underneath chassis | `cockpit.glb` + `onboarding-intro.png` | `Старт за минуту` | Muted sub-pulse + soft rim tick starts (116 BPM) |
| SF-04 | 8.5-11.5 | 3.0 | Dark slate `#16181E` | Tight macro architectural crop highlighting merged subgroup card & real `26%` progress bar | Real `home-dark.png` cropped cleanly to active `Иностранный язык` card | `Одна карточка · две подгруппы` | Bass drops briefly for clarity; crisp glass tap |
| SF-05 | 11.5-14.5 | 3.0 | Neutral slate `#1C1E24` | 3/4 rim-lit full hardware hero positioned right-of-center with asymmetric typographic axis | `cockpit.glb` + `home-dark.png` (24 декабря, ИС-251) | `День без лишнего` | Full 116 BPM minimal groove |
| SF-06 | 14.5-17.0 | 2.5 | Split polarity `#0B0B0E` / `#F3F3F6` | Stark 50/50 horizon-locked match cut aligning Dark and Light devices | `cockpit.glb` x2 (`home-dark.png` / `home-light.png`) | `Тёмная · Светлая` | Filtered air texture swell on polarity cut |
| SF-07 | 17.0-20.0 | 3.0 | Warm gray `#E4E5EA` | Dual depth-staged planes (orthographic rhythm), crisp drop shadows | `schedule-week-dark.png` + corrected `bells-sheet.png` (`10:15:22`) | `Неделя и звонки` | Clockwork 16th-note micro-ticks |
| SF-08 | 20.0-23.5 | 3.5 | Light studio `#E7E8ED` | Architectural aerial spread of all 4 independent 3D native widget slabs | `widget-4x1`, `widget-4x2`, `widget-4x3`, `widget-2x2` (zero gallery host) | `4 виджета · Android` | Texture lift + crisp soft placement taps |
| SF-09 | 23.5-26.5 | 3.0 | Stone slate `#20232B` | Tight diagonal macro pairing `4x2` live slab and `2x2` square slab | `widget-4x2.png` + `widget-2x2.png` physical extruded slabs | `Пара. Кабинет. Прогресс.` | Percussive mute for macro focus |
| SF-10 | 26.5-29.5 | 3.0 | Dark studio `#14161C` | Elevated floating notification pill over rim-lit phone top edge | `live-update.png` trimmed cleanly + top of `cockpit.glb` | `Android 16 Live Updates` | Double-tick notification glass harmonic |
| SF-11 | 29.5-33.0 | 3.5 | Slate `#1A1D24` | Low-horizon tracking pair with strong cool silver rim separating frames | `cockpit.glb` x2 (`eios-dark.png` + `eios-analytics-dark.png`) | `ЭИОС и оценки` | Warm chord lift, steady sub pulse |
| SF-12 | 33.0-36.0 | 3.0 | Off-white `#F2F3F6` | Clean daylight overhead reading angle with soft paper cast shadow | `cockpit.glb` + `material-viewer-page1.png` | `Лекции в PDF` | Percussion thins to airy Rhodes sustain |
| SF-13 | 36.0-39.0 | 3.0 | Stepped slate `#1D2027` | Isometric dual-slab study showing calm grouped settings | `profile-appearance.png` + `settings-notifications.png` | `Шесть палитр. Точные пуши.` | Subtle fade of groove into silence preparation |
| SF-14 | 39.0-42.0 | 3.0 | Off-white gallery `#F3F3F6` | Calm return echoing `SF-01`, centered monolith and clean typographic lockup | `BrandMark3D` | `ZIFRA 42 · Учебный ритм · Android · GPL-3.0` | 3-note Zifra 42 sonic logo at `39.3s` -> silence |

---

## 4. Audio Direction & Licensing Manifest

- **Composition**: 100% original procedural electronic synthesis (`make_audio_reboot.py`, Python `numpy` + `scipy` + FFmpeg `loudnorm`). Zero third-party stock loops, zero copyrighted samples, zero unlicensed SFX.
- **Tempo & Key**: **116 BPM**, D Dorian (calm, modern, non-melodramatic industrial clarity).
- **Stems** (`out/reboot/audio/stems/`, 48 kHz stereo WAV):
  1. `01_music.wav` - restrained Rhodes-like electric piano chords & evolving low-mid pad
  2. `02_bass_perc.wav` - muted sub-bass pulse + clockwork rim clicks quantized to 116 BPM
  3. `03_ui_foley.wav` - minimal glass/mechanical taps placed strictly on key cuts
  4. `04_textures.wav` - soft low-pass air transitions on polarity switch (`14.5s`) and widget reveal (`20.0s`)
  5. `05_sonic_logo.wav` - 3-note crystalline Zifra 42 signature (`D5 - A4 - F#5` airy harmonic tail) at `39.3s`, resolving cleanly before `42.0s`
- **Mastering**: two-pass FFmpeg `loudnorm=I=-14:TP=-1.0:LRA=7`, verified with `ebur128=peak=true`.
- **License**: Original project asset (free of third-party encumbrances; no external stock licensing required).
- **3D Model License**: `public/models/cockpit.glb` reused from `app/src/main/assets/intro/cockpit.glb` (Apache-2.0 asset already shipped in this repository).
- **Fonts**: `Onest` and `Inter` (SIL OFL 1.1, reused from `app/src/main/res/font/`).

---

## 5. Approval Gate Deliverables

Generated in this preproduction pass:
1. 14 static `1920x1080` styleframes (`out/reboot/styleframes/sf-01.png` .. `sf-14.png`)
2. 4x4 labeled contact sheet (`out/reboot/styleframes-sheet.png`)
3. 5 isolated audio stems + mastered `reboot-master.wav` (`-14 LUFS`, `<= -1.0 dBTP`)
4. 42-second timed animatic (`out/reboot/animatic-42s.mp4`)

**Held until operator approval:**
- Full animated 60 FPS 42-second master film
- 15-second GitHub teaser
- 6-8 second silent README loop
- Independently composed vertical cut (`1080x1920`)
- Coordinated feature posters, social preview, and hero artwork
- Redesigned non-slideshow interactive presentation (`docs/presentation/index.html`)
