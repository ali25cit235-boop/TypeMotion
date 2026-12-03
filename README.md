# TypeMotion — setup & build

Typography video maker for Android (Kotlin + Jetpack Compose).
Our own build, inspired by the KineCut feature set — new name, new UI,
no ads, no meme stickers.

## Decisions (Ali, 3 Dec 2026 — locked)
- Name: **TypeMotion**, package `com.typemotion.app`
- **NO ADS ANYWHERE** — no AdMob, no ad SDKs, not even on export.
- **NO meme stickers** (the copyrighted ones from KineCut).
- Watermark: our own **"TypeMotion"** (Step 3).
- SFX: 100 MyInstants sounds + 37 CC0 sounds bundled (see `app/src/main/assets/`).
- AI agent inside the app: **future phase (Step 6)**, not now.

## Environment needed (NOT installed on this VM yet — 3 Dec 2026)
1. **JDK 17** (Temurin/OpenJDK) — ~300 MB download, ~500 MB installed.
2. **Android SDK command-line tools** — ~150 MB download, then:
   - `platform-tools` (~15 MB), `build-tools;34.0.0` (~70 MB),
     `platforms;android-34` (~70 MB), `cmdline-tools;latest` (included above).
   - Total SDK footprint ≈ 500 MB–1 GB. Set `ANDROID_HOME` / `ANDROID_SDK_ROOT`.
3. **Gradle** — comes via the wrapper (`gradlew`, downloads Gradle 8.7 ≈ 130 MB
   on first run). No separate Gradle install needed.
4. **Kotlin** — comes via the Gradle plugin (2.0.20). No separate install.

Disk free on this VM: 115 GB — plenty.

## Build (once the SDK is installed)
```bash
cd ~/workspace/typemotion
export ANDROID_HOME=$HOME/Android/Sdk
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```
Note: the `gradlew` launcher script + `gradle-wrapper.jar` are NOT in this
skeleton yet — they are generated when the project is first opened in Android
Studio, or by running `gradle wrapper` once Gradle is installed. The
`gradle/wrapper/gradle-wrapper.properties` (Gradle 8.7) is already here.

## Project layout
```
typemotion/
├── PLAN.md                  — full build plan (steps 1–6)
├── settings.gradle.kts
├── build.gradle.kts         — AGP 8.5.2, Kotlin 2.0.20
├── gradle.properties
├── gradle/wrapper/          — Gradle 8.7
└── app/
    ├── build.gradle.kts     — compileSdk 34, minSdk 26, targetSdk 34
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml   — minimal permissions, NO ad permissions
        ├── java/com/typemotion/app/
        │   ├── MainActivity.kt   — placeholder home (shows SFX counts)
        │   └── ui/theme/Theme.kt
        ├── res/values/         — strings.xml, themes.xml
        └── assets/
            ├── sfx/            — 100 MyInstants MP3s + sfx-manifest.md
            └── sfx-cc0/        — 37 CC0 MP3s + MANIFEST.md
```

## SFX libraries — read before using
- `assets/sfx/` (MyInstants): user-uploaded **meme clips — NOT CC0/free**.
  Fine for analysis/scripting, but **check copyright before posting videos**
  that use them (especially music clips + famous show/game sounds).
  `#38 Hub Intro Sound` is an adult-site intro — **never use it**.
  12 sounds are UNCERTAIN (foreign lyrics/unknown content) — verify or skip.
- `assets/sfx-cc0/` (CC0): safe to use and post.
