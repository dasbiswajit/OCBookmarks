package org.schabi.ocbookmarks.model

import java.util.Date

/**
 * Created by the-scrabi on 14.05.17.
 * modified by bisasda
 */
class Bookmark {

    var id = -1
    var url = ""
    var title = ""
    var description = ""
    var lastModified: Date? = null
    var tags = ArrayList<String>()
    var folders: List<Int> = ArrayList()


    override fun toString(): String {
        var tagsString = "["
        for (tag in tags) {
            tagsString += "$tag,"
        }
        tagsString += "]"
        var foldersString = "["
        for (folder in folders) {
            foldersString += "$folder,"
        }
        foldersString += "]"
        return """
             id:$id
             url:$url
             title:$title
             description:$description
             lastModified:${lastModified.toString()}
             tags:$tagsString
             folders:$foldersString
             """.trimIndent()
    }

    companion object {
        @JvmStatic
        fun emptyInstance(): Bookmark {
            return Bookmark()
        }
    }
}