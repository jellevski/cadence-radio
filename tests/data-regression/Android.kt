package android.content
import java.io.File
import android.net.Uri
import android.database.Cursor
class Context(val root: File) {
 init { android.os.Environment.registerExternalRoot(File(root,"external")) }
 val applicationContext get() = this
 val packageName="regression"
 val cacheDir = File(root,"cache").also { it.mkdirs() }
 val filesDir = File(root,"files").also { it.mkdirs() }
 fun startForegroundService(intent:Intent) {}
 fun startService(intent:Intent) {}
 val contentResolver = ContentResolver()
 val testStore = androidx.datastore.preferences.core.TestStore()
 var externalAvailable = true
 var permissionGranted = true
 var mountedVolumes: Set<String> = setOf("external_primary")
 fun checkSelfPermission(permission:String)=if(permissionGranted) 0 else -1
 fun getExternalFilesDir(type: String): File? = if(externalAvailable) File(root,"external/$type").also{it.mkdirs()} else null
}
class ContentResolver {
 var queryImpl: () -> Cursor? = { android.database.MapCursor(emptyList()) }
 var queryWithProjection: ((Uri, Array<String>?) -> Cursor?)? = null
 fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, sort: String?): Cursor? =
   queryWithProjection?.invoke(uri, projection) ?: queryImpl()
 fun delete(uri: Uri, selection: String?, args: Array<String>?): Int = 1
 fun update(uri: Uri, values: ContentValues, selection: String?, args: Array<String>?): Int = 1
 fun notifyChange(uri: Uri, observer: Any?) {}
}
object ContentUris { fun withAppendedId(uri: Uri, id: Long) = Uri.parse("$uri/$id") }
class ContentValues {
 val values = linkedMapOf<String,Any?>()
 fun put(key:String, value:String?) { values[key]=value }
 fun put(key:String, value:Long) { values[key]=value }
 fun put(key:String, value:Int) { values[key]=value }
}
