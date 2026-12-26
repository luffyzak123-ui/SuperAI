package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object ShareUtils {

    fun shareText(context: Context, text: String, targetPackage: String? = null) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            if (targetPackage != null) {
                `package` = targetPackage
            }
        }
        try {
            if (targetPackage != null) {
                context.startActivity(sendIntent)
            } else {
                context.startActivity(Intent.createChooser(sendIntent, "Share via"))
            }
        } catch (_: Exception) {
            // Fallback to general share sheet if specific app isn't installed
            try {
                val fallback = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                context.startActivity(Intent.createChooser(fallback, "Share via"))
            } catch (_: Exception) {
            }
        }
    }

    fun shareBitmap(
        context: Context,
        bitmap: Bitmap,
        caption: String? = null,
        targetPackage: String? = null
    ): Boolean {
        return try {
            val cacheDir = File(context.cacheDir, "edits").apply { mkdirs() }
            val outFile = File(cacheDir, "superai_edit_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, stream)
            }
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                if (!caption.isNullOrBlank()) {
                    putExtra(Intent.EXTRA_TEXT, caption)
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (targetPackage != null) `package` = targetPackage
            }
            try {
                if (targetPackage != null) context.startActivity(intent)
                else context.startActivity(Intent.createChooser(intent, "Share photo"))
            } catch (_: Exception) {
                val chooser = Intent(Intent.ACTION_SEND).apply {
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    if (!caption.isNullOrBlank()) putExtra(Intent.EXTRA_TEXT, caption)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(chooser, "Share photo"))
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openSocialProfile(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
            // No browser/app installed
        }
    }
}
