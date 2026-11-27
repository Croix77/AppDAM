package cl.duoc.m.repository

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import cl.duoc.m.data.remote.dto.RemoteWorkDto

interface RemoteWorkStore {
    fun saveAll(works: List<RemoteWorkDto>)
    fun save(work: RemoteWorkDto)
    fun all(): List<RemoteWorkDto>
    fun delete(id: Long)
}

class RemoteWorkCache(context: Context, accountId: Long) :
    SQLiteOpenHelper(context, "mpaz_remote_cache_account_${accountId}.db", null, 1), RemoteWorkStore {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE remote_work(
                id INTEGER PRIMARY KEY,
                teacher_id INTEGER NOT NULL,
                course TEXT NOT NULL,
                subject TEXT NOT NULL,
                title TEXT NOT NULL,
                instructions TEXT NOT NULL,
                due_date TEXT NOT NULL,
                etiqueta TEXT NOT NULL DEFAULT ''
            )"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS remote_work")
        onCreate(db)
    }

    override fun saveAll(works: List<RemoteWorkDto>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("remote_work", null, null)
            works.forEach { saveInternal(db, it) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    override fun save(work: RemoteWorkDto) {
        saveInternal(writableDatabase, work)
    }

    private fun saveInternal(db: SQLiteDatabase, work: RemoteWorkDto) {
        val id = work.id ?: return
        val values = ContentValues().apply {
            put("id", id)
            put("teacher_id", work.teacherId)
            put("course", work.course)
            put("subject", work.subject)
            put("title", work.title)
            put("instructions", work.instructions)
            put("due_date", work.dueDate)
            put("etiqueta", work.etiqueta)
        }
        db.insertWithOnConflict("remote_work", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    override fun all(): List<RemoteWorkDto> {
        val result = mutableListOf<RemoteWorkDto>()
        readableDatabase.rawQuery("SELECT * FROM remote_work ORDER BY due_date, id", null).use { cursor ->
            while (cursor.moveToNext()) {
                result += RemoteWorkDto(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                    teacherId = cursor.getLong(cursor.getColumnIndexOrThrow("teacher_id")),
                    course = cursor.getString(cursor.getColumnIndexOrThrow("course")),
                    subject = cursor.getString(cursor.getColumnIndexOrThrow("subject")),
                    title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                    instructions = cursor.getString(cursor.getColumnIndexOrThrow("instructions")),
                    dueDate = cursor.getString(cursor.getColumnIndexOrThrow("due_date")),
                    etiqueta = cursor.getString(cursor.getColumnIndexOrThrow("etiqueta"))
                )
            }
        }
        return result
    }

    override fun delete(id: Long) {
        writableDatabase.delete("remote_work", "id=?", arrayOf(id.toString()))
    }
}
