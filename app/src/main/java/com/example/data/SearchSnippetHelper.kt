package com.example.data

fun buildSearchSnippet(rawText: String, queryLower: String, maxLen: Int = 92): String {
    val flat = rawText.replace(Regex("\\s+"), " ").trim()
    if (flat.length <= maxLen) return flat
    val idx = flat.lowercase().indexOf(queryLower)
    if (idx < 0) return flat.take(maxLen).trimEnd() + "…"
    val start = (idx - 26).coerceAtLeast(0)
    val end = (start + maxLen).coerceAtMost(flat.length)
    val prefix = if (start > 0) "…" else ""
    val suffix = if (end < flat.length) "…" else ""
    return prefix + flat.substring(start, end).trim() + suffix
}
