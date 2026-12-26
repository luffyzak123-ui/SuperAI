package com.example.util

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.data.DocumentAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

private const val DOC_TAG = "DocumentReader"
private const val MAX_PDF_BYTES = 6 * 1024 * 1024 // 6 MB safe inline multimodal cap
private const val MAX_TEXT_BYTES = 512 * 1024
private const val MAX_TEXT_CHARS = 40_000

object DocumentReader {

    suspend fun loadDocument(
        context: Context,
        uri: Uri
    ): Result<DocumentAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri).orEmpty().ifBlank { "application/octet-stream" }
            val displayName = resolveDisplayName(context, uri).ifBlank { "Document" }
            val isPdf = mimeType.contains("pdf", ignoreCase = true) ||
                displayName.endsWith(".pdf", ignoreCase = true)

            if (isPdf) {
                val bytes = resolver.openInputStream(uri)?.use { input ->
                    readBoundedBytes(input, MAX_PDF_BYTES)
                } ?: throw IllegalStateException("Couldn't open that PDF file.")

                if (bytes.isEmpty()) {
                    throw IllegalStateException("That PDF looks empty.")
                }

                val pageCount = runCatching {
                    resolver.openFileDescriptor(uri, "r")?.use { pfd ->
                        PdfRenderer(pfd).use { renderer -> renderer.pageCount }
                    } ?: 0
                }.getOrDefault(0)

                DocumentAttachment(
                    id = UUID.randomUUID().toString(),
                    displayName = displayName,
                    mimeType = "application/pdf",
                    rawBytes = bytes,
                    extractedText = null,
                    pageCount = pageCount,
                    sizeBytes = bytes.size.toLong()
                )
            } else {
                val bytes = resolver.openInputStream(uri)?.use { input ->
                    readBoundedBytes(input, MAX_TEXT_BYTES)
                } ?: throw IllegalStateException("Couldn't read that file.")

                val text = bytes.toString(Charsets.UTF_8).trim().take(MAX_TEXT_CHARS)
                if (text.isBlank()) {
                    throw IllegalStateException("That note file appears to be empty.")
                }

                DocumentAttachment(
                    id = UUID.randomUUID().toString(),
                    displayName = displayName,
                    mimeType = if (mimeType == "application/octet-stream") "text/plain" else mimeType,
                    rawBytes = null,
                    extractedText = text,
                    pageCount = 0,
                    sizeBytes = bytes.size.toLong()
                )
            }
        }.onFailure { Log.w(DOC_TAG, "Document load failed: ${it.message}") }
    }

    private fun readBoundedBytes(input: java.io.InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalStateException("File is too large (max ${maxBytes / (1024 * 1024)} MB for PDFs).")
            }
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx).orEmpty() else ""
                } else ""
            }.orEmpty()
        }.getOrDefault("")
    }
}
