package org.schabi.ocbookmarks.database

import androidx.room.*

@Dao
interface DbFolderDao {
    @Query("SELECT * FROM DbFolder")
    fun getAll(): List<DbFolder>

    @Query("SELECT * FROM DbFolder WHERE id IN (:folderIds)")
    fun loadAllByIds(folderIds: IntArray): List<DbFolder>

    @Query("SELECT * FROM DbFolder WHERE id LIKE :folderId LIMIT 1")
    fun findByID(folderId: Int): DbFolder

    @Query("SELECT * FROM DbFolder WHERE parent_folder LIKE :id LIMIT 1")
    fun findByParentID(id: Int): DbFolder

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(vararg dbFolders: DbFolder)

    @Delete
    fun delete(dbFolder: DbFolder)

    fun importFromFolder(folder: org.schabi.ocbookmarks.REST.model.Folder) {
        var current = DbFolder(folder.id, folder.title, folder.parentFolderId)
        insertAll(current)
        for (f in folder.children) {
            importFromFolder(f)
        }
    }
}
