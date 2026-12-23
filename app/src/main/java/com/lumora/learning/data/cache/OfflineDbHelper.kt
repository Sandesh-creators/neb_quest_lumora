package com.lumora.learning.data.cache

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONObject

data class OfflineItem(
    val itemId: String,
    val subjectId: String,
    val lessonId: String,
    val materialType: String,
    val title: String,
    val localPath: String = "",
    val remotePath: String = "",
    val externalUrl: String = "",
    val inlineText: String = "",
    val sizeBytes: Long = 0,
    val remoteUpdatedAt: String = "",
    val status: String = "queued",
    val downloadedAt: Long = 0,
    val isRequired: Boolean = false,
    val errorMessage: String = ""
)

data class OfflineSyncEntry(
    val id: Long,
    val kind: String,
    val payload: JSONObject,
    val attempts: Int
)

/** SQLite store for selective offline downloads and the offline sync queue. */
class OfflineDbHelper private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS offline_items (
                item_id TEXT PRIMARY KEY,
                subject_id TEXT NOT NULL,
                lesson_id TEXT NOT NULL,
                material_type TEXT NOT NULL,
                title TEXT NOT NULL,
                local_path TEXT NOT NULL DEFAULT '',
                remote_path TEXT NOT NULL DEFAULT '',
                external_url TEXT NOT NULL DEFAULT '',
                inline_text TEXT NOT NULL DEFAULT '',
                size_bytes INTEGER NOT NULL DEFAULT 0,
                remote_updated_at TEXT NOT NULL DEFAULT '',
                status TEXT NOT NULL DEFAULT 'queued',
                downloaded_at INTEGER NOT NULL DEFAULT 0,
                is_required INTEGER NOT NULL DEFAULT 0,
                error_message TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_offline_subject ON offline_items(subject_id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_offline_lesson ON offline_items(lesson_id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_offline_status ON offline_items(status)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS offline_sync_queue (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                kind TEXT NOT NULL,
                payload TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                attempts INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // v1 baseline; future versions add migrations here.
    }

    @Synchronized
    fun upsert(item: OfflineItem) {
        val cv = ContentValues().apply {
            put("item_id", item.itemId)
            put("subject_id", item.subjectId)
            put("lesson_id", item.lessonId)
            put("material_type", item.materialType)
            put("title", item.title)
            put("local_path", item.localPath)
            put("remote_path", item.remotePath)
            put("external_url", item.externalUrl)
            put("inline_text", item.inlineText)
            put("size_bytes", item.sizeBytes)
            put("remote_updated_at", item.remoteUpdatedAt)
            put("status", item.status)
            put("downloaded_at", item.downloadedAt)
            put("is_required", if (item.isRequired) 1 else 0)
            put("error_message", item.errorMessage)
        }
        writableDatabase.insertWithOnConflict(TABLE_ITEMS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    @Synchronized
    fun updateStatus(
        itemId: String,
        status: String,
        localPath: String? = null,
        sizeBytes: Long? = null,
        downloadedAt: Long? = null,
        errorMessage: String? = null,
        remoteUpdatedAt: String? = null
    ) {
        val cv = ContentValues().apply {
            put("status", status)
            if (localPath != null) put("local_path", localPath)
            if (sizeBytes != null) put("size_bytes", sizeBytes)
            if (downloadedAt != null) put("downloaded_at", downloadedAt)
            if (errorMessage != null) put("error_message", errorMessage)
            if (remoteUpdatedAt != null) put("remote_updated_at", remoteUpdatedAt)
        }
        writableDatabase.update(TABLE_ITEMS, cv, "item_id=?", arrayOf(itemId))
    }

    @Synchronized
    fun getItem(itemId: String): OfflineItem? {
        readableDatabase.query(TABLE_ITEMS, null, "item_id=?", arrayOf(itemId), null, null, null).use { c ->
            if (c.moveToFirst()) return fromCursor(c)
        }
        return null
    }

    @Synchronized
    fun getAll(): List<OfflineItem> {
        val out = mutableListOf<OfflineItem>()
        readableDatabase.query(TABLE_ITEMS, null, null, null, null, null, "subject_id ASC, lesson_id ASC, material_type ASC").use { c ->
            while (c.moveToNext()) out.add(fromCursor(c))
        }
        return out
    }

    @Synchronized
    fun getForLesson(lessonId: String): List<OfflineItem> {
        val out = mutableListOf<OfflineItem>()
        readableDatabase.query(TABLE_ITEMS, null, "lesson_id=?", arrayOf(lessonId), null, null, null).use { c ->
            while (c.moveToNext()) out.add(fromCursor(c))
        }
        return out
    }

    @Synchronized
    fun getForSubject(subjectId: String): List<OfflineItem> {
        val out = mutableListOf<OfflineItem>()
        readableDatabase.query(TABLE_ITEMS, null, "subject_id=?", arrayOf(subjectId), null, null, null).use { c ->
            while (c.moveToNext()) out.add(fromCursor(c))
        }
        return out
    }

    @Synchronized
    fun delete(itemId: String) {
        writableDatabase.delete(TABLE_ITEMS, "item_id=?", arrayOf(itemId))
    }

    @Synchronized
    fun pendingCount(): Int {
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM $TABLE_ITEMS WHERE status IN ('queued','downloading')", null
        ).use { c -> if (c.moveToFirst()) return c.getInt(0) }
        return 0
    }

    // ---------------- sync queue ----------------
    @Synchronized
    fun queueSync(kind: String, payload: JSONObject) {
        val cv = ContentValues().apply {
            put("kind", kind)
            put("payload", payload.toString())
            put("created_at", System.currentTimeMillis())
            put("attempts", 0)
        }
        writableDatabase.insert("offline_sync_queue", null, cv)
    }

    @Synchronized
    fun pendingSyncCount(): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM offline_sync_queue", null).use { c ->
            if (c.moveToFirst()) return c.getInt(0)
        }
        return 0
    }

    @Synchronized
    fun listSync(limit: Int = 100): List<OfflineSyncEntry> {
        val out = mutableListOf<OfflineSyncEntry>()
        readableDatabase.query("offline_sync_queue", null, null, null, null, null, "id ASC", limit.toString()).use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(c.getColumnIndexOrThrow("id"))
                val kind = c.getString(c.getColumnIndexOrThrow("kind"))
                val raw = c.getString(c.getColumnIndexOrThrow("payload"))
                val attempts = c.getInt(c.getColumnIndexOrThrow("attempts"))
                try { out.add(OfflineSyncEntry(id, kind, JSONObject(raw), attempts)) } catch (_: Exception) {
                    writableDatabase.delete("offline_sync_queue", "id=?", arrayOf(id.toString()))
                }
            }
        }
        return out
    }

    @Synchronized
    fun deleteSync(id: Long) {
        writableDatabase.delete("offline_sync_queue", "id=?", arrayOf(id.toString()))
    }

    @Synchronized
    fun bumpSyncAttempt(id: Long) {
        writableDatabase.execSQL("UPDATE offline_sync_queue SET attempts = attempts + 1 WHERE id = ?", arrayOf(id))
    }

    private fun fromCursor(c: android.database.Cursor): OfflineItem = OfflineItem(
        itemId = c.getString(c.getColumnIndexOrThrow("item_id")),
        subjectId = c.getString(c.getColumnIndexOrThrow("subject_id")),
        lessonId = c.getString(c.getColumnIndexOrThrow("lesson_id")),
        materialType = c.getString(c.getColumnIndexOrThrow("material_type")),
        title = c.getString(c.getColumnIndexOrThrow("title")),
        localPath = c.getString(c.getColumnIndexOrThrow("local_path")),
        remotePath = c.getString(c.getColumnIndexOrThrow("remote_path")),
        externalUrl = c.getString(c.getColumnIndexOrThrow("external_url")),
        inlineText = c.getString(c.getColumnIndexOrThrow("inline_text")),
        sizeBytes = c.getLong(c.getColumnIndexOrThrow("size_bytes")),
        remoteUpdatedAt = c.getString(c.getColumnIndexOrThrow("remote_updated_at")),
        status = c.getString(c.getColumnIndexOrThrow("status")),
        downloadedAt = c.getLong(c.getColumnIndexOrThrow("downloaded_at")),
        isRequired = c.getInt(c.getColumnIndexOrThrow("is_required")) == 1,
        errorMessage = c.getString(c.getColumnIndexOrThrow("error_message"))
    )

    companion object {
        private const val DB_NAME = "lumora_offline.db"
        private const val DB_VERSION = 1
        private const val TABLE_ITEMS = "offline_items"

        @Volatile
        private var instance: OfflineDbHelper? = null

        fun get(ctx: Context): OfflineDbHelper {
            return instance ?: synchronized(this) {
                instance ?: OfflineDbHelper(ctx.applicationContext).also {
                    instance = it
                    it.writableDatabase
                }
            }
        }
    }
}
