package `in`.radioindia.smartplayer.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName = "native_stations")
data class StationEntity(
    @PrimaryKey val url: String,
    val title: String,
    val artworkUrl: String = "",
    val isFavorite: Boolean = false,
    val lastPlayedAt: Long = 0L,
    val region: String = "",
    val language: String = "",
    val genre: String = ""
)

/**
 * The part of a station row Android Auto can play by itself: a real http(s) stream.
 * A directory page is HTML that only the phone WebView can turn into a stream URL, and a
 * non-http address is never audio, so those rows are left out of the car browse and search
 * pages. Filtering in SQL rather than in Kotlin is what keeps each LIMIT/OFFSET page
 * contiguous.
 */
private const val CAR_PLAYABLE =
    "(url LIKE 'http://%' OR url LIKE 'https://%') " +
        "AND genre NOT LIKE 'directory-page%' AND genre NOT LIKE 'directory:%'"

@Dao
interface StationDao {
    @Query("SELECT * FROM native_stations WHERE isFavorite = 1 ORDER BY title COLLATE NOCASE")
    suspend fun getFavorites(): List<StationEntity>

    @Query("SELECT * FROM native_stations WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 30")
    suspend fun getRecent(): List<StationEntity>

    /**
     * One page of favourites for the Android Auto browse tree. A negative [limit] means
     * "no limit", which is how SQLite spells an unbounded read. Rows the car cannot play
     * are excluded with [CAR_PLAYABLE].
     */
    @Query(
        "SELECT * FROM native_stations WHERE isFavorite = 1 " +
            "AND " + CAR_PLAYABLE + " " +
            "ORDER BY title COLLATE NOCASE, url LIMIT :limit OFFSET :offset"
    )
    suspend fun getFavoritesPage(limit: Int, offset: Int): List<StationEntity>

    /** One page of the last 30 played stations, for the Auto browse tree. */
    @Query(
        "SELECT * FROM (" +
            "SELECT * FROM native_stations WHERE lastPlayedAt > 0 " +
            "AND " + CAR_PLAYABLE + " " +
            "ORDER BY lastPlayedAt DESC, url LIMIT 30" +
            ") ORDER BY lastPlayedAt DESC, url LIMIT :limit OFFSET :offset"
    )
    suspend fun getRecentPage(limit: Int, offset: Int): List<StationEntity>

    @Query("SELECT * FROM native_stations WHERE url = :url LIMIT 1")
    suspend fun findByUrl(url: String): StationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(station: StationEntity)

    @Query("UPDATE native_stations SET isFavorite = 0 WHERE url = :url")
    suspend fun removeFavorite(url: String)

    @Query("DELETE FROM native_stations WHERE url = :url AND isFavorite = 0 AND lastPlayedAt = 0")
    suspend fun deleteIfUnused(url: String)

    /** Full catalogue, used by the v2.5 export writer. */
    @Query("SELECT * FROM native_stations ORDER BY title COLLATE NOCASE")
    suspend fun getAll(): List<StationEntity>

    /** One page of the full catalogue, for the Android Auto browse tree. */
    @Query(
        "SELECT * FROM native_stations " +
            "WHERE " + CAR_PLAYABLE + " " +
            "ORDER BY title COLLATE NOCASE, url " +
            "LIMIT :limit OFFSET :offset"
    )
    suspend fun getAllPage(limit: Int, offset: Int): List<StationEntity>

    /**
     * One page of the catalogue matching [query] by station title, for car search.
     * A negative [limit] means "no limit", the same contract as the browse pages.
     */
    @Query(
        "SELECT * FROM native_stations WHERE title LIKE '%' || :query || '%' " +
            "AND " + CAR_PLAYABLE + " " +
            "ORDER BY title COLLATE NOCASE, url LIMIT :limit OFFSET :offset"
    )
    suspend fun searchPage(query: String, limit: Int, offset: Int): List<StationEntity>

    /** Bulk delete for the Discover multi-select mode. */
    @Query("DELETE FROM native_stations WHERE url IN (:urls)")
    suspend fun deleteByUrls(urls: List<String>)

    /**
     * Discover catalogue query: name search plus region, language and genre filters.
     * Empty filter values mean "no filter". Sorting is applied in Kotlin so the
     * v2.5 sort control can choose title, reverse title or recently played.
     */
    @Query(
        "SELECT * FROM native_stations " +
            "WHERE (:nameQuery = '' OR title LIKE '%' || :nameQuery || '%') " +
            "AND (:region = '' OR region = :region) " +
            "AND (:language = '' OR language = :language) " +
            "AND (:genre = '' OR genre = :genre)"
    )
    suspend fun searchStations(
        nameQuery: String,
        region: String,
        language: String,
        genre: String
    ): List<StationEntity>
}

/**
 * App v2.3 shipped database schema version 1 (url, title, artwork, favourite flag,
 * last-played timestamp). App v2.4 adds region, language and genre columns.
 *
 * ALTER TABLE keeps every existing row, so all v2.3 favourites and listening history
 * survive the in-place upgrade; no data is exported, cleared or re-created.
 */
private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE native_stations ADD COLUMN region TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE native_stations ADD COLUMN language TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE native_stations ADD COLUMN genre TEXT NOT NULL DEFAULT ''")
    }
}

@Database(entities = [StationEntity::class], version = 2, exportSchema = false)
abstract class StationDatabase : RoomDatabase() {
    abstract fun stationDao(): StationDao

    companion object {
        @Volatile private var INSTANCE: StationDatabase? = null
        fun get(context: Context): StationDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StationDatabase::class.java,
                    "radio_india_stations.db"
                ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
    }
}
