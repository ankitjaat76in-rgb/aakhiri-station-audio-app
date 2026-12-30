# Demo 1: Aakhiri Station — Android Audio Story App

A production-ready, offline-first **Android Audio Story App** built with **Kotlin, Jetpack Compose (Material 3), and AndroidX Media3 (`ExoPlayer` + `MediaSessionService`)**, featuring a sleek dark-mode UI and a complete **10-part Hindi/Hinglish mystery audio drama** (*"Demo 1: Aakhiri Station"*) with authentic Indian neural voices and FFmpeg auto-ducked SFX/BGM.

---

## Highlights

- **True Background & Screen-Off Playback:** `AudioPlaybackService` extends `MediaSessionService` with `foregroundServiceType="mediaPlayback"`, `C.WAKE_MODE_LOCAL`, audio-focus handling, headphone-disconnect pause, and rich lock-screen / notification controls (Play, Pause, Next Part, Previous Part, Seek bar).
- **Auto-Advance Across All 10 Parts:** Part 1 → Part 10 plays seamlessly even while the phone screen is locked.
- **Zero-Server Local-First Design:** All audio MP3s, `catalog.json`, cover art, bookmarks, playback speed, and exact resume timestamps stay 100% on-device.
- **Authentic Indian Neural Voice Pipeline (Zero Server Cost):**
  - **Narrator:** `hi-IN-MadhurNeural` (`-8Hz`, `-10%`, warm storytelling EQ)
  - **Aarav:** `hi-IN-MadhurNeural` (`+5Hz`, `+5%`, youthful crisp EQ)
  - **Meera:** `hi-IN-SwaraNeural` (`+0Hz`, `+0%`, clear brave tone)
  - **Station Master:** `hi-IN-MadhurNeural` (`-18Hz`, `-20%`, deep raspy EQ + eerie room echo)
  - **PA Announcement:** `hi-IN-SwaraNeural` (`-4Hz`, `-15%`, Indian railway loudspeaker bandpass + platform echo)
  - **Raghav:** `hi-IN-MadhurNeural` (`-12Hz`, `-3%`, distinct mid-low presence EQ)
  - **Drop-In Overrides:** Put ElevenLabs / Sarvam AI / Cartesia `.mp3` clips in `audio_pipeline/overrides/part_XX/line_YYY.mp3` and re-run `generate_audio.py` with zero code change.
- **Cinematic Procedural SFX & BGM:** Rain, thunder, moving train rail rhythm, locomotive horn, brake screech, echoing brass station bell, wet gravel footsteps, creaking door, clock stopping at 2:15 AM, heavy diversion lever, collapsing bridge, suspense drone, and heartbeat pulse—mixed with **FFmpeg `sidechaincompress` auto-ducking** (Voice 100%, SFX/BGM 20–30%).
- **Clean Monetization Slots:** Non-intrusive bottom banner ad slot (`320×50`) and optional native card ad slot in Library (zero full-screen popups).

---

## Project Structure

```text
aakhiri-station/
├── .github/workflows/build-apk.yml     # Auto audio-gen + APK build + GitHub Release link
├── audio_pipeline/
│   ├── voices.json                     # Modular Indian neural voice & mix config
│   ├── requirements.txt                # edge-tts
│   ├── sfx_generator.py                # Procedural zero-copyright SFX & BGM synthesizer
│   ├── generate_audio.py               # Edge-TTS + SSML/pause splicing + FFmpeg mixer
│   ├── scripts/part_01.json..part_10.json
│   └── overrides/                      # Zero-code drop-in folder for ElevenLabs/Sarvam/Cartesia
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml         # Foreground service & notification permissions
│       ├── assets/audio/               # Bundled part_01.mp3..part_10.mp3 + catalog.json
│       ├── res/drawable-nodpi/         # Cinematic cover artwork
│       └── java/com/aakhiristation/app/
│           ├── AudioStoryApplication.kt
│           ├── MainActivity.kt
│           ├── data/                   # StoryModels, StoryRepository, PreferencesStore
│           ├── playback/               # AudioPlaybackService (Media3), PlaybackManager
│           └── ui/                     # Theme, MainViewModel, components, 5 Compose screens
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

---

## Quick Start: Regenerate Audio Locally

```bash
sudo apt-get install -y ffmpeg
pip install -r audio_pipeline/requirements.txt
python3 audio_pipeline/generate_audio.py          # uses cache; adds overrides
python3 audio_pipeline/generate_audio.py --force  # re-synthesizes all lines
```

## Build APK Locally

```bash
gradle assembleDebug assembleRelease
# Outputs:
#   app/build/outputs/apk/debug/app-debug.apk
#   app/build/outputs/apk/release/app-release.apk
```

## Get a Direct APK Download Link via GitHub Actions

1. Push this folder to a new GitHub repository (`main` branch).
2. GitHub Actions automatically runs **Build Android APK (Aakhiri Station)** (generating audio if `assets/audio/` isn't committed, then compiling debug & release APKs).
3. Open the repository's **Releases** tab to get a **direct downloadable link** for `AakhiriStation-release.apk` (and `AakhiriStation-debug.apk`), or download from **Actions → Artifacts**.
4. For Google Play publishing, replace `signingConfig = signingConfigs.getByName("debug")` in `app/build.gradle.kts` with your release keystore secrets.
