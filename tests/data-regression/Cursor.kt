package android.database
class MapCursor(val rows:List<Map<String,Any?>>, val failAfter:Int=Int.MAX_VALUE, projection:List<String>?=null):Cursor {
 var i=-1
 val columns=projection ?: (rows.flatMap{it.keys} + listOf("_id","title","artist","data","size","duration","date_modified","mime_type","relative_path","volume_name")).distinct()
 override fun moveToNext():Boolean { if(i+1>=failAfter) throw SecurityException("partial cursor"); i++; return i<rows.size }
 override fun getColumnIndex(name:String)=columns.indexOf(name)
 override fun getColumnIndexOrThrow(name:String)=columns.indexOf(name).also{require(it>=0){name}}
 override fun getString(index:Int):String?=rows[i][columns[index]]?.toString()
 override fun getLong(index:Int):Long=(rows[i][columns[index]] as? Number)?.toLong()?:0
 override fun getInt(index:Int):Int=getLong(index).toInt()
 override fun close() {}
}
