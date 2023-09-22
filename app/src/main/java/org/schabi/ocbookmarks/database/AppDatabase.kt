package org.schabi.ocbookmarks.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room.databaseBuilder
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import org.schabi.ocbookmarks.database.migrations.Migrations

@Database(
    version = 3,
    entities = [DbFolder::class, DbBookmark::class]
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    companion object {
        const val DATABASE_NAME = "BookmarksAppDatabase"
        @JvmStatic
        fun getDB(context: Context): AppDatabase {
            return  databaseBuilder(
                context,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(Migrations.MIGRATION_1_2)
                .addMigrations(Migrations.MIGRATION_2_3)
                .build()
        }
    }
    abstract fun folderDao(): DbFolderDao
    abstract fun bookmarksDao(): DbBookmarkDao

    fun tags(): ArrayList<String> {
        val tagList = ArrayList<String>()

        bookmarksDao().getAll().forEach { bookmark ->
            bookmark.tags.forEach { tag ->
                if(!tagList.contains(tag)) {
                    tagList.add(tag)
                }
            }
        }

        return tagList
    }
}
