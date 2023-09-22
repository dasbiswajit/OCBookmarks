package org.schabi.ocbookmarks.api

import android.content.Context
import com.nextcloud.android.sso.QueryParam
import org.json.JSONArray
import org.json.JSONException
import org.schabi.ocbookmarks.api.rest.exceptions.RequestException

class TagsAPI(private val mContext: Context): API(mContext) {

    @Throws(RequestException::class)
    fun getTags(): Array<String?>? {
        return try {
            val data: JSONArray = mConnector.sendWithSSO("GET", "/tag", emptyList<QueryParam>()).getJSONArray("data")
            val tags = arrayOfNulls<String>(data.length())
            for (i in tags.indices) {
                tags[i] = data.getString(i)
            }
            tags
        } catch (je: JSONException) {
            throw RequestException(
                "Could not get all tags",
                je
            )
        }
    }

    @Throws(RequestException::class)
    fun deleteTag(tag: String?) {
        mConnector.sendWithSSO("DELETE", "/tag", listOf<QueryParam>(QueryParam("old_name", tag)))
    }

    @Throws(RequestException::class)
    fun renameTag(oldName: String?, newName: String?) {
        val parameter: MutableCollection<QueryParam> = ArrayList(2)
        parameter.add(QueryParam("old_name", oldName))
        parameter.add(QueryParam("new_name", newName))
        mConnector.sendWithSSO("POST", "/tag", parameter)
    }

}