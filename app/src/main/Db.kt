package com.example.dominoscore

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class Db(context: Context) : SQLiteOpenHelper(context, "domino.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE games(id INTEGER PRIMARY KEY, created_at INTEGER)")
        db.execSQL("CREATE TABLE player(game_id INTEGER, idx INTEGER, name TEXT)")
        db.execSQL("CREATE TABLE score_event(id INTEGER PRIMARY KEY, game_id INTEGER, player INTEGER, delta INTEGER, created_at INTEGER)")
    }
    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) {}

    private fun latest(db: SQLiteDatabase): Long? =
        db.rawQuery("SELECT MAX(id) FROM games", null).use { if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else null }

    /** حفظ كامل داخل معاملة واحدة. المباريات السابقة تبقى محفوظة. */
    fun save(g: Game, fresh: Boolean) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val id = if (fresh) db.insertOrThrow("games", null, ContentValues().apply { put("created_at", System.currentTimeMillis()) })
                     else latest(db)!!
            db.delete("player", "game_id=$id", null)
            db.delete("score_event", "game_id=$id", null)
            g.names.forEachIndexed { i, n ->
                db.insertOrThrow("player", null, ContentValues().apply { put("game_id", id); put("idx", i); put("name", n) })
            }
            g.events.forEach { e ->
                db.insertOrThrow("score_event", null, ContentValues().apply {
                    put("game_id", id); put("player", e.player); put("delta", e.delta); put("created_at", e.at)
                })
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun load(): Game? {
        val db = readableDatabase
        val id = latest(db) ?: return null
        val names = db.rawQuery("SELECT name FROM player WHERE game_id=$id ORDER BY idx", null)
            .use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }
        val events = db.rawQuery("SELECT player,delta,created_at FROM score_event WHERE game_id=$id ORDER BY id", null)
            .use { c -> buildList { while (c.moveToNext()) add(Event(c.getInt(0), c.getInt(1), c.getLong(2))) } }
        return Game(names, events.toMutableList())
    }
}
