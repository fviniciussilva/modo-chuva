package com.modochuva.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FinanceEntry(
    val id: Long,
    val type: String, // "INCOME" ou "EXPENSE"
    val description: String,
    val amount: Double,
    val createdAt: Long
)

data class OilChangeEntry(
    val id: Long,
    val kmCurrent: Int,
    val kmNext: Int,
    val note: String,
    val createdAt: Long
)

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "modo_chuva.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE finances (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                type TEXT NOT NULL,
                description TEXT NOT NULL,
                amount REAL NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE oil_changes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                km_current INTEGER NOT NULL,
                km_next INTEGER NOT NULL,
                note TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS finances")
        db.execSQL("DROP TABLE IF EXISTS oil_changes")
        onCreate(db)
    }

    fun addFinance(type: String, description: String, amount: Double) {
        val values = ContentValues().apply {
            put("type", type)
            put("description", description)
            put("amount", amount)
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insert("finances", null, values)
    }

    fun getWeeklySummary(): Triple<Double, Double, Double> {
        val sevenDaysAgo = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
        var income = 0.0
        var expense = 0.0
        val cursor = readableDatabase.rawQuery(
            "SELECT type, SUM(amount) FROM finances WHERE created_at >= ? GROUP BY type",
            arrayOf(sevenDaysAgo.toString())
        )
        cursor.use {
            while (it.moveToNext()) {
                val type = it.getString(0)
                val total = it.getDouble(1)
                if (type == "INCOME") income = total else expense = total
            }
        }
        return Triple(income, expense, income - expense)
    }

    fun getRecentFinances(limit: Int = 6): List<FinanceEntry> {
        val list = mutableListOf<FinanceEntry>()
        val cursor = readableDatabase.rawQuery(
            "SELECT id, type, description, amount, created_at FROM finances ORDER BY created_at DESC LIMIT ?",
            arrayOf(limit.toString())
        )
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    FinanceEntry(
                        id = it.getLong(0),
                        type = it.getString(1),
                        description = it.getString(2),
                        amount = it.getDouble(3),
                        createdAt = it.getLong(4)
                    )
                )
            }
        }
        return list
    }

    fun addOilChange(kmCurrent: Int, kmNext: Int, note: String) {
        val values = ContentValues().apply {
            put("km_current", kmCurrent)
            put("km_next", kmNext)
            put("note", note)
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insert("oil_changes", null, values)
    }

    fun getRecentOilChanges(limit: Int = 5): List<OilChangeEntry> {
        val list = mutableListOf<OilChangeEntry>()
        val cursor = readableDatabase.rawQuery(
            "SELECT id, km_current, km_next, note, created_at FROM oil_changes ORDER BY created_at DESC LIMIT ?",
            arrayOf(limit.toString())
        )
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    OilChangeEntry(
                        id = it.getLong(0),
                        kmCurrent = it.getInt(1),
                        kmNext = it.getInt(2),
                        note = it.getString(3),
                        createdAt = it.getLong(4)
                    )
                )
            }
        }
        return list
    }

    companion object {
        fun formatDate(millis: Long): String {
            return SimpleDateFormat("dd/MM", Locale("pt", "BR")).format(Date(millis))
        }
    }
}
