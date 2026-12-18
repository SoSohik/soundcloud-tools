package com.sosohik.soundcloudtools

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SoundCloudToolsScreen()
                }
            }
        }
    }
}

@Composable
fun SoundCloudToolsScreen() {
    var playlistUrl by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Встав посилання на плейлист SoundCloud і обери дію.") }
    var lastZipPath by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    fun appendStatus(line: String) {
        status += "\n" + line
    }

    fun runExportList() {
        status = "Отримую список треків..."
        lastZipPath = null
        scope.launch {
            try {
                val api = SoundCloudApi(BuildConfig.SOUNDCLOUD_CLIENT_ID)
                val (title, tracks) = withContext(Dispatchers.IO) {
                    val resolved = api.resolve(playlistUrl)
                    resolved.optString("title", "playlist") to api.extractTracks(resolved)
                }
                val listText = PlaylistExporter.toText(title, tracks)
                val outFile = File(context.getExternalFilesDir(null), "soundcloud_list_export.zip")
                withContext(Dispatchers.IO) {
                    ZipUtils.buildZip(outFile, "playlist.txt", listText, emptyList())
                }
                lastZipPath = outFile.absolutePath
                status = "Готово! Знайдено ${tracks.size} треків.\nZIP зі списком: ${outFile.absolutePath}"
            } catch (e: Exception) {
                status = "Помилка: ${e.message}"
            }
        }
    }

    fun runDownloadAllowed() {
        status = "Отримую список треків..."
        lastZipPath = null
        scope.launch {
            try {
                val api = SoundCloudApi(BuildConfig.SOUNDCLOUD_CLIENT_ID)
                val (title, tracks) = withContext(Dispatchers.IO) {
                    val resolved = api.resolve(playlistUrl)
                    resolved.optString("title", "playlist") to api.extractTracks(resolved)
                }
                status = "Знайдено ${tracks.size} треків. Перевіряю дозволи на завантаження..."

                val results = withContext(Dispatchers.IO) {
                    TrackDownloader.downloadAllowed(api, tracks) { line -> appendStatus(line) }
                }

                val listText = PlaylistExporter.toText(title, tracks)
                val audioEntries = results.mapNotNull { r ->
                    r.bytes?.let { bytes ->
                        val fileName = ZipUtils.sanitizeFileName("${r.track.artist} - ${r.track.title}") + ".mp3"
                        fileName to bytes
                    }
                }

                val outFile = File(context.getExternalFilesDir(null), "soundcloud_export.zip")
                withContext(Dispatchers.IO) {
                    ZipUtils.buildZip(outFile, "playlist.txt", listText, audioEntries)
                }

                lastZipPath = outFile.absolutePath
                val downloaded = audioEntries.size
                val skipped = results.size - downloaded
                status = "Готово! Завантажено $downloaded з ${results.size} треків " +
                    "(дозволено автором). Пропущено: $skipped.\nZIP: ${outFile.absolutePath}"
            } catch (e: Exception) {
                status = "Помилка: ${e.message}"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("SoundCloud Tools", style = MaterialTheme.typography.headlineSmall)
        Text("Лише офіційний API. Завантажуються тільки треки, де автор сам дозволив download.")

        OutlinedTextField(
            value = playlistUrl,
            onValueChange = { playlistUrl = it },
            label = { Text("Посилання на плейлист SoundCloud") },
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { runExportList() }, enabled = playlistUrl.isNotBlank()) {
                Text("Export list")
            }
            Button(onClick = { runDownloadAllowed() }, enabled = playlistUrl.isNotBlank()) {
                Text("Download allowed + ZIP")
            }
        }

        Divider()
        Text(status)
    }
}
