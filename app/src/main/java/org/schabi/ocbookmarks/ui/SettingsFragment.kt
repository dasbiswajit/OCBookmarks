package org.schabi.ocbookmarks.ui

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager
import androidx.room.Room
import org.schabi.ocbookmarks.R
import org.schabi.ocbookmarks.REST.model.Folder
import org.schabi.ocbookmarks.database.AppDatabase
import org.schabi.ocbookmarks.ui.dialogs.FolderChoosenInterface
import org.schabi.ocbookmarks.ui.dialogs.FolderChooserDialog

class SettingsFragment : PreferenceFragmentCompat(), FolderChoosenInterface {

    var mDefaultFolderPreference: Preference? = null
    var mQuickshareFolderPreference: Preference? = null

    var mSharedPref: SharedPreferences? = null

    private val PREFERENCE_DEFAULT = 1
    private val PREFERENCE_QUICKSHARE = 2

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.app_preferences, rootKey)
    }

    override fun onStart() {
        super.onStart()


        mDefaultFolderPreference = this.findPreference("pref_add_default_folder")
        mQuickshareFolderPreference = this.findPreference("pref_quickadd_default_folder")
        mSharedPref = PreferenceManager.getDefaultSharedPreferences(requireActivity())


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

    private fun updateSummaries(){
        mDefaultFolderPreference?.summary = activity?.let { getDefaultFolder(it).title }
        mQuickshareFolderPreference?.summary = activity?.let { getQuickshareFolder(it).title }
    }

    companion object {

        fun getQuickshareFolder(activity: Activity): Folder {
            val sharedPref = PreferenceManager.getDefaultSharedPreferences(activity)
            val id = sharedPref?.getInt("pref_quickadd_default_folder", -1) ?: -1
            return getRoomDB(activity.applicationContext).folderDao().findByID(id).asModel()
        }

        fun getDefaultFolder(activity: Activity): Folder {
            val sharedPref = PreferenceManager.getDefaultSharedPreferences(activity)
            val id = sharedPref?.getInt("pref_add_default_folder", -1) ?: -1
            return getRoomDB(activity.applicationContext).folderDao().findByID(id).asModel()
        }

        private fun getRoomDB(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                AppDatabase.DATABASE_NAME
            )
                .allowMainThreadQueries() // Todo: fix that. Make it work async
                .build()
        }
    }
}