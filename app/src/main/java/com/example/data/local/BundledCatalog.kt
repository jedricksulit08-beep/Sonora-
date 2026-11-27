package com.example.data.local

import com.example.data.model.MoodCategory
import com.example.data.model.SonoraTrack
import com.example.data.model.TrackSource

object BundledCatalog {
    val bundledTracks: List<SonoraTrack> = listOf(
        SonoraTrack(
            id = "sonora_midnight_rain",
            title = "Midnight Rain (Full Studio Mix)",
            artist = "Sonora Collective",
            album = "Quiet Hours Vol. 1",
            genre = "Lo-Fi Chill",
            durationMs = 160_000L,
            artworkUrl = "preset:midnight_lofi",
            audioUrl = "raw:sonora_midnight_rain",
            sourceType = TrackSource.BUNDLED,
            lyrics = """
                [Instrumental Sanctuary — 72 BPM]
                Warm Rhodes chords drift beneath soft midnight rain.
                Breathe in slowly, let the city lights fade into stillness.
                Full-length offline master ready anytime without Wi-Fi.
            """.trimIndent(),
            offlineReady = true,
            featured = true
        ),
        SonoraTrack(
            id = "sonora_velvet_horizon",
            title = "Velvet Horizon (Full Acoustic)",
            artist = "Kairo & Luna",
            album = "Seafoam Twilight",
            genre = "Acoustic Chill",
            durationMs = 170_000L,
            artworkUrl = "preset:acoustic_breeze",
            audioUrl = "raw:sonora_velvet_horizon",
            sourceType = TrackSource.BUNDLED,
            lyrics = """
                [Instrumental Sanctuary — 68 BPM]
                Gentle twilight plucks over ocean mist harmonies.
                Crafted for evening unwinding and quiet reflection.
            """.trimIndent(),
            offlineReady = true,
            featured = true
        ),
        SonoraTrack(
            id = "sonora_deep_focus",
            title = "Deep Focus Sanctuary (Full Edition)",
            artist = "Aether Labs",
            album = "Obsidian Waves",
            genre = "Ambient Focus",
            durationMs = 180_000L,
            artworkUrl = "preset:deep_focus",
            audioUrl = "raw:sonora_deep_focus",
            sourceType = TrackSource.BUNDLED,
            lyrics = """
                [Instrumental Sanctuary — 60 BPM]
                Meditative D-minor harmonic swells and soft chimes.
                Designed to sustain flow state and calm clarity.
            """.trimIndent(),
            offlineReady = true,
            featured = true
        ),
        SonoraTrack(
            id = "sonora_afterglow_drive",
            title = "Afterglow Night Drive (Full Mix)",
            artist = "Nocturne Echo",
            album = "Neon Horizon",
            genre = "Chillwave",
            durationMs = 155_000L,
            artworkUrl = "preset:hero",
            audioUrl = "raw:sonora_afterglow_drive",
            sourceType = TrackSource.BUNDLED,
            lyrics = """
                [Instrumental Sanctuary — 80 BPM]
                Warm sub-bass pulse and shimmering late-night pads.
                Smooth cruising soundtrack for quiet highways.
            """.trimIndent(),
            offlineReady = true,
            featured = false
        ),
        SonoraTrack(
            id = "sonora_morning_mist",
            title = "Morning Mist Reverie (Full Version)",
            artist = "Solstice Garden",
            album = "First Light",
            genre = "Sleep & Calm",
            durationMs = 165_000L,
            artworkUrl = "preset:acoustic_breeze",
            audioUrl = "raw:sonora_morning_mist",
            sourceType = TrackSource.BUNDLED,
            lyrics = """
                [Instrumental Sanctuary — 66 BPM]
                Pentatonic kalimba chimes floating over velvet air.
                Ideal for gentle mornings, reading, and restorative rest.
            """.trimIndent(),
            offlineReady = true,
            featured = false
        )
    )

    val moodCategories: List<MoodCategory> = listOf(
        MoodCategory("lofi", "Lo-Fi & Rain", "Late-night study & chill", "lofi", 0xFF194B49, 0xFF0E232B),
        MoodCategory("ambient", "Deep Focus", "Pure flow & calm", "ambient", 0xFF28305E, 0xFF12172E),
        MoodCategory("acoustic", "Acoustic Breeze", "Warm strings & twilight", "acoustic", 0xFF4F3448, 0xFF1E1420),
        MoodCategory("electronic", "Night Drive", "Chillwave & synth glow", "electronic", 0xFF17455E, 0xFF0D2030),
        MoodCategory("rnb", "Velvet R&B", "Smooth midnight soul", "r&b", 0xFF542F3A, 0xFF211218),
        MoodCategory("pop", "Indie & Pop", "Fresh full-length tracks", "pop", 0xFF2E4A36, 0xFF132219),
        MoodCategory("hiphop", "Chill Beats", "Laid-back grooves", "hip hop", 0xFF4E3D26, 0xFF201910),
        MoodCategory("sleep", "Sleep & Rest", "Soft restorative drones", "sleep", 0xFF202A44, 0xFF0C121E)
    )
}
