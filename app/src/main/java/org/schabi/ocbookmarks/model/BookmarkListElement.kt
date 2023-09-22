package org.schabi.ocbookmarks.model

class BookmarkListElement {

    private var mFolder: Folder? = null

    private var mBookmark: Bookmark? = null

    var isFolder: Boolean
        private set

    constructor(folder: Folder?) {
        isFolder = true
        mFolder = folder
    }

    constructor(bookmark: Bookmark?) {
        isFolder = false
        mBookmark = bookmark
    }

    fun getBookmark(): Bookmark? {
        return mBookmark
    }

    fun getFolder(): Folder? {
        return mFolder
    }
}