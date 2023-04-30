package org.schabi.ocbookmarks.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters

@Entity
data class DbBookmark(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "url") val url: String?,
    @ColumnInfo(name = "title") val title: String?,
    @ColumnInfo(name = "description") val description: String?,


    /*@TypeConverters(Converters::class)
    @ColumnInfo(name = "tags") val tags: ArrayList<String>,
    @TypeConverters(Converters::class)
    @ColumnInfo(name = "folders") val folders: ArrayList<Int>,
*/
) {
    override fun toString(): String = "DbBookmark[$id]: $title - $url"
}
