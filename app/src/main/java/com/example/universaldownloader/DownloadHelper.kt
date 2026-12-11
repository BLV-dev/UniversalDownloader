package com.example.universaldownloader

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.webkit.URLUtil
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object DownloadHelper {
    fun isDirectFile(url: String): Boolean {
        val cleanUrl = url.substringBefore("?").lowercase()
        val extensions = listOf(".apk", ".zip", ".iso", ".rar", ".7z", ".tar", ".gz", ".pdf", ".exe", ".dmg", ".deb")
        return extensions.any { cleanUrl.endsWith(it) }
    }

    fun downloadDirectFile(context: Context, url: String) {
        val fileName = URLUtil.guessFileName(url, null, null)
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle(fileName)
            .setDescription("Downloading file...")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            .setAllowedOverMetered(true)

        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.enqueue(request)
    }

    suspend fun downloadMedia(
        url: String,
        audioOnly: Boolean,
        onProgress: (Float, String) -> Unit
    ) = withContext(Dispatchers.IO) {
        val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val request = YoutubeDLRequest(url).apply {
            addOption("-o", File(downloadDir, "%(title)s.%(ext)s").absolutePath)
            addOption("--no-mtime")
            if (audioOnly) {
                addOption("-x")
                addOption("--audio-format", "mp3")
            } else {
                addOption("-f", "bv*+ba/b")
                addOption("--merge-output-format", "mp4")
            }
        }
        YoutubeDL.getInstance().execute(request) { progress, _, line ->
            onProgress(progress, line)
        }
    }
}
