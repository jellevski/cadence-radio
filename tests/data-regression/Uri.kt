package android.net
import java.io.File
class Uri private constructor(private val raw: String) {
 val scheme get() = raw.substringBefore(":")
 val pathSegments get()=raw.substringAfter("://").substringAfter("/", "").split("/").filter{it.isNotEmpty()}
 val path get() = if(scheme=="file") raw.removePrefix("file://") else raw
 companion object { fun parse(raw:String)=Uri(raw); fun fromFile(file:File)=Uri("file://${file.absolutePath}") }
 override fun toString()=raw
}
