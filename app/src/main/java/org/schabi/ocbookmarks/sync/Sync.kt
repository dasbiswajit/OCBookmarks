package org.schabi.ocbookmarks.sync

import android.content.Context
import android.util.Log
import androidx.room.Room
import com.nextcloud.android.sso.helper.SingleAccountHelper
import org.schabi.ocbookmarks.R
import org.schabi.ocbookmarks.REST.OCBookmarksRestConnector
import org.schabi.ocbookmarks.REST.model.Bookmark
import org.schabi.ocbookmarks.REST.model.Folder
import org.schabi.ocbookmarks.api.SSOUtil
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
        val ssoa = SingleAccountHelper.getCurrentSingleSignOnAccount(mContext)
        val nextcloudAPI = SSOUtil.getNextcloudAPI(mContext, ssoa)

        try {
            val connector = OCBookmarksRestConnector(nextcloudAPI)
            val data = connector.rawBookmarks
            val b = connector.getFromRawJson(data)
            var i = 0
            for (bookmark in b) {
                mProgessCallbacks.forEach {it.updateProgress(i++, b.size, mContext.getString(R.string.sync_progress_initialfetch))}
                mDB.bookmarksDao().insertAll(DbBookmark.asDB(bookmark))
            }
            mProgessCallbacks.forEach {it.updateProgress(0, 0, mContext.getString(R.string.sync_progress_processingfolder))}
            mDB.folderDao().importFromFolder(connector.folders)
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
}