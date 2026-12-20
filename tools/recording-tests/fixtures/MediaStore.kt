package android.provider
object MediaStore { object Audio { object Media {
    const val DISPLAY_NAME="display_name"; const val TITLE="title"; const val ARTIST="artist"
    const val MIME_TYPE="mime_type"; const val RELATIVE_PATH="relative_path"; const val IS_PENDING="is_pending"
    val EXTERNAL_CONTENT_URI = android.net.Uri.parse("content://audio")
} } }
