# Architecture

## Application structure

Radio India Smart Player is a native Kotlin Android application using Jetpack Compose and Material 3.

| Area | Responsibility |
|---|---|
| MainActivity.kt | Compose host, navigation, station selection, player-controller connection and app state |
| RadioPlaybackService.kt | Media3 ExoPlayer and MediaSessionService for direct authorized internet-radio streams |
| WebCatalog.kt | Hidden WebView catalogue reader for supported sources that the app currently integrates with programmatically |
| OnlineRadioPlayerScreen.kt | Invisible, attached WebView host for OnlineRadioFM's own station page/player |
| StationCatalog.kt and data/ | Room station persistence, favourites and listening history |
| Equalizer.kt | Audio effects attached to the Media3 audio session |
| FmRadioCapability.kt | FM feature/installed-system-app capability hints; not a tuner driver |

## Playback paths

### Native Media3 path

User-provided or supported-directory stream URLs are validated and passed to the app's Media3 service. The service owns the ExoPlayer and MediaSession. This path supports background playback, notification/lock-screen controls, audio focus, retry, equalizer and stream metadata when available.

### OnlineRadioFM.in path

OnlineRadioFM station pages are loaded in an invisible, attached in-app WebView while the native Compose screens remain visible. The website's own player is used. Top-level navigation to hosts outside OnlineRadioFM is blocked, so links do not launch an external browser. The app does not programmatically extract stream URLs or rehost audio from this source.

This separation is intentional: OnlineRadioFM's [Terms of Service](https://onlineradiofm.in/terms-of-service) describe its directory role and prohibit data-mining/scraping or similar extraction methods. The website player is therefore not represented as a native Media3 stream. The app shows the selected OnlineRadioFM station in the mini-player/Now Playing UI. Its transport button mutes/unmutes accessible HTML audio/video elements instead of pausing the website player. The app listens for HTML audio/video play, pause, buffering and error events exposed by the top-level page and reflects those states in its mini-player and expanded Now Playing UI. This is best-effort only: cross-origin embedded player frames are isolated by browser security and may not expose their media state or accept host-app commands. Website audio may continue while the app is backgrounded, subject to Android/WebView lifecycle and process limits, but it is not hosted by the native Media3 foreground service and is not guaranteed to survive process termination. The website's own controls remain authoritative.

### FM hardware path

The FM screen currently reports Android feature/system-app hints. Android does not expose a universal public FM tuner control API. A production hardware tuner implementation requires an adapter for the actual device firmware (vendor service or JNI library), appropriate permissions/signing where required, and audio routing support. Detection alone is not proof that tuning works.

## State and persistence

- Room stores user-added/native stream catalogue entries, metadata, favourites and last-played timestamps.
- SharedPreferences stores player/equalizer settings, source preferences and the continue-listening station.
- Catalogue import/export is user-initiated through Android's Storage Access Framework.
- Website playback remains owned by the website page; it is not written as a verified native stream URL. Page-level HTML media events can update the in-app status UI, but do not create a Media3 session.

## Source boundaries

- Directory pages are not audio broadcasters. Stream availability, geo-restrictions and uptime are controlled by the broadcaster/stream host.
- Do not add scraping, token extraction, DRM bypass or stream proxying to OnlineRadioFM. Prefer its own in-app website player or a stream URL independently supplied/authorized by the broadcaster.
- Do not claim FM support based only on SoC family or a feature flag. Verify the actual device's vendor implementation.
