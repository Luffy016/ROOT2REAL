# SWIGO Widgets: Android Handoff

Prototype: `index.html` (+ `styles.css`, `app.js`). The character renderer `swigo-character.js` is extracted unchanged from `ghost-character-preview-and-spec.html` (the approved ghost mascot, with its 12 expressions). No existing file was modified. The art is the vector version; replace it with the approved raster/vector exports in section 4, keeping every pose name. The ghost has no pendant; its signature element is the green pendant, which takes over the pendant's emotional role.

## 1. Widget layouts (dp, portrait phone)
| Widget | Grid | Target size | Content |
|---|---|---|---|
| Small | 2x2 | 110x110 min, design at 170x170 | Bubble (max 3 lines, 11sp), SWIGO 104dp wide, streak chip top-right |
| Medium | 4x2 | 250x110 min, design at 340x170 | Row: SWIGO 112dp left; right column: bubble, `DAY 042 / 309` + bar, `3 / 5 MISSIONS` + streak chip + XP, `NEXT:` line (1 line, ellipsis) |
| Large | 4x4 | 250x250 min, design at 340x450 | Header (day, level chip, streak chip); hero row (SWIGO 170dp + bubble); roadmap bar; missions + XP bar; 5-item checklist; milestone + countdown; 3 quick actions |

Corner radius 28dp; padding 12dp (use `@android:dimen/system_app_widget_background_radius` on Android 12+ where possible). Provide `sizeClass` layouts via Glance `SizeMode.Responsive(DpSize(110,110), DpSize(250,110), DpSize(250,250))`.

## 2. Component hierarchy
```
WidgetRoot (Box, background = glass surface)
 ├─ Bubble (Box, 9-patch/shape drawable, tail on left (m, l) or bottom (s))
 ├─ Character (Image, tap = HeadPat)
 ├─ ParticlesOverlay (static image only on proud / celebrating / comeback / pat)
 ├─ AccessoryOverlay (sunglasses, happy only)
 ├─ StreakChip, LevelChip
 ├─ ProgressBar x2 (roadmap, XP) (LinearProgressIndicator)
 ├─ MissionList (Column of 5 Rows, tap = CompleteMission(index))
 ├─ MilestoneCountdown (Text, updated per minute, no seconds on Android)
 └─ QuickActions (Row of 3 Buttons)
```

## 3. Mood to expression mapping
Renderer keys (`E` in `swigo-character.js`) are reused unchanged. All 12 ghost expressions exist.
| Mood | Expression asset | Pendant | Extra | Status |
|---|---|---|---|---|
| Happy (Cool Boss) | `happy` | soft pulse | sunglasses overlay | **accessory missing** |
| Angry (Baka) | `angry` | steady glow | anger mark | existing |
| Frustrated (Chaos) | `furious` | fast bright flicker | shake (in-app only), red pulse | existing |
| Sleepy | `sleepy` | dim | Z z | existing |
| Focused | `focused` | steady | none | existing |
| Proud | `proud` | slow pulse | gold particles, sparkle | particles missing as asset |
| Celebrating | `celebrate` | bright pulse | gold particles, spin | particles missing as asset |
| Comeback | `happy` | pulse | gold particles | **dedicated comeback pose missing** (excited, tail streaming) |
| Curious | `curious` | steady | one raised brow | existing |
| Head pat (temporary) | `happy` + sparkles | bright fast pulse | sparkles | optional dedicated "pat" pose (eyes closed, blush) |

## 4. Required assets
- Per expression: transparent WebP, 512x512 (small/medium) and 1024x1024 (large), no baked text. Names: `swigo_{expr}.webp`. Keep the 12 existing expressions: idle, happy, curious, focused, sleepy, sad, disappointed, angry, furious, shocked, celebrate, proud.
- **Missing, to be produced without changing the approved design:** `swigo_acc_sunglasses.webp` (overlay registered to both eyes, same canvas as the pose), `swigo_comeback.webp`, `swigo_particles_gold.webp` (3 static variants), `swigo_pendant_glow.webp` (soft green/gold glow, drawn over the pendant), optional `swigo_pat.webp`.
- Effects (tear, sweat, Z z, anger mark, shock lines, sparkles) are vector overlays in the prototype; export as one transparent `swigo_fx_{name}.webp` each.
- Light and dark: keep the 2.4px lavender-ink outline (#3a3370) in the export; add a soft shadow variant for light wallpapers.
- Keep total bitmap size per widget under the RemoteViews memory limit; prefer small drawables.

## 5. Colours and type
Body gradient #FFFFFF to #D5DAF2, tail gradient #EEF0FC to #C9B8F0, outline #3a3370, eyes #0f2f3a with teal iris #8ff0e4 to #1f9c9a, collar #5b4fb0, pendant #4fb283, accent gold #F4B85B, cyan #73D9DC, nebula blue #6376C9, midnight #171B32. Surface dark `rgba(23,27,50,.74)`, light `rgba(255,255,255,.78)`. Bubble: ivory #E9E2D3 on dark, ink #171B32 on light. Mood glow: happy/proud/celebrating #F4B85B, angry #ff8a5b, frustrated #ff4455, sleepy/curious #6376C9, focused/comeback #73D9DC. Type: system rounded or Nunito (bundled), bubble 11sp (S) / 12.5sp (M) / 13.5sp (L) bold, labels 10.5sp uppercase, numbers tabular.

## 6. Dialogue
Source of truth: `MOODS` and `PATS` in `app.js` (en / mixed / romaji, nicknames per mood). Rules: nickname chosen at line pick; intensity Calm replaces `!` with `.` and sentence-cases ALL CAPS, Normal collapses `!!` to `!`, CHAOTIC ends lines with `!!`. Profanity off uses the `c` (clean) variant of a line. Bubble positioning: S bubble above character with bottom tail; M and L bubble right of character with left tail, vertically centred on the face.

## 7. Interaction and widget tap actions
- Tap SWIGO: `actionRunCallback<HeadPatAction>`: increment pats, show `pat` pose + pat line, schedule revert after ~1.8 s. Widgets cannot animate, so use a second update posted from the callback via `Handler`/`goAsync()`, with an `AlarmManager` fallback. Revert may be delayed if the process dies.
- Tap mission row: `actionRunCallback<CompleteMissionAction>(index)` → +20 XP, `celebrate` pose for ~2.4 s, then revert.
- Start session: opens app `SessionScreen` (`actionStartActivity`), widget sets mood `focused` until session ends.
- Complete mission: completes the next incomplete mission. Pat: same as head pat.
- Body tap outside SWIGO: open app Home.
- State in DataStore: mood, intensity, language, profanity, pats, xp, streak, day, missions.

## 8. Glance compatibility
Supported: Box/Row/Column, Text, Image (static), LinearProgressIndicator, Button, click actions, responsive sizes. **Not supported in widgets:** Lottie, continuous animation, blur (`backdrop-filter`), CSS glow, shake, pendant pulse. Browser-only in this prototype: bobbing, shake, pendant pulse, particle rise, glow pulse, seconds countdown, backdrop blur. Widget equivalents: static pose swap, static glow image behind SWIGO, flat translucent surface, minute-level countdown.

## 9. Compose screens (in-app)
1. **Companion Home**: full SWIGO (Lottie rig, all browser animations), mood, dialogue, pat target.
2. **Missions**: checklist, session start, XP/level.
3. **Roadmap**: day / total, milestones, countdown.
4. **Settings**: intensity, language, profanity, nickname preview, widget previews.
5. **Widget config** activity: size picker, background style.

## 10. Reaction timing
Head pat reaction 1.8 s; completion celebration 2.4 s; mood changes immediate; countdown refresh every minute (widget) or second (app); reduced-motion: static pose.
