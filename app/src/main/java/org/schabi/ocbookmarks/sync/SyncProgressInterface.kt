package org.schabi.ocbookmarks.sync

interface SyncProgressInterface {
    fun updateProgress(item: Int, overall: Int, title: String)
    fun start()
    fun end()
}