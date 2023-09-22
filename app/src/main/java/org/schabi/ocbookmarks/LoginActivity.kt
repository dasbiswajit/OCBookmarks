package org.schabi.ocbookmarks;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.nextcloud.android.sso.AccountImporter;
import com.nextcloud.android.sso.BuildConfig;
import com.nextcloud.android.sso.api.NextcloudAPI;
import com.nextcloud.android.sso.exceptions.AccountImportCancelledException;
import com.nextcloud.android.sso.exceptions.AndroidGetAccountsPermissionNotGranted;
import com.nextcloud.android.sso.exceptions.NextcloudFilesAppAccountNotFoundException;
import com.nextcloud.android.sso.exceptions.NextcloudFilesAppNotInstalledException;
import com.nextcloud.android.sso.exceptions.NoCurrentAccountSelectedException;
import com.nextcloud.android.sso.helper.SingleAccountHelper;
import com.nextcloud.android.sso.ui.UiExceptionManager;

import org.schabi.ocbookmarks.REST.OCBookmarksRestConnector;
import org.schabi.ocbookmarks.REST.RequestException;
import org.schabi.ocbookmarks.api.SSOUtil;
import org.schabi.ocbookmarks.sync.Sync;
import org.schabi.ocbookmarks.sync.SyncProgressInterface;


public class LoginAcitivty extends AppCompatActivity implements SyncProgressInterface {

    // reply info
    private static final int OK = 0;
    private static final int CONNECTION_FAIL = 1;
    private static final int HOST_NOT_FOUND = 2;
    private static final int FILE_NOT_FOUND = 3;
    private static final int TIME_OUT = 4;
    private static final int SSO_FAILED = 5;
    private static final int BOOKMARK_NOT_INSTALLED = 6;


    Button ssoButton;
    TextView errorView;
    View errorContainer;

    ProgressBar mLoadingIcon;

    SharedPreferences sharedPrefs;
    String TAG = this.getClass().toString();
    Context mContext;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mContext = this;
        ssoButton = findViewById(R.id.ssoButton);
        errorView = findViewById(R.id.loginErrorView);
        errorContainer = findViewById(R.id.errorContainer);
        mLoadingIcon = findViewById(R.id.loadingIcon);

        sharedPrefs = getSharedPreferences(getPackageName(), Context.MODE_PRIVATE);

        ssoButton.setOnClickListener(v -> {
            try {
                AccountImporter.pickNewAccount(LoginAcitivty.this);
            } catch (NextcloudFilesAppNotInstalledException | AndroidGetAccountsPermissionNotGranted e) {
                UiExceptionManager.showDialogForException(LoginAcitivty.this, e);
            }
        });
        checkIfSSOIsDone(this.getApplicationContext(), TAG);
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkIfSSOIsDone(this.getApplicationContext(), TAG);
    }

    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        try {
            AccountImporter.onActivityResult(requestCode, resultCode, data, this, (account) -> {
                Log.d(TAG, "Login Attempt: "+account.name);
                SingleAccountHelper.commitCurrentAccount(this.getApplicationContext(), account.name);
                if(checkIfSSOIsDone(this.getApplicationContext(), TAG)) {
                    Sync sync = new Sync(this);
                    sync.registerProgressCallback(this);
                    sync.async();
                }
            });
        } catch (AccountImportCancelledException e) {
            Log.i("log", "Account import has been canceled.");
        }
    }

    private void setLoadingState(boolean isLoading) {
        runOnUiThread(() -> {
            if(isLoading) {
                mLoadingIcon.setVisibility(View.VISIBLE);
                ssoButton.setVisibility(View.INVISIBLE);
            } else {
                mLoadingIcon.setVisibility(View.INVISIBLE);
                ssoButton.setVisibility(View.VISIBLE);
            }
        });
    }

    static boolean checkIfSSOIsDone(Context context, String tag) {
        Log.i(tag, "Try logging in!");
        try {
            SingleAccountHelper.getCurrentSingleSignOnAccount(context);
            return true;
        } catch (NextcloudFilesAppAccountNotFoundException | NoCurrentAccountSelectedException e) {
            Log.i(tag, "No Account available. Please log in.");
        }
        return false;
    }

    @Override
    public void updateProgress(int item, int overall, @NonNull String title) {

    }

    @Override
    public void start() {
        Log.i(TAG, "Sync: Start");
        setLoadingState(true);
    }

    @Override
    public void end() {
        Log.i(TAG, "Sync: End");
        setLoadingState(false);
        Intent intent = new Intent(mContext, MainActivity.class);
        startActivity(intent);
    }
}
