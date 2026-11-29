package org.fasolauncher.app.core.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Base locale du launcher (disposition de l'accueil, favoris). Schéma exporté dans
 * `app/schemas/` ; toute évolution passe par une migration testée.
 */
@Database(
    entities = [HomePageEntity::class, HomeItemEntity::class, FavoriteQuoteEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class FasoDatabase : RoomDatabase() {
    abstract fun layoutDao(): LayoutDao
    abstract fun favoriteDao(): FavoriteDao

    companion object {
        const val NAME = "faso_launcher.db"

        fun build(context: Context): FasoDatabase =
            Room.databaseBuilder(context.applicationContext, FasoDatabase::class.java, NAME)
                .build()
    }
}
