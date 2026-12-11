package com.nska.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.google.firebase.auth.FirebaseAuth

class DBHelper(context: Context) : SQLiteOpenHelper(context, "NSKA.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE students(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                owner_uid TEXT NOT NULL DEFAULT '',
                name TEXT,
                phone TEXT,
                belt TEXT,
                fee TEXT,
                date TEXT
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE fees(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                owner_uid TEXT NOT NULL DEFAULT '',
                name TEXT,
                amount TEXT,
                date TEXT
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE attendance(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                owner_uid TEXT NOT NULL DEFAULT '',
                name TEXT,
                date TEXT,
                status TEXT
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE equipment(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                owner_uid TEXT NOT NULL DEFAULT '',
                name TEXT,
                qty TEXT
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS students")
        db.execSQL("DROP TABLE IF EXISTS fees")
        db.execSQL("DROP TABLE IF EXISTS attendance")
        db.execSQL("DROP TABLE IF EXISTS equipment")
        onCreate(db)
    }

    private fun currentOwnerUid(): String {
        return FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
    }

    fun addStudent(name: String, phone: String, belt: String, fee: String, date: String): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("owner_uid", currentOwnerUid())
            put("name", name)
            put("phone", phone)
            put("belt", belt)
            put("fee", fee)
            put("date", date)
        }
        return db.insert("students", null, values) != -1L
    }

    fun getStudents(): ArrayList<String> {
        val list = ArrayList<String>()
        val db = readableDatabase
        db.rawQuery(
            "SELECT name, belt, fee FROM students WHERE owner_uid = ? ORDER BY id DESC",
            arrayOf(currentOwnerUid())
        ).use { c ->
            val nameIdx = c.getColumnIndexOrThrow("name")
            val beltIdx = c.getColumnIndexOrThrow("belt")
            val feeIdx = c.getColumnIndexOrThrow("fee")
            while (c.moveToNext()) {
                list.add("${c.getString(nameIdx)} | ${c.getString(beltIdx)} | ${c.getString(feeIdx)}")
            }
        }
        return list
    }

    fun addFee(name: String, amount: String, date: String): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("owner_uid", currentOwnerUid())
            put("name", name)
            put("amount", amount)
            put("date", date)
        }
        return db.insert("fees", null, values) != -1L
    }

    fun getFees(): ArrayList<String> {
        val list = ArrayList<String>()
        val db = readableDatabase
        db.rawQuery(
            "SELECT name, amount, date FROM fees WHERE owner_uid = ? ORDER BY id DESC",
            arrayOf(currentOwnerUid())
        ).use { c ->
            val nameIdx = c.getColumnIndexOrThrow("name")
            val amountIdx = c.getColumnIndexOrThrow("amount")
            val dateIdx = c.getColumnIndexOrThrow("date")
            while (c.moveToNext()) {
                list.add("${c.getString(nameIdx)} | ${c.getString(amountIdx)} | ${c.getString(dateIdx)}")
            }
        }
        return list
    }

    fun addAttendance(name: String, date: String, status: String): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("owner_uid", currentOwnerUid())
            put("name", name)
            put("date", date)
            put("status", status)
        }
        return db.insert("attendance", null, values) != -1L
    }

    fun getAttendance(): ArrayList<String> {
        val list = ArrayList<String>()
        val db = readableDatabase
        db.rawQuery(
            "SELECT name, date, status FROM attendance WHERE owner_uid = ? ORDER BY id DESC",
            arrayOf(currentOwnerUid())
        ).use { c ->
            val nameIdx = c.getColumnIndexOrThrow("name")
            val dateIdx = c.getColumnIndexOrThrow("date")
            val statusIdx = c.getColumnIndexOrThrow("status")
            while (c.moveToNext()) {
                list.add("${c.getString(nameIdx)} | ${c.getString(dateIdx)} | ${c.getString(statusIdx)}")
            }
        }
        return list
    }

    fun addEquipment(name: String, qty: String): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("owner_uid", currentOwnerUid())
            put("name", name)
            put("qty", qty)
        }
        return db.insert("equipment", null, values) != -1L
    }

    fun getEquipment(): ArrayList<String> {
        val list = ArrayList<String>()
        val db = readableDatabase
        db.rawQuery(
            "SELECT name, qty FROM equipment WHERE owner_uid = ? ORDER BY id DESC",
            arrayOf(currentOwnerUid())
        ).use { c ->
            val nameIdx = c.getColumnIndexOrThrow("name")
            val qtyIdx = c.getColumnIndexOrThrow("qty")
            while (c.moveToNext()) {
                list.add("${c.getString(nameIdx)} | Qty: ${c.getString(qtyIdx)}")
            }
        }
        return list
    }
}
