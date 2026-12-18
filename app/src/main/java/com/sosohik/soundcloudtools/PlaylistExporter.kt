package com.sosohik.soundcloudtools

/**
 * Builds a plain-text / CSV listing of playlist tracks — metadata only, no audio.
 * Works for any playlist regardless of each track's download permission.
 */
object PlaylistExporter {

    fun toText(playlistTitle: String, tracks: List<ScTrack>): String {
        val sb = StringBuilder()
        sb.appendLine("Playlist: $playlistTitle")
        sb.appendLine("Tracks: ${tracks.size}")
        sb.appendLine("-".repeat(60))
        tracks.forEachIndexed { index, t ->
            val duration = formatDuration(t.durationMs)
            sb.appendLine("${index + 1}. ${t.artist} - ${t.title} [$duration]")
            sb.appendLine("   ${t.permalinkUrl}")
            sb.appendLine(if (t.downloadable) "   download: allowed by artist" else "   download: not allowed by artist")
        }
        return sb.toString()
    }

    fun toCsv(tracks: List<ScTrack>): String {
        val sb = StringBuilder()
        sb.appendLine("title,artist,url,duration_ms,downloadable")
        tracks.forEach { t ->
            sb.appendLine("\"${t.title.replace("\"", "'")}\",\"${t.artist.replace("\"", "'")}\",${t.permalinkUrl},${t.durationMs},${t.downloadable}")
        }
        return sb.toString()
    }

    private fun formatDuration(ms: Long): String {
        val totalSeconds = ms / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "%d:%02d".format(minutes, seconds)
    }
}
