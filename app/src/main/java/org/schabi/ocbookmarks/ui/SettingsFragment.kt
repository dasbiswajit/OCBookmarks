package org.schabi.ocbookmarks.ui

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.room.Room
import org.schabi.ocbookmarks.R
import org.schabi.ocbookmarks.REST.model.Folder
import org.schabi.ocbookmarks.database.AppDatabase
import org.schabi.ocbookmarks.ui.dialogs.FolderChoosenInterface
import org.schabi.ocbookmarks.ui.dialogs.FolderChooserDialog

class SettingsFragment : PreferenceFragmentCompat(), FolderChoosenInterface {

    var mDefaultFolderPreference: Preference? = null
    var mQuickshareFolderPreference: Preference? = null

    lateinit var mDB: AppDatabase

    var mSharedPref: SharedPreferences? = null

    private val PREFERENCE_DEFAULT = 1
    private val PREFERENCE_QUICKSHARE = 2

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.app_preferences, rootKey)
    }

    override fun onStart() {
        super.onStart()
        mDB = Room.databaseBuilder(
            requireContext(),
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        )
            .allowMainThreadQueries() // Todo: fix that. Make it work async
            .build()


        mDefaultFolderPreference = this.findPreference("pref_add_default_folder")
        mQuickshareFolderPreference = this.findPreference("pref_quickadd_default_folder")
        mSharedPref = activity?.getSharedPreferences("app_preferences", Context.MODE_PRIVATE)


        updateSummaries()

        mDefaultFolderPreference?.setOnPreferenceClickListener {
            val f = FolderChooserDialog(requireActivity())
            f.setFolderChoosenListener(this, PREFERENCE_DEFAULT)
            f.show()
            true
        }

        mQuickshareFolderPreference?.setOnPreferenceClickListener {
            val f = FolderChooserDialog(requireActivity())
            f.setFolderChoosenListener(this, PREFERENCE_QUICKSHARE)
            f.show()
            true
        }
    }

    override fun onFolderChoosen(folder: Int, type: Int) {
        Log.e("TAG", "folder: $folder")
        when(type) {
            PREFERENCE_DEFAULT -> {
                mSharedPref?.edit()?.putInt(mDefaultFolderPreference?.key, folder)?.apply()
            }
            PREFERENCE_QUICKSHARE -> {
                mSharedPref?.edit()?.putInt(mQuickshareFolderPreference?.key, folder)?.apply()
            }
        }
        updateSummaries()
    }

    fun updateSummaries(){
        mDefaultFolderPreference?.summary = getDefaultFolder().title
        mQuickshareFolderPreference?.summary = getQuickshareFolder().title
    }

    fun getQuickshareFolder(): Folder {
        val id = mSharedPref?.getInt(mQuickshareFolderPreference?.key, -1) ?: -1
        return mDB.folderDao().findByID(id).asModel()
    }

    fun getDefaultFolder(): Folder {
        val id = mSharedPref?.getInt(mDefaultFolderPreference?.key, -1) ?: -1
        return mDB.folderDao().findByID(id).asModel()
    }
}