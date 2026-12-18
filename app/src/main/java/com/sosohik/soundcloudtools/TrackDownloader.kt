package com.sosohik.soundcloudtools

/**
 * Downloads ONLY tracks the artist has explicitly marked as downloadable via the
 * official SoundCloud API (`downloadable == true` and a valid `downloadUrl`).
 * Everything else is reported as skipped, never force-downloaded.
 */
object TrackDownloader {

    data class DownloadResult(
        val track: ScTrack,
        val bytes: ByteArray?,
        val skippedReason: String?
    )

    fun downloadAllowed(api: SoundCloudApi, tracks: List<ScTrack>, onProgress: (String) -> Unit = {}): List<DownloadResult> {
        return tracks.map { track ->
            if (!track.downloadable || track.downloadUrl.isNullOrBlank()) {
                onProgress("Пропущено (не дозволено автором): ${track.artist} - ${track.title}")
                DownloadResult(track, null, "Завантаження не дозволено автором")
            } else {
                try {
                    onProgress("Завантажую: ${track.artist} - ${track.title}")
                    val bytes = api.downloadTrackBytes(track)
                    DownloadResult(track, bytes, null)
                } catch (e: Exception) {
                    onProgress("Помилка: ${track.title} — ${e.message}")
                    DownloadResult(track, null, e.message ?: "Unknown error")
                }
            }
        }
    }
}
