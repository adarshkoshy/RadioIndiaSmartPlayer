package `in`.radioindia.smartplayer

import android.content.ComponentName
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaBrowser
import androidx.media3.session.MediaConstants
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.SessionError
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import `in`.radioindia.smartplayer.data.StationDatabase
import `in`.radioindia.smartplayer.data.StationEntity
import `in`.radioindia.smartplayer.data.playableStreamUrl
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class AutoAndDatabaseInstrumentedTest {

    private val targetContext
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun runOnMainSync(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(block)
        }
    }

    private fun <T> onBrowser(block: () -> ListenableFuture<T>): T {
        lateinit var future: ListenableFuture<T>
        runOnMainSync {
            future = block()
        }
        return future.get(10, TimeUnit.SECONDS)
    }

    private fun withMediaBrowser(block: (MediaBrowser) -> Unit) {
        val token = SessionToken(
            targetContext,
            ComponentName(targetContext, RadioPlaybackService::class.java)
        )
        val browserFuture = MediaBrowser.Builder(targetContext, token)
            .setApplicationLooper(Looper.getMainLooper())
            .buildAsync()
        val browser = browserFuture.get(15, TimeUnit.SECONDS)
        try {
            block(browser)
        } finally {
            runOnMainSync {
                browser.stop()
                browser.clearMediaItems()
                browser.release()
            }
        }
    }

    @Test
    fun t01_migration1To3_preservesRowsAndCreatesIndexes() {
        val dbFile = targetContext.getDatabasePath("radio_india_stations.db")
        dbFile.parentFile?.mkdirs()
        targetContext.deleteDatabase("radio_india_stations.db")

        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { legacyDb ->
            legacyDb.execSQL(
                """
                CREATE TABLE IF NOT EXISTS native_stations (
                    url TEXT NOT NULL PRIMARY KEY,
                    title TEXT NOT NULL,
                    artworkUrl TEXT NOT NULL,
                    isFavorite INTEGER NOT NULL,
                    lastPlayedAt INTEGER NOT NULL
                )
                """.trimIndent()
            )
            legacyDb.execSQL(
                """
                INSERT INTO native_stations (url, title, artworkUrl, isFavorite, lastPlayedAt)
                VALUES
                ('https://stream.example.in/legacy-fav.aac', 'Legacy Fav FM', 'https://cdn.example.in/fav.png', 1, 1700000000000),
                ('https://stream.example.in/legacy-recent.mp3', 'Legacy Recent FM', '', 0, 1700000500000)
                """.trimIndent()
            )
            legacyDb.version = 1
        }

        val db = StationDatabase.getInstance(targetContext)
        val migratedRows = runBlocking { db.stationDao().getAll() }
        assertEquals(2, migratedRows.size)

        val fav = migratedRows.first { it.url == "https://stream.example.in/legacy-fav.aac" }
        assertEquals("Legacy Fav FM", fav.title)
        assertEquals("https://cdn.example.in/fav.png", fav.artworkUrl)
        assertTrue(fav.isFavorite)
        assertEquals(1700000000000L, fav.lastPlayedAt)
        assertEquals("", fav.region)
        assertEquals("", fav.language)
        assertEquals("", fav.genre)
        assertEquals("", fav.resolvedStreamUrl)

        val sqliteDb = db.openHelper.writableDatabase
        assertEquals(3, sqliteDb.version)

        val indexNames = mutableSetOf<String>()
        sqliteDb.query("PRAGMA index_list('native_stations')").use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                if (nameIdx >= 0) indexNames.add(cursor.getString(nameIdx))
            }
        }
        assertTrue(
            "Expected idx_stations_fav_title in $indexNames",
            indexNames.contains("idx_stations_fav_title")
        )
        assertTrue(
            "Expected idx_stations_recent in $indexNames",
            indexNames.contains("idx_stations_recent")
        )
        assertTrue(
            "Expected idx_stations_filters in $indexNames",
            indexNames.contains("idx_stations_filters")
        )
    }

    @Test
    fun t02_carPlayable_excludesOnlineRadioFmAndSupportsSingleRowResolvedStreamUrl() = runBlocking {
        val db = StationDatabase.getInstance(targetContext)
        db.clearAllTables()
        val dao = db.stationDao()

        val directFav = StationEntity(
            url = "https://stream.example.in/direct-fav.aac",
            title = "Direct Fav FM",
            isFavorite = true,
            lastPlayedAt = 2000L,
            region = "Kerala",
            language = "Malayalam",
            genre = "Music"
        )
        val onlineRadioFav = StationEntity(
            url = "https://onlineradiofm.in/stations/mirchi",
            title = "OnlineRadioFM Mirchi",
            isFavorite = true,
            lastPlayedAt = 3000L,
            genre = "directory-page:onlineradiofm",
            resolvedStreamUrl = "https://should-never-expose.example.com/mirchi.aac"
        )
        val onlineRadioEmptyGenre = StationEntity(
            url = "https://onlineradiofm.in/stations/empty-genre",
            title = "OnlineRadioFM Empty Genre",
            isFavorite = true,
            lastPlayedAt = 3100L,
            genre = ""
        )
        val onlineRadioMobileCustomGenre = StationEntity(
            url = "https://m.onlineradiofm.in/stations/red-fm",
            title = "OnlineRadioFM Mobile Custom",
            isFavorite = true,
            lastPlayedAt = 3200L,
            genre = "Music"
        )
        val onlineRadioLegacyGenre = StationEntity(
            url = "https://onlineradiofm.in/stations/legacy",
            title = "OnlineRadioFM Legacy Genre",
            isFavorite = true,
            lastPlayedAt = 3300L,
            genre = "directory:onlineradiofm",
            resolvedStreamUrl = "https://should-never-expose.example.com/legacy.aac"
        )
        val innocentLookalike = StationEntity(
            url = "https://notonlineradiofm.in/stream.aac",
            title = "Innocent Lookalike FM",
            isFavorite = true,
            lastPlayedAt = 3400L,
            genre = "Music"
        )
        val radioIndiaPage = StationEntity(
            url = "https://www.radioindia.in/radio/kerala/club-fm",
            title = "Club FM Kerala",
            isFavorite = true,
            lastPlayedAt = 4000L,
            region = "Kerala",
            language = "Malayalam",
            genre = "directory-page:radioindia",
            resolvedStreamUrl = ""
        )

        dao.upsert(directFav)
        dao.upsert(onlineRadioFav)
        dao.upsert(onlineRadioEmptyGenre)
        dao.upsert(onlineRadioMobileCustomGenre)
        dao.upsert(onlineRadioLegacyGenre)
        dao.upsert(innocentLookalike)
        dao.upsert(radioIndiaPage)

        // Before resolution: directFav and innocentLookalike are CAR_PLAYABLE; all OnlineRadioFM variants are excluded.
        val beforeFavs = dao.getFavoritesPage(50, 0)
        assertEquals(listOf("Direct Fav FM", "Innocent Lookalike FM"), beforeFavs.map { it.title })

        // Resolving RadioIndia.in page updates the single row in-place.
        val resolvedStream = "https://cdn.radioindia.example/club-fm-128.aac"
        dao.updateResolvedStreamUrl(radioIndiaPage.url, resolvedStream)

        val allRows = dao.getAll()
        assertEquals(7, allRows.size) // No duplicate row created.

        val afterFavs = dao.getFavoritesPage(50, 0)
        assertEquals(
            listOf("Club FM Kerala", "Direct Fav FM", "Innocent Lookalike FM"),
            afterFavs.map { it.title }
        )

        val clubEntity = afterFavs.first { it.title == "Club FM Kerala" }
        assertEquals(resolvedStream, clubEntity.playableStreamUrl())

        val autoItem = AutoLibrary.stationItem(clubEntity)
        assertEquals(radioIndiaPage.url, autoItem.mediaId)
        assertEquals(resolvedStream, autoItem.localConfiguration?.uri?.toString())
        assertEquals(
            "Club FM Kerala",
            autoItem.mediaMetadata.extras?.getString(AutoLibrary.EXTRA_STATION_TITLE)
        )
        assertEquals(
            radioIndiaPage.url,
            autoItem.mediaMetadata.extras?.getString(AutoLibrary.EXTRA_STATION_URL)
        )
        assertEquals(MediaMetadata.MEDIA_TYPE_RADIO_STATION, autoItem.mediaMetadata.mediaType)

        // All OnlineRadioFM variants (explicit, empty genre, custom genre, legacy genre, m. subdomain) stay strictly excluded.
        val blockedUrls = setOf(
            onlineRadioFav.url,
            onlineRadioEmptyGenre.url,
            onlineRadioMobileCustomGenre.url,
            onlineRadioLegacyGenre.url
        )
        assertFalse(dao.getAllPage(50, 0).any { it.url in blockedUrls })
        assertFalse(dao.getRecentPage(30, 0).any { it.url in blockedUrls })
        assertFalse(dao.searchPage("OnlineRadioFM", 50, 0).any { it.url in blockedUrls })

        // Innocent non-matching domain ("notonlineradiofm.in") is NOT falsely excluded.
        assertTrue(dao.getAllPage(50, 0).any { it.url == innocentLookalike.url })
        assertTrue(dao.getRecentPage(30, 0).any { it.url == innocentLookalike.url })
        assertTrue(dao.searchPage("Lookalike", 50, 0).any { it.url == innocentLookalike.url })
    }

    @Test
    fun t03_mediaLibraryService_browseSearchVoiceAndResumptionWorkEndToEnd() {
        val db = StationDatabase.getInstance(targetContext)
        db.clearAllTables()
        val dao = db.stationDao()

        val clubUrl = "https://stream.example.in/club-fm.aac"
        val mangoUrl = "https://stream.example.in/radio-mango.mp3"
        val onlineUrl = "https://onlineradiofm.in/stations/mirchi"
        runBlocking {
            dao.upsert(
                StationEntity(
                    url = clubUrl,
                    title = "Club FM",
                    artworkUrl = "https://cdn.example.in/club.png",
                    isFavorite = true,
                    lastPlayedAt = 5000L,
                    region = "Kerala",
                    language = "Malayalam",
                    genre = "Pop"
                )
            )
            dao.upsert(
                StationEntity(
                    url = mangoUrl,
                    title = "Radio Mango",
                    isFavorite = false,
                    lastPlayedAt = 4000L,
                    region = "Kerala",
                    language = "Malayalam",
                    genre = "Music"
                )
            )
            dao.upsert(
                StationEntity(
                    url = onlineUrl,
                    title = "OnlineRadioFM Mirchi",
                    isFavorite = true,
                    lastPlayedAt = 9000L,
                    genre = "directory-page:onlineradiofm"
                )
            )
        }

        withMediaBrowser { browser ->
            // 1. Normal library root + Auto content style extras.
            val rootResult = onBrowser { browser.getLibraryRoot(null) }
            assertEquals(LibraryResult.RESULT_SUCCESS, rootResult.resultCode)
            assertEquals(AutoLibrary.ROOT_ID, rootResult.value?.mediaId)
            val rootExtras = rootResult.params?.extras
            assertNotNull(rootExtras)
            assertEquals(
                MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
                rootExtras!!.getInt(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_BROWSABLE)
            )
            assertEquals(
                MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM,
                rootExtras.getInt(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_PLAYABLE)
            )
            assertTrue(rootExtras.getBoolean("android.media.browse.SEARCH_SUPPORTED"))

            // 2. Recent root (isRecent = true).
            val recentParams = MediaLibraryService.LibraryParams.Builder().setRecent(true).build()
            val recentRootResult = onBrowser { browser.getLibraryRoot(recentParams) }
            assertEquals(LibraryResult.RESULT_SUCCESS, recentRootResult.resultCode)
            assertEquals(AutoLibrary.RECENT_ROOT_ID, recentRootResult.value?.mediaId)

            val recentRootChildren = onBrowser {
                browser.getChildren(AutoLibrary.RECENT_ROOT_ID, 0, 10, null)
            }
            assertEquals(listOf("Club FM", "Radio Mango"), recentRootChildren.value!!.map { it.mediaMetadata.title.toString() })
            assertTrue(
                onBrowser { browser.getChildren(AutoLibrary.RECENT_ROOT_ID, 1, 10, null) }
                    .value!!.isEmpty()
            )

            // 3. Root folders + strict page > 0 termination.
            val rootChildren = onBrowser { browser.getChildren(AutoLibrary.ROOT_ID, 0, 20, null) }
            assertEquals(
                listOf(AutoLibrary.FAVORITES_ID, AutoLibrary.RECENT_ID, AutoLibrary.ALL_ID),
                rootChildren.value!!.map { it.mediaId }
            )
            assertTrue(
                onBrowser { browser.getChildren(AutoLibrary.ROOT_ID, 1, 20, null) }
                    .value!!.isEmpty()
            )

            // 4. Favourites, Recent, and All unbounded paging.
            val favs = onBrowser { browser.getChildren(AutoLibrary.FAVORITES_ID, 0, 20, null) }
                .value!!
            assertEquals(listOf("Club FM"), favs.map { it.mediaMetadata.title.toString() })

            val allPage0 = onBrowser {
                browser.getChildren(AutoLibrary.ALL_ID, 0, Int.MAX_VALUE, null)
            }.value!!
            assertEquals(listOf("Club FM", "Radio Mango"), allPage0.map { it.mediaMetadata.title.toString() })
            val allPage1 = onBrowser {
                browser.getChildren(AutoLibrary.ALL_ID, 1, Int.MAX_VALUE, null)
            }.value!!
            assertTrue(allPage1.isEmpty())

            // 5. Missing item returns SessionError.ERROR_BAD_VALUE.
            val missingItem = onBrowser { browser.getItem("https://missing.example.in/nope") }
            assertEquals(SessionError.ERROR_BAD_VALUE, missingItem.resultCode)

            // 6. Search + getSearchResult.
            val searchAck = onBrowser { browser.search("Mango", null) }
            assertEquals(LibraryResult.RESULT_SUCCESS, searchAck.resultCode)
            val searchHits = onBrowser { browser.getSearchResult("Mango", 0, 20, null) }
                .value!!
            assertEquals(listOf("Radio Mango"), searchHits.map { it.mediaMetadata.title.toString() })

            // 7. Voice search query resolution via onSetMediaItems / onAddMediaItems.
            val voiceItem = MediaItem.Builder()
                .setRequestMetadata(
                    MediaItem.RequestMetadata.Builder()
                        .setSearchQuery("Club")
                        .build()
                )
                .build()
            runOnMainSync {
                browser.setMediaItem(voiceItem)
            }
            var resolvedMediaId: String? = null
            val deadline = System.currentTimeMillis() + 5_000L
            while (System.currentTimeMillis() < deadline) {
                runOnMainSync {
                    resolvedMediaId = browser.currentMediaItem?.mediaId
                }
                if (!resolvedMediaId.isNullOrBlank()) break
                Thread.sleep(100L)
            }
            assertEquals(clubUrl, resolvedMediaId)
        }
    }

    @Test
    fun t04_roomIndexedQueries_1000RowsExecuteWithinBudget() = runBlocking {
        val db = StationDatabase.getInstance(targetContext)
        db.clearAllTables()
        val dao = db.stationDao()

        db.runInTransaction {
            runBlocking {
                for (i in 1..1000) {
                    dao.upsert(
                        StationEntity(
                            url = "https://stream.example.in/station-$i.aac",
                            title = if (i % 50 == 0) "Mirchi Special $i" else "Station $i",
                            isFavorite = i % 4 == 0,
                            lastPlayedAt = if (i % 3 == 0) 1_700_000_000_000L + i else 0L,
                            region = if (i % 2 == 0) "Kerala" else "Delhi",
                            language = if (i % 2 == 0) "Malayalam" else "Hindi",
                            genre = "Music"
                        )
                    )
                }
            }
        }

        val startNs = System.nanoTime()
        val favPage = dao.getFavoritesPage(50, 0)
        val recentPage = dao.getRecentPage(30, 0)
        val searchHits = dao.searchPage("Mirchi", 50, 0)
        val filtered = dao.searchStations("", "Kerala", "Malayalam", "")
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0

        assertEquals(50, favPage.size)
        assertEquals(30, recentPage.size)
        assertEquals(20, searchHits.size)
        assertEquals(500, filtered.size)
        assertTrue("Expected 4 indexed 1,000-row Room queries < 500ms, took ${elapsedMs}ms", elapsedMs < 500.0)
    }

    @Test
    fun t05_onPlaybackResumption_handlesPopulatedAndEmptyCatalogue() {
        val db = StationDatabase.getInstance(targetContext)
        db.clearAllTables()
        val dao = db.stationDao()
        val prefs = targetContext.getSharedPreferences(AutoLibrary.PREFS_NAME, 0)
        val callback = AutoBrowseCallback(dao, targetContext)
        try {
            runBlocking {
                // (a) Empty Room + empty SharedPreferences -> throws NoSuchElementException
                prefs.edit().clear().commit()
                try {
                    callback.resolvePlaybackResumptionForTest()
                    fail("Expected NoSuchElementException when Room and SharedPreferences are empty")
                } catch (_: NoSuchElementException) {
                    // Expected
                }

                // (b) Empty Room + valid last_station_url in SharedPreferences -> falls back to resumeItemFromPrefs()
                val fallbackUrl = "https://stream.example.in/fallback.aac"
                prefs.edit()
                    .clear()
                    .putString("last_station_url", fallbackUrl)
                    .putString("last_station_title", "Fallback FM")
                    .putString("last_station_region", "Kerala")
                    .putString("last_station_language", "Malayalam")
                    .putString("last_station_genre", "Music")
                    .commit()
                val prefsResume = callback.resolvePlaybackResumptionForTest()
                assertEquals(1, prefsResume.mediaItems.size)
                val prefsItem = prefsResume.mediaItems.first()
                assertEquals(fallbackUrl, prefsItem.mediaId)
                assertEquals(fallbackUrl, prefsItem.localConfiguration?.uri?.toString())
                assertEquals(
                    "Fallback FM",
                    prefsItem.mediaMetadata.extras?.getString(AutoLibrary.EXTRA_STATION_TITLE)
                )
                assertEquals(
                    fallbackUrl,
                    prefsItem.mediaMetadata.extras?.getString(AutoLibrary.EXTRA_STATION_URL)
                )

                // (c) Empty Room + onlineradiofm.in URL in SharedPreferences -> rejected (NoSuchElementException)
                for (blockedUrl in listOf(
                    "https://onlineradiofm.in/stations/mirchi",
                    "https://m.onlineradiofm.in/stations/red-fm"
                )) {
                    prefs.edit()
                        .clear()
                        .putString("last_station_url", blockedUrl)
                        .putString("last_station_title", "Blocked OnlineRadioFM")
                        .commit()
                    try {
                        callback.resolvePlaybackResumptionForTest()
                        fail("Expected NoSuchElementException for OnlineRadioFM URL: $blockedUrl")
                    } catch (_: NoSuchElementException) {
                        // Expected
                    }
                }

                // (d) Populated Room -> returns the most recently played CAR_PLAYABLE station
                // (even when an OnlineRadioFM row has a newer timestamp or SharedPreferences has a different URL).
                prefs.edit()
                    .clear()
                    .putString("last_station_url", fallbackUrl)
                    .putString("last_station_title", "Fallback FM")
                    .commit()
                dao.upsert(
                    StationEntity(
                        url = "https://stream.example.in/older.aac",
                        title = "Older FM",
                        isFavorite = true,
                        lastPlayedAt = 100_000L
                    )
                )
                dao.upsert(
                    StationEntity(
                        url = "https://stream.example.in/resume.aac",
                        title = "Resume FM",
                        isFavorite = false,
                        lastPlayedAt = 200_000L
                    )
                )
                dao.upsert(
                    StationEntity(
                        url = "https://onlineradiofm.in/stations/newer-blocked",
                        title = "Blocked Newer",
                        isFavorite = true,
                        lastPlayedAt = 999_999L,
                        genre = ""
                    )
                )

                val populatedResume = callback.resolvePlaybackResumptionForTest()
                assertEquals(1, populatedResume.mediaItems.size)
                val resumedItem = populatedResume.mediaItems.first()
                assertEquals("https://stream.example.in/resume.aac", resumedItem.mediaId)
                assertEquals(
                    "Resume FM",
                    resumedItem.mediaMetadata.extras?.getString(AutoLibrary.EXTRA_STATION_TITLE)
                )
            }
        } finally {
            prefs.edit().clear().commit()
            callback.release()
        }
    }
}
