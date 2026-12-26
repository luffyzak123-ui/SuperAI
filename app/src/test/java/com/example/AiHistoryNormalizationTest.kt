package com.example

import com.example.data.AiService
import com.example.data.ChatMessageUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiHistoryNormalizationTest {

    @Test
    fun dropsLeadingModelAndBlankOrErroredMessages() {
        val raw = listOf(
            ChatMessageUi(id = "1", role = "assistant", text = "Welcome!"),
            ChatMessageUi(id = "2", role = "user", text = "   "),
            ChatMessageUi(id = "3", role = "user", text = "Hi"),
            ChatMessageUi(id = "4", role = "assistant", text = "Failed", error = "Network"),
            ChatMessageUi(id = "5", role = "assistant", text = "Hey there!")
        )
        val result = AiService.normalizeGeminiHistory(raw)
        assertEquals(listOf("user" to "Hi", "model" to "Hey there!"), result)
    }

    @Test
    fun mergesConsecutiveSameRoleAndTrimsTrailingUser() {
        val raw = listOf(
            ChatMessageUi(id = "1", role = "user", text = "Part 1"),
            ChatMessageUi(id = "2", role = "user", text = "Part 2"),
            ChatMessageUi(id = "3", role = "assistant", text = "Got it"),
            ChatMessageUi(id = "4", role = "user", text = "Dangling user msg")
        )
        val result = AiService.normalizeGeminiHistory(raw)
        assertEquals(listOf("user" to "Part 1\n\nPart 2", "model" to "Got it"), result)
    }

    @Test
    fun slicingRetainsUserAsFirstTurn() {
        val raw = (1..20).map { i ->
            ChatMessageUi(
                id = "$i",
                role = if (i % 2 == 1) "user" else "assistant",
                text = "msg $i"
            )
        }
        val result = AiService.normalizeGeminiHistory(raw, maxTurns = 5)
        assertTrue(result.isNotEmpty())
        assertEquals("user", result.first().first)
        assertEquals("model", result.last().first)
        assertEquals(4, result.size)
    }
}
