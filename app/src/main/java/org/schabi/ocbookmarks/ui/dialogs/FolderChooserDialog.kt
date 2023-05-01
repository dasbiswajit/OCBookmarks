package org.schabi.ocbookmarks.ui.dialogs

import android.app.Activity
import android.app.Dialog
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.room.Room.databaseBuilder
import org.schabi.ocbookmarks.R
import org.schabi.ocbookmarks.REST.model.BookmarkListElement
import org.schabi.ocbookmarks.REST.model.Folder
import org.schabi.ocbookmarks.database.AppDatabase
import org.schabi.ocbookmarks.listener.FolderListener
import org.schabi.ocbookmarks.ui.BookmarksRecyclerViewAdapter

class FolderChooserDialog(activity: Activity): Dialog(activity), FolderListener {

    private var mSelectedFolder: Folder? = null
    private var mRootFolder: Folder? = null
    private lateinit var mDB: AppDatabase


    private lateinit var mPath: TextView
    private lateinit var mCurrent: TextView

    private var mFolderChoosenInterface: FolderChoosenInterface? = null
    private var mFolderInterfaceType = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.dialog_folder_chooser)
        window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)

        setCancelable(false)
        mDB = databaseBuilder(
            this.context,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        )
            .allowMainThreadQueries() // Todo: fix that. Make it work async
            .build()
    }

    override fun show() {
        super.show()

        mRootFolder = mDB.folderDao().getHierachyById(-1)
        mSelectedFolder = mDB.folderDao().getHierachyById(-1)

        mPath = findViewById(R.id.folderPathTextView)
        mCurrent = findViewById(R.id.currentFolderTextView)
        val selectButton = findViewById<Button>(R.id.buttonSelect)
        selectButton.setOnClickListener {
            mFolderChoosenInterface?.onFolderChoosen(mSelectedFolder?.id ?: Folder.ROOT_ID, mFolderInterfaceType)
            this.cancel()
        }

        mPath.text = "/"
        mCurrent.text = mRootFolder?.title
        updateFolderList()
    }

    override fun changeFolderCallback(f: Folder) {
        var title = "/"+f.title

        var parents = f
        while(parents.id != Folder.ROOT_ID) {
            parents = mDB.folderDao().findByID(parents.parentFolderId).asModel()
            if(parents.id != Folder.ROOT_ID) {
                title = "/${parents.title}$title"
            }
        }

        mPath.text = title
        mCurrent.text = f.title

        if(f.id == Folder.UP_ID) {
            mSelectedFolder = mDB.folderDao().getHierachyById(f.parentFolderId)
        } else {
            mSelectedFolder = mDB.folderDao().getHierachyById(f.id)
        }
        updateFolderList()
    }

    private fun updateFolderList(){
        val mFilteredBookmarks = ArrayList<BookmarkListElement>()

        if(mSelectedFolder!!.id != Folder.ROOT_ID) {
            val up = mDB.folderDao().findByID(mSelectedFolder!!.parentFolderId).asModel()
            up.title = ".."
            up.id = Folder.UP_ID
            mFilteredBookmarks.add(BookmarkListElement(up))
        }

        mSelectedFolder!!.children.forEach {
            mFilteredBookmarks.add(BookmarkListElement(it))
        }

        val recyclerView = findViewById<RecyclerView>(R.id.folderList)
        val adapter = BookmarksRecyclerViewAdapter(mFilteredBookmarks, context)
        adapter.setBookmarkFolderListener(this)
        recyclerView.adapter = adapter
        recyclerView.layoutManager = LinearLayoutManager(this.context)
    }

    fun setFolderChoosenListener(listener: FolderChoosenInterface, type: Int) {
        mFolderChoosenInterface = listener
        mFolderInterfaceType = type
    }
}