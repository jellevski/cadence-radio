package android.net
class Uri private constructor(private val raw: String) {
    override fun toString() = raw
    companion object {
        fun parse(raw: String) = Uri(raw)
        fun fromFile(file: java.io.File) = Uri(file.toURI().toString())
    }
}
