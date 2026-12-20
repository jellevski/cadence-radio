package android.provider
import android.net.Uri
import android.content.Context
object MediaStore {
 const val VOLUME_EXTERNAL_PRIMARY="external_primary"
 fun getExternalVolumeNames(context:Context): Set<String> = context.mountedVolumes
 object MediaColumns { const val VOLUME_NAME="volume_name" }
 object Audio { object Media {
 val EXTERNAL_CONTENT_URI=Uri.parse("content://media/external/audio/media")
 fun getContentUri(volumeName:String)=Uri.parse("content://media/$volumeName/audio/media")
 const val _ID="_id"; const val TITLE="title"; const val ARTIST="artist"; const val DATA="data"
 const val SIZE="size"; const val DURATION="duration"; const val DATE_MODIFIED="date_modified"
 const val MIME_TYPE="mime_type"; const val RELATIVE_PATH="relative_path"; const val IS_RECORDING="is_recording"
 } }
}
