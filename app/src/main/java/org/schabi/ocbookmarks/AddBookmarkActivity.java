package org.schabi.ocbookmarks;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.PreferenceManager;

import com.nextcloud.android.sso.BuildConfig;

import org.schabi.ocbookmarks.api.BookmarkAPI;
import org.schabi.ocbookmarks.model.Bookmark;
import org.schabi.ocbookmarks.listener.BookmarkListener;

import java.util.ArrayList;

public class AddBookmarkActivity extends AppCompatActivity implements BookmarkListener {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_bookmark);
        setTitle("");

        Intent intent = getIntent();
        String title = intent.getStringExtra(Intent.EXTRA_SUBJECT);
        String url = intent.getStringExtra(Intent.EXTRA_TEXT);


        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        String tags = prefs.getString("pref_add_default_tags", getString(R.string.pref_add_default_tags_default));

        ArrayList<String> list = new ArrayList<>();
        for (String s : tags.split(",")) {
            if(!s.isBlank()) {
                list.add(s);
            }
        }

        EditBookmarkDialog bookmarkDialog = new EditBookmarkDialog();
        bookmarkDialog.newBookmark(title, url, list);
        AlertDialog dialog = bookmarkDialog.getDialog(this, null, this);
        dialog.show();

        dialog.setOnDismissListener(dialog1 -> AddBookmarkActivity.this.finish());
    }


    private void update(Bookmark bookmark) {
        AsyncTask<Void, Void, String> updateTask = new AsyncTask<Void, Void, String>() {
            @Override
            protected String doInBackground(Void... params) {
                try {
                    BookmarkAPI bookmarkApi = new BookmarkAPI(AddBookmarkActivity.this);
                    bookmarkApi.addBookmark(bookmark);
                } catch (Exception e) {
                    if(BuildConfig.DEBUG) e.printStackTrace();
                    return getString(R.string.could_not_add_bookmark);
                }
                return null;
            }

            @Override
            protected void onPostExecute(String result) {
                if(result != null) {
                    Toast.makeText(AddBookmarkActivity.this,
                            result,
                            Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(AddBookmarkActivity.this,
                            R.string.bookmark_saved,
                            Toast.LENGTH_SHORT).show();
                }
            }
        }.execute();
    }

    @Override
    public void bookmarkChanged(Bookmark bookmark) {
        update(bookmark);
    }

    @Override
    public void deleteBookmark(Bookmark bookmark) {}
}
