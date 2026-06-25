package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import kotlinx.coroutines.flow.Flow

// ── Entities ────────────────────────────────────────────────────────────────

@Entity(tableName = "cached_groups")
data class CachedGroup(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val coverUrl: String?,
    val visibility: String,
    val memberCount: Int,
    val photoCount: Int,
    val ownerId: String,
    val createdAt: String,
    val updatedAt: String
)

@Entity(tableName = "cached_albums")
data class CachedAlbum(
    @PrimaryKey val id: String,
    val groupId: String,
    val title: String,
    val description: String,
    val coverPhotoUrl: String?,
    val photoCount: Int,
    val createdAt: String,
    val updatedAt: String
)

@Entity(tableName = "cached_photos")
data class CachedPhoto(
    @PrimaryKey val id: String,
    val albumId: String,
    val groupId: String,
    val uploaderId: String,
    val storagePath: String,
    val caption: String,
    val likeCount: Int,
    val url: String?,
    val createdAt: String
)

@Entity(tableName = "cached_explore_groups")
data class CachedExploreGroup(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val coverUrl: String?,
    val visibility: String,
    val memberCount: Int,
    val photoCount: Int,
    val ownerId: String,
    val ownerDisplayName: String?,
    val ownerAvatarUrl: String?,
    val popularityScore: Double,
    val createdAt: String,
    val updatedAt: String
)

// ── DAOs ────────────────────────────────────────────────────────────────────

@Dao
interface GroupDao {
    @Query("SELECT * FROM cached_groups ORDER BY updatedAt DESC")
    suspend fun getAll(): List<CachedGroup>

    @Query("SELECT * FROM cached_groups WHERE id = :id")
    suspend fun getById(id: String): CachedGroup?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(groups: List<CachedGroup>)

    @Query("DELETE FROM cached_groups")
    suspend fun clearAll()
}

@Dao
interface AlbumDao {
    @Query("SELECT * FROM cached_albums WHERE groupId = :groupId ORDER BY updatedAt DESC")
    suspend fun getByGroupId(groupId: String): List<CachedAlbum>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(albums: List<CachedAlbum>)

    @Query("DELETE FROM cached_albums WHERE groupId = :groupId")
    suspend fun deleteByGroupId(groupId: String)
}

@Dao
interface PhotoDao {
    @Query("SELECT * FROM cached_photos WHERE albumId = :albumId ORDER BY createdAt DESC")
    suspend fun getByAlbumId(albumId: String): List<CachedPhoto>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(photos: List<CachedPhoto>)

    @Query("DELETE FROM cached_photos WHERE albumId = :albumId")
    suspend fun deleteByAlbumId(albumId: String)
}

@Dao
interface ExploreGroupDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(groups: List<CachedExploreGroup>)

    @Query("SELECT * FROM cached_explore_groups ORDER BY popularity_score DESC")
    fun getAllFlow(): Flow<List<CachedExploreGroup>>

    @Query("DELETE FROM cached_explore_groups")
    suspend fun clearAll()
}

// ── Database ────────────────────────────────────────────────────────────────

@Database(
    entities = [CachedGroup::class, CachedAlbum::class, CachedPhoto::class, CachedExploreGroup::class],
    version = 2,
    exportSchema = false
)
abstract class EkipDatabase : RoomDatabase() {
    abstract fun groupDao(): GroupDao
    abstract fun albumDao(): AlbumDao
    abstract fun photoDao(): PhotoDao
    abstract fun exploreGroupDao(): ExploreGroupDao

    companion object {
        @Volatile
        private var INSTANCE: EkipDatabase? = null

        fun getInstance(context: Context): EkipDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    EkipDatabase::class.java,
                    "ekip_cache.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
