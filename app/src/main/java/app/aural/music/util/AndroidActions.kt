package app.aural.music.util

import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import app.aural.music.model.Song
import java.io.File

object AndroidActions {

    fun shareSongs(context: Context, songs: List<Song>): Result<Unit> = runCatching {
        if (songs.isEmpty()) error("No songs selected to share.")
        val uris = ArrayList<Uri>()
        for (song in songs) {
            val file = File(song.filePath)
            val uri = if (file.exists() && file.canRead()) {
                runCatching {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }.getOrElse { Uri.parse(song.contentUri) }
            } else {
                Uri.parse(song.contentUri)
            }
            uris.add(uri)
        }

        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = songs.first().mimeType.ifBlank { "audio/*" }
                putExtra(Intent.EXTRA_STREAM, uris.first())
                putExtra(Intent.EXTRA_SUBJECT, "${songs.first().artist} - ${songs.first().title}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "audio/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        val chooser = Intent.createChooser(intent, "Share audio").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    /**
     * Returns true if ringtone was set; false if WRITE_SETTINGS permission was requested via system screen.
     */
    fun setAsRingtone(context: Context, song: Song, type: Int = RingtoneManager.TYPE_RINGTONE): Result<String> = runCatching {
        if (!Settings.System.canWrite(context)) {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return@runCatching "Enable 'Modify system settings' then tap Set as Ringtone again."
        }
        val uri = Uri.parse(song.contentUri)
        RingtoneManager.setActualDefaultRingtoneUri(context, type, uri)
        "Set \"${song.title}\" as ringtone."
    }

    fun openAppSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openUrl(context: Context, url: String): Result<Unit> = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
