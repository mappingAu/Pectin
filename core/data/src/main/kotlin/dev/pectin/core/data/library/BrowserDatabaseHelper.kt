package dev.pectin.core.data.library

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Small, explicit SQLite schema for bookmarks/history.
 *
 * We deliberately avoid Room's code generator for now: AGP 9's built-in Kotlin
 * plus KSP adds a compiler-version matching risk for a tiny schema. The
 * repository surface is Room-shaped so it can be swapped later without touching
 * the UI (ADR-022).
 */
class BrowserDatabaseHelper(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION,
) {
    init {
        setWriteAheadLoggingEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE bookmarks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                url TEXT NOT NULL UNIQUE,
                title TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                folder_id INTEGER
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE history (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                url TEXT NOT NULL,
                title TEXT NOT NULL,
                visited_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE folders (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX history_visited_at_idx ON history(visited_at DESC)")
        db.execSQL("CREATE INDEX history_url_idx ON history(url)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE bookmarks ADD COLUMN folder_id INTEGER")
            db.execSQL(
                """
                CREATE TABLE folders (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    created_at INTEGER NOT NULL
                )
                """.trimIndent(),
            )
        }
    }

    fun bookmarks(): List<Bookmark> {
        val result = mutableListOf<Bookmark>()
        readableDatabase.query(
            "bookmarks",
            arrayOf("id", "url", "title", "created_at", "folder_id"),
            null,
            null,
            null,
            null,
            "created_at DESC",
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += Bookmark(
                    id = cursor.getLong(0),
                    url = cursor.getString(1),
                    title = cursor.getString(2),
                    createdAt = cursor.getLong(3),
                    folderId = if (cursor.isNull(4)) null else cursor.getLong(4),
                )
            }
        }
        return result
    }

    fun upsertBookmark(url: String, title: String, createdAt: Long, folderId: Long? = null): Long {
        val values = ContentValues().apply {
            put("url", url)
            put("title", title)
            put("created_at", createdAt)
            if (folderId == null) putNull("folder_id") else put("folder_id", folderId)
        }
        return writableDatabase.insertWithOnConflict(
            "bookmarks",
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE,
        )
    }

    fun deleteBookmark(id: Long) {
        writableDatabase.delete("bookmarks", "id = ?", arrayOf(id.toString()))
    }

    fun folders(): List<BookmarkFolder> {
        val result = mutableListOf<BookmarkFolder>()
        readableDatabase.query(
            "folders",
            arrayOf("id", "name", "created_at"),
            null,
            null,
            null,
            null,
            "created_at DESC",
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += BookmarkFolder(
                    id = cursor.getLong(0),
                    name = cursor.getString(1),
                    createdAt = cursor.getLong(2),
                )
            }
        }
        return result
    }

    fun insertFolder(name: String, createdAt: Long): Long {
        val values = ContentValues().apply {
            put("name", name)
            put("created_at", createdAt)
        }
        return writableDatabase.insert("folders", null, values)
    }

    fun deleteFolder(id: Long) {
        writableDatabase.update(
            "bookmarks",
            ContentValues().apply { putNull("folder_id") },
            "folder_id = ?",
            arrayOf(id.toString()),
        )
        writableDatabase.delete("folders", "id = ?", arrayOf(id.toString()))
    }

    fun setBookmarkFolder(bookmarkId: Long, folderId: Long?) {
        val values = ContentValues().apply {
            if (folderId == null) putNull("folder_id") else put("folder_id", folderId)
        }
        writableDatabase.update("bookmarks", values, "id = ?", arrayOf(bookmarkId.toString()))
    }

    fun insertHistory(url: String, title: String, visitedAt: Long): Long {
        val values = ContentValues().apply {
            put("url", url)
            put("title", title)
            put("visited_at", visitedAt)
        }
        return writableDatabase.insert("history", null, values)
    }

    fun history(limit: Int = 2000): List<HistoryEntry> {
        val result = mutableListOf<HistoryEntry>()
        readableDatabase.query(
            "history",
            arrayOf("id", "url", "title", "visited_at"),
            null,
            null,
            null,
            null,
            "visited_at DESC",
            limit.toString(),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += HistoryEntry(
                    id = cursor.getLong(0),
                    url = cursor.getString(1),
                    title = cursor.getString(2),
                    visitedAt = cursor.getLong(3),
                )
            }
        }
        return result
    }

    fun deleteHistory(id: Long) {
        writableDatabase.delete("history", "id = ?", arrayOf(id.toString()))
    }

    fun deleteHistoryRange(startInclusive: Long, endExclusive: Long) {
        writableDatabase.delete(
            "history",
            "visited_at >= ? AND visited_at < ?",
            arrayOf(startInclusive.toString(), endExclusive.toString()),
        )
    }

    fun clearHistory() {
        writableDatabase.delete("history", null, null)
    }

    private companion object {
        const val DATABASE_NAME = "pectin.db"
        const val DATABASE_VERSION = 2
    }
}
