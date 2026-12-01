package com.carelog.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Measurement(
    val id: Long,
    val type: String,
    val value: String,
    val unit: String,
    val note: String,
    val recordedAt: Long
)

data class Medication(
    val id: Long,
    val name: String,
    val dosage: String,
    val reminderTime: String
)

data class Appointment(
    val id: Long,
    val title: String,
    val provider: String,
    val location: String,
    val dateTime: String,
    val note: String
)

class CareLogDatabase(context: Context) :
    SQLiteOpenHelper(context, "carelog.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE measurements (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                type TEXT NOT NULL,
                value TEXT NOT NULL,
                unit TEXT NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                recorded_at INTEGER NOT NULL
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE medications (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                dosage TEXT NOT NULL,
                reminder_time TEXT NOT NULL
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE appointments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                provider TEXT NOT NULL,
                location TEXT NOT NULL,
                date_time TEXT NOT NULL,
                note TEXT NOT NULL DEFAULT ''
            )""".trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun addMeasurement(type: String, value: String, unit: String, note: String) {
        val values = ContentValues().apply {
            put("type", type)
            put("value", value)
            put("unit", unit)
            put("note", note)
            put("recorded_at", System.currentTimeMillis())
        }
        writableDatabase.insertOrThrow("measurements", null, values)
    }

    fun measurements(): List<Measurement> {
        val result = mutableListOf<Measurement>()
        readableDatabase.query(
            "measurements",
            arrayOf("id", "type", "value", "unit", "note", "recorded_at"),
            null,
            null,
            null,
            null,
            "recorded_at DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += Measurement(
                    cursor.getLong(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3),
                    cursor.getString(4),
                    cursor.getLong(5)
                )
            }
        }
        return result
    }

    fun addMedication(name: String, dosage: String, reminderTime: String): Long {
        val values = ContentValues().apply {
            put("name", name)
            put("dosage", dosage)
            put("reminder_time", reminderTime)
        }
        return writableDatabase.insertOrThrow("medications", null, values)
    }

    fun medications(): List<Medication> {
        val result = mutableListOf<Medication>()
        readableDatabase.query(
            "medications",
            arrayOf("id", "name", "dosage", "reminder_time"),
            null,
            null,
            null,
            null,
            "name COLLATE NOCASE"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += Medication(
                    cursor.getLong(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3)
                )
            }
        }
        return result
    }

    fun deleteMedication(id: Long) {
        writableDatabase.delete("medications", "id = ?", arrayOf(id.toString()))
    }

    fun addAppointment(
        title: String,
        provider: String,
        location: String,
        dateTime: String,
        note: String
    ) {
        val values = ContentValues().apply {
            put("title", title)
            put("provider", provider)
            put("location", location)
            put("date_time", dateTime)
            put("note", note)
        }
        writableDatabase.insertOrThrow("appointments", null, values)
    }

    fun appointments(): List<Appointment> {
        val result = mutableListOf<Appointment>()
        readableDatabase.query(
            "appointments",
            arrayOf("id", "title", "provider", "location", "date_time", "note"),
            null,
            null,
            null,
            null,
            "date_time ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += Appointment(
                    cursor.getLong(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3),
                    cursor.getString(4),
                    cursor.getString(5)
                )
            }
        }
        return result
    }
}
