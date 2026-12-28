package com.atlas.assistant
import org.junit.Assert.*
import org.junit.Test

class LocalPromptTest {
    @Test fun memoryOffExcludesEarlierMessages() {
        val messages = listOf(Message("user", "GIZLI_ESKI"), Message("assistant", "eski yanıt"), Message("user", "Son soru"))
        val prompt = LocalPrompt.build(Config(remember = false), messages)
        assertFalse(prompt.contains("GIZLI_ESKI"))
        assertTrue(prompt.contains("Son soru"))
    }
    @Test fun historyOnUsesRecentBoundedContext() {
        val messages = (1..8).map { Message("user", "gecmis-$it") } + Message("user", "yeni")
        val prompt = LocalPrompt.build(Config(), messages)
        assertFalse(prompt.contains("gecmis-1"))
        assertTrue(prompt.contains("gecmis-8"))
        assertTrue(prompt.endsWith("/no_think"))
    }
    @Test fun hiddenThinkingNotSpoken() {
        assertEquals("Merhaba", LocalPrompt.clean("<think>ara düşünce</think>Merhaba"))
        assertEquals("", LocalPrompt.clean("<think>tamamlanmamış"))
    }
}
