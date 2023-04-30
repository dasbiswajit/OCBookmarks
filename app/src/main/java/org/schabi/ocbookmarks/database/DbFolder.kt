package org.schabi.ocbookmarks.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class DbFolder(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "title") val title: String?,
    @ColumnInfo(name = "parent_folder") val parentFolder: Int
) {
    override fun toString(): String = "Folder[$id]: $title - $parentFolder"
}
