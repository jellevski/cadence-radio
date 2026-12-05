package nl.jelle.radiomuziek.model

enum class NowPlayingStyle {
    AURORA,
    STUDIO,
    MINIMAL;

    companion object {
        fun fromString(value: String?): NowPlayingStyle =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: AURORA
    }
}
