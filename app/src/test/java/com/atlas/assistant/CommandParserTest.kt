package com.atlas.assistant

import org.junit.Test
import org.junit.Assert.*

class CommandParserTest {

    @Test
    fun turkishNormalization() {

        assertEquals(
            "torch_on",
            CommandParser.parse("Hey Atlas, el fenerini aç!")
        )

        assertEquals(
            "battery",
            CommandParser.parse("Şarjım kaç?")
        )

        assertEquals(
            "time",
            CommandParser.parse("Atlas saat kaç?")
        )

        assertEquals(
            "dial:+905551234567",
            CommandParser.parse("Ara +90 555 123 4567")
        )
    }

    @Test
    fun arbitraryCommandsDoNotExecute() {

        assertNull(
            CommandParser.parse("feneri aç ve sonra bir mesaj gönder")
        )

        assertNull(
            CommandParser.parse("ara 123+456")
        )

        assertNull(
            CommandParser.parse("bana bir hikaye anlat")
        )

        assertNull(
            CommandParser.parse("feneri açma")
        )
    }
}
