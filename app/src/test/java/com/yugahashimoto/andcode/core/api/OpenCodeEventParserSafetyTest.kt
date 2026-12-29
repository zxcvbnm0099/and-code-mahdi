package com.yugahashimoto.andcode.core.api

import org.junit.Assert.assertTrue
import org.junit.Test

class OpenCodeEventParserSafetyTest {
    private val parser = OpenCodeEventParser()

    @Test
    fun `malformed events missing required fields degrade safely to Unknown without crashing`() {
        val payloads =
            listOf(
                """{"type":"message.updated","properties":{}}""",
                """{"type":"message.part.updated","properties":{}}""",
                """{"type":"message.part.delta","properties":{"sessionID":"s1"}}""",
                """{"type":"permission.asked","properties":{"id":"p1"}}""",
                """{"type":"permission.replied","properties":{}}""",
                """{"type":"question.asked","properties":{"questions":[{"question":"ok?"}]}}""",
                """{"type":"question.replied","properties":{"sessionID":"s1"}}""",
                """{"type":"session.idle","properties":{}}""",
                """{"type":"session.created","properties":{}}""",
                """{"type":"session.updated","properties":{}}""",
                """{"type":"session.status","properties":{"sessionID":"s1"}}""",
                """not-json-at-all""",
            )
        payloads.forEach { raw ->
            val parsed = parser.parse(raw)
            assertTrue("Expected Unknown for $raw but got $parsed", parsed is OpenCodeEvent.Unknown)
        }
    }
}
