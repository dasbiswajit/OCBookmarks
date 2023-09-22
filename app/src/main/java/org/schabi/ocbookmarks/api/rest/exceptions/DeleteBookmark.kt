package org.schabi.ocbookmarks.REST

import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

class DeleteBookmark {

    fun delete() {
        val executor = Executors.newSingleThreadExecutor()
        val handler = Handler(Looper.getMainLooper())
        /*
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
                });*/
    }
}