package org.schabi.ocbookmarks.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import org.schabi.ocbookmarks.model.Bookmark
import java.util.Date

@Entity
data class DbBookmark(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "url") val url: String?,
    @ColumnInfo(name = "title") val title: String?,
    @ColumnInfo(name = "description") val description: String?,
    @ColumnInfo(name = "tags") val tags: ArrayList<String>,
    @ColumnInfo(name = "folders") val folders: ArrayList<Int>,
    @ColumnInfo(name = "lastModified") var lastModified: Long,
    @ColumnInfo(name = "userID") var userID: String,
    @ColumnInfo(name = "syncUpstream") var syncUpstream: Boolean,

) {

    fun setChanged() {
        lastModified = System.currentTimeMillis()
        syncUpstream = true
    }
    override fun toString(): String = "DbBookmark[$id]: $title - $url"


    fun asModel(): Bookmark {
        val bookmark = Bookmark.emptyInstance()
        bookmark.id = this.id
        bookmark.title = this.title.toString()
        bookmark.url = this.url.toString()
        bookmark.description = this.description.toString()
        bookmark.tags = this.tags
        bookmark.folders = this.folders
        return bookmark
    }

    companion object {
        fun asDB(bookmark: Bookmark): DbBookmark {
            return DbBookmark(
                bookmark.id,
                bookmark.url,
                bookmark.title,
                bookmark.description,
                bookmark.tags,
                bookmark.folders as ArrayList<Int>,
                0,
                "", // TODO: Get current user,
            false
            );
        }
    }

}
