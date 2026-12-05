# Known limitations and roadmap

## OnlineRadioFM.in

**Current behavior:** selecting an OnlineRadioFM station loads its original station page in an invisible, attached in-app WebView. The app's native screens remain visible; top-level navigation to external hosts is blocked rather than handed to a browser.

**Why it is not a native Media3 stream:** the directory's [Terms of Service](https://onlineradiofm.in/terms-of-service) prohibit data mining/scraping and similar extraction methods. The app therefore does not harvest direct stream URLs from OnlineRadioFM pages. The website controls playback. The hidden WebView allows page audio to run without displaying a separate web-player screen, subject to Android/WebView lifecycle limits.

**Consequences:**
- The Now Playing transport button mutes/unmutes accessible page audio instead of pausing the website player. Cross-origin embedded players may not be script-accessible, so the mute action may not affect every player; the site's own controls remain authoritative.
- The app shows the selected station in the mini-player and expanded Now Playing view, with a distinct muted status when muted. It synchronizes play/pause/buffering/error states when the top-level page exposes HTML media events; cross-origin embedded players may not expose those events, so state can remain unknown or stale.
- Media3 notification/lock-screen controls, stream quality, equalizer and native foreground-service persistence are not available for this WebView audio. Android may suspend or terminate WebView playback when the app/process is backgrounded; continuous playback is not guaranteed.
- A broadcaster-authorized direct stream URL can still be added separately through the native Add Stream workflow.

## FM hardware radio

Current implementation is a capability-detection/UI foundation and system FM app handoff. It is not an integrated FM tuner.

Required work for a true native tuner:
1. Identify supported device families and firmware interfaces.
2. Implement a vendor adapter (for example, the matching Qualcomm/MediaTek JNI or system service) behind a stable app-level tuner interface.
3. Add tuner lifecycle, frequency validation, seek/scan and station presets.
4. Add RDS decoding only when exposed by the vendor stack.
5. Integrate antenna/headset requirements and audio routing.
6. Add recording only where the tuner/audio stack exposes a supported capture path.
7. Validate on physical devices and ROMs; an emulator cannot validate RF reception.

A chipset family or Android feature flag alone does not prove that the device exposes a working FM receiver. Privileged system-app APIs, platform signing and vendor libraries may be required.

## General validation

- Live radio streams may be offline, geo-restricted, changed or removed by their broadcasters.
- Website DOM changes can break catalogue extraction for sources that permit the app's current integration.
- A green APK build is not a substitute for physical-device audio testing.
- The emulator smoke workflow is intentionally disabled/removed at the user's request.

## Next engineering priorities

1. Add automated unit tests for stream URL validation, station import/export and source routing.
2. Add UI tests that do not depend on booting a full emulator if the CI environment supports them.
3. Add physical-device diagnostics for Media3 and WebView playback without collecting personal data.
4. Implement FM vendor adapters only for confirmed device/firmware targets.
5. Keep WebView player state reporting best-effort and limited to page-exposed media events; do not attempt to bypass cross-origin isolation.
