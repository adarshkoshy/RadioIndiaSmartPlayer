# Radio India Smart Player — Material You + Room + Media3 (v2.6)

## What's new in v2.6 — Second website source: RadiosIndia.com
- **RadiosIndia.com is now embedded alongside RadioIndia.in.** The Listen tab has a **Website source** switcher (Material 3 segmented buttons) to move between the two directories; the choice is remembered across app restarts and restored after process death.
- Both sites keep their own host allow-list: navigation stays inside RadioIndia.in / RadiosIndia.com (with and without `www`), and every other link is blocked from loading in the WebView.
- No deep links are hard-coded for RadiosIndia.com — its category URLs are not stable, so the app opens its home page and you browse categories within the site itself.
- **Website favourites now work for pages from either source** (previously only RadioIndia.in pages could be saved), and the Favourites list shows the full host + path so both sources are distinguishable.
- The Regions tab still deep-links into RadioIndia.in's per-state directories and points to the Listen source switcher for RadiosIndia.com.
- App version updated to 2.6 (versionCode 8). No database schema change and no new permissions — the upgrade from v2.5 is a plain app update.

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
Station names, direct stream URLs, artwork URLs, region, language, genre, favourite state and last-played timestamps are stored locally in Room. They are not uploaded by this app. Export only happens when you choose a file through the system picker; import only reads files you pick.

## Website boundary (RadioIndia.in & RadiosIndia.com)
RadioIndia.in and RadiosIndia.com are embedded as directories and website playback surfaces through the WebView. The app does not scrape station listings from either site, extract stream URLs, proxy audio or rehost third-party broadcasts — navigation is limited to each site's own hosts, and both sites play audio in their own player inside the WebView. Native catalogue listings are built only from user-added authorized streams, imported files you choose, or a permitted API/feed if one becomes available in a future version.

## Upgrade notes (v2.5 → v2.6)
- No schema change: database stays at schema version 2, so the upgrade from v2.5 is a plain app update (coming from v2.3/v2.4, `MIGRATION_1_2` still applies).
- Website favourites saved in earlier versions keep working; only RadioIndia.in pages could be saved before v2.6, and rows now show the full host + path.
- The previously active website source is restored on start; default remains RadioIndia.in.

## Build
1. Open in Android Studio with Android SDK 35.
2. Sync Gradle. Dependencies: Room 2.6.1, KSP 2.0.21-1.0.28, Coil Compose 2.7.0, Media3 1.11.1 and activity-compose 1.10.0 (SAF result APIs).
3. Build via **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Test: switch website sources on Listen and confirm the WebView loads each site; open a few links inside each site and confirm external links stay blocked; save a favourite from each source and reopen it from Favourites.

## Remaining work
- Full Gradle build and physical-device QA have not been run in this environment; build the project in Android Studio and fix any compilation issues that surface.
- Add a licensed/authorized station catalogue and metadata refresh (planned for v2.7).

This independent app is not affiliated with RadioIndia.in, RadiosIndia.com or any broadcaster.
