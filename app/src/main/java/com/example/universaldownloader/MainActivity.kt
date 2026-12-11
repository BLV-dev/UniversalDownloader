package com.example.universaldownloader

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sharedUrl = if (intent?.action == Intent.ACTION_SEND) {
            intent.getStringExtra(Intent.EXTRA_TEXT) ?: ""
        } else ""

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    DownloaderScreen(initialUrl = sharedUrl)
                }
            }
        }
    }
}

@Composable
fun DownloaderScreen(initialUrl: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var url by remember { mutableStateOf(initialUrl) }
    var selectedMode by remember { mutableStateOf("Video (MP4)") }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("Ready") }
    var isBusy by remember { mutableStateOf(false) }

    val modes = listOf("Video (MP4)", "Audio (MP3)", "Direct File (APK/ZIP/ISO)")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Universal Downloader", style = MaterialTheme.typography.headlineMedium)

        OutlinedTextField(
            value = url,
            onValueChange = {
                url = it
                if (DownloadHelper.isDirectFile(it)) {
                    selectedMode = "Direct File (APK/ZIP/ISO)"
                }
            },
            label = { Text("Paste URL") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            modes.forEach { mode ->
                FilterChip(
                    selected = selectedMode == mode,
                    onClick = { selectedMode = mode },
                    label = { Text(mode.substringBefore(" ")) }
                )
            }
        }

        Button(
            onClick = {
                if (url.isBlank()) return@Button
                if (selectedMode.startsWith("Direct")) {
                    DownloadHelper.downloadDirectFile(context, url.trim())
                    statusText = "Started in Android Download Manager"
                } else {
                    isBusy = true
                    statusText = "Starting..."
                    scope.launch {
                        try {
                            DownloadHelper.downloadMedia(
                                url = url.trim(),
                                audioOnly = selectedMode.startsWith("Audio")
                            ) { prog, line ->
                                if (prog >= 0f) progress = prog / 100f
                                statusText = line
                            }
                            statusText = "Saved to Downloads!"
                        } catch (e: Exception) {
                            statusText = "Error: ${e.localizedMessage}"
                        } finally {
                            isBusy = false
                        }
                    }
                }
            },
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isBusy) "Working..." else "Download")
        }

        OutlinedButton(
            onClick = {
                isBusy = true
                statusText = "Updating yt-dlp core..."
                scope.launch {
                    try {
                        val status = withContext(Dispatchers.IO) {
                            YoutubeDL.getInstance().updateYoutubeDL(context)
                        }
                        statusText = "Update status: $status"
                    } catch (e: Exception) {
                        statusText = "Update failed: ${e.localizedMessage}"
                    } finally {
                        isBusy = false
                    }
                }
            },
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Update yt-dlp Engine")
        }

        if (isBusy) {
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        }

        Text(statusText, style = MaterialTheme.typography.bodySmall)
    }
}
