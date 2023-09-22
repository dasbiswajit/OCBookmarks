package org.schabi.ocbookmarks.api

import android.content.Context
import android.widget.Toast
import com.nextcloud.android.sso.api.NextcloudAPI
import com.nextcloud.android.sso.exceptions.NextcloudFilesAppAccountNotFoundException
import com.nextcloud.android.sso.exceptions.NoCurrentAccountSelectedException
import com.nextcloud.android.sso.helper.SingleAccountHelper
import org.schabi.ocbookmarks.R
import org.schabi.ocbookmarks.api.rest.OCBookmarksRestConnector

open class API(private val mContext: Context) {


    var mConnector: OCBookmarksRestConnector

    init {
        var nextcloudAPI: NextcloudAPI? = null
        try {
            val ssoa = SingleAccountHelper.getCurrentSingleSignOnAccount(mContext)
            nextcloudAPI = SSOUtil.getNextcloudAPI(mContext, ssoa)
        } catch (e: NextcloudFilesAppAccountNotFoundException) {
            Toast.makeText(
                mContext,
                R.string.nextcloud_files_app_account_not_found_message,
                Toast.LENGTH_SHORT
            ).show()
            e.printStackTrace()
        } catch (e: NoCurrentAccountSelectedException) {
            Toast.makeText(
                mContext,
                R.string.no_current_account_selected_exception_message,
                Toast.LENGTH_SHORT
            ).show()
            e.printStackTrace()
        }

        mConnector =
            OCBookmarksRestConnector(nextcloudAPI)
    }
}