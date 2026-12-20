package android.provider
object MediaStore { const val VOLUME_EXTERNAL_PRIMARY="external_primary"; object Audio { object Media {
    const val DISPLAY_NAME="display_name"; const val TITLE="title"; const val ARTIST="artist"
    const val MIME_TYPE="mime_type"; const val RELATIVE_PATH="relative_path"; const val IS_PENDING="is_pending"
    fun getContentUri(volumeName: String) = android.net.Uri.parse("content://media/$volumeName/audio/media")
    val EXTERNAL_CONTENT_URI = android.net.Uri.parse("content://audio")
} } }
