package android.os
import java.io.File
object Build { object VERSION { var SDK_INT=28 }; object VERSION_CODES { const val Q=29; const val R=30; const val TIRAMISU=33; const val UPSIDE_DOWN_CAKE=34 } }
object Environment {
 const val DIRECTORY_MUSIC="Music"; const val MEDIA_MOUNTED="mounted"
 var root=File("."); var state=MEDIA_MOUNTED
 fun getExternalStorageState()=state
 fun getExternalStorageState(file:File)=state
 fun getExternalStoragePublicDirectory(type:String)=File(root,type)
}
