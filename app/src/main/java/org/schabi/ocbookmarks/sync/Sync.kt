package org.schabi.ocbookmarks.sync

import android.content.Context
import org.schabi.ocbookmarks.api.BookmarkAPI
import org.schabi.ocbookmarks.api.FolderAPI
import org.schabi.ocbookmarks.database.AppDatabase.Companion.getDB
import org.schabi.ocbookmarks.database.DbBookmark
import org.schabi.ocbookmarks.database.DbBookmark.Companion.asDB

class Sync(private val mContext: Context) {

    private var mDatabase = getDB(mContext)
    private var mBookmarkApi = BookmarkAPI(mContext)
    private var mFolderApi = FolderAPI(mContext)



    fun updateRemoteBookmarks() {
        val bookmarksDatabase = mDatabase.bookmarksDao()

        val changed: List<DbBookmark> = bookmarksDatabase.loadAllChanged()
        for (bookmark in changed) {
            val remoteBookmark = mBookmarkApi.addBookmark(bookmark.asModel())
            if (remoteBookmark != null) {
                bookmarksDatabase.delete(bookmark)
                bookmarksDatabase.insertAll(asDB(remoteBookmark))
            }
        }
    }

    fun updateLocal() {
        val bookmarksDatabase = mDatabase.bookmarksDao()
        for (bookmark in mBookmarkApi.getBookmarks()) {
            bookmarksDatabase.insertAll(asDB(bookmark!!))
        }

        mFolderApi.getFolders()?.let { mDatabase.folderDao().importFromFolder(it) }
    }

}