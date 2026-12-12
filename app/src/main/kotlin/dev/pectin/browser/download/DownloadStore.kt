package dev.pectin.browser.download

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DownloadStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "pectin_downloads.db",
    null,
    1,
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE downloads (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                url TEXT NOT NULL,
                file_name TEXT NOT NULL,
                mime_type TEXT NOT NULL,
                content_length INTEGER NOT NULL,
                bytes_downloaded INTEGER NOT NULL,
                status TEXT NOT NULL,
                error TEXT,
                destination_uri TEXT,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun all(): List<DownloadItem> {
        val items = mutableListOf<DownloadItem>()
        readableDatabase.query(
            "downloads",
            arrayOf(
                "id", "url", "file_name", "mime_type", "content_length",
                "bytes_downloaded", "status", "error", "destination_uri",
                "created_at", "updated_at",
            ),
            null,
            null,
            null,
            null,
            "created_at DESC",
        ).use { cursor ->
            while (cursor.moveToNext()) {
                items += DownloadItem(
                    id = cursor.getLong(0),
                    url = cursor.getString(1),
                    fileName = cursor.getString(2),
                    mimeType = cursor.getString(3),
                    contentLength = cursor.getLong(4),
                    bytesDownloaded = cursor.getLong(5),
                    status = runCatching { DownloadStatus.valueOf(cursor.getString(6)) }
                        .getOrDefault(DownloadStatus.FAILED),
                    error = cursor.getString(7),
                    destinationUri = cursor.getString(8),
                    createdAt = cursor.getLong(9),
                    updatedAt = cursor.getLong(10),
                )
            }
        }
        return items
    }

    fun insert(item: DownloadItem): Long {
        val values = ContentValues().apply {
            put("url", item.url)
            put("file_name", item.fileName)
            put("mime_type", item.mimeType)
            put("content_length", item.contentLength)
            put("bytes_downloaded", item.bytesDownloaded)
            put("status", item.status.name)
            put("error", item.error)
            put("destination_uri", item.destinationUri)
            put("created_at", item.createdAt)
            put("updated_at", item.updatedAt)
        }
        return writableDatabase.insert("downloads", null, values)
    }

    fun update(item: DownloadItem) {
        val values = ContentValues().apply {
            put("file_name", item.fileName)
            put("mime_type", item.mimeType)
            put("content_length", item.contentLength)
            put("bytes_downloaded", item.bytesDownloaded)
            put("status", item.status.name)
            put("error", item.error)
            put("destination_uri", item.destinationUri)
            put("updated_at", item.updatedAt)
        }
        writableDatabase.update("downloads", values, "id = ?", arrayOf(item.id.toString()))
    }

    fun delete(id: Long) {
        writableDatabase.delete("downloads", "id = ?", arrayOf(id.toString()))
    }

    fun deleteCompleted() {
        writableDatabase.delete(
            "downloads",
            "status IN (?, ?)",
            arrayOf(DownloadStatus.COMPLETED.name, DownloadStatus.CANCELED.name),
        )
    }
}
