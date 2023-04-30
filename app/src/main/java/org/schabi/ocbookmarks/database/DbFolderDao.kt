package org.schabi.ocbookmarks.database

import androidx.room.*
import org.schabi.ocbookmarks.REST.model.Folder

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
        val childIDs = ArrayList<Int>();

        for (child in folder.children) {
            childIDs.add(child.id)
        }

        val current = DbFolder(folder.id, folder.title, folder.parentFolderId, childIDs)
        insertAll(current)
        for (f in folder.children) {
            importFromFolder(f)
        }
    }


    fun getHierachyById(folderId: Int): Folder {
        val folderDB = findByID(folderId)
        val folder = folderDB.asModel()
        for (id in folderDB.childIDs){
            folder.children.add(getHierachyById(id))
        }
        return folder
    }
}
