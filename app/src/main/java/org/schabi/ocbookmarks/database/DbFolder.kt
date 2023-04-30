package org.schabi.ocbookmarks.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import org.schabi.ocbookmarks.REST.model.Folder

@Entity
data class DbFolder(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "title") val title: String?,
    @ColumnInfo(name = "parent_folder") val parentFolder: Int,
    @ColumnInfo(name = "children") val childIDs: ArrayList<Int>
) {
    override fun toString(): String = "Folder[$id]: $title - $parentFolder"

    fun asModel(): Folder {
        val folder = Folder()
        folder.id = this.id
        folder.title = this.title
        folder.parentFolderId = this.parentFolder
        return folder
    }
}
