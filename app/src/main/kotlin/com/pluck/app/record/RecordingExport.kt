package com.pluck.app.record

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import com.pluck.app.R
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Exporting a recording out of app-private storage: zip the session folder,
 * then either share it (Android share sheet) or save it to the public
 * Downloads folder. Shared so both Setup and the end-of-session Summary use it.
 */
object RecordingExport {

    /** The newest `session_*` folder, or null if nothing has been recorded. */
    fun latestSession(context: Context): File? =
        context.getExternalFilesDir("recordings")
            ?.listFiles { f -> f.isDirectory && f.name.startsWith("session_") }
            ?.maxByOrNull { it.name }

    /** Zip [dir] into the cache; returns the zip file (throws on I/O error). */
    fun zipTo(context: Context, dir: File): File {
        val shares = File(context.cacheDir, "shares").apply { mkdirs() }
        val out = File(shares, "${dir.name}.zip")
        zipDirectory(dir, out)
        return out
    }

    /** Hand [zip] to the Android share sheet via a FileProvider content URI. */
    fun share(context: Context, zip: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", zip)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(send, context.getString(R.string.export_share_title))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /**
     * Copy [zip] into public Downloads/Pluck via MediaStore (no permission on
     * Android 10+). Returns false if unsupported (pre-10) or on failure.
     */
    fun saveToDownloads(context: Context, zip: File): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, zip.name)
            put(MediaStore.Downloads.MIME_TYPE, "application/zip")
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Pluck")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
        return try {
            resolver.openOutputStream(uri)?.use { out ->
                zip.inputStream().use { it.copyTo(out) }
            } ?: return false
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            false
        }
    }
}

/**
 * Ask whether to share or save [dir], then zip off the main thread and do it.
 * Shows progress and the outcome as snackbars on the activity's content view.
 */
fun AppCompatActivity.exportRecording(dir: File) {
    val root = findViewById<View>(android.R.id.content)
    AlertDialog.Builder(this)
        .setTitle(R.string.export_share_title)
        .setItems(
            arrayOf(
                getString(R.string.export_share_option),
                getString(R.string.export_save_option),
            ),
        ) { _, which ->
            Snackbar.make(root, R.string.export_preparing, Snackbar.LENGTH_SHORT).show()
            lifecycleScope.launch {
                val zip = withContext(Dispatchers.IO) {
                    runCatching { RecordingExport.zipTo(this@exportRecording, dir) }.getOrNull()
                }
                if (zip == null) {
                    Snackbar.make(root, R.string.export_failed, Snackbar.LENGTH_SHORT).show()
                    return@launch
                }
                when (which) {
                    0 -> RecordingExport.share(this@exportRecording, zip)
                    else -> {
                        val ok = withContext(Dispatchers.IO) {
                            RecordingExport.saveToDownloads(this@exportRecording, zip)
                        }
                        val msg = if (ok) R.string.export_saved else R.string.export_save_unsupported
                        Snackbar.make(root, msg, Snackbar.LENGTH_LONG).show()
                    }
                }
            }
        }
        .show()
}
