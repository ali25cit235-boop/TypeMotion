# SFX Library — Manifest

Local sound-effects library for Ali's video work (Remotion videos for @zyvora.ali, ZYVORA shop reels, YouTube AI channel, personal Instagram videos).
Built 1 Dec 2026. All sounds are short, clean one-shots for video editing. No signup, no payment, no attribution required for any file.

**Totals: 37 sounds, 0.52 MB.** All files MP3. Every file was verified with `ffprobe` (real audio, duration recorded below).

## Sources (chosen)

- **RezaParsian/free-sfx-bgm-pack** (GitHub, `master` branch) — 40 code-synthesized SFX, CC0 1.0, zero samples / zero copyright risk. Chosen for: whoosh, pop, click, ding, tick, riser, impact, sparkle, success chime, notification — clean synthesized sounds that fit motion-graphics timing exactly. Repo: https://github.com/RezaParsian/free-sfx-bgm-pack
- **Barty-Bart/motion-graphics — skills/sound-effects/sfx** (GitHub, `main` branch) — 110 bundled OGGs, all CC0 1.0, from Kenney packs and Freesound CC0 creators, with a per-file manifest (source URL + licence). Chosen for: real recorded variety (whooshes, swooshes, pops, impacts, thuds) to complement the synthesized Reza sounds, and for the curated 'default kit' top picks. Repo: https://github.com/Barty-Bart/motion-graphics
- Kenney packs direct from kenney.nl were **not** used: kenney.nl returns HTTP 403 to this VM's downloads (even the pack pages), so the Kenney sounds here come via the Barty bundle instead, which ships the same CC0 Kenney files with licence info.
- Soundza/SoundKit was **not** used: its sounds are embedded as base64 inside registry files rather than plain audio files, so it was not a clean source for a local library.
- Skipped by rule: Freesound and Pixabay direct downloads (Freesound needs a free account to download; Pixabay individual downloads were not needed once the two GitHub packs covered every category). Mixkit was not used: its licence forbids redistributing sounds as a standalone pack, so Mixkit sounds are not stored in this library — fetch them per-project if ever needed.

## Licence notes

- **CC0 1.0 (public domain):** every file in this library. Free for commercial use, no attribution required. Crediting the original creators is appreciated but optional.
- Reza files are synthesized from code (no recordings), so there is no performer/sample copyright and no Content ID risk from the sound itself.
- Barty files are OGG previews converted here to MP3 (libmp3lame q4); original source URLs are listed per file below so any file can be re-fetched in original quality.
- Nothing in this library is NC (non-commercial), unclear-licence, or attribution-required. When in doubt a file was left out.

## Files

| File | Category | Use in videos | Duration | Size | Source | Licence |
|---|---|---|---|---|---|---|
| `whoosh-01.mp3` | whoosh | Scene cuts, fast transitions, title reveals | 0.95s | 19.9 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/whoosh_transition.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `whoosh-02.mp3` | whoosh | Short whoosh for quick cuts / swipe-ins | 0.42s | 9.7 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/whoosh_short.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `whoosh-03.mp3` | whoosh | Classic full whoosh (default kit pick) | 0.42s | 8.2 KB | https://freesound.org/people/qubodup/sounds/60013/ | CC0 1.0 |
| `pop-01.mp3` | pop | Bubble/pop for stickers, emojis, pop-ins | 0.13s | 3.6 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/pop_bubble.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `pop-02.mp3` | pop | Neutral pop for bullet/text pop-ins (default kit pick) | 0.11s | 2.2 KB | https://freesound.org/people/ethernel0/sounds/776016/ | CC0 1.0 |
| `pop-03.mp3` | pop | Short percussive pop for UI elements | 0.09s | 1.9 KB | https://freesound.org/people/Narjara/sounds/527522/ | CC0 1.0 — Narjara via Freesound (CC0; credit given voluntarily) |
| `click-01.mp3` | click | Clean UI click for buttons / taps | 0.07s | 2.6 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/ui_click.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `click-02.mp3` | click | Double-click for selections / toggles | 0.20s | 5.1 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/ui_double_click.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `click-03.mp3` | click | Classic click (default kit pick) | 0.09s | 3.6 KB | https://freesound.org/people/adh.dreaming/sounds/671105/ | CC0 1.0 |
| `ding-01.mp3` | ding | Bright ding for highlights / callouts | 0.55s | 12.3 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/coin_ping.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `ding-02.mp3` | ding | Soft bell ding for small reveals | 1.00s | 21.0 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/terminal_bell.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `ding-03.mp3` | ding | Confirmation ding (Kenney interface) | 0.28s | 2.6 KB | https://kenney.nl/assets/interface-sounds | CC0 1.0 — Kenney (kenney.nl), CC0; credit optional |
| `swoosh-01.mp3` | swoosh | Paper swipe swoosh for slide transitions | 0.30s | 7.2 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/swipe_paper.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `swoosh-02.mp3` | swoosh | Airy swoosh for movement / pans | 0.30s | 2.7 KB | https://freesound.org/people/migoreng1/sounds/786514/ | CC0 1.0 — migoreng1 via Freesound (CC0; credit optional) |
| `swoosh-03.mp3` | swoosh | Classic swoosh for whip-pans | 2.14s | 17.6 KB | https://freesound.org/people/Halgrimm/sounds/169867/ | CC0 1.0 — Halgrimm via Freesound (CC0; credit optional) |
| `transition-sweep-01.mp3` | transition sweep | Reverse sweep for scene changes | 0.75s | 15.9 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/rewind_sweep.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `transition-sweep-02.mp3` | transition sweep | Woosh sweep for transitions | 1.50s | 23.0 KB | https://freesound.org/people/florianreichelt/sounds/683096/ | CC0 1.0 — florianreichelt via Freesound (CC0; credit optional) |
| `transition-sweep-03.mp3` | transition sweep | Swipe sweep for slide changes | 0.84s | 15.9 KB | https://freesound.org/people/LilMati/sounds/702773/ | CC0 1.0 — LilMati via Freesound (CC0; credit optional) |
| `success-chime-01.mp3` | success chime | Success / win chime for good news, offer reveals | 1.50s | 30.7 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/success_chime.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `success-chime-02.mp3` | success chime | Glass chime for clean success moments (Kenney) | 0.27s | 2.2 KB | https://kenney.nl/assets/interface-sounds | CC0 1.0 — Kenney (kenney.nl), CC0; credit optional |
| `tick-01.mp3` | tick | Short cut tick for counters / edits on the beat | 0.09s | 3.1 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/cut_tick.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `tick-02.mp3` | tick | Single countdown tick | 0.09s | 3.1 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/countdown_tick_single.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `tick-03.mp3` | tick | Prompt tick for typing / step reveals | 0.05s | 2.1 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/prompt_tick.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `tick-04.mp3` | tick | Click-tick for small UI steps (default kit pick) | 0.02s | 1.2 KB | https://freesound.org/people/Squirrel_404/sounds/683048/ | CC0 1.0 |
| `thud-01.mp3` | thud | Deep thud for heavy landings / emphasis | 1.60s | 32.7 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/impact_deep.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `thud-02.mp3` | thud | Soft heavy thud (Kenney impact) | 0.53s | 3.1 KB | https://kenney.nl/assets/impact-sounds | CC0 1.0 — Kenney (kenney.nl), CC0; credit optional |
| `thud-03.mp3` | thud | Soft drum-like thud for title stamps | 0.75s | 9.3 KB | https://freesound.org/people/DeVern/sounds/524817/ | CC0 1.0 — DeVern via Freesound (CC0; credit given voluntarily) |
| `sparkle-01.mp3` | sparkle | Magic sparkle for shine / premium reveals | 1.70s | 34.7 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/sparkle_magic.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `sparkle-02.mp3` | sparkle | Bright triangle ping for sparkle accents | 3.54s | 24.7 KB | https://freesound.org/people/cabled_mess/sounds/349504/ | CC0 1.0 — cabled_mess via Freesound (CC0; credit optional) |
| `riser-01.mp3` | riser | Tension riser building to a reveal | 2.60s | 52.1 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/riser_tension.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `riser-02.mp3` | riser | Subtle cinematic riser (default kit pick) | 2.01s | 15.2 KB | https://freesound.org/people/BeaconStudio/sounds/859482/ | CC0 1.0 |
| `riser-03.mp3` | riser | Short riser for quick build-ups | 2.46s | 39.2 KB | https://freesound.org/people/syntheffects/sounds/685256/ | CC0 1.0 — syntheffects via Freesound (CC0; credit optional) |
| `impact-01.mp3` | impact | Bright impact hit for title slams | 0.55s | 12.3 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/impact_bright.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `impact-02.mp3` | impact | Cinematic boom impact for big moments | 3.00s | 59.7 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/boom_cinematic.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `impact-03.mp3` | impact | Soft impact for gentle emphasis (default kit pick) | 0.27s | 3.2 KB | https://freesound.org/people/peoplearehappy/sounds/841274/ | CC0 1.0 |
| `notification-01.mp3` | notification | Notification ding for alerts / message pops | 0.85s | 17.9 KB | https://github.com/RezaParsian/free-sfx-bgm-pack (audio-pack/mp3/sfx/notification_ding.mp3) | CC0 1.0 (code-synthesized, no samples) |
| `notification-02.mp3` | notification | Soft notification bell | 0.69s | 12.9 KB | https://freesound.org/people/LegitCheese/sounds/571513/ | CC0 1.0 — LegitCheese via Freesound (CC0; credit optional) |

## Original filenames (for re-fetching)

- `whoosh-01.mp3` ← `whoosh_transition.mp3`
- `whoosh-02.mp3` ← `whoosh_short.mp3`
- `whoosh-03.mp3` ← `kit/whoosh.ogg`
- `pop-01.mp3` ← `pop_bubble.mp3`
- `pop-02.mp3` ← `kit/pop.ogg`
- `pop-03.mp3` ← `pop/fs527522.ogg — Narjara via Freesound (CC0; credit given voluntarily)`
- `click-01.mp3` ← `ui_click.mp3`
- `click-02.mp3` ← `ui_double_click.mp3`
- `click-03.mp3` ← `kit/click.ogg`
- `ding-01.mp3` ← `coin_ping.mp3`
- `ding-02.mp3` ← `terminal_bell.mp3`
- `ding-03.mp3` ← `ding/kenney-interface-confirmation-001.ogg — Kenney (kenney.nl), CC0; credit optional`
- `swoosh-01.mp3` ← `swipe_paper.mp3`
- `swoosh-02.mp3` ← `transition/fs-786514-swoosh-v2.ogg — migoreng1 via Freesound (CC0; credit optional)`
- `swoosh-03.mp3` ← `whoosh/fs-169867-swoosh.ogg — Halgrimm via Freesound (CC0; credit optional)`
- `transition-sweep-01.mp3` ← `rewind_sweep.mp3`
- `transition-sweep-02.mp3` ← `transition/fs-683096-woosh.ogg — florianreichelt via Freesound (CC0; credit optional)`
- `transition-sweep-03.mp3` ← `transition/fs-702773-swipe-wav.ogg — LilMati via Freesound (CC0; credit optional)`
- `success-chime-01.mp3` ← `success_chime.mp3`
- `success-chime-02.mp3` ← `ding/kenney-interface-glass-001.ogg — Kenney (kenney.nl), CC0; credit optional`
- `tick-01.mp3` ← `cut_tick.mp3`
- `tick-02.mp3` ← `countdown_tick_single.mp3`
- `tick-03.mp3` ← `prompt_tick.mp3`
- `tick-04.mp3` ← `kit/tick.ogg`
- `thud-01.mp3` ← `impact_deep.mp3`
- `thud-02.mp3` ← `impact/kenney-impact-impactsoft-heavy-000.ogg — Kenney (kenney.nl), CC0; credit optional`
- `thud-03.mp3` ← `impact/fs524817.ogg — DeVern via Freesound (CC0; credit given voluntarily)`
- `sparkle-01.mp3` ← `sparkle_magic.mp3`
- `sparkle-02.mp3` ← `ding/fs-349504-triangle-open-04.ogg — cabled_mess via Freesound (CC0; credit optional)`
- `riser-01.mp3` ← `riser_tension.mp3`
- `riser-02.mp3` ← `kit/riser.ogg`
- `riser-03.mp3` ← `riser/fs-685256-riser-sound-effect-short-wav.ogg — syntheffects via Freesound (CC0; credit optional)`
- `impact-01.mp3` ← `impact_bright.mp3`
- `impact-02.mp3` ← `boom_cinematic.mp3`
- `impact-03.mp3` ← `kit/impact.ogg`
- `notification-01.mp3` ← `notification_ding.mp3`
- `notification-02.mp3` ← `ding/fs-571513-soft-notifications-bell-ding-d.ogg — LegitCheese via Freesound (CC0; credit optional)`

## Categories covered

- click: 3
- ding: 3
- impact: 3
- notification: 2
- pop: 3
- riser: 3
- sparkle: 2
- success chime: 2
- swoosh: 3
- thud: 3
- tick: 4
- transition sweep: 3
- whoosh: 3

All 13 requested categories are covered: whoosh, pop, click, ding, swoosh, transition sweep, success chime, tick, thud, sparkle, riser, impact, notification.
