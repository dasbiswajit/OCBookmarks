package org.schabi.ocbookmarks;

import static org.schabi.ocbookmarks.database.AppDatabase.DATABASE_NAME;

import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.SubMenu;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.room.Room;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.navigation.NavigationView;
import com.nextcloud.android.sso.AccountImporter;
import com.nextcloud.android.sso.BuildConfig;
import com.nextcloud.android.sso.api.NextcloudAPI;
import com.nextcloud.android.sso.exceptions.AccountImportCancelledException;
import com.nextcloud.android.sso.exceptions.AndroidGetAccountsPermissionNotGranted;
import com.nextcloud.android.sso.exceptions.NextcloudFilesAppAccountNotFoundException;
import com.nextcloud.android.sso.exceptions.NextcloudFilesAppNotInstalledException;
import com.nextcloud.android.sso.exceptions.NoCurrentAccountSelectedException;
import com.nextcloud.android.sso.exceptions.SSOException;
import com.nextcloud.android.sso.helper.SingleAccountHelper;
import com.nextcloud.android.sso.model.SingleSignOnAccount;
import com.nextcloud.android.sso.ui.UiExceptionManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.schabi.ocbookmarks.REST.model.Bookmark;
import org.schabi.ocbookmarks.REST.OCBookmarksRestConnector;
import org.schabi.ocbookmarks.REST.model.Folder;
import org.schabi.ocbookmarks.api.SSOUtil;
import org.schabi.ocbookmarks.database.AppDatabase;
import org.schabi.ocbookmarks.database.DbBookmark;
import org.schabi.ocbookmarks.database.DbFolder;
import org.schabi.ocbookmarks.listener.BookmarkListener;
import org.schabi.ocbookmarks.listener.OnRequestReloadListener;
import org.schabi.ocbookmarks.ui.AboutFragment;
import org.schabi.ocbookmarks.ui.IconHandler;
import org.schabi.ocbookmarks.ui.SettingsFragment;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


public class MainActivity extends AppCompatActivity {

    private static final String DATA_FILE_NAME = "data.json";
    private static final String DATA_BACKUP_FILE_NAME = "data-backup.json";
    private static final int TAGLIST_MIN_ID = 10;

    private NextcloudAPI mNextcloudAPI = null;

    private BookmarkFragment mBookmarkFragment = null;
    private ProgressBar mainProgressBar;

    private NavigationView navigationview;
    private DrawerLayout drawerLayout;

    private LinearLayout normalToolbar;
    private LinearLayout searchToolbar;
    private TextView searchButton;
    private ImageButton backButton;
    private SearchView searchBar;
    private ImageButton menuButton;
    private ImageButton accountSwitcher;

    private static final String TAG = MainActivity.class.toString();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);

        // first, check if we have sso access.
        prepareSSO();
        // update data:
        reloadData();



        //Get Navigationview and do the action
        drawerLayout = findViewById(R.id.drawer_layout);
        navigationview = findViewById(R.id.nvView);
        navigationview.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();

            if(id == R.id.settings_activity) {
                setFragment(new SettingsFragment());
            } else if(id == R.id.about_activity) {
                setFragment(new AboutFragment());
            } else if(id >= TAGLIST_MIN_ID) {
                setFragment(mBookmarkFragment);
                String tag = item.getTitle().toString();
                mBookmarkFragment.showByTag(tag);
            } else {
                setFragment(mBookmarkFragment);
                mBookmarkFragment.releaseTag();
            }
            drawerLayout.closeDrawer(this.navigationview);
            return true;
        });

        ActionBarDrawerToggle drawerToggle = new ActionBarDrawerToggle(this, drawerLayout, R.string.nav_open, R.string.nav_close);
        drawerLayout.addDrawerListener(drawerToggle);
        drawerToggle.syncState();

        normalToolbar =  findViewById(R.id.normalToolbar);
        searchToolbar =  findViewById(R.id.searchToolbar);
        searchButton = findViewById(R.id.search_text);
        backButton = findViewById(R.id.backButton);
        searchBar = findViewById(R.id.searchbar);
        menuButton = findViewById(R.id.menu_button);
        accountSwitcher = findViewById(R.id.accountSwitcher);

        searchButton.setOnClickListener(v -> {
            searchToolbar.setVisibility(View.VISIBLE);
            normalToolbar.setVisibility(View.GONE);
            searchBar.setIconified(false);
        });

        backButton.setOnClickListener(v->{
            searchToolbar.setVisibility(View.GONE);
            normalToolbar.setVisibility(View.VISIBLE);
        });

        menuButton.setOnClickListener(v->{
            drawerLayout.openDrawer(GravityCompat.START);
        });

        searchBar.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                searchBookmarks(query);
                searchToolbar.setVisibility(View.GONE);
                normalToolbar.setVisibility(View.VISIBLE);
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                searchBookmarks(newText);
                return false;
            }
        });
        searchBar.setOnCloseListener(() -> {
            searchToolbar.setVisibility(View.GONE);
            normalToolbar.setVisibility(View.VISIBLE);
            return false;
        });


        accountSwitcher.setOnClickListener( v -> {
            try {
                SSOUtil.invalidateAPICache();
                AccountImporter.pickNewAccount(MainActivity.this);
            } catch (NextcloudFilesAppNotInstalledException | AndroidGetAccountsPermissionNotGranted e) {
                e.printStackTrace();
            }
        });


        FloatingActionButton fab = findViewById(R.id.fab);
        fab.setOnClickListener(view -> {
            EditBookmarkDialog bookmarkDialog = new EditBookmarkDialog();
            AlertDialog dialog = bookmarkDialog.getDialog(MainActivity.this, null, new BookmarkListener() {
                @Override
                public void bookmarkChanged(Bookmark bookmark) {
                    bookmark.setFolders(Arrays.asList(mBookmarkFragment.getCurrentFolder().getId()));
                    addEditBookmark(bookmark);
                }

                @Override
                public void deleteBookmark(Bookmark bookmark) {}
            });
            dialog.show();
        });

        mainProgressBar = findViewById(R.id.mainProgressBar);


        if(savedInstanceState == null) {
            mBookmarkFragment = new BookmarkFragment();
            setupBookmarkFragmentListener();
        }

    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        try {
            AccountImporter.onActivityResult(requestCode, resultCode, data, this, (account) -> {
                SingleAccountHelper.setCurrentAccount(this.getApplicationContext(), account.name);
                mBookmarkFragment = new BookmarkFragment();
                mNextcloudAPI = null;
                setupBookmarkFragmentListener();
                prepareSSO();
            });
        } catch (AccountImportCancelledException e) {
            Log.i("log", "Account import has been canceled.");
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        AccountImporter.onRequestPermissionsResult(requestCode, permissions, grantResults, this);
    }

    private void setFragment(Fragment fragment) {

        if(!fragment.getClass().equals(BookmarkFragment.class)) {
            normalToolbar.setVisibility(View.VISIBLE);
            searchToolbar.setVisibility(View.GONE);
            findViewById(R.id.search_text).setVisibility(View.INVISIBLE);
            findViewById(R.id.fab).setVisibility(View.INVISIBLE);
        } else {
            normalToolbar.setVisibility(View.VISIBLE);
            findViewById(R.id.search_text).setVisibility(View.VISIBLE);
            findViewById(R.id.fab).setVisibility(View.VISIBLE);
        }


        FragmentManager fm = getSupportFragmentManager();
        fm.beginTransaction()
                .replace(R.id.container, fragment)
                .commit();
    }


    private void setupBookmarkFragmentListener() {

        setFragment(mBookmarkFragment);

        mBookmarkFragment.setOnRequestReloadListener(new OnRequestReloadListener() {
            @Override
            public void requestReload() {
                reloadData();
            }
        });

        mBookmarkFragment.setBookmarkListener(new BookmarkListener() {
            @Override
            public void bookmarkChanged(Bookmark bookmark) {
                addEditBookmark(bookmark);
            }

            @Override
            public void deleteBookmark(final Bookmark bookmark) {
                setRefreshing(true);

                ExecutorService executor = Executors.newSingleThreadExecutor();
                Handler handler = new Handler(Looper.getMainLooper());

                executor.execute(() -> {
                    OCBookmarksRestConnector connector = new OCBookmarksRestConnector(mNextcloudAPI);
                    try {
                        connector.deleteBookmark(bookmark);
                    } catch (Exception e) {
                        Toast.makeText(
                                MainActivity.this,
                                getString(R.string.could_not_delete_bookmark),
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }
                    handler.post(() -> {
                        reloadData();
                    });
                });
            }
        });
    }

    private void searchBookmarks(String query) {
        if(mBookmarkFragment != null) {
            mBookmarkFragment.search(query);
        }
    }

    private void addEditBookmark(final Bookmark bookmark) {
        setRefreshing(true);

        ExecutorService executor = Executors.newSingleThreadExecutor();
        Handler handler = new Handler(Looper.getMainLooper());

        executor.execute(() -> {
            OCBookmarksRestConnector connector = new OCBookmarksRestConnector(mNextcloudAPI);
//                        loginData.token,
//                        loginData.ssologin);
            if(bookmark.getId() < 0) {
                // add new bookmark
                try {
                    connector.addBookmark(bookmark);
                } catch (Exception e) {
                    if(BuildConfig.DEBUG) e.printStackTrace();

                    Toast.makeText(
                            MainActivity.this,
                            getString(R.string.could_not_add_bookmark),
                            Toast.LENGTH_LONG
                    ).show();
                    return;
                }
            } else {
                try {
                    connector.editBookmark(bookmark);
                } catch (Exception e) {
                    if(BuildConfig.DEBUG) e.printStackTrace();
                    Toast.makeText(
                            MainActivity.this,
                            getString(R.string.could_not_change_bookmark),
                            Toast.LENGTH_LONG
                    ).show();
                    return;
                }
            }
            handler.post(this::reloadData);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        prepareSSO();
    }

    @Override
    public void onBackPressed() {
        if (mBookmarkFragment.isVisible()) {
            mBookmarkFragment.onBackHandled();
        } else {
            setFragment(mBookmarkFragment);
        }
    }


    private void prepareSSO() {
        if(mNextcloudAPI != null) {
            Log.e(TAG, "API is already set up, we can continue...");
            return;
        }

        try {
            Log.e(TAG, "Prepare the API");
            SingleSignOnAccount ssoa = SingleAccountHelper.getCurrentSingleSignOnAccount(this.getApplicationContext());
            Log.e(TAG, "Found user: "+ssoa.name);
            mNextcloudAPI = SSOUtil.getNextcloudAPI(this, ssoa);
            Log.e(TAG, "Done!");

            //View headerView = navigationview.getHeaderView(0);
            //TextView userTextView= (TextView)headerView.findViewById(R.id.usernameTextView);
            //userTextView.setText(ssoa.userId);

        } catch (NextcloudFilesAppAccountNotFoundException e) {
            e.printStackTrace();
            SSOUtil.invalidateAPICache();
        } catch (NoCurrentAccountSelectedException e) {
            Log.e(TAG, "Exception: No Account set up, log in again!");
            Log.e(TAG, e.toString());
            Intent intent = new Intent(this, LoginAcitivty.class);
            startActivity(intent);
            finish();
        }
    }


    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Inflate the menu; this adds items to the action bar if it is present.
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        MenuItem backupDataItem = menu.findItem(R.id.action_backup_data);
        if (backupDataItem != null) {
            backupDataItem.setVisible(getDataFileIfExists() != null);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        // Handle action bar item clicks here. The action bar will
        // automatically handle clicks on the Home/Up button, so long
        // as you specify a parent activity in AndroidManifest.xml.
        int id = item.getItemId();

        //noinspection SimplifiableIfStatement
        switch (id) {
            case R.id.action_change_login:
                try {
                    SSOUtil.invalidateAPICache();
                    SingleAccountHelper.setCurrentAccount(this, null);
                    SingleAccountHelper.reauthenticateCurrentAccount(this);
                } catch (SSOException e) {
                    UiExceptionManager.showDialogForException(this, e);
                }
                Intent intent = new Intent(this, LoginAcitivty.class);
                startActivity(intent);
                return true;
            case R.id.action_reload_icons:
                IconHandler iconHandler = new IconHandler(MainActivity.this);
                iconHandler.deleteAll();
                reloadData();
                return true;
            case R.id.action_backup_data:
                new BackupDataTask(this).execute();
                return true;
            case android.R.id.home:
                if (drawerLayout.isDrawerOpen(this.navigationview)) {
                    drawerLayout.closeDrawer(this.navigationview);
                } else {
                    drawerLayout.openDrawer(this.navigationview);
                }

                this.onBackPressed();
                return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void reloadData() {
        RelodDataTask relodDataTask = new RelodDataTask();
        relodDataTask.execute();
    }

    private void setRefreshing(boolean refresh) {
        mBookmarkFragment.setRefreshing(refresh);
    }

    private class RelodDataTask extends AsyncTask<Void, Void, Bookmark[]> {
        AppDatabase db = Room.databaseBuilder(getApplicationContext(), AppDatabase.class, DATABASE_NAME).build();
        Folder root = null;
        protected Bookmark[] doInBackground(Void... bla) {
            try {
                prepareSSO();
                OCBookmarksRestConnector connector =
                        new OCBookmarksRestConnector(mNextcloudAPI);

                root = connector.getFolders();

                JSONArray data = connector.getRawBookmarks();


                Bookmark[] b = connector.getFromRawJson(data);
                for (Bookmark bookmark : b) {
                    Log.e("DB", "add: "+bookmark.getTitle());
                    DbBookmark dbb = new DbBookmark(
                            bookmark.getId(),
                            bookmark.getUrl(),
                            bookmark.getTitle(),
                            bookmark.getDescription(),
                            bookmark.getTags(),
                            (ArrayList<Integer>) bookmark.getFolders()
                    );
                    db.bookmarksDao().insertAll(dbb);
                    Log.e("DB", "add: "+bookmark.getFolders().get(0));

                }

                db.folderDao().importFromFolder(connector.getFolders());

            } catch (Exception e) {
                e.printStackTrace();
            }


            List<DbBookmark> bookmarkList = db.bookmarksDao().getAll();

            Bookmark[] bookmarks2 = new Bookmark[bookmarkList.size()];

            for (int i = 0; i < bookmarkList.size(); i++) {
                Bookmark b = Bookmark.emptyInstance();
                b.setId(bookmarkList.get(i).getId());
                b.setTitle(bookmarkList.get(i).getTitle());
                b.setUrl(bookmarkList.get(i).getUrl());
                b.setDescription(bookmarkList.get(i).getDescription());
                b.setTags(bookmarkList.get(i).getTags());
                b.setFolders(bookmarkList.get(i).getFolders());
                Log.e("DB", "load from database: "+b.getTitle());
                bookmarks2[i] = b;
            }

            DbFolder f = db.folderDao().findByID(-1);
            root = new Folder();
            root.setId(f.getId());
            root.setTitle(f.getTitle());
            root.setParentFolderId(f.getParentFolder());

            return bookmarks2;
        }

        protected void onPostExecute(Bookmark[] bookmarks) {
            if(bookmarks == null) {
                Toast.makeText(MainActivity.this, R.string.connectino_failed, Toast.LENGTH_SHORT)
                        .show();
            } else {
                mainProgressBar.setVisibility(View.GONE);
                mBookmarkFragment.updateData(root, bookmarks);


                Menu menu = navigationview.getMenu();
                menu.removeGroup(R.id.tag_group);
                SubMenu subMenu = menu.addSubMenu(R.id.tag_group, 1, Menu.NONE, R.string.nav_drawer_tags_header);

                int i = TAGLIST_MIN_ID;
                for (String tag: Bookmark.getTagsFromBookmarks(bookmarks)) {
                    MenuItem menuItem = subMenu.add(i, i++, Menu.NONE, tag);
                    menuItem.setIcon(R.drawable.ic_tag);
                }
                setRefreshing(false);
            }
        }
    }

    private static class BackupDataTask extends AsyncTask<Void, Void, String> {
        private WeakReference<MainActivity> activityReference;

        BackupDataTask(MainActivity mainActivity) {
            this.activityReference = new WeakReference<>(mainActivity);
        }

        @Override
        protected String doInBackground(Void... voids) {
            final MainActivity mainActivity = activityReference.get();
            if (mainActivity == null || mainActivity.isFinishing()) {
                return null;
            }

            final File dataFile = mainActivity.getDataFileIfExists();
            if (dataFile == null) {
                Log.e(this.getClass().getName(), DATA_FILE_NAME + " does not exist");
                return null;
            }

            final File backupDir = mainActivity.getExternalFilesDir(null);
            if (backupDir == null) {
                Log.e(this.getClass().getName(), "External storage not available");
                return null;
            }

            final File backupFile = new File(backupDir, DATA_BACKUP_FILE_NAME);
            if (backupFile.exists() && !backupFile.delete()) {
                Log.e(this.getClass().getName(), "Existing backup file could not be deleted");
                return null;
            }

            try {
                doCopy(dataFile, backupFile);
                return backupFile.getAbsolutePath();
            } catch (Exception e) {
                Log.e(this.getClass().getName(), "Error creating backup of " + dataFile, e);
                return null;
            }
        }

        @Override
        protected void onPostExecute(String backupFilePath) {
            final MainActivity mainActivity = activityReference.get();
            if (mainActivity == null || mainActivity.isFinishing()) {
                return;
            }
            if (backupFilePath != null) {
                mainActivity.mainProgressBar.setVisibility(View.GONE);
                mainActivity.setRefreshing(false);
                Toast.makeText(
                        mainActivity,
                        mainActivity.getApplicationContext().getString(
                                R.string.backup_successful,
                                backupFilePath),
                        Toast.LENGTH_LONG)
                        .show();
            } else {
                Toast.makeText(
                        mainActivity,
                        R.string.backup_failed,
                        Toast.LENGTH_SHORT)
                        .show();
            }
        }

        private void doCopy(final File dataFile, final File backupFile) throws Exception {
            try (final InputStream fis = new FileInputStream(dataFile);
                 final OutputStream fos = new FileOutputStream(backupFile)) {
                final byte[] buffer = new byte[1024];

                int length;
                while ((length = fis.read(buffer)) > 0) {
                    fos.write(buffer, 0, length);
                }
                fos.flush();
            }
        }
    }

    private File getDataFileIfExists() {
        final File dataFile = new File(getFilesDir() + File.pathSeparator + DATA_FILE_NAME);
        return dataFile.exists() ? dataFile : null;
    }

    private void loadFromFile() {
        File jsonFile = getDataFileIfExists();
        if (jsonFile != null) {
            StringBuilder text = new StringBuilder();
            mainProgressBar.setVisibility(View.GONE);
            try {
                BufferedReader br = new BufferedReader(new FileReader(jsonFile));
                String line;
                while ((line = br.readLine()) != null) {
                    text.append(line);
                    text.append("\n");
                }
                br.close();
                OCBookmarksRestConnector connector = new OCBookmarksRestConnector(mNextcloudAPI);
                Bookmark[] bookmarks = connector.getFromRawJson(new JSONArray(text.toString()));
                mBookmarkFragment.updateData(connector.getFolders(), bookmarks);
            } catch (JSONException je) {
                if (BuildConfig.DEBUG) je.printStackTrace();
            } catch (Exception e) {
                if (BuildConfig.DEBUG) e.printStackTrace();
            }
        }
    }
}
