package vn.hieu.sign2

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class SignItem(
    val id: Long, val type: String, val value: String, val location: String,
    val latitude: Double?, val longitude: Double?, val radius: Int
)
data class DriveEvent(
    val id: Long, val kind: String, val detail: String, val latitude: Double,
    val longitude: Double, val speedKmh: Float, val time: Long
)

class SignDb(ctx: Context) : SQLiteOpenHelper(ctx, "hieusign2.db", null, 2) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE signs(id INTEGER PRIMARY KEY AUTOINCREMENT, type TEXT NOT NULL, value TEXT, location TEXT, latitude REAL, longitude REAL, radius INTEGER NOT NULL DEFAULT 300)")
        db.execSQL("CREATE TABLE drive_events(id INTEGER PRIMARY KEY AUTOINCREMENT, kind TEXT NOT NULL, detail TEXT, latitude REAL NOT NULL, longitude REAL NOT NULL, speed REAL NOT NULL, time INTEGER NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE signs ADD COLUMN latitude REAL")
            db.execSQL("ALTER TABLE signs ADD COLUMN longitude REAL")
            db.execSQL("ALTER TABLE signs ADD COLUMN radius INTEGER NOT NULL DEFAULT 300")
            db.execSQL("CREATE TABLE IF NOT EXISTS drive_events(id INTEGER PRIMARY KEY AUTOINCREMENT, kind TEXT NOT NULL, detail TEXT, latitude REAL NOT NULL, longitude REAL NOT NULL, speed REAL NOT NULL, time INTEGER NOT NULL)")
        }
    }
    fun add(type:String, value:String, location:String, lat:Double?, lon:Double?, radius:Int=300) {
        writableDatabase.insert("signs", null, ContentValues().apply {
            put("type",type); put("value",value); put("location",location)
            if(lat != null && lon != null) { put("latitude",lat); put("longitude",lon) }
            put("radius",radius)
        })
    }
    fun all():List<SignItem> {
        val out= mutableListOf<SignItem>()
        readableDatabase.rawQuery("SELECT id,type,value,location,latitude,longitude,radius FROM signs ORDER BY id DESC",null).use { c ->
            while(c.moveToNext()) out.add(SignItem(c.getLong(0),c.getString(1) ?: "",c.getString(2) ?: "",c.getString(3) ?: "", if(c.isNull(4)) null else c.getDouble(4), if(c.isNull(5)) null else c.getDouble(5),c.getInt(6)))
        }
        return out
    }
    fun update(id:Long,value:String) { writableDatabase.update("signs",ContentValues().apply { put("value",value) },"id=?",arrayOf(id.toString())) }
    fun delete(id:Long) { writableDatabase.delete("signs","id=?",arrayOf(id.toString())) }
    fun log(kind:String,detail:String,lat:Double,lon:Double,speed:Float,time:Long) {
        writableDatabase.insert("drive_events",null,ContentValues().apply { put("kind",kind); put("detail",detail); put("latitude",lat); put("longitude",lon); put("speed",speed); put("time",time) })
    }
    fun events(limit:Int=200):List<DriveEvent> {
        val out= mutableListOf<DriveEvent>()
        readableDatabase.rawQuery("SELECT id,kind,detail,latitude,longitude,speed,time FROM drive_events ORDER BY time DESC LIMIT ?",arrayOf(limit.toString())).use { c ->
            while(c.moveToNext()) out.add(DriveEvent(c.getLong(0),c.getString(1),c.getString(2) ?: "",c.getDouble(3),c.getDouble(4),c.getFloat(5),c.getLong(6)))
        }
        return out
    }
}