package org.schabi.ocbookmarks.database

import androidx.room.*
import org.schabi.ocbookmarks.REST.model.Bookmark
import org.schabi.ocbookmarks.ui.BookmarksRecyclerViewAdapter

@Dao
@TypeConverters(value = [Converters::class])
interface DbBookmarkDao {
    @Query("SELECT * FROM DbBookmark")
    fun getAll(): List<DbBookmark>

    fun getAllAsBookmark(): ArrayList<Bookmark> {
        var results = arrayListOf<Bookmark>();
        getAll().forEach {
            results.add(it.asModel())
        }
        return results
    }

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
