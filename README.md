# Radio India Smart Player — Material You + Room + Media3 (v2.5)

## What's new in v2.5 — Station Management
- **Edit any station**: name, stream URL, artwork URL, region, language and genre can all be updated from Discover or Favourites (station overflow menu → **Edit details**). The favourite flag and listening history are preserved; changing the stream URL merges into the destination row and removes the old entry.
- **Delete stations**: single-station delete with a confirmation dialog, or **multi-select bulk delete** — long-press a Discover card to enter selection mode, tick stations, then delete them all at once (Select all / Clear / Delete in the selection toolbar; system back exits selection mode).
- **Import / export the catalogue**: the Discover overflow menu offers **Import stations** and **Export stations** through the system file picker (SAF). Export writes a human-readable JSON file (`radio-india-stations.json`); import parses it, validates every entry (HTTPS URLs only) and merges it into the catalogue, keeping your local favourite flags and history. Malformed or non-HTTPS entries are skipped and reported.
- **Better organization and selection controls**: a sort control (Title A–Z, Title Z–A, Recently played) for Discover, a favourite star toggle on every Discover card, and a management menu on Favourites entries (edit details / remove from favourites).
- App version updated to 2.5 (versionCode 7). No database schema change — v2.4's schema version 2 is reused.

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
Station names, direct stream URLs, artwork URLs, region, language, genre, favourite state and last-played timestamps are stored locally in Room. They are not uploaded by this app. Export only happens when you choose a file through the system picker; import only reads files you pick.

## RadioIndia.in boundary
RadioIndia.in remains embedded as the directory and website playback surface through the WebView. The app does not scrape station listings, extract stream URLs, proxy audio or rehost third-party broadcasts. Native catalogue listings are built only from user-added authorized streams, imported files you choose, or a permitted API/feed if one becomes available in a future version.

## Upgrade notes (v2.4 → v2.5)
- No schema change: database stays at schema version 2, so the upgrade from v2.4 is a plain app update.
- Coming from v2.3, the `MIGRATION_1_2` migration still applies; the `native_favorites` and `recent_streams` SharedPreferences keys from v2.2 continue to be migrated.
- Stations created before v2.4 have empty region/language/genre — use **Edit details** to fill them in.

## Build
1. Open in Android Studio with Android SDK 35.
2. Sync Gradle. Dependencies: Room 2.6.1, KSP 2.0.21-1.0.28, Coil Compose 2.7.0, Media3 1.11.1 and activity-compose 1.10.0 (SAF result APIs).
3. Build via **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Test: edit a station (also with a changed stream URL), delete one, multi-select delete, export then re-import the same file, and confirm favourites/history survive each operation.

## Remaining work
- Full Gradle build and physical-device QA have not been run in this environment; build the project in Android Studio and fix any compilation issues that surface.
- Add a licensed/authorized station catalogue and metadata refresh (planned for v2.7).

This independent app is not affiliated with RadioIndia.in or any broadcaster.
