package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.example.data.ChatMessageUi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ChatExportFormatter {

    fun formatConversationAsMarkdown(
        title: String,
        messages: List<ChatMessageUi>
    ): String {
        val headerDate = SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault()).format(Date())
        val sb = StringBuilder()
        sb.append("# ").append(title.ifBlank { "SuperAI Chat" }).append("\n")
        sb.append("_Exported from SuperAI on ").append(headerDate).append("_\n\n")

        messages.filter { it.text.isNotBlank() && it.error == null }.forEach { msg ->
            val speaker = if (msg.role == "user") "**You**" else "**SuperAI**"
            val time = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(msg.timestampMillis))
            sb.append(speaker).append(" · ").append(time).append("\n")
            if (!msg.attachedDocName.isNullOrBlank()) {
                sb.append("📄 _Attached: ").append(msg.attachedDocName).append("_\n")
            }
            sb.append(msg.text.trim()).append("\n\n---\n\n")
        }
        return sb.toString().trim()
    }

    fun copyToClipboard(context: Context, text: String, label: String = "SuperAI Reply"): Boolean {
        return try {
            val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return false
            manager.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        } catch (_: Exception) {
            false
        }
    }
}
