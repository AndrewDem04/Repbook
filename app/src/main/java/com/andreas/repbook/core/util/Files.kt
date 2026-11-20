package com.andreas.repbook.core.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

/** Reading picked files, writing files, sharing and copying text. */
object Files {

    /** Largest file the app reads: 500 KB, like the web app. */
    const val MAX_FILE_BYTES = 500_000L

    sealed interface ReadResult {
        data class Text(val text: String) : ReadResult
        data object TooBig : ReadResult
        data object Unreadable : ReadResult
    }

    /** Reads a text file the user picked with the system file picker. */
    fun readText(context: Context, uri: Uri): ReadResult = try {
        val size = context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else null
        }
        if (size != null && size > MAX_FILE_BYTES) {
            ReadResult.TooBig
        } else {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            when {
                bytes == null -> ReadResult.Unreadable
                bytes.size > MAX_FILE_BYTES -> ReadResult.TooBig
                else -> ReadResult.Text(bytes.decodeToString())
            }
        }
    } catch (e: IOException) {
        ReadResult.Unreadable
    } catch (e: SecurityException) {
        ReadResult.Unreadable
    }

    /** Writes text to a file the user created with the system "save as" dialog. */
    fun writeText(context: Context, uri: Uri, text: String): Boolean = try {
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) } != null
    } catch (e: IOException) {
        false
    } catch (e: SecurityException) {
        false
    }

    /** Opens the Android share sheet with [text] as a .json file attachment. */
    fun shareJson(context: Context, fileName: String, text: String) {
        val folder = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(folder, fileName).apply { writeText(text) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, null))
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, text))
    }

    /** A safe file name from a program name: "3-Day Aesthetic Split" → "3-Day Aesthetic Split.json". */
    fun jsonFileName(name: String): String =
        name.replace(Regex("[^\\p{L}\\p{N} ._-]"), "").trim().ifEmpty { "program" } + ".json"
}
