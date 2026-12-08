package com.yourfriendy.analyser.chat

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

/** A chat file handed to the app by the share sheet; AppRoot consumes and clears it. */
object SharedChat {
    var uri by mutableStateOf<Uri?>(null)
}

/** Reads a WhatsApp export (.txt, or the .zip WhatsApp makes when media is included) from a content Uri. */
object ChatImport {
    private const val MAX_BYTES = 64L * 1024 * 1024

    fun load(context: Context, uri: Uri): ParsedChat {
        val name = displayName(context, uri)
        val input = context.contentResolver.openInputStream(uri) ?: error("Cannot open file")
        val text = input.use { readText(BufferedInputStream(it)) }
        return ChatParser.parse(text, titleFrom(name))
    }

    private fun readText(s: BufferedInputStream): String {
        s.mark(4)
        val b0 = s.read(); val b1 = s.read()
        s.reset()
        val bytes = if (b0 == 'P'.code && b1 == 'K'.code) readZipChat(s) else readLimited(s)
        return String(bytes, Charsets.UTF_8)
    }

    private fun readZipChat(s: InputStream): ByteArray {
        ZipInputStream(s).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                val n = e.name.lowercase()
                if (!e.isDirectory && n.endsWith(".txt") && !n.startsWith("__macosx")) return readLimited(z)
            }
        }
        error("No chat text file found inside the zip")
    }

    private fun readLimited(s: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val n = s.read(buf)
            if (n < 0) break
            total += n
            if (total > MAX_BYTES) error("File too large")
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun displayName(context: Context, uri: Uri): String {
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) return c.getString(0) ?: ""
            }
        } catch (_: Exception) { }
        return uri.lastPathSegment ?: ""
    }

    fun titleFrom(fileName: String): String {
        val base = fileName.substringBeforeLast('.', fileName)
            .replace(Regex("^WhatsApp Chat( with| -)?\\s*", RegexOption.IGNORE_CASE), "").trim()
        return base.ifEmpty { "WhatsApp chat" }
    }
}
