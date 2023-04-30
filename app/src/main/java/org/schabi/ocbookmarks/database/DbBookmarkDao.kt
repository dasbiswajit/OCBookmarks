package org.schabi.ocbookmarks.database

import androidx.room.*

@Dao
interface DbBookmarkDao {
    @Query("SELECT * FROM DbBookmark")
    fun getAll(): List<DbBookmark>

    @Query("SELECT * FROM DbBookmark WHERE id IN (:folderIds)")
    fun loadAllByIds(folderIds: IntArray): List<DbBookmark>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(vararg dbFolders: DbBookmark)

    @Delete
    fun delete(dbFolder: DbBookmark)
}
