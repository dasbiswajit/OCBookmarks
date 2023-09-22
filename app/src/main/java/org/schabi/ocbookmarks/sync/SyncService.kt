package org.schabi.ocbookmarks.sync

import android.app.IntentService
import android.content.Context
import android.content.Intent

private const val ACTION_SYNC = "org.schabi.ocbookmarks.sync.action.sync"
/**
 * An [IntentService] subclass for handling asynchronous task requests in
 * a service on a separate handler thread.

 * TODO: Customize class - update intent actions, extra parameters and static
 * helper methods.

 */
class SyncService : IntentService("SyncService") {


    override fun onHandleIntent(intent: Intent?) {
        when (intent?.action) {
            ACTION_SYNC -> {
                handleSync()
            }
        }
    }

    /**
     * Handle action Foo in the provided background thread with the provided
     * parameters.
     */
    private fun handleSync() {
        Sync(this).sync()
    }
    companion object {

        const val TAG = "SyncService"
        /**
         * Starts this service to perform action Foo with the given parameters. If
         * the service is already performing a task this action will be queued.
         *
         * @see IntentService
         */
        // TODO: Customize helper method
        @JvmStatic
        fun startSync(context: Context) {
            val intent = Intent(context, SyncService::class.java).apply {
                action = ACTION_SYNC
            }
            context.startService(intent)
        }
    }
}