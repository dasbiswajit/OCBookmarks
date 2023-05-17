package org.schabi.ocbookmarks.listener

import org.schabi.ocbookmarks.model.Folder

interface FolderListener {
    fun changeFolderCallback(f: Folder)
}