package com.example.data.model

enum class TrackSource(val wireValue: String) {
    BUNDLED("bundled"),
    AUDIUS("audius"),
    OWNER("owner");

    companion object {
        fun fromWire(value: String?): TrackSource =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: BUNDLED
    }
}

enum class RepeatModeState {
    OFF,
    ALL,
    ONE
}

enum class EqualizerPreset(val label: String, val subtitle: String) {
    WARM_STUDIO("Warm Sanctuary", "Gentle lows and silky highs for late nights"),
    DEEP_LOFI("Midnight Lo-Fi", "Cozy sub-bass warmth with softened treble"),
    CRYSTAL_ACOUSTIC("Acoustic Clarity", "Balanced vocals and crisp strings"),
    PURE_FLAT("Studio Flat", "Uncolored master reference output")
}

data class SonoraTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationMs: Long,
    val artworkUrl: String,
    val audioUrl: String,
    val sourceType: TrackSource,
    val lyrics: String = "",
    val offlineReady: Boolean = false,
    val localFilePath: String? = null,
    val featured: Boolean = false,
    val visibility: String = "public"
)

data class SonoraPlaylist(
    val id: String,
    val name: String,
    val description: String,
    val coverKey: String,
    val trackCount: Int,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class SonoraSearchHistoryItem(
    val id: String,
    val query: String,
    val searchedAtMillis: Long
)

data class SonoraOwnerUpdate(
    val id: String,
    val title: String,
    val message: String,
    val versionTag: String,
    val category: String,
    val pinned: Boolean,
    val visibility: String,
    val updatedAtMillis: Long
)

data class MoodCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val searchQuery: String,
    val startColorHex: Long,
    val endColorHex: Long
)
