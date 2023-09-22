package org.schabi.ocbookmarks.REST

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.nextcloud.android.sso.helper.SingleAccountHelper
import org.schabi.ocbookmarks.BuildConfig
import org.schabi.ocbookmarks.api.SSOUtil
import java.util.concurrent.Executors

class CreateBookmark(private val mContext: Context) {

    val mAccount = SingleAccountHelper.getCurrentSingleSignOnAccount(mContext)
    val mApi = SSOUtil.getNextcloudAPI(mContext, mAccount)

    private fun create() {

        val executor = Executors.newSingleThreadExecutor()
        val handler = Handler(Looper.getMainLooper())

/*
        executor.execute {
            val connector = OCBookmarksRestConnector(mApi)
//                        loginData.token,
//                        loginData.ssologin);
            if (bookmark.getId() < 0) {
                // add new bookmark
                try {
                    connector.addBookmark(bookmark)
                } catch (e: Exception) {
                    if (BuildConfig.DEBUG) e.printStackTrace()
                    Toast.makeText(
                        this@MainActivity,
                        getString(R.string.could_not_add_bookmark),
                        Toast.LENGTH_LONG
                    ).show()
                    return@execute
                }
            } else {
                try {
                    connector.editBookmark(bookmark)
                } catch (e: Exception) {
                    if (BuildConfig.DEBUG) e.printStackTrace()
                    Toast.makeText(
                        this@MainActivity,
                        getString(R.string.could_not_change_bookmark),
                        Toast.LENGTH_LONG
                    ).show()
                    return@execute
                }
            }
            handler.post { this.reloadData() }
        }*/
    }

}