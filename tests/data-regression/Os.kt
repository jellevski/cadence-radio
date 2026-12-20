package android.os
import java.io.File
object Build { object VERSION { var SDK_INT=28 }; object VERSION_CODES { const val O=26; const val Q=29; const val R=30; const val TIRAMISU=33; const val UPSIDE_DOWN_CAKE=34 } }
object Environment {
 const val DIRECTORY_MUSIC="Music"; const val MEDIA_MOUNTED="mounted"; const val MEDIA_UNKNOWN="unknown"
 var root=File("."); var state=MEDIA_MOUNTED
 // Only registered external mount roots have a storage state. Relative and
 // app-internal paths return unknown, just like paths outside Android volumes.
 val externalRoots=linkedMapOf<String,String?>()
 fun registerExternalRoot(file:File, mountState:String?=null) { externalRoots[file.canonicalPath]=mountState }
 fun getExternalStorageState()=state
 fun getExternalStorageState(file:File):String {
   if(!file.isAbsolute) return MEDIA_UNKNOWN
   val path=file.canonicalPath
   val mounts=externalRoots + (root.canonicalPath to null)
   val mount=mounts.entries.filter{path==it.key || path.startsWith(it.key+File.separator)}.maxByOrNull{it.key.length}
   return if(mount==null) MEDIA_UNKNOWN else mount.value ?: state
 }
 fun getExternalStoragePublicDirectory(type:String)=File(root,type)
}
