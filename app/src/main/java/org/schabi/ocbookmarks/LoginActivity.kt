package org.schabi.ocbookmarks

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.nextcloud.android.sso.AccountImporter
import com.nextcloud.android.sso.exceptions.AccountImportCancelledException
import com.nextcloud.android.sso.exceptions.AndroidGetAccountsPermissionNotGranted
import com.nextcloud.android.sso.exceptions.NextcloudFilesAppAccountNotFoundException
import com.nextcloud.android.sso.exceptions.NextcloudFilesAppNotInstalledException
import com.nextcloud.android.sso.exceptions.NoCurrentAccountSelectedException
import com.nextcloud.android.sso.helper.SingleAccountHelper
import com.nextcloud.android.sso.model.SingleSignOnAccount
import com.nextcloud.android.sso.ui.UiExceptionManager
import org.schabi.ocbookmarks.databinding.ActivityLoginBinding
import org.schabi.ocbookmarks.sync.Sync
import org.schabi.ocbookmarks.sync.SyncProgressInterface

class LoginActivity : AppCompatActivity(), SyncProgressInterface {

    companion object {
        private val TAG = LoginActivity::class.java.toString()

        fun checkIfSSOIsDone(context: Context?, tag: String?): Boolean {
            try {
                SingleAccountHelper.getCurrentSingleSignOnAccount(context)
                return true
            } catch (e: NextcloudFilesAppAccountNotFoundException) {
                Log.e(tag, "No Account available. Please log in.")
            } catch (e: NoCurrentAccountSelectedException) {
                Log.e(tag, "No Account available. Please log in.")
            }
            return false
        }
    }

    private lateinit var mSsoButton: Button
    private lateinit var mErrorView: TextView
    private lateinit var mErrorContainer: View
    private lateinit var mLoadingIcon: ProgressBar
    private lateinit var mLoadingText: TextView

    private lateinit var mSharedPrefs: SharedPreferences
    private lateinit var mContext: Context

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        mContext = this

        mSsoButton = binding.ssoButton
        mErrorView = binding.loginErrorView
        mErrorContainer = binding.errorContainer
        mLoadingIcon = binding.loadingIcon
        mLoadingText = binding.loginProgressTextview

        mSharedPrefs = getSharedPreferences(packageName, MODE_PRIVATE)
        mSsoButton.setOnClickListener {
            try {
                AccountImporter.pickNewAccount(this@LoginActivity)
            } catch (e: NextcloudFilesAppNotInstalledException) {
                UiExceptionManager.showDialogForException(this@LoginActivity, e)
            } catch (e: AndroidGetAccountsPermissionNotGranted) {
                UiExceptionManager.showDialogForException(this@LoginActivity, e)
            }
        }
        checkIfSSOIsDone(this.applicationContext, TAG)
    }

    override fun onResume() {
        super.onResume()
        checkIfSSOIsDone(this.applicationContext, TAG)
    }

    @Deprecated("Deprecated in Java")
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
                if (checkIfSSOIsDone(this.applicationContext, TAG)) {
                    val sync = Sync(this)
                    sync.registerProgressCallback(this)
                    sync.async()
                }
            }
        } catch (e: AccountImportCancelledException) {
            Log.e(TAG, "Account import has been canceled.")
        }
    }

    private fun setLoadingState(isLoading: Boolean) {
        runOnUiThread {
            if (isLoading) {
                mLoadingIcon.visibility = View.VISIBLE
                mLoadingText.visibility = View.VISIBLE
                mSsoButton.visibility = View.INVISIBLE
            } else {
                mLoadingIcon.visibility = View.INVISIBLE
                mLoadingText.visibility = View.INVISIBLE
                mSsoButton.visibility = View.VISIBLE
            }
        }
    }

    @SuppressLint("SetTextI18n")
    override fun updateProgress(item: Int, overall: Int, title: String) {
        runOnUiThread {
            if(item == 0 && overall == 0) {
                mLoadingText.text = title
            } else {
                mLoadingText.text = "$item/$overall - $title"
            }
        }
    }

    override fun start() {
        setLoadingState(true)
    }

    override fun end() {
        setLoadingState(false)
        val intent = Intent(mContext, MainActivity::class.java)
        startActivity(intent)
    }
}