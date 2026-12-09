# Radio India Smart Player — Native Android Internet Radio

**Download:** each push to `main` publishes a pre-release carrying a debug APK — see [Releases](https://github.com/adarshkoshy/RadioIndiaSmartPlayer/releases). Only the ten most recent pre-releases are kept; older builds are pruned periodically.

## Current development notes
- **OnlineRadioFM.in stations now play as native streams in Android Auto.** Each station page publishes its stream in an inline script as `var FILE = "https://stream.zeno.fm/..."`. The app reads that line, caches the stream URL and plays it with ExoPlayer, so the car gets queue, notification, lock-screen controls and equalizer for these stations. If the site changes its player markup the extractor stops matching, and only that source is affected.
- **The phone keeps the hidden WebView player for OnlineRadioFM.** Selecting an OnlineRadioFM station on the phone loads its original page in the background while the native screens stay visible, and the Now Playing transport button mutes/unmutes accessible website audio. Top-level links outside OnlineRadioFM are blocked instead of opening an external browser. Cross-origin frames may not expose state, and this website audio is not hosted by the Media3 service.
- **FM Radio remains capability-detection and handoff groundwork.** Hardware tuning requires a device-specific vendor backend, tuner service/JNI library and compatible audio routing. A generic Snapdragon label does not guarantee that those components are exposed to third-party apps.
- **CI policy:** the Android emulator smoke workflow has been removed at the user's request. The APK build/pre-release workflow remains enabled on pushes to main and manual dispatch.
- **Android Auto (v3.2):** the playback service is a Media3 `MediaLibraryService`, so the car head unit can browse **Favourites**, **Recently played** (plus a 5-station "Recent stations" root) and **All stations**, search by name, and start any of them without the phone UI, with heart/mute controls on the car. Android Auto is declared through `automotive_app_desc.xml`. **Favourites are imported automatically**: every station pinned on the phone appears in the car's Favourites folder, including website-directory favourites that have never been played — the car resolves their stream URL the first time one is tapped and persists it, and pinning/unpinning on the phone refreshes the car list live. OnlineRadioFM.in favourites are included too: the car reads the stream URL their page publishes (`var FILE`) on the first tap. Station identity is keyed by the station's own page URL, so stations sharing a relay no longer alias each other's names, and a stale cached stream is re-resolved instead of failing as "station does not play". This has not yet been run on a head unit or the Desktop Head Unit, and artwork depends on each station's HTTPS artwork URL.
- Development documentation: [Architecture](docs/ARCHITECTURE.md), [Build and release](docs/DEVELOPMENT.md), [Known limitations and roadmap](docs/KNOWN_LIMITATIONS.md).


## What's new in v3.3 — OnlineRadioFM stations in Android Auto
- **OnlineRadioFM stations now reach Android Auto.** `AutoLibrary.resolveDirectoryPageStream` reads the `var FILE = "..."` line that every OnlineRadioFM station page serves, so an OnlineRadioFM favourite is listed in the car's Favourites folder and plays through ExoPlayer after the first tap resolves and caches its stream URL.
- **The SQL exclusions for OnlineRadioFM are gone.** `CAR_PLAYABLE` and `getAllFavoritesPage` no longer filter `onlineradiofm` rows, so these stations also appear under All stations, Recently played, search and the 50-station queue once their stream is known.
- **The phone UI is unchanged.** Selecting an OnlineRadioFM station on the phone still opens the site's own player in the hidden WebView; the car uses the native stream.
- App version 3.3 (versionCode 15). No database schema change (still schema version 3).
- **27 JVM unit tests**, 0 failures: `AutoLibraryTest` 10, `ChallengerRegressionTest` 7, `EngineUnitTest` 8, `NowPlayingStateTest` 2.
- Not verified on a head unit or the Desktop Head Unit: no Android device or emulator is available in this build environment.

## What's new in v3.2 — Merged v3.1 + v3.0 fixes (Android Auto auto-import)
- **Merged the v3.1 and v3.0 lines into one release.** v3.1's native UI shell (adaptive shell, studio icons/motion, night theme, coil cache tuning), the now-playing bar and expanded player sheet, the Equalizer + bass/widen/loudness wiring, the network wake / DefaultLoadControl tuning, the Media3 notification plus the "Directory Radio Playback" notification with Mute/Stop for website stations, the car's heart/mute buttons, 50-item queue expansion, playback resumption, voice search and the `observeCarPlayableFingerprint` live refresh are all retained.
- **Android Auto favourites are now imported automatically.** Every station pinned on the phone appears in the car's Favourites folder — including website-directory favourites that have never been played (previously filtered out). The car resolves their stream URL on the first tap and writes it back to Room, and pinning/unpinning on the phone refreshes the car list without reconnecting. OnlineRadioFM.in favourites (website-owned audio) stay phone-only.
- **Fixed the v3.1 station-integration regressions** that made some stations unplayable or play the wrong station: `findByUrl`/`touchLastPlayed` are exact primary-key lookups again (no more aliasing through a shared `resolvedStreamUrl`); `resolvedUrlToTitle` only keeps streams owned by exactly one station; the car's play path re-checks a cached stream and re-resolves it when it no longer answers; and stale cache can no longer surface as "this station does not play".
- App version 3.2 (versionCode 14). No database schema change (still schema version 3, migrations 1→2→3).
- **26 JVM unit tests**, 0 failures: `AutoLibraryTest` 9, `ChallengerRegressionTest` 7, `EngineUnitTest` 8, `NowPlayingStateTest` 2.

## What's new in v3.0 — Runs like an app, not a browser
- **The websites now run invisibly; the UI is fully native.** RadioIndia.in and RadiosIndia.com are loaded by a hidden, zero-size WebView that only reads their listing pages. The Listen tab renders the extracted stations in a **native Compose grid** (artwork, name, one-tap play) — the sites' own players, ads, banners and navigation never appear on screen.
- **One-tap native playback from the web catalog.** Tapping a station card silently loads its station page in the hidden WebView, pulls the embedded stream list (`#radio-streams-json`), decrypts it exactly as the site's own web player does (AES-256-CFB; key derived from the page's `#last-update` timestamp, verified against the live site) and hands the resolved HTTPS stream straight to the native background ExoPlayer with the full v2.7–v2.9 stack (audio focus, retry, equalizer, sound boost).
- **The whole app is now native-first.** The Listen tab shows: source switcher (RadioIndia.in / RadiosIndia.com), Continue-listening chip, Add-stream form, and the native region browser; tapping a region opens that region's station grid read in the background. The Regions tab loads a region's station grid through the same hidden extractor instead of opening a visible browser page.
- App version updated to 3.0 (versionCode 12). Added the `media3-exoplayer-hls` module for the HLS (`.m3u8`) streams the directories broadcast. No database schema change; the WebView requires no new permissions.

## What was in v2.9 — Sound Boost
- **Bass boost, stereo widening and a loudness boost for the native background player**: the equalizer dialog (Tune button in the mini-player) gains a **Sound boost** section — a bass boost slider and a stereo width slider (both 0-100%) and a loudness boost slider (up to +10 dB) that helps with streams broadcasting at low volume.
- **Independent, failure-tolerant effects**: bass boost (`BassBoost`), stereo widening (`Virtualizer`) and loudness (`LoudnessEnhancer`) each attach to the same pre-generated audio session the equalizer uses. If the device's audio engine rejects one of them, the others keep working and the missing one simply stays inactive — the UI never blocks on it.
- **Nothing runs silently**: an effect is only enabled while its slider is above zero, so level 0 always means fully off, and stored strengths are re-applied before playback whenever the service starts.
- **All boost levels persist locally** (SharedPreferences: `fx_bass` / `fx_widen` / `fx_gain_mb`), exactly like the equalizer settings, and survive app restarts.
- App version updated to 2.9 (versionCode 11). No database schema change and no new permissions — the upgrade from v2.8 is a plain app update.

## What was in v2.8 — Equalizer & Stream Quality
- **Five-band equalizer for the native background player**: a new Tune button in the mini-player opens the equalizer — an enable switch, the device's own presets (Normal, Classical, Dance, Jazz, Pop, Rock, …) as chips, and per-band custom level sliders with frequency (60 Hz – 1 kHz…) and dB labels. The band count, frequency centers and level range are read from the device's audio engine at runtime, so they always match what the hardware supports.
- **Equalizer settings persist**: the enabled flag, the chosen preset and every custom band level are stored locally (SharedPreferences). Whenever the playback service starts, it re-attaches the equalizer to the player's audio session and re-applies your stored curve before enabling the effect — the sound stays the way you left it across app restarts.
- **Live stream quality readout**: while a native stream plays, the mini-player's health line shows what the stream actually delivers — codec (AAC / MP3 / Opus / FLAC / Dolby Digital…), sample rate, bitrate and channel layout, e.g. `LIVE RADIO • AAC • 44.1 kHz • 128 kbps • stereo`. Anything the stream doesn't advertise is simply omitted.
- **Engine details**: the player now owns a pre-generated, stable audio session id (`AudioManager.generateAudioSessionId` passed to `ExoPlayer.Builder.setAudioSessionId`) so the effect can attach before playback starts; audio Format changes are published from the service to the UI through shared in-process state.

## What was in v2.7 — Playback & Stability
- **One-tap retry after a stream failure**: when a live stream drops or fails to load, the mini-player's play button turns into a **reconnect** button that replays the last stream (prepare + play). The error message names the error and points at the retry button.
- **Playback health in the mini-player**: the status line shows **STREAM OFFLINE** / **BUFFERING** / **SLEEP TIMER SET** / **LIVE RADIO** (v2.8 appends the live stream quality when known) based on the actual player state instead of a static label.
- **Continue listening**: the Listen tab shows a resume chip for the most recently played native stream — one tap reconnects you to the station you listened to last, even after an app restart (remembered locally in SharedPreferences).
- **Playback service hardening** (`RadioPlaybackService`):
  - Media **audio attributes with automatic audio-focus handling** — the stream now ducks or pauses correctly against calls, navigation prompts and other media apps.
  - **Pause on becoming noisy** — playback pauses when headphones are unplugged instead of blasting from the speaker.
  - **Network wake mode** — a partial wake lock is held while buffering so live streams keep playing with the screen off.
  - **Clean task removal** — the service stops itself when the app task is swiped away and nothing is playing.

## What was in v2.6 — Second website source: RadiosIndia.com
- **RadiosIndia.com is now embedded alongside RadioIndia.in.** The Listen tab has a **Website source** switcher (Material 3 segmented buttons) to move between the two directories; the choice is remembered across app restarts and restored after process death.
- Both sites keep their own host allow-list: navigation stays inside RadioIndia.in / RadiosIndia.com (with and without `www`), and every other link is blocked from loading in the WebView.
- No deep links are hard-coded for RadiosIndia.com — its category URLs are not stable, so the app opens its home page and you browse categories within the site itself.
- **Website favourites now work for pages from either source** (previously only RadioIndia.in pages could be saved), and the Favourites list shows the full host + path so both sources are distinguishable.
- The Regions tab still deep-links into RadioIndia.in's per-state directories and points to the Listen source switcher for RadiosIndia.com.

## What was in v2.5 — Station Management
- **Edit any station**: name, stream URL, artwork URL, region, language and genre can all be updated from Discover or Favourites (station overflow menu → **Edit details**). The favourite flag and listening history are preserved; changing the stream URL merges into the destination row and removes the old entry.
- **Delete stations**: single-station delete with a confirmation dialog, or **multi-select bulk delete** — long-press a Discover card to enter selection mode, tick stations, then delete them all at once (Select all / Clear / Delete in the selection toolbar; system back exits selection mode).
- **Import / export the catalogue**: the Discover overflow menu offers **Import stations** and **Export stations** through the system file picker (SAF). Export writes a human-readable JSON file (`radio-india-stations.json`); import parses it, validates every entry (HTTPS URLs only) and merges it into the catalogue, keeping your local favourite flags and history. Malformed or non-HTTPS entries are skipped and reported.
- **Better organization and selection controls**: a sort control (Title A–Z, Title Z–A, Recently played) for Discover, a favourite star toggle on every Discover card, and a management menu on Favourites entries (edit details / remove from favourites).

## What was in v2.4 — Native Discover & Station Catalogue
- Native **Discover** tab with **search by station name** and **filters for region, language and genre**.
- Add Stream form with station name, stream URL, artwork URL, region, language, genre and a favourite option.
- Room database stores region, language and genre (schema version 2), with an **automatic in-place migration from the v2.3 database** (`ALTER TABLE`, favourites and history preserved).
- Discover results show station artwork and metadata (region • language • genre) and can be played directly, with background playback, lock-screen controls and the mini-player.

## Import / export file format
```json
{
  "app": "in.radioindia.smartplayer",
  "format": "radioindia-stations",
  "version": 2,
  "exportedAt": 1760000000000,
  "stationCount": 3,
  "stations": [
    {
      "title": "Example Radio",
      "url": "https://example.com/stream",
      "artworkUrl": "https://example.com/logo.png",
      "isFavorite": true,
      "region": "Kerala",
      "language": "Malayalam",
      "genre": "Music"
    }
  ]
}
```
Listening history (`lastPlayedAt`) is device-local and never exported, so imports never distort the receiving device's Recently played ordering.

## Data and privacy
Station names, direct stream URLs, artwork URLs, region, language, genre, favourite state and last-played timestamps are stored locally in Room. The equalizer configuration (enabled flag, preset, band levels) and the sound boost levels (bass, stereo width, loudness gain) are stored locally in SharedPreferences. None of it is uploaded by this app. Export only happens when you choose a file through the system picker; import only reads files you pick. The last-played station remembered for the resume chip is also device-local.

## Website boundary (RadioIndia.in & RadiosIndia.com)
RadioIndia.in, RadiosIndia.com and OnlineRadioFM.in remain the directory authorities. The hidden, invisible WebView only reads pages those sites publish to any browser (directory listings and each station page's own embedded stream data) — the sites' players, ads and banners are never rendered on screen, audio is never proxied or rehosted, and playback happens in the app's native player with the station's own name and artwork shown in the media notification. Navigation inside each hidden WebView stays limited to that source's own hosts; OnlineRadioFM pages are loaded invisibly and external top-level navigation is blocked. The native Discover catalogue is built from user-added authorized streams and imported files you choose.

## Upgrade notes (v2.8 → v2.9)
- No schema change: database stays at schema version 2, so the upgrade from v2.8 is a plain app update (coming from v2.3/v2.4, `MIGRATION_1_2` still applies).
- No new permissions. Bass boost, stereo widening and the loudness boost attach to the app's own audio session, which needs no extra permission.
- The sound boost effects apply to the **native background player** only; audio played inside the WebView sites keeps using the sites' own players.
- Boost levels default to 0 (off) after the update, so existing listeners hear no change until they move a slider. If a device's audio engine does not support one of the effects, its slider simply stays inactive without affecting the others.

## Build
1. Open in Android Studio with Android SDK 36 (Gradle 8.11.1+ required by AGP 8.9.2).
2. Sync Gradle. Dependencies: AGP 8.9.2, Kotlin 2.2.0, KSP 2.2.0-2.0.2, Room 2.7.1, Coil Compose 2.7.0, Media3 1.11.1 and activity-compose 1.10.0 (SAF result APIs). Kotlin sources escape the `in` package segment with backticks (`package \`in\`.radioindia.smartplayer`) because `in` is a Kotlin keyword.
3. Build via **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Test: play a stream and open the equalizer from the mini-player (Tune button); pick a preset and confirm the sound changes; adjust the Sound boost sliders (bass / width / gain) and confirm each one changes the sound while above zero and is silent at zero; verify all boost levels survive an app restart; check the status line shows codec/bitrate while playing; re-test v2.8 items — equalizer toggle, presets and custom bands; and the v2.7 items — screen-off playback, headphone unplug, airplane-mode reconnect, resume chip and call ducking.


The build is verified both in CI and locally: `gradle :app:assembleDebug` produces `app/build/outputs/apk/debug/app-debug.apk`, and `gradle :app:testDebugUnitTest` runs the 26 JVM tests with 0 failures (JDK 17, Gradle 8.11.1, Android SDK 36, build-tools 36.0.0).

## Remaining work
- The debug APK builds and the 26 JVM unit tests pass; physical-device QA (extraction reliability across site changes, playback, effects, Android Auto on a head unit or the Desktop Head Unit) is still pending, and `UiSmokeTest` has not been run on a device or emulator.
- The extraction scripts target the directories' current page markup; if either site is redesigned, the listing harvester or the stream decryption may need updating.

This independent app is not affiliated with RadioIndia.in, RadiosIndia.com or any broadcaster.
