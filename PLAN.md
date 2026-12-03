# TypeMotion — Build Plan

**App:** TypeMotion — typography video maker for Android
**Package:** `com.typemotion.app` · **Version:** 0.1.0 (Step 1)
**Stack:** Kotlin 2.0.20 + Jetpack Compose (Material 3), AGP 8.5.2, Gradle 8.7,
compileSdk 34, minSdk 26, targetSdk 34
**Reference:** KineCut 3.9.8 feature inventory — `~/workspace/kinecut-apk/INVENTORY.md`
(read it before building any feature; it is the feature checklist)
**Project:** `~/workspace/typemotion/` · **Setup notes:** `README.md`

---

## Decisions (Ali, 3 Dec 2026 — LOCKED, do not reverse without Ali)

| # | Decision |
|---|----------|
| 1 | Name **TypeMotion**, package `com.typemotion.app` |
| 2 | **NO ADS ANYWHERE** — no AdMob, no ad SDKs, no AD_ID / ad-services permissions, not even on export. (KineCut's ads are the first thing removed.) |
| 3 | **NO meme stickers** — KineCut's 70 stickers are copyrighted meme cutouts (Spider-Man, The Office, anime). We ship ZERO of them. |
| 4 | Watermark = our own **"TypeMotion"** (small, corner, tasteful — Step 3). |
| 5 | SFX library = **100 MyInstants sounds** + **37 CC0 sounds**, bundled in the app (done in Step 1). |
| 6 | **AI agent inside the app is a FUTURE phase (Step 6)** — it will analyse a video and add/edit SFX itself. NOT built now. |
| 7 | Creator permission: KineCut's creator (Yashwant Shila) gave Ali permission on Instagram to build this — add new features, send him the APK link back, and publish our own APK on Play Store under a different name with changed UI. |
| 8 | **Stickers = 114 GENERIC animated GIFs** bundled in `assets/stickers/` (22 kept from the first 35-pack + 92 new from Giphy, all verified animated + transparent where claimed; see `assets/stickers/STICKERS.md`). 13 copyrighted/celebrity clips from the first pack EXCLUDED (The Office, WWE, Simpsons, Adam Sandler, Bad Bunny, Michael Jordan, Bryan Cranston, Breaking Bad, Snoopy, Dead Meat James, gifbin watermark). No movie/TV/anime characters, no celebrity faces — ever. |
| 9 | **Gemini API auto-edit (AI edits the video per script) = FUTURE** — after Step 6 planning, NOT in this batch. **UI redesign = LATER phase** — after this batch (SFX + stickers + sticker animations) is complete. |

---

## KineCut feature reference (what we are matching, from INVENTORY.md)

- **Typography videos:** text with fonts + text animations + emoji accents.
  KineCut ships 101 bundled fonts + a 275-font downloadable Google Fonts catalog
  (incl. **Noto Nastaliq Urdu + Amiri** for Urdu script), 14 caption fonts,
  154 emoji accents.
- **Script-to-Video + Text-to-Voice:** type a script → Gemini AI voices in
  22 languages (30 voices each for Urdu/Hindi/English: Achernar, Zephyr, Puck…)
  + 10 offline voices for en/hi. Gemini needs the user's own Google AI Studio
  API key; Groq is used for audio transcription.
- **Background remover:** on-device ML Kit selfie segmentation (TFLite model).
- **Flight Map VFX:** animated flight paths over world maps; country-map VFX.
- **Effects engine:** 15 GLSL shaders (LUT, HSL, transforms, HDR/SDR).
- **Built-in SFX:** 24 (vine-boom, are-baap-re, dry-fart, faaah, anime-wow… —
  several overlap our MyInstants 100).
- **Export:** foreground-service export; KineCut code mentions 30 fps and a
  720p retry path. **1080p/4K export NOT confirmed in KineCut — our target
  is 1080p/30fps from the start (see open questions).**
- **Monetisation in KineCut:** ads only (no subscription/premium). We remove
  all of it — TypeMotion is ad-free by design.

---

## Steps

### Step 1 — Project setup + plan ✅ DONE (3 Dec 2026)
- [x] Environment checked: **no Java, no Android SDK, no Gradle, no Android
      Studio on this VM** — install needed before any build (see README.md;
      JDK 17 ≈ 300 MB dl, SDK ≈ 500 MB–1 GB, Gradle wrapper ≈ 130 MB).
- [x] Project skeleton: Kotlin + Compose, package `com.typemotion.app`,
      MainActivity + placeholder home screen (shows bundled SFX counts).
- [x] Manifest: minimal permissions only — **no AD_ID, no ad-services,
      no WRITE_SETTINGS, no INSTALL_PACKAGES, no DUMP** (grep-verified).
- [x] SFX copied: `assets/sfx/` = 100 MyInstants MP3s + `sfx-manifest.md`;
      `assets/sfx-cc0/` = 37 CC0 MP3s + `MANIFEST.md`. Two sets labelled.
- [x] This plan written.

### Step 2 — Core editor (NEXT)
- Text input → animated typography on a 9:16 canvas (1080×1920).
- Font picker: bundle a starter set from Google Fonts (OFL) incl. Urdu
  (Noto Nastaliq Urdu, Amiri) + on-demand download catalog (like KineCut's
  `font_library.json` idea — our own list, not their file).
- Text animations: pop-in, typewriter, slide, fade, bounce (start with 5).
- Timeline: per-line timing (words-per-second, like the bean-head kit's
  3.7 w/s rule).
- Preview player (Compose + Canvas) + **export to MP4 1080×1920, 30 fps**
  via MediaCodec/MediaMuxer (no server, on-device like KineCut's native engine).
- Foreground-service export with progress notification.
- **No ads, no meme stickers.** Final brand theme (crimson/gold) replaces
  the Step 1 placeholder theme + icon.
- **Needs first:** JDK 17 + Android SDK install (Step 1 blocker), then
  `./gradlew assembleDebug` must pass.

### Step 3 — SFX library + stickers + TypeMotion watermark
- **Stickers: DONE (3 Dec 2026)** — 114 generic animated GIFs in
  `assets/stickers/` + `STICKERS.md` (categories: Impact 5, Effect 27,
  Reaction 30, Celebration 15, Pointer 19, Text 14, Money 4; 111 transparent).
  13 copyrighted/celebrity clips from the first pack excluded (listed in
  STICKERS.md). Giphy content is user/brand uploaded, not CC0 — keep source
  URLs in STICKERS.md for attribution if ever needed.
- **Sticker browser (to build):** categories as above; tap to preview, drag /
  place on the timeline at a timestamp, resize + move freely.
- **STICKER ANIMATIONS (feature spec — Ali, 3 Dec 2026):** like text/caption
  animations, every sticker gets an **entry animation**, chosen per sticker
  in the editor. Options (one per sticker):
  `slide-from-left`, `slide-from-right`, `slide-from-top`, `slide-from-bottom`,
  `pop-in`, `fade-in`, `bounce`, `zoom-in`, `spin-in`.
  Plus **duration/speed control** (0.2–1.5s slider). Default: `pop-in`, 0.4s.
  The animation runs once on entry; the GIF loops underneath it.
  Implementation: Compose `Animatable` / `AnimatedVisibility` + `GraphicsLayer`
  (translationX/Y, scale, alpha, rotation) driven by the chosen entry animation;
  export bakes the entry animation into the rendered frames (same render path
  as text animations — one animation engine for text + stickers).
- In-app SFX browser: two tabs — "Meme" (MyInstants 100, with the copyright
  warning shown in-app) and "Safe" (CC0 37).
- Tap to preview, drag/place on the timeline at a timestamp, volume control.
- **SFX #38 (Hub Intro Sound) is EXCLUDED from the app** — adult-site intro,
  never ship it. 12 UNCERTAIN sounds ship but flagged "verify before posting".
- TypeMotion watermark drawn on export (corner, small). Toggle in settings
  (default ON — it is our brand; Ali decides if it can be turned off).
- SFX metadata from `sfx-manifest.md` (name, duration, FUNNY/SERIOUS beat tag).

### Step 4 — Voices (Gemini + offline)
- Script-to-Voice: user pastes script → Gemini TTS (user's own Google AI
  Studio API key, stored on-device only) — 22 languages, Urdu/Hindi/English
  first.
- Offline voices for en/hi (on-device TTS, no key needed) as fallback.
- Voice preview per voice (short sample), speed control.
- Transcription (Groq) only if the user adds a Groq key — optional, off
  by default. Audio sent to Groq must be disclosed in-app (privacy).

### Step 5 — Background remover + effects
- Background remover: ML Kit selfie segmentation (on-device TFLite, same
  approach as KineCut — model downloaded from Google, not copied from KineCut).
- Effects: GLSL shader set (LUT, HSL, brightness/contrast, vignette) +
  Flight Map VFX (our own map data, not KineCut's bins).
- Emoji accents: our own set (drawn/licensed, NOT KineCut's 154 WebPs).

### Step 6 — AI agent inside the app (FUTURE)
- An in-app agent that analyses a finished video and adds/edits SFX itself
  (picks beats from the SFX library, places them on the timeline, suggests
  music) — the feature Ali described 3 Dec 2026.
- Design only in Step 6 planning; build after Steps 2–5 are stable and
  the app is in Ali's hands.

---

## Open questions (for Ali — Step 2 needs answers)

1. **Export resolution:** target 1080p/30fps (recommended — matches Reels/Shorts/
   TikTok) or also 720p for slower phones? (KineCut only confirmed 720p.)
2. **Min SDK:** 26 (Android 8.0+, same as KineCut) or 24 to cover older phones?
   (26 recommended — fewer compatibility bugs.)
3. **Target SDK:** 34 now, or 35 (Android 15)? Play Store will require newer
   targets over time; 34 is the safe Step 2 choice.
4. **Watermark toggle:** can users turn the TypeMotion watermark off, or is it
   always on?
5. **Fonts at launch:** bundle ~20 starter fonts in the APK, or download all
   on demand? (Bundling 20 keeps the APK small; download needs internet.)
6. **Play Store:** publish under Ali's account or a parent's account?
   (Ali is 17 — Play developer account needs 18+; same constraint as before.)

## Blockers for Step 2
- **JDK 17 + Android SDK install on this VM: HALTED (Ali, 3 Dec ~17:00) — do
  NOT retry the install here.** Build moves to **Ali's laptop (Android
  Studio)** — Ali is installing it himself (he has Kotlin history: built an
  overlay-permission app before). Project ZIP v0.1 (7.6 MB) was sent to Ali
  3 Dec ~17:03 (link expires 5 Dec ~17:03); the stickers batch goes to him
  as an updated ZIP/folder next.
- **Shared Drive workflow (Ali, 3 Dec ~17:06):** the TypeMotion project/APK
  lives in ONE shared place (Google Drive, single updated copy) — Ali uploads
  his builds there, Muse uploads her changes there, both download from there.
  (Not the locked aliwebstudio account — a different Drive.)
- Open questions 1–6 above need Ali's answers before Step 2 design is final.
