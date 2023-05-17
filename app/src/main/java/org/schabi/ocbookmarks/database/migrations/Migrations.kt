package org.schabi.ocbookmarks.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class Migrations {

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE 'DbBookmark' ADD COLUMN 'lastModified' INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}