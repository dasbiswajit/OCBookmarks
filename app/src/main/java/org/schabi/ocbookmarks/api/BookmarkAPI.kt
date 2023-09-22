package org.schabi.ocbookmarks.api

import android.content.Context
import android.util.Log
import com.nextcloud.android.sso.QueryParam
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.schabi.ocbookmarks.model.Bookmark
import org.schabi.ocbookmarks.model.Bookmark.Companion.emptyInstance
import org.schabi.ocbookmarks.api.rest.exceptions.RequestException
import java.util.Date

class BookmarkAPI(private val mContext: Context): API(mContext) {


    private val PAGE_SIZE = 300

    @Throws(RequestException::class)
    fun getRawBookmarks(): JSONArray {
        return try {
            val bookmarks = JSONArray()
            var resultLength = PAGE_SIZE
            var page = 0
            while (resultLength == PAGE_SIZE) {
                val parameter: MutableCollection<QueryParam> = java.util.ArrayList()
                parameter.add(QueryParam("page", page++.toString()))
                parameter.add(QueryParam("limit", PAGE_SIZE.toString()))
                val now: JSONObject = mConnector.sendWithSSO("GET", "/bookmark", parameter)
                val data = now.getJSONArray("data")
                for (i in 0 until data.length()) {
                    val bm = data[i] as JSONObject
                    bookmarks.put(bm)
                }
                resultLength = bookmarks.length()
            }
            bookmarks
        } catch (e: JSONException) {
            throw RequestException(
                "Could not parse data",
                e
            )
        }
    }

    @Throws(RequestException::class)
    fun getFromRawJson(data: JSONArray): ArrayList<Bookmark> {
        return try {
            val bookmarks = arrayListOf<Bookmark>()
            for (i in 0 until data.length()) {
                val bookmark = data.getJSONObject(i)
                getBookmarkFromJsonO(bookmark)?.let { bookmarks.add(it) }
            }
            bookmarks
        } catch (e: JSONException) {
            throw RequestException(
                "Could not parse data",
                e
            )
        }
    }

    @Throws(RequestException::class)
    fun getBookmarks(): ArrayList<Bookmark> {
        val data = getRawBookmarks()
        return getFromRawJson(data)
    }

    @Throws(RequestException::class)
    fun getTagBookmarks(tags: java.util.ArrayList<String?>): java.util.ArrayList<Bookmark>? {
        val bookmarks = JSONArray()
        try {
            var resultLength = PAGE_SIZE
            var page = 0
            while (resultLength == PAGE_SIZE) {
                val parameter: MutableCollection<QueryParam> = java.util.ArrayList()
                parameter.add(QueryParam("page", page++.toString()))
                parameter.add(QueryParam("limit", PAGE_SIZE.toString()))
                for (tag in tags) {
                    parameter.add(QueryParam("tags[]", tag))
                }
                val now: JSONObject = mConnector.sendWithSSO("GET", "/bookmark", parameter)
                val data = now.getJSONArray("data")
                for (i in 0 until data.length()) {
                    val bm = data[i] as JSONObject
                    bookmarks.put(bm)
                }
                resultLength = bookmarks.length()
            }
        } catch (e: JSONException) {
            throw RequestException(
                "Could not parse data",
                e
            )
        }
        val results = java.util.ArrayList<Bookmark>()
        results.addAll(getFromRawJson(bookmarks))
        return results
    }


    @Throws(RequestException::class)
    protected fun getBookmarkFromJsonO(jBookmark: JSONObject): Bookmark? {
        var tags: java.util.ArrayList<String>
        try {
            val jTags = jBookmark.getJSONArray("tags")
            tags = java.util.ArrayList()
            for (j in 0 until jTags.length()) {
                tags.add(jTags.getString(j))
            }
        } catch (je: JSONException) {
            throw RequestException(
                "Could not parse array",
                je
            )
        }
        val folders: MutableList<Int>
        try {
            val jfolders = jBookmark.getJSONArray("folders")
            folders = java.util.ArrayList(jfolders.length())
            for (j in 0 until jfolders.length()) {
                folders.add(jfolders.getInt(j))
            }
        } catch (je: JSONException) {
            throw RequestException(
                "Could not parse folder array",
                je
            )
        }


        // Todo: another api error we need to fix
        if (tags.size == 1 && tags[0].isEmpty()) {
            tags = java.util.ArrayList()
        }
        return try {
            Log.e("TAG", "TEST: ")
            Log.e("TAG", "TEST: $jBookmark")
            val instance = emptyInstance()
            instance.id = jBookmark.getInt("id")
            instance.url = jBookmark.getString("url")
            instance.title = jBookmark.getString("title")
            // instance.set(jBookmark.getString("userId"));
            instance.description = jBookmark.getString("description")
            instance.lastModified = Date(jBookmark.getLong("lastmodified") * 1000)
            // instance.setClickcount(jBookmark.getInt("clickcount"));
            instance.tags = tags
            instance.folders = folders
            instance
        } catch (je: JSONException) {
            throw RequestException(
                "Could not gather all data",
                je
            )
        }
    }

    private fun createBookmarkParameter(bookmark: Bookmark): MutableCollection<QueryParam> {
        val parameter: MutableCollection<QueryParam> = java.util.ArrayList(3 + bookmark.tags.size)
        if (!bookmark.title.isEmpty() && !bookmark.url.startsWith("http")) {
            // Title can only be set if the sheme is given
            // This is a bug we need to fix
            bookmark.url = "http://" + bookmark.url
        }
        parameter.add(QueryParam("url", bookmark.url))
        parameter.add(QueryParam("title", bookmark.title))
        parameter.add(QueryParam("description", bookmark.description))
        for (tag: String in bookmark.tags) {
            parameter.add(QueryParam("tags[]", tag))
        }
        for (folder: Int in bookmark.folders) {
            parameter.add(QueryParam("folders[]", folder.toString()))
        }
        return parameter
    }

    fun upload(bookmark: Bookmark): Bookmark? {
        return if (bookmark.id == -1) {
            addBookmark(bookmark)
        } else {
            editBookmark(bookmark)
        }
    }

    @Throws(RequestException::class)
    fun addBookmark(bookmark: Bookmark): Bookmark? {
        try {
            if (bookmark.id == -1) {
                val reply: JSONObject =
                    mConnector.sendWithSSO("POST", "/bookmark", createBookmarkParameter(bookmark))
                return getBookmarkFromJsonO(reply.getJSONObject("item"))
            } else {
                throw RequestException(
                    "Bookmark id is set. Maybe this bookmark already exist: id=" + bookmark.id
                )
            }
        } catch (je: JSONException) {
            throw RequestException(
                "Could not parse reply",
                je
            )
        }
    }

    @Throws(RequestException::class)
    fun deleteBookmark(bookmark: Bookmark) {
        if (bookmark.id < 0) {
            return
        }
        mConnector.sendWithSSO("DELETE", "/bookmark/" + bookmark.id, emptyList<QueryParam>())
    }

    @Throws(RequestException::class)
    fun editBookmark(bookmark: Bookmark): Bookmark? {
        return editBookmark(bookmark, bookmark.id)
    }

    @Throws(RequestException::class)
    fun editBookmark(bookmark: Bookmark, newRecordId: Int): Bookmark? {
        if (bookmark.id < 0) {
            throw RequestException(
                "Bookmark has no valid id. Maybe you want to add a bookmark? id="
                        + bookmark.id
            )
        }
        if (bookmark.url.isEmpty()) {
            throw RequestException("Bookmark has no url. Maybe you want to add a bookmark?")
        }
        val parameter = createBookmarkParameter(bookmark)
        parameter.add(QueryParam("record_id", newRecordId.toString()))
        return getBookmarkFromJsonO(mConnector.sendWithSSO("PUT", "/bookmark/" + bookmark.id, parameter))
    }


}