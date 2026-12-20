package android.database.sqlite
import android.content.Context
import android.content.ContentValues
import android.database.MapCursor
open class SQLiteOpenHelper(context:Context,name:String,factory:Any?,version:Int) {
 val writableDatabase=SQLiteDatabase()
 val readableDatabase get()=writableDatabase
 open fun onCreate(db:SQLiteDatabase) {}
 open fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int) {}
}
class SQLiteDatabase {
 companion object { const val CONFLICT_REPLACE=5 }
 val rows=linkedMapOf<String,MutableMap<String,Any?>>()
 fun execSQL(sql:String) {}
 fun beginTransaction() {}
 fun setTransactionSuccessful() {}
 fun endTransaction() {}
 fun insertWithOnConflict(table:String,nullColumnHack:String?,values:ContentValues,conflict:Int):Long { rows[values.values["result_id"].toString()]=(mapOf("custom_title" to null)+values.values).toMutableMap(); return rows.size.toLong() }
 private fun matches(row:Map<String,Any?>,where:String?,args:Array<String>?):Boolean = where==null || row[where.substringBefore(" =")]?.toString()==args?.firstOrNull()
 fun query(table:String,columns:Array<String>?,selection:String?,args:Array<String>?,group:String?,having:String?,order:String?) = MapCursor(rows.values.filter{matches(it,selection,args)}.map{it.toMap()})
 fun delete(table:String,where:String,args:Array<String>):Int { val ids=rows.filter{matches(it.value,where,args)}.keys.toList(); ids.forEach{rows.remove(it)}; return ids.size }
 fun update(table:String,values:ContentValues,where:String,args:Array<String>):Int { val targets=rows.values.filter{matches(it,where,args)}; targets.forEach{it.putAll(values.values)}; return targets.size }
}
