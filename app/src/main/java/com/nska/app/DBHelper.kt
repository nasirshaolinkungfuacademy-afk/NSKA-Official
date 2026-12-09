package com.nska.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DBHelper(context: Context) : SQLiteOpenHelper(context, "UniversalWarrior.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE students(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, phone TEXT, belt TEXT, fee TEXT, date TEXT)")
        db.execSQL("CREATE TABLE fees(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, amount TEXT, date TEXT, status TEXT)")
        db.execSQL("CREATE TABLE attendance(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, date TEXT, status TEXT)")
        db.execSQL("CREATE TABLE equipment(id INTEGER PRIMARY KEY AUTOINCREMENT, item TEXT, qty TEXT, price TEXT)")
    }

    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) {
        db.execSQL("DROP TABLE IF EXISTS students")
        db.execSQL("DROP TABLE IF EXISTS fees")
        db.execSQL("DROP TABLE IF EXISTS attendance")
        db.execSQL("DROP TABLE IF EXISTS equipment")
        onCreate(db)
    }

    fun addStudent(name: String, phone: String, belt: String, fee: String, date: String): Boolean {
        val db = writableDatabase
        val v = ContentValues().apply {
            put("name", name); put("phone", phone); put("belt", belt); put("fee", fee); put("date", date)
        }
        return db.insert("students", null, v) != -1L
    }

    fun getStudents(): ArrayList<String> {
        val list = ArrayList<String>()
        val db = readableDatabase
        val c = db.rawQuery("SELECT * FROM students", null)
        while (c.moveToNext()) {
            list.add("👤 ${c.getString(1)} | ${c.getString(3)} Belt | Fee: ${c.getString(4)} | ${c.getString(2)}")
        }
        c.close()
        return list
    }

    fun addFee(name: String, amount: String, date: String, status: String): Boolean {
        val db = writableDatabase
        val v = ContentValues().apply {
            put("name", name); put("amount", amount); put("date", date); put("status", status)
        }
        return db.insert("fees", null, v) != -1L
    }

    fun getFees(): ArrayList<String> {
        val list = ArrayList<String>()
        val db = readableDatabase
        val c = db.rawQuery("SELECT * FROM fees", null)
        while (c.moveToNext()) {
            list.add("💰 ${c.getString(1)} | Rs.${c.getString(2)} | ${c.getString(3)} | ${c.getString(4)}")
        }
        c.close()
        return list
    }

    fun addAttendance(name: String, date: String, status: String): Boolean {
        val db = writableDatabase
        val v = ContentValues().apply {
            put("name", name); put("date", date); put("status", status)
        }
        return db.insert("attendance", null, v) != -1L
    }

    fun addEquipment(item: String, qty: String, price: String): Boolean {
        val db = writableDatabase
        val v = ContentValues().apply {
            put("item", item); put("qty", qty); put("price", price)
        }
        return db.insert("equipment", null, v) != -1L
    }

    fun getEquipment(): ArrayList<String> {
        val list = ArrayList<String>()
        val db = readableDatabase
        val c = db.rawQuery("SELECT * FROM equipment", null)
        while (c.moveToNext()) {
            list.add("🥋 ${c.getString(1)} | Qty: ${c.getString(2)} | Rs.${c.getString(3)}")
        }
        c.close()
        return list
    }
}
