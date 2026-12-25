package com.yugahashimoto.andcode.runtime.local

import com.yugahashimoto.andcode.core.diagnostics.StallDiagnosis
import com.yugahashimoto.andcode.core.diagnostics.StallReason
import com.yugahashimoto.andcode.core.diagnostics.supportingDetail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class StallRecoveryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun `composeAgentContext bounds oversized custom prompts inline while pointing to full file`() {
        val base = "# Base context".toByteArray(Charsets.UTF_8)
        val hugePrompt = "Rule line with guidance.\n".repeat(2500)
        val composed = composeAgentContext(base, hugePrompt).toString(Charsets.UTF_8)

        assertTrue(composed.contains("## User instructions"))
        assertTrue(composed.contains(CUSTOM_PROMPT_GUEST_PATH))
        assertTrue(composed.toByteArray(Charsets.UTF_8).size < hugePrompt.toByteArray(Charsets.UTF_8).size)
    }

    @Test
    fun `localRuntimeEnvironment exports TLS cert paths for Alpine PRoot`() {
        val env = localRuntimeEnvironment(suiteEnvironment = emptyMap(), prootTmp = File("/tmp/proot"))
        assertEquals("/etc/ssl/certs/ca-certificates.crt", env["SSL_CERT_FILE"])
        assertEquals("/etc/ssl/certs", env["SSL_CERT_DIR"])
    }

    @Test
    fun `extractStallLogHint strips ANSI codes and selects latest error line`() {
        val log = temporaryFolder.newFile("opencode-local.log")
        log.writeText(
            """
            info starting server
            debug loading config
            ${"\u001B[31m"}ERROR fetch failed: Temporary failure resolving 'opencode.ai'${"\u001B[0m"}
            info waiting
            """.trimIndent(),
        )

        val hint = extractStallLogHint(log)
        assertEquals("ERROR fetch failed: Temporary failure resolving 'opencode.ai'", hint)
    }

    @Test
    fun `extractStallLogHint returns null when log has no error keywords`() {
        val log = temporaryFolder.newFile("clean.log")
        log.writeText("info started ok\ninfo connected\n")

        assertNull(extractStallLogHint(log))
    }

    @Test
    fun `supportingDetail exposes non-blank diagnostic detail for NO_OUTPUT`() {
        val withHint = StallDiagnosis(reason = StallReason.NO_OUTPUT, detail = "HTTP 429 rate limit exceeded")
        val withoutHint = StallDiagnosis(reason = StallReason.NO_OUTPUT, detail = null)

        assertEquals("HTTP 429 rate limit exceeded", withHint.supportingDetail())
        assertNull(withoutHint.supportingDetail())
    }
}
