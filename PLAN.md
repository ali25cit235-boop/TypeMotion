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
| 9 | **Gemini API auto-edit (AI edits the video per script) = FUTURE** — after Step 6 planning, NOT in this batch. **UI = KineCut's as-is for now; UI redesign/changes ONLY when Ali says what to change (Ali, 3 Dec ~19:28).** |
| 10 | **UI REDESIGN — FULL BRIEF (Ali, 3 Dec ~19:20; PARKED — Ali, 3 Dec ~19:28: pehle KineCut ka UI as-is use hoga, changes sirf tab jab Ali bataye):** build the BEST UI using the UI/UX Pro Max skill + all other website/design skills. **Liquid Glass, fully transparent** surfaces everywhere. **NO blue colours** — premium colours only, Muse's best judgment. **Dark mode + Light mode** (both, fully working). **ALL fonts downloaded/bundled** — every font in the app, working offline (copy 100 OFL TTFs (101 total bundled; Luckiest Guy is Apache-2.0, excluded) from `~/workspace/kinecut-apk/extracted/assets/fonts/` — creator permission + OFL; measure total size and report). **ALL styles downloaded/bundled** — every text style working offline. **Best Liquid Glass animations, Muse's judgment** (M3 Expressive springs, shared-element transitions, micro-interactions, bottom sheets) + any other best-in-class touches Muse judges fit. **Work in PARTS, smaller first** (Ali, 3 Dec ~19:21). Build goes through **GitHub Actions only** (run #1 already succeeded) — **NEVER retry the SDK install** on VM or server. |

---

## BUILD SEQUENCE — CORRECTED (Ali, 3 Dec ~19:24)

UI redesign goes LAST. Clone ALL KineCut features first, then change the UI at the very end. (Coordinator redirect after Ali was unhappy UI started first.)

| Part | PLAN.md step | What |
|---|---|---|
| A | Step 2 | **DONE 3 Dec 2026** — commit 356720d; run 47132761498 SUCCESS; APK `typemotion-debug-apk` 78,679,790 bytes (~75.0 MB). Core editor: text input → animated typography on 9:16 canvas, font picker, 5 text animations to start, per-line timeline timing, preview player, export MP4 1080×1920 30fps on-device, foreground-service export with progress. |
| B | Step 3 | **DONE 3 Dec 2026** — commit 9d8c1bd; run 47135541903 SUCCESS; APK `typemotion-debug-apk` 78,794,973 bytes (~75.1 MB). SFX browser (two tabs Meme/Safe), stickers browser, sticker entry animations per Step 3 spec, TypeMotion watermark on export. ⚠️ Known gap: export is video-only, no audio mixdown yet — carried into Part C. |
| C | Step 4 | Voices: Gemini TTS (user's own Google AI Studio key, on-device only) + offline voices fallback. **IN PROGRESS — spawned 3 Dec 2026 (Part C agent). Includes audio mixdown into export (SFX + voice), the Part B gap.** |
| D | Step 5 | Background remover (ML Kit on-device) + effects (GLSL shader set). |
| E (LAST) | Decision 10 | UI redesign: Liquid Glass, no blue, premium colours, dark+light modes, all fonts/styles bundled. |

Everything cloned EXCEPT ads — and NO meme stickers either (copyrighted, Decision 3 locked; the 114 generic stickers stay). Regression rule + future-proof navigation (extensible bottom nav/sections, one consistent motion system, no dead-end design) apply to every part.
Parked UI theme work (Part 1, stopped 19:25): `ui/theme/Theme.kt` (312 lines) + `ui/theme/Type.kt` (196 lines) kept — signature-compatible with MainActivity, font loading try/catch with Default fallback, no conflict with Parts A–D; Part E will refine/replace them. Glass components were never started.

## FINAL SPEC (Ali, 3 Dec ~19:28 — SUPERSEDES the redesign plan above)

**Faithful clone, stopgap version.** Everything WORKING exactly like the reference app. Only TWO changes allowed:
1. **NAME = TypeMotion** (package `com.typemotion.app` — done; verified 19:29: zero "KineCut" strings anywhere in `app/src/main/`).
2. **Ads removed** (no AdMob, no ad SDKs, no ad permissions).

Everything else — UI, screens, flows, features — the reference app's, SAME, as-is. **NO redesign, NO extra improvements, NO new touches** in this version. The Liquid Glass / premium UI brief (Decision 10) stays PARKED. Any change (including UI) happens ONLY when Ali tells us what to change, later. Later updates come after this working clone.
**Process:** Parts A–D in order; push to GitHub after EACH part (server bridge) so the repo updates fast and each build verifies. Report after each part: what was cloned, what was pushed, build status. APK download by Ali himself (browser download task stopped).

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

### Step 2 — Core editor (DONE — Part A, 3 Dec 2026, commit 356720d; GitHub Actions run 47132761498 SUCCESS; APK artifact `typemotion-debug-apk` 78,679,790 bytes ~75.0 MB)
- [x] Text input → animated typography on a 9:16 canvas (1080×1920).
- [x] Font picker: all 100 OFL fonts from FontRegistry (Main/Caption/Language + search, live preview).
- [x] Text animations: pop-in, typewriter, slide, fade, bounce (5 starters, from TextStylePresets).
- [x] Timeline: per-line timing (~3.7 w/s, min 0.8s/line, 150ms gaps; drag a block to move its start).
- [x] Preview player (Compose + Canvas) + **export to MP4 1080×1920, 30 fps**
  via MediaCodec/MediaMuxer (no server, on-device). Shared `AnimationMath.entranceState`
  engine drives preview + export, so preview = export frame-for-frame.
- [x] Foreground-service export with progress notification (ExportService; saves to Movies/TypeMotion via MediaStore, then Done/Share).
- [x] Home/Projects screen replaces Step 1 placeholder (project list, delete, auto-save to SharedPreferences JSON); extensible bottom nav — Sounds (Step 3), Voices (Step 4), Effects (Step 5), AI Agent (Step 6) open labelled "coming in Step N" screens.
- [x] "TypeMotion" watermark hook drawn on preview + export (draw hook in FrameRenderer; toggle comes in Step 3).
- Known limits: export is CPU-bound (pure-Kotlin ARGB→YUV, ~1 min for a ~10s clip on a mid-range phone — GPU path is a later optimisation); timeline duration via slider/"Auto duration"/"Re-time all", not edge-drag; no on-device runtime test yet — Ali to smoke-test (new project → type script → play preview → export).
- Build fixes on the way: `drawIntoCanvas` missing import (diagnosed via Checks API annotations after a temporary workflow diagnostic step, removed after green); FilterChip `@OptIn`; LinearProgressIndicator Float overload; `kotlinx-coroutines-android:1.8.1` added as an explicit dep (matches BOM 2024.09.00).

### Step 3 — SFX library + stickers + TypeMotion watermark (DONE — Part B, 3 Dec 2026, commit 9d8c1bd; GitHub Actions run 47135541903 SUCCESS; APK artifact `typemotion-debug-apk` 78,794,973 bytes ~75.1 MB; +115 KB vs Part A, assets unchanged)
- [x] SFX browser: two tabs — Meme (99 MyInstants, #38 excluded, copyright warning shown in-app) + Safe (37 CC0). Tap to preview (MediaPlayer), add at playhead, per-clip volume slider. Metadata (name, duration, FUNNY/SERIOUS beat tag) from manifests.
- [x] Stickers browser: all 114 GIFs in 7 categories (Impact 5, Effect 27, Reaction 30, Celebration 15, Pointer 19, Text 14, Money 4). Static first-frame grid; tap for animated preview; add at playhead; drag on canvas to move, drag timeline block to move in time; size (10–90%) + on-screen duration (1–10s) sliders.
- [x] Sticker entry animations: exactly the 9 spec options + 0.2–1.5s slider, default pop-in 0.4s. Implemented in the shared `AnimationMath` engine (`stickerEntranceState`, `rotationDegrees` on `EntranceState`); export bakes entry animation into frames via `FrameRenderer.drawSticker` — preview = export. GIF loops underneath.
- [x] TypeMotion watermark toggle in the editor (default ON), wired to preview + export.
- [x] Bottom-nav Sounds tab opens the real library (preview-only standalone screen); Voices/Effects/AI Agent slots unchanged for Steps 4–6.
- Implementation notes: NO Coil added — animated GIF preview/canvas/export all use platform `android.graphics.Movie` (one GIF path, zero new deps; ThreadLocal Movie cache; static-first-frame fallback). No other new deps; no SDK/Gradle install attempted. Step 2 projects load cleanly (new JSON keys default to empty/watermark-on).
- ⚠️ KNOWN GAP (carried into Part C): **exported MP4 is video-only — no audio mixdown yet.** Placed SFX play during preview playback and their timing/volume are stored on the timeline, but they are NOT mixed into the export. Mixing (MP3 decode → AAC encode → mux) is a Part C prerequisite, since voices are also useless without audio in export.
- Original spec (kept for reference — implemented above): sticker browser (categories, tap to preview, drag/place on timeline, resize + move freely); sticker entry animations (9 options + 0.2–1.5s slider, default pop-in 0.4s, runs once on entry, GIF loops underneath; Compose Animatable/AnimatedVisibility + GraphicsLayer; export bakes entry animation into frames — one animation engine for text + stickers); SFX browser (Meme/Safe tabs, tap to preview, place on timeline, volume control); SFX #38 EXCLUDED (adult-site intro, never ship); 12 UNCERTAIN sounds flagged "verify before posting"; watermark on export (corner, small), toggle in settings, default ON; SFX metadata from `sfx-manifest.md` (name, duration, FUNNY/SERIOUS beat tag). 13 copyrighted/celebrity clips from the first sticker pack excluded (listed in STICKERS.md). Giphy content is user/brand uploaded, not CC0 — keep source URLs in STICKERS.md for attribution if ever needed.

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
5. **Fonts at launch: ANSWERED (Ali, 3 Dec ~19:20) — bundle ALL fonts downloaded in the APK** (100 OFL TTFs — 101 total bundled; Luckiest Guy excluded, Apache-2.0), not ~20, not on-demand only.
6. **Play Store:** publish under Ali's account or a parent's account?
   (Ali is 17 — Play developer account needs 18+; same constraint as before.)

## Blockers for Step 2 — RESOLVED 3 Dec 2026
- **SDK install on this VM: HALTED — do NOT retry, ever.** Build moved to
  **GitHub Actions** — WORKING: run #1 "Android Build" succeeded 3 Dec 19:02
  PKT, APK artifact `typemotion-debug-apk` (~64 MB) produced. Push path:
  server bridge (EC2 `~/typemotion-git/TypeMotion`, deploy key "TypeMotion
  Server", `GIT_SSH_COMMAND="ssh -i ~/.ssh/id_github_typemotion"`).
  Ali's laptop Android Studio is a second build path, not needed for this.
- Open questions 1–4, 6 still open (Ali's answers pending); Q5 answered above.
