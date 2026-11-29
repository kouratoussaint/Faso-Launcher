package org.fasolauncher.app.core.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LayoutDao {
    @Query("SELECT * FROM home_pages ORDER BY position")
    fun observePages(): Flow<List<HomePageEntity>>

    @Query("SELECT * FROM home_items")
    fun observeItems(): Flow<List<HomeItemEntity>>

    @Query("SELECT * FROM home_pages ORDER BY position")
    suspend fun pages(): List<HomePageEntity>

    @Query("SELECT * FROM home_items")
    suspend fun items(): List<HomeItemEntity>

    @Query("SELECT * FROM home_items WHERE id = :id")
    suspend fun item(id: Long): HomeItemEntity?

    @Query("SELECT * FROM home_items WHERE container = 0 AND pageId = :pageId")
    suspend fun desktopItems(pageId: Long): List<HomeItemEntity>

    @Query("SELECT * FROM home_items WHERE container = 1 ORDER BY cellX")
    suspend fun dockItems(): List<HomeItemEntity>

    @Query("SELECT * FROM home_items WHERE container = 2 AND folderId = :folderId ORDER BY cellX")
    suspend fun folderChildren(folderId: Long): List<HomeItemEntity>

    /** Comparaison exacte du préfixe `paquet/` (LIKE traiterait « _ » comme joker). */
    @Query("SELECT * FROM home_items WHERE type = 0 AND userSerial = :serial AND substr(component, 1, length(:packageName) + 1) = :packageName || '/'")
    suspend fun appsOfPackage(packageName: String, serial: Long): List<HomeItemEntity>

    @Query("SELECT COUNT(*) FROM home_pages")
    suspend fun pageCount(): Int

    @Query("SELECT widgetId FROM home_items WHERE type = 3 AND widgetId IS NOT NULL")
    suspend fun allWidgetIds(): List<Int>

    @Insert
    suspend fun insertPage(page: HomePageEntity): Long

    @Insert
    suspend fun insertItem(item: HomeItemEntity): Long

    @Update
    suspend fun updateItem(item: HomeItemEntity)

    @Update
    suspend fun updateItems(items: List<HomeItemEntity>)

    @Update
    suspend fun updatePages(pages: List<HomePageEntity>)

    @Query("DELETE FROM home_items WHERE id = :id")
    suspend fun deleteItem(id: Long)

    @Query("DELETE FROM home_items WHERE container = 2 AND folderId = :folderId")
    suspend fun deleteFolderChildren(folderId: Long)

    @Query("DELETE FROM home_pages WHERE id = :id")
    suspend fun deletePage(id: Long)

    @Query("DELETE FROM home_items")
    suspend fun clearItems()

    @Query("DELETE FROM home_pages")
    suspend fun clearPages()
}

@Dao
interface FavoriteDao {
    @Query("SELECT quoteId FROM favorite_quotes ORDER BY addedAt DESC")
    fun observeIds(): Flow<List<String>>

    @Query("SELECT quoteId FROM favorite_quotes ORDER BY addedAt DESC")
    suspend fun ids(): List<String>

    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun add(entity: FavoriteQuoteEntity)

    @Query("DELETE FROM favorite_quotes WHERE quoteId = :id")
    suspend fun remove(id: String)

    @Query("DELETE FROM favorite_quotes")
    suspend fun clear()
}
