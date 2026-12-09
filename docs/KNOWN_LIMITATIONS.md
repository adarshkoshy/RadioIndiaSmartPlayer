# Known limitations and roadmap

## OnlineRadioFM.in

**Current behavior:** each OnlineRadioFM station page publishes its stream in an inline script as `var FILE = "https://stream.zeno.fm/..."`. `AutoLibrary.extractOnlineRadioFmStream` reads that line, so the station can play as a normal native Media3 stream — in the car and in the app.

**In Android Auto:** OnlineRadioFM favourites are listed with the other favourites. The first tap on one resolves and caches its stream URL; later taps play the cached URL. Favourites added after the car connected appear because the browse list listens to the catalogue fingerprint.

**On the phone:** selecting an OnlineRadioFM station still loads its own page in an invisible, attached in-app WebView, which stays as the fallback player. Its transport button mutes/unmutes accessible page audio; cross-origin frames may not respond, and the site's own controls remain authoritative. This WebView audio is not hosted by the Media3 foreground service, so Android may stop it in the background.

**Fragility:** the page markup can change. A redesign of the OnlineRadioFM player makes the `var FILE` regex stop matching, and then the car shows "station does not play" for that station until the extractor is updated. A broadcaster-supplied direct stream URL can also be added through the native Add Stream workflow.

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
