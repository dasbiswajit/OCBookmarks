package org.schabi.ocbookmarks.sync

import android.content.Context
import android.util.Log
import androidx.room.Room
import org.schabi.ocbookmarks.R
import org.schabi.ocbookmarks.api.BookmarkAPI
import org.schabi.ocbookmarks.api.FolderAPI
import org.schabi.ocbookmarks.model.Bookmark
import org.schabi.ocbookmarks.model.Folder
import org.schabi.ocbookmarks.database.AppDatabase
import org.schabi.ocbookmarks.database.DbBookmark

class Sync(private var mContext: Context) {

    companion object {
        const val TAG = "SyncService"
    }

    private var mDB = Room.databaseBuilder(mContext, AppDatabase::class.java, AppDatabase.DATABASE_NAME).build()
    private var mRoot: Folder? = null
    private val mTags = ArrayList<String>()
    private var mProgessCallbacks = arrayListOf<SyncProgressInterface>()

    fun registerProgressCallback(callback: SyncProgressInterface) {
        mProgessCallbacks.add(callback)
    }

    fun async() {
        Thread {
            mProgessCallbacks.forEach {it.start()}
            sync()
            mProgessCallbacks.forEach {it.end()}
        }.start()
    }

    fun sync() {

        mProgessCallbacks.forEach {it.updateProgress(0, 0, mContext.getString(R.string.sync_progress_initialfetch))}
        try {
            val bookmarkApi = BookmarkAPI(mContext)
            val folderApi = FolderAPI(mContext)
            val data = bookmarkApi.getRawBookmarks()
            val b = bookmarkApi.getFromRawJson(data)
            var i = 0
            for (bookmark in b) {
                mProgessCallbacks.forEach {it.updateProgress(i++, b.size, mContext.getString(R.string.sync_progress_initialfetch))}
                mDB.bookmarksDao().insertAll(DbBookmark.asDB(bookmark))
            }
            mProgessCallbacks.forEach {it.updateProgress(0, 0, mContext.getString(R.string.sync_progress_processingfolder))}
            folderApi.getFolders()?.let { mDB.folderDao().importFromFolder(it) }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        mRoot = mDB.folderDao().getHierachyById(-1)
        mProgessCallbacks.forEach {it.updateProgress(0, 0, mContext.getString(R.string.sync_progress_processingtags))}
        mTags.clear()
        mTags.addAll(mDB.tags())
        val bookmarkList = mDB.bookmarksDao().getAll()
        val bookmarks2 = arrayOfNulls<Bookmark>(bookmarkList.size)
        for (i in bookmarkList.indices) {
            bookmarks2[i] = bookmarkList[i].asModel()
        }
        Log.e(TAG, "Sync: End")
    }

    /*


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



     */
}