package org.schabi.ocbookmarks;

import static org.schabi.ocbookmarks.database.AppDatabase.DATABASE_NAME;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.room.Room;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import org.schabi.ocbookmarks.REST.model.Bookmark;
import org.schabi.ocbookmarks.REST.model.BookmarkListElement;
import org.schabi.ocbookmarks.REST.model.Folder;
import org.schabi.ocbookmarks.database.AppDatabase;
import org.schabi.ocbookmarks.database.DbBookmark;
import org.schabi.ocbookmarks.listener.BookmarkListener;
import org.schabi.ocbookmarks.listener.FolderListener;
import org.schabi.ocbookmarks.listener.OnRequestReloadListener;
import org.schabi.ocbookmarks.ui.BookmarksRecyclerViewAdapter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Created by the-scrabi on 15.05.17.
 */

public class BookmarkFragment extends Fragment implements FolderListener {

    private ArrayList<Bookmark> mBookmarkList = new ArrayList<>();
    private ArrayList<BookmarkListElement> mFilteredBookmarks = new ArrayList<>();
    private BookmarksRecyclerViewAdapter mAdapter;
    private SwipeRefreshLayout refreshLayout;

    private Folder mRootFolder;
    private Folder mCurrentFolder;

    private String mTagFilter = "";
    private String mSearchTerm = "";


    private OnRequestReloadListener onRequestReloadListener = null;
    private BookmarkListener bookmarkListener = null;



    @Override
    public void changeFolderCallback(@NonNull Folder f) {
        if(f.getId() == Folder.UP_ID) {
            f = getFolderFromID(mCurrentFolder.getParentFolderId());
        }
        buildCurrentView(f);
    }


    public void setBookmarkListener(BookmarkListener listener) {
        bookmarkListener = listener;
    }

    public void setOnRequestReloadListener(OnRequestReloadListener listener) {
        onRequestReloadListener = listener;
    }

    public boolean onBackHandled() {
        if(mCurrentFolder ==  null) {
            return false;
        }
        if(mRootFolder.getId() == mCurrentFolder.getId()) {
            return false;
        }

        Folder f = getFolderFromID(mCurrentFolder.getParentFolderId());
        buildCurrentView(f);

        return true;
    }

    private Folder getFolderFromID(int id) {
        if(id == mRootFolder.getId()) {
            return mRootFolder;
        }
        return getFolderFromID(id, mRootFolder);
    }

    private Folder getFolderFromID(int id, Folder level) {
        for(Folder f: level.getChildren()){
            if(f.getId() == id) {
                return f;
            }
            Folder m = getFolderFromID(id, f);
            if(m != null) {
                return m;
            }
        }
        return null;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fagment_bookmarks, container, false);

        refreshLayout = (SwipeRefreshLayout) rootView.findViewById(R.id.swiperefresh_bookmarks);

        RecyclerView recyclerView = (RecyclerView) rootView.findViewById(R.id.rv);
        mAdapter = new BookmarksRecyclerViewAdapter(mFilteredBookmarks, getContext());
        mAdapter.setBookmarkListener(bookmarkListener);
        mAdapter.setBookmarkFolderListener(this);
        recyclerView.setAdapter(mAdapter);
        recyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));


        refreshLayout.setOnRefreshListener(() -> {
            if(onRequestReloadListener != null) {
                onRequestReloadListener.requestReload();
            }
        });

        return rootView;
    }

    public void buildCurrentView(Folder currentFolder) {
        mCurrentFolder = currentFolder;
        mFilteredBookmarks = new ArrayList<>();

        if(!isCurrentFolderRoot()) {
            Folder up = new Folder();
            up.setTitle("..");
            up.setId(Folder.UP_ID);
            mFilteredBookmarks.add(new BookmarkListElement(up));
        }

        for (Folder f: currentFolder.getChildren()) {
            if(checkIfFolderContainsBookmarkSomewhere(f)) {
                mFilteredBookmarks.add(new BookmarkListElement(f));
            }
        }

        for (Bookmark b : mBookmarkList) {


            if (b.getFolders().contains(currentFolder.getId()) && doesFilterApplyToBookmark(b)){
                mFilteredBookmarks.add(new BookmarkListElement(b));
            }
        }

        mAdapter.updateBookmarklist(mFilteredBookmarks);
    }

    private boolean doesFilterApplyToBookmark(Bookmark b) {
        boolean shouldAdd = true;

        if(!mSearchTerm.equals("") &&
                !b.getTitle().contains(mSearchTerm) &&
                !b.getDescription().contains(mSearchTerm) &&
                !b.getUrl().contains(mSearchTerm)
        ) {
            shouldAdd = false;
        }

        if(!mTagFilter.equals("") && !b.getTags().contains(mTagFilter)) {
            shouldAdd = false;
        }
        return shouldAdd;
    }

    /**
     * This is computationally expensive.
     * @param f
     * @return
     */
    private boolean checkIfFolderContainsBookmarkSomewhere(Folder f) {

        // If the search is empty, always show folders, even when empty.
        if(mSearchTerm.equals("")){
            return true;
        }

        PriorityQueue<Folder> folderQueue = new PriorityQueue<>();
        ArrayList<Integer> subFolderList = new ArrayList<>();
        subFolderList.add(f.getId());

        folderQueue.addAll(f.getChildren());
        while(folderQueue.peek() != null) {
            Folder subFolder = folderQueue.poll();
            subFolderList.add(subFolder.getId());

            // Also add when foldername contains searchterm.
            if(subFolder.getTitle().contains(mSearchTerm)) {
                return true;
            }
            for (Folder child :subFolder.getChildren()) {
                folderQueue.add(child);
            }
        }

        for (Bookmark bookmark :mBookmarkList) {
            if(doesFilterApplyToBookmark(bookmark)) {
                for (int folderid :bookmark.getFolders()) {
                    if(subFolderList.contains(folderid)){
                        return true;
                    }
                }
            }
        }

        return false;
    }

    public void showByTag(String tag) {
        mTagFilter = tag;
        buildCurrentView(mCurrentFolder);
    }

    public void releaseTag() {
        mTagFilter = "";
        buildCurrentView(mCurrentFolder);
    }

    public void search(String term) {
        mSearchTerm = term;
        buildCurrentView(mCurrentFolder);
    }

    public void clearSearch() {
        mSearchTerm = "";
        buildCurrentView(mCurrentFolder);
    }

    public void updateData(Folder hierarchy, Bookmark[] bookmarks) {


        AppDatabase db = Room.databaseBuilder(this.getContext(), AppDatabase.class, DATABASE_NAME).build();
        List<DbBookmark> bookmarkList = db.bookmarksDao().getAll();

        Bookmark[] bookmarks2 = new Bookmark[bookmarkList.size()];

        for (int i = 0; i < bookmarkList.size(); i++) {
            Bookmark b = Bookmark.emptyInstance();
            b.setId(bookmarkList.get(i).getId());
            b.setTitle(bookmarkList.get(i).getTitle());
            b.setUrl(bookmarkList.get(i).getUrl());
            b.setDescription(bookmarkList.get(i).getDescription());
            //b.setTags(bookmarkList.get(i).getTags());
            //b.setFolders(bookmarkList.get(i).getFolders());
            bookmarks2[i] = b;
        }

        mRootFolder = hierarchy;
        mBookmarkList.clear();
        mFilteredBookmarks.clear();
        mSearchTerm = "";
        mTagFilter = "";
        mBookmarkList.addAll(Arrays.asList(bookmarks2));
        buildCurrentView(mRootFolder);
    }

    public boolean isCurrentFolderRoot() {
        return mRootFolder.equals(mCurrentFolder);
    }

    public void setRefreshing(boolean refresh) {
        refreshLayout.setRefreshing(refresh);
    }

    public Folder getCurrentFolder() {
        if(mCurrentFolder == null) {
            Log.e("TAG", "gcf" + mRootFolder.getTitle());
            return mRootFolder;
        }
        Log.e("TAG", "gcf" + mCurrentFolder.getTitle());
        return mCurrentFolder;
    }
}
