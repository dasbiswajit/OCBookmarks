package org.schabi.ocbookmarks;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.PreferenceManager;

import com.nextcloud.android.sso.BuildConfig;
import com.nextcloud.android.sso.api.NextcloudAPI;
import com.nextcloud.android.sso.exceptions.NextcloudFilesAppAccountNotFoundException;
import com.nextcloud.android.sso.exceptions.NoCurrentAccountSelectedException;
import com.nextcloud.android.sso.helper.SingleAccountHelper;
import com.nextcloud.android.sso.model.SingleSignOnAccount;

import org.schabi.ocbookmarks.api.BookmarkAPI;
import org.schabi.ocbookmarks.api.rest.exceptions.RequestException;
import org.schabi.ocbookmarks.model.Bookmark;
import org.schabi.ocbookmarks.model.Folder;
import org.schabi.ocbookmarks.api.SSOUtil;
import org.schabi.ocbookmarks.database.AppDatabase;
import org.schabi.ocbookmarks.database.DbBookmark;

import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class QuickaddBookmarkActivity extends AppCompatActivity {


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_bookmark);
        setTitle("");


        TextView stateView = findViewById(R.id.adding_text_view);
        ProgressBar progressView = findViewById(R.id.progressView);
        ImageView successView = findViewById(R.id.successView);

        Intent intent = getIntent();
        String title = intent.getStringExtra(Intent.EXTRA_SUBJECT);
        String url = intent.getStringExtra(Intent.EXTRA_TEXT);

        Bookmark bookmark = Bookmark.emptyInstance();
        bookmark.setTitle(title);
        bookmark.setUrl(url);

        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        String tags = prefs.getString("pref_quickadd_default_tags", getString(R.string.pref_quickadd_default_tags_default));
        int folder = prefs.getInt("pref_add_default_folder", Folder.ROOT_ID);

        ArrayList<Integer> folders = new ArrayList<Integer>();
        folders.add(folder);
        bookmark.setFolders(folders);


        ArrayList<String> list = new ArrayList<>();
        for (String s : tags.split(",")) {
            list.add(String.valueOf(s));
        }
        bookmark.setTags(list);


        ExecutorService executor = Executors.newSingleThreadExecutor();
        Handler handler = new Handler(Looper.getMainLooper());

        executor.execute(() -> {

            String result = getString(R.string.bookmark_saved);
            NextcloudAPI nextcloudAPI = null;
            try {
                SingleSignOnAccount ssoa =  SingleAccountHelper.getCurrentSingleSignOnAccount(QuickaddBookmarkActivity.this.getApplicationContext());
                nextcloudAPI = SSOUtil.getNextcloudAPI(QuickaddBookmarkActivity.this, ssoa);
            } catch (NextcloudFilesAppAccountNotFoundException e) {
                Toast.makeText(QuickaddBookmarkActivity.this,
                        R.string.nextcloud_files_app_account_not_found_message,
                        Toast.LENGTH_SHORT).show();
                e.printStackTrace();
            } catch ( NoCurrentAccountSelectedException e) {
                Toast.makeText(QuickaddBookmarkActivity.this,
                        R.string.no_current_account_selected_exception_message,
                        Toast.LENGTH_SHORT).show();
                e.printStackTrace();
            }

            BookmarkAPI bookmarkApi = new BookmarkAPI(this);

            boolean bookmarkExists = false;
            try {
                for (Bookmark remoteBookmark: bookmarkApi.getTagBookmarks(list)) {
                    if (remoteBookmark.getTitle().equals(bookmark.getTitle())
                            && remoteBookmark.getUrl().equals(bookmark.getUrl())) {
                        bookmarkExists = true;
                        break;
                    }
                }
            } catch (RequestException e) {
                e.printStackTrace();
            }

            if(!bookmarkExists){
                try {
                    //connector.addBookmark(bookmark);
                    AppDatabase db = AppDatabase.getDB(getApplicationContext());
                    DbBookmark newB = DbBookmark.Companion.asDB(bookmark);
                    newB.setChanged();
                    db.bookmarksDao().insertAll(newB);
                } catch (Exception e) {
                    if(BuildConfig.DEBUG) e.printStackTrace();
                    result = getString(R.string.could_not_add_bookmark);
                }
            } else {
                result = getString(R.string.bookmark_already_added);
            }
            String finalResult = result;
            handler.post(() -> {
                progressView.setVisibility(View.GONE);
                successView.setVisibility(View.VISIBLE);
                stateView.setText(finalResult);

                Toast.makeText(QuickaddBookmarkActivity.this,
                        finalResult,
                        Toast.LENGTH_LONG).show();
                finish();
            });
        });




    }
}
