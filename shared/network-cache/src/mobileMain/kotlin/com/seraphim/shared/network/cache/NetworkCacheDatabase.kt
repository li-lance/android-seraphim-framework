package com.seraphim.shared.network.cache

import androidx.room.ConstructedBy
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.Transaction
import androidx.room.Upsert

@Entity(tableName = "network_cache", indices = [Index("scope", "tag"), Index("staleUntil")])
data class NetworkCacheEntity(
    @PrimaryKey val key: String,
    val scope: String,
    val tag: String,
    val payload: String,
    val updatedAt: Long,
    val expiresAt: Long,
    val staleUntil: Long,
    val etag: String?,
    val cacheControl: String?,
)

@Dao
interface NetworkCacheDao {
    @Query("SELECT * FROM network_cache WHERE `key` = :key")
    suspend fun get(key: String): NetworkCacheEntity?

    @Upsert
    suspend fun upsert(entry: NetworkCacheEntity)

    @Query("DELETE FROM network_cache WHERE staleUntil <= :now AND etag IS NULL")
    suspend fun prune(now: Long)

    @Query(
        "DELETE FROM network_cache WHERE `key` IN (SELECT `key` FROM network_cache ORDER BY updatedAt DESC LIMIT -1 OFFSET 512)",
    )
    suspend fun trim()

    @Transaction
    suspend fun put(entry: NetworkCacheEntity) {
        prune(entry.updatedAt)
        upsert(entry)
        trim()
    }

    @Query("DELETE FROM network_cache WHERE `key` = :key")
    suspend fun remove(key: String)

    @Query("DELETE FROM network_cache WHERE scope = :scope")
    suspend fun clearScope(scope: String)

    @Query("DELETE FROM network_cache WHERE scope = :scope AND tag = :tag")
    suspend fun clearTag(scope: String, tag: String)
}

@Database(entities = [NetworkCacheEntity::class], version = 1)
@ConstructedBy(CacheDatabaseConstructor::class)
abstract class NetworkCacheDatabase : RoomDatabase() {
    abstract fun cacheDao(): NetworkCacheDao
}

@Suppress("KotlinNoActualForExpect")
expect object CacheDatabaseConstructor : RoomDatabaseConstructor<NetworkCacheDatabase> {
    override fun initialize(): NetworkCacheDatabase
}
