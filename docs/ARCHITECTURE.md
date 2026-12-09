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

An OnlineRadioFM station page is read by `AutoLibrary.resolveDirectoryPageStream`. The page publishes its stream in an inline script as `var FILE = "https://stream.zeno.fm/..."`, so `extractOnlineRadioFmStream` reads that one line and the app plays the stream with the native Media3 player. Audio is never proxied or rehosted.

On the phone, selecting an OnlineRadioFM station loads its own page in an invisible, attached WebView (`OnlineRadioPlayerScreen.kt`) while the native Compose screens remain visible; top-level navigation to hosts outside OnlineRadioFM is blocked. That website player remains the fallback, and its transport button mutes/unmutes accessible HTML audio/video elements. The app reflects the play, pause, buffering and error events that the top-level page exposes, which is best-effort because cross-origin frames may not expose state. This website audio is not hosted by the Media3 foreground service.

In the car, an OnlineRadioFM favourite is listed with the other favourites. The first tap resolves `var FILE`, the stream URL is cached in `resolvedStreamUrl`, and later taps play that cached stream through ExoPlayer with the normal queue, notification and equalizer. If OnlineRadioFM changes its player markup, the regex stops matching and only this source is affected; the next candidate extractor in the same function still runs.

### FM hardware path

The FM screen currently reports Android feature/system-app hints. Android does not expose a universal public FM tuner control API. A production hardware tuner implementation requires an adapter for the actual device firmware (vendor service or JNI library), appropriate permissions/signing where required, and audio routing support. Detection alone is not proof that tuning works.

## State and persistence

- Room stores user-added/native stream catalogue entries, metadata, favourites and last-played timestamps.
- SharedPreferences stores player/equalizer settings, source preferences and the continue-listening station.
- Catalogue import/export is user-initiated through Android's Storage Access Framework.
- Website playback remains owned by the website page; it is not written as a verified native stream URL. Page-level HTML media events can update the in-app status UI, but do not create a Media3 session.

## Source boundaries

- Directory pages are not audio broadcasters. Stream availability, geo-restrictions and uptime are controlled by the broadcaster/stream host.
- The OnlineRadioFM extractor reads only the stream URL the station page already serves to any browser (`var FILE`). Do not add account/token extraction, DRM bypass or stream proxying to it.
- Do not claim FM support based only on SoC family or a feature flag. Verify the actual device's vendor implementation.
