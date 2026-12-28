package vn.hieu.sign2

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class SignItem(val id: Long, val type: String, val value: String, val location: String)
class SignDb(ctx: Context) : SQLiteOpenHelper(ctx,"hieusign2.db",null,1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE signs(id INTEGER PRIMARY KEY AUTOINCREMENT, type TEXT NOT NULL, value TEXT, location TEXT)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    fun add(type:String,value:String,location:String) {
        writableDatabase.insert("signs",null,ContentValues().apply { put("type",type); put("value",value); put("location",location) })
    }
    fun all():List<SignItem> {
        val result= mutableListOf<SignItem>()
        readableDatabase.rawQuery("SELECT id,type,value,location FROM signs ORDER BY id DESC",null).use { c ->
            while(c.moveToNext()) result.add(SignItem(c.getLong(0),c.getString(1) ?: "",c.getString(2) ?: "",c.getString(3) ?: ""))
        }
        return result
    }
    fun update(id:Long,value:String) { writableDatabase.update("signs",ContentValues().apply { put("value",value) },"id=?",arrayOf(id.toString())) }
    fun delete(id:Long) { writableDatabase.delete("signs","id=?",arrayOf(id.toString())) }
}
