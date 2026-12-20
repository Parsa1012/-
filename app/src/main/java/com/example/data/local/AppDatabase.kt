package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Database(
    entities = [
        FavoriteEntity::class,
        RecentFileEntity::class,
        SearchHistoryEntity::class,
        TrashEntryEntity::class,
        CachedFileEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun recentFileDao(): RecentFileDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun trashDao(): TrashDao
    abstract fun cachedFileDao(): CachedFileDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "smart_file_manager.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class LocalDbRepository(private val db: AppDatabase) {
    val favorites: Flow<List<FavoriteEntity>> = db.favoriteDao().observeAll()
    val recentFiles: Flow<List<RecentFileEntity>> = db.recentFileDao().observeAll()
    val searchHistory: Flow<List<SearchHistoryEntity>> = db.searchHistoryDao().observeAll()
    val trashEntries: Flow<List<TrashEntryEntity>> = db.trashDao().observeAll()
    val cachedFiles: Flow<List<CachedFileEntity>> = db.cachedFileDao().observeAll()

    suspend fun addFavorite(entity: FavoriteEntity) = db.favoriteDao().insert(entity)
    suspend fun removeFavorite(path: String) = db.favoriteDao().deleteByPath(path)
    suspend fun clearFavorites() = db.favoriteDao().clearAll()

    suspend fun recordRecent(entity: RecentFileEntity) = db.recentFileDao().upsert(entity)
    suspend fun removeRecent(path: String) = db.recentFileDao().deleteByPath(path)
    suspend fun clearRecent() = db.recentFileDao().clearAll()

    suspend fun addSearchHistory(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            db.searchHistoryDao().upsert(SearchHistoryEntity(trimmed))
        }
    }
    suspend fun removeSearchHistory(query: String) = db.searchHistoryDao().deleteByQuery(query)
    suspend fun clearSearchHistory() = db.searchHistoryDao().clearAll()

    suspend fun addTrashEntry(entity: TrashEntryEntity): Long = db.trashDao().insert(entity)
    suspend fun removeTrashEntry(id: Long) = db.trashDao().deleteById(id)
    suspend fun clearTrashEntries() = db.trashDao().clearAll()

    suspend fun replaceCache(items: List<CachedFileEntity>) {
        db.cachedFileDao().clearAll()
        if (items.isNotEmpty()) {
            items.chunked(500).forEach { chunk ->
                db.cachedFileDao().insertAll(chunk)
            }
        }
    }

    suspend fun getCachedOnce(): List<CachedFileEntity> = db.cachedFileDao().getAllOnce()
    suspend fun clearCache() = db.cachedFileDao().clearAll()
}
