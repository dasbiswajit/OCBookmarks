package org.schabi.ocbookmarks.api

import android.content.Context
import com.nextcloud.android.sso.QueryParam
import org.json.JSONArray
import org.json.JSONException
import org.schabi.ocbookmarks.model.Folder
import org.schabi.ocbookmarks.api.rest.exceptions.RequestException

class FolderAPI(private val mContext: Context): API(mContext) {

    @Throws(RequestException::class)
    fun getFolders(): Folder? {
        return try {
            val data: JSONArray =
                mConnector.sendWithSSO("GET", "/folder", emptyList<QueryParam>()).getJSONArray("data")
            val root = Folder.createEmptyRootFolder()
            fillChildren(root, data)
            root
        } catch (je: JSONException) {
            throw RequestException(
                "Could not get all folders",
                je
            )
        }
    }

    private fun fillChildren(rootFolder: Folder, children: JSONArray?) {
        if (children == null || children.length() < 1) {
            return
        }
        val childFolderList: MutableList<Folder> = ArrayList()
        for (i in 0 until children.length()) {
            try {
                val folderJson = children.getJSONObject(i)
                val folder = Folder()
                folder.id = folderJson.getInt("id")
                folder.parentFolderId = folderJson.getInt("parent_folder")
                folder.title = folderJson.getString("title")
                if (folderJson.has("children")) {
                    fillChildren(folder, folderJson.getJSONArray("children"))
                }
                childFolderList.add(folder)
            } catch (e: JSONException) {
                e.printStackTrace()
            }
        }
        rootFolder.children = childFolderList
    }

}