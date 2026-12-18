package com.sosohik.soundcloudtools

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Track metadata as returned by the official SoundCloud API.
 * `downloadable` + `downloadUrl` are only populated when the artist has
 * explicitly enabled downloads for that track — this app never bypasses that flag.
 */
data class ScTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val permalinkUrl: String,
    val durationMs: Long,
    val downloadable: Boolean,
    val downloadUrl: String?
)

class SoundCloudApiException(message: String) : Exception(message)

class SoundCloudApi(private val clientId: String) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    /** Resolves any soundcloud.com URL (playlist, album, or single track) to its API JSON. */
    fun resolve(url: String): JSONObject {
        if (clientId.isBlank()) {
            throw SoundCloudApiException(
                "SOUNDCLOUD_CLIENT_ID не налаштовано. Додай local.properties (див. README)."
            )
        }
        val apiUrl = "https://api.soundcloud.com/resolve" +
            "?url=" + java.net.URLEncoder.encode(url, "UTF-8") +
            "&client_id=" + clientId

        val request = Request.Builder().url(apiUrl).build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw SoundCloudApiException("SoundCloud API error ${response.code}: $body")
            }
            return JSONObject(body)
        }
    }

    /** Extracts the track list from a resolved playlist/album JSON, or wraps a single track. */
    fun extractTracks(resolved: JSONObject): List<ScTrack> {
        val kind = resolved.optString("kind")
        val rawTracks: JSONArray = when (kind) {
            "playlist" -> resolved.optJSONArray("tracks") ?: JSONArray()
            "track" -> JSONArray().put(resolved)
            else -> resolved.optJSONArray("tracks") ?: JSONArray()
        }

        val tracks = mutableListOf<ScTrack>()
        for (i in 0 until rawTracks.length()) {
            val t = rawTracks.getJSONObject(i)
            val userObj = t.optJSONObject("user")
            tracks.add(
                ScTrack(
                    id = t.optLong("id"),
                    title = t.optString("title", "Unknown title"),
                    artist = userObj?.optString("username") ?: "Unknown artist",
                    permalinkUrl = t.optString("permalink_url", ""),
                    durationMs = t.optLong("duration", 0L),
                    downloadable = t.optBoolean("downloadable", false),
                    downloadUrl = t.optString("download_url", null).takeIf { !it.isNullOrBlank() }
                )
            )
        }
        return tracks
    }

    /** Downloads the raw audio bytes for a track. Caller must have already checked `downloadable`. */
    fun downloadTrackBytes(track: ScTrack): ByteArray {
        val url = track.downloadUrl + "?client_id=" + clientId
        val request = Request.Builder().url(url).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw SoundCloudApiException("Download failed for '${track.title}': HTTP ${response.code}")
            }
            return response.body?.bytes() ?: ByteArray(0)
        }
    }
}
