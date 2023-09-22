package org.schabi.ocbookmarks

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import androidx.room.Room.databaseBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.navigation.NavigationView
import com.nextcloud.android.sso.AccountImporter
import com.nextcloud.android.sso.exceptions.AccountImportCancelledException
import com.nextcloud.android.sso.exceptions.AndroidGetAccountsPermissionNotGranted
import com.nextcloud.android.sso.exceptions.NextcloudFilesAppNotInstalledException
import com.nextcloud.android.sso.exceptions.SSOException
import com.nextcloud.android.sso.helper.SingleAccountHelper
import com.nextcloud.android.sso.model.SingleSignOnAccount
import com.nextcloud.android.sso.ui.UiExceptionManager
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.schabi.ocbookmarks.REST.model.Bookmark
import org.schabi.ocbookmarks.api.SSOUtil
import org.schabi.ocbookmarks.database.AppDatabase
import org.schabi.ocbookmarks.databinding.ActivityMainBinding
import org.schabi.ocbookmarks.listener.BookmarkListener
import org.schabi.ocbookmarks.sync.Sync
import org.schabi.ocbookmarks.sync.SyncProgressInterface
import org.schabi.ocbookmarks.ui.AboutFragment
import org.schabi.ocbookmarks.ui.IconHandler
import org.schabi.ocbookmarks.ui.SettingsFragment

class MainActivity : AppCompatActivity(), SyncProgressInterface {
    companion object {
        private val TAG = MainActivity::class.java.toString()
        private const val TAGLIST_MIN_ID = 10
    }

    private lateinit var binding: ActivityMainBinding


    private lateinit var mBookmarkFragment: BookmarkFragment

    private lateinit var mNavigationView: NavigationView
    private lateinit var mDrawerLayout: DrawerLayout
    private lateinit var mNormalToolbar: LinearLayout
    private lateinit var mSearchToolbar: LinearLayout
    private lateinit var mSearchText: TextView
    private lateinit var mBackButton: ImageButton
    private lateinit var mSearchBar: SearchView
    private lateinit var mMenuButton: ImageButton
    private lateinit var mAccountSwitcher: ImageButton
    private lateinit var mFab: FloatingActionButton


    private lateinit var mDB: AppDatabase
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // first, check if we have sso access.
        if (!LoginActivity.checkIfSSOIsDone(this.applicationContext, TAG)) {
            login()
        }
        mDB = databaseBuilder(this, AppDatabase::class.java, AppDatabase.DATABASE_NAME).build()

        //Get Navigationview and do the action
        mDrawerLayout = binding.drawerLayout
        mNavigationView = binding.nvView
        mNormalToolbar = binding.appBarMain.normalToolbar
        mSearchToolbar = binding.appBarMain.searchToolbar
        mSearchText = binding.appBarMain.searchText
        mBackButton = binding.appBarMain.backButton
        mSearchBar = binding.appBarMain.searchbar
        mMenuButton = binding.appBarMain.menuButton
        mAccountSwitcher = binding.appBarMain.accountSwitcher
        mFab = findViewById(R.id.fab)

        mNavigationView.setNavigationItemSelectedListener { item: MenuItem ->
            val id = item.itemId
            if (id == R.id.settings_activity) {
                setFragment(SettingsFragment())
            } else if (id == R.id.about_activity) {
                setFragment(AboutFragment())
            } else if (id >= TAGLIST_MIN_ID) {
                setFragment(mBookmarkFragment)
                val tag = item.title.toString()
                mBookmarkFragment.showByTag(tag)
            } else {
                setFragment(mBookmarkFragment)
                mBookmarkFragment.releaseTag()
            }
            mDrawerLayout.closeDrawer(mNavigationView)
            true
        }
        val drawerToggle = ActionBarDrawerToggle(
            this,
            mDrawerLayout,
            R.string.nav_open,
            R.string.nav_close
        )
        mDrawerLayout.addDrawerListener(drawerToggle)
        drawerToggle.syncState()


        mSearchText.setOnClickListener {
            mSearchToolbar.visibility = View.VISIBLE
            mNormalToolbar.visibility = View.GONE
            mSearchBar.isIconified = false
        }
        mBackButton.setOnClickListener {
            mSearchToolbar.visibility = View.GONE
            mNormalToolbar.visibility = View.VISIBLE
        }
        mMenuButton.setOnClickListener {
            mDrawerLayout.openDrawer(GravityCompat.START)
        }
        mSearchBar.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String): Boolean {
                searchBookmarks(query)
                mSearchToolbar.visibility = View.GONE
                mNormalToolbar.visibility = View.VISIBLE
                return false
            }

            override fun onQueryTextChange(newText: String): Boolean {
                searchBookmarks(newText)
                return false
            }
        })
        mSearchBar.setOnCloseListener {
            mSearchToolbar.visibility = View.GONE
            mNormalToolbar.visibility = View.VISIBLE
            false
        }
        mAccountSwitcher.setOnClickListener {
            try {
                SSOUtil.invalidateAPICache()
                AccountImporter.pickNewAccount(this@MainActivity)
            } catch (e: NextcloudFilesAppNotInstalledException) {
                e.printStackTrace()
            } catch (e: AndroidGetAccountsPermissionNotGranted) {
                e.printStackTrace()
            }
        }
        mFab.setOnClickListener {
            val bookmarkDialog = EditBookmarkDialog()
            val dialog =
                bookmarkDialog.getDialog(this@MainActivity, null, object : BookmarkListener {
                    override fun bookmarkChanged(bookmark: Bookmark) {
                        bookmark.folders = listOf(mBookmarkFragment.currentFolder.id)
                        addEditBookmark(bookmark)
                    }

                    override fun deleteBookmark(bookmark: Bookmark) {}
                })
            dialog.show()
        }
        if (savedInstanceState == null) {
            createBookmarkFragment()
        }
        loadDataIntoUi()
    }

    public override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        try {
            AccountImporter.onActivityResult(
                requestCode,
                resultCode,
                data,
                this
            ) { account: SingleSignOnAccount ->
                SingleAccountHelper.commitCurrentAccount(this.applicationContext, account.name)
                createBookmarkFragment()
            }
        } catch (e: AccountImportCancelledException) {
            Log.i("log", "Account import has been canceled.")
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        AccountImporter.onRequestPermissionsResult(requestCode, permissions, grantResults, this)
    }

    private fun setFragment(fragment: Fragment) {
        if (fragment.javaClass != BookmarkFragment::class.java) {
            mNormalToolbar.visibility = View.VISIBLE
            mSearchToolbar.visibility = View.GONE
            mSearchText.visibility = View.INVISIBLE
            mFab.visibility = View.INVISIBLE
        } else {
            mNormalToolbar.visibility = View.VISIBLE
            mSearchText.visibility = View.VISIBLE
            mFab.visibility = View.VISIBLE
        }
        val fm = supportFragmentManager
        fm.beginTransaction()
            .replace(R.id.container, fragment)
            .commit()
    }

    private fun setupBookmarkFragmentListener() {
        setFragment(mBookmarkFragment)
        mBookmarkFragment.setOnRequestReloadListener { reloadData() }
        mBookmarkFragment.setBookmarkListener(object : BookmarkListener {
            override fun bookmarkChanged(bookmark: Bookmark) {
                addEditBookmark(bookmark)
            }

            override fun deleteBookmark(bookmark: Bookmark) {
                setRefreshing(true)
            }
        })
    }

    private fun createBookmarkFragment() {
        mBookmarkFragment = BookmarkFragment()
        setupBookmarkFragmentListener()
    }

    private fun searchBookmarks(query: String) {
        mBookmarkFragment.search(query)
    }

    private fun addEditBookmark(bookmark: Bookmark) {
        setRefreshing(true)
    }

    public override fun onResume() {
        super.onResume()
    }

    override fun onBackPressed() {
        if (mBookmarkFragment.isVisible) {
            mBookmarkFragment.onBackHandled()
        } else {
            setFragment(mBookmarkFragment)
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        // Inflate the menu; this adds items to the action bar if it is present.
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        // Handle action bar item clicks here. The action bar will
        // automatically handle clicks on the Home/Up button, so long
        // as you specify a parent activity in AndroidManifest.xml.
        val id = item.itemId
        if (id == R.id.action_change_login) {
            login()
            return true
        }
        if (id == R.id.action_reload_icons) {
            val iconHandler = IconHandler(this@MainActivity)
            iconHandler.deleteAll()
            reloadData()
            return true
        }
        if (id == android.R.id.home) {
            if (mDrawerLayout.isDrawerOpen(mNavigationView)) {
                mDrawerLayout.closeDrawer(mNavigationView)
            } else {
                mDrawerLayout.openDrawer(mNavigationView)
            }
            onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun login() {
        try {
            SSOUtil.invalidateAPICache()
            SingleAccountHelper.commitCurrentAccount(this, null)
            SingleAccountHelper.reauthenticateCurrentAccount(this)
        } catch (e: SSOException) {
            UiExceptionManager.showDialogForException(this, e)
        }
        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)
    }

    private fun reloadData() {
        val sync = Sync(this)
        sync.registerProgressCallback(this)
        sync.async()
    }

    private fun setRefreshing(refresh: Boolean) {
        mBookmarkFragment.setRefreshing(refresh)
    }

    @OptIn(DelicateCoroutinesApi::class)
    private fun loadDataIntoUi() {
        GlobalScope.launch {
            withContext(Dispatchers.IO) {
                val bookmarks = mDB.bookmarksDao().getAllAsBookmark()
                val root = mDB.folderDao().getHierachyById(-1)
                mBookmarkFragment.updateData(root, bookmarks)
                val menu = mNavigationView.menu
                menu.removeGroup(R.id.tag_group)
                val subMenu =
                    menu.addSubMenu(R.id.tag_group, 1, Menu.NONE, R.string.nav_drawer_tags_header)
                var i = TAGLIST_MIN_ID
                for (tag in mDB.tags()) {
                    val menuItem = subMenu.add(i, i++, Menu.NONE, tag)
                    menuItem.setIcon(R.drawable.ic_tag)
                }

                // run this after a tiny delay, to prevent a racecondition with the fragment still
                // redrawing the list. We can only update the state when not scrolling.
                Handler(Looper.getMainLooper()).postDelayed({
                    runOnUiThread{
                        setRefreshing(false)
                    }
                }, 100)
            }
        }
    }

    override fun updateProgress(item: Int, overall: Int, title: String) {}
    override fun start() {
        setRefreshing(true)
    }

    override fun end() {
        setRefreshing(false)
    }
}