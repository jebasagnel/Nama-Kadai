package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

object ExportFileUtils {
    private const val EXPORTS_DIR_NAME = "exports"
    private const val STALE_EXPORT_MAX_AGE_MS = 24L * 60L * 60L * 1000L
    const val DEFAULT_MAX_IMPORT_BYTES = 15 * 1024 * 1024

    fun sanitizeFileSegment(raw: String, fallback: String = "kadaiorder", maxLength: Int = 36): String {
        val cleaned = raw
            .trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(maxLength)
        return cleaned.ifBlank { fallback }
    }

    fun writeExportFileToCache(context: Context, fileName: String, content: String): Uri {
        val safeName = File(fileName).name.ifBlank { "export.txt" }
        val exportsDir = File(context.cacheDir, EXPORTS_DIR_NAME)
        if (!exportsDir.exists()) {
            exportsDir.mkdirs()
        }
        cleanupStaleExports(exportsDir)
        val outFile = File(exportsDir, safeName)
        val tmpFile = File(exportsDir, "$safeName.tmp")
        tmpFile.writeText(content, Charsets.UTF_8)
        if (outFile.exists() && !tmpFile.renameTo(outFile)) {
            outFile.writeText(content, Charsets.UTF_8)
            tmpFile.delete()
        } else if (!outFile.exists() && !tmpFile.renameTo(outFile)) {
            outFile.writeText(content, Charsets.UTF_8)
            tmpFile.delete()
        }
        val authority = "${context.packageName}.fileprovider"
        return FileProvider.getUriForFile(context, authority, outFile)
    }

    fun shareExportFile(
        context: Context,
        uri: Uri,
        mimeType: String,
        subject: String,
        chooserTitle: String
    ): Result<Unit> = runCatching {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(subject, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }

    fun sharePlainText(
        context: Context,
        text: String,
        subject: String,
        chooserTitle: String
    ): Result<Unit> = runCatching {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
    }

    fun writeTextToUri(context: Context, uri: Uri, content: String): Result<Unit> = runCatching {
        val stream = context.contentResolver.openOutputStream(uri, "wt")
            ?: context.contentResolver.openOutputStream(uri)
            ?: throw IOException("Unable to open destination file.")
        stream.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
            out.flush()
        }
    }

    fun readTextFromUri(
        context: Context,
        uri: Uri,
        maxBytes: Int = DEFAULT_MAX_IMPORT_BYTES
    ): Result<String> = runCatching {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open selected file.")
        stream.use { input ->
            val buffer = ByteArray(16 * 1024)
            val output = ByteArrayOutputStream()
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                if (total > maxBytes) {
                    throw IllegalArgumentException("Backup file is too large (limit ${maxBytes / (1024 * 1024)} MB).")
                }
                output.write(buffer, 0, read)
            }
            val raw = output.toString(Charsets.UTF_8.name())
            if (raw.startsWith('\uFEFF')) raw.substring(1) else raw
        }
    }

    private fun cleanupStaleExports(exportsDir: File) {
        val cutoff = System.currentTimeMillis() - STALE_EXPORT_MAX_AGE_MS
        exportsDir.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) {
                runCatching { file.delete() }
            }
        }
    }
}
