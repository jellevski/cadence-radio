package android.content
import android.net.Uri
import android.os.PowerManager
import android.app.NotificationManager
import java.io.*
import java.nio.file.Files
import java.util.concurrent.ConcurrentHashMap

open class Context {
    val root: File = Files.createTempDirectory(java.nio.file.Path.of(System.getProperty("recording.test.dir")), "service-").toFile()
    var filesDir: File = File(root, "files").apply { mkdirs() }
    val cacheDir = File(root, "cache").apply { mkdirs() }
    var externalDir: File? = File(root, "external").apply { mkdirs() }
    val contentResolver = ContentResolver()
    val powerManager = PowerManager()
    val applicationContext get() = this
    val packageName = "nl.jelle.radiomuziek"
    fun getExternalFilesDir(type: String): File? = externalDir?.let { File(it, type) }
    fun getSystemService(name: String): Any = if (name == POWER_SERVICE) powerManager else NotificationManager()
    fun getString(id: Int, vararg args: Any) = "fixture:$id"
    companion object { const val POWER_SERVICE = "power"; const val NOTIFICATION_SERVICE = "notification" }
}
class Intent {
    constructor()
    constructor(context: Context, clazz: Class<*>)
    var action: String? = null
    private val extras = mutableMapOf<String, Any>()
    fun putExtra(key: String, value: String): Intent { extras[key] = value; return this }
    fun putExtra(key: String, value: Long): Intent { extras[key] = value; return this }
    fun getStringExtra(key: String) = extras[key] as? String
    fun getLongExtra(key: String, fallback: Long) = extras[key] as? Long ?: fallback
}
class ContentValues {
    val values = mutableMapOf<String, Any>()
    fun put(key: String, value: String) { values[key] = value }
    fun put(key: String, value: Int) { values[key] = value }
    fun clear() { values.clear() }
}
class ContentResolver {
    @Volatile var nullOutput = false
    @Volatile var failInsert = false
    @Volatile var failWrite = false
    @Volatile var failPublish = false
    val entries = ConcurrentHashMap<String, ByteArrayOutputStream>()
    val deleted = java.util.concurrent.CopyOnWriteArrayList<String>()
    fun insert(uri: Uri, values: ContentValues): Uri? {
        if (failInsert) throw IOException("fixture insert failure")
        val result = Uri.parse("content://recording/" + java.util.UUID.randomUUID())
        entries[result.toString()] = ByteArrayOutputStream()
        return result
    }
    fun openOutputStream(uri: Uri): OutputStream? {
        if (nullOutput) return null
        if (failWrite) return object : OutputStream() { override fun write(b: Int) { throw IOException("fixture write failure") } }
        return entries[uri.toString()]
    }
    fun update(uri: Uri, values: ContentValues, selection: String?, args: Array<String>?): Int = if (failPublish) 0 else 1
    fun delete(uri: Uri, selection: String?, args: Array<String>?): Int {
        deleted += uri.toString(); entries.remove(uri.toString()); return 1
    }
}
