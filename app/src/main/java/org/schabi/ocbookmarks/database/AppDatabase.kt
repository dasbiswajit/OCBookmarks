package org.schabi.ocbookmarks.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [DbFolder::class, DbBookmark::class], version = 1)
//@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    companion object {
        const val DATABASE_NAME = "BookmarksAppDatabase"
    }
    abstract fun folderDao(): DbFolderDao
    abstract fun bookmarksDao(): DbBookmarkDao

    fun tags(): ArrayList<String> {
        val tagList = ArrayList<String>()

        /*bookmarksDao().getAll().forEach { bookmark ->
            bookmark.tags.forEach { tag ->
                if(!tagList.contains(tag)) {
                    tagList.add(tag)
                }
            }
        }*/

        return tagList
    }
}
