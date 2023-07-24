package org.schabi.ocbookmarks.database

import androidx.room.*

@Dao
@TypeConverters(value = [Converters::class])
interface DbBookmarkDao {
    @Query("SELECT * FROM DbBookmark")
    fun getAll(): List<DbBookmark>

    @Query("SELECT * FROM DbBookmark WHERE id IN (:folderIds)")
    fun loadAllByIds(folderIds: IntArray): List<DbBookmark>

    @Query("SELECT * FROM DbBookmark WHERE syncUpstream > 0")
    fun loadAllChanged(): List<DbBookmark>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(vararg dbFolders: DbBookmark)

    @Delete
    fun delete(dbFolder: DbBookmark)

    @Update
    fun update(dbFolder: DbBookmark)


}
