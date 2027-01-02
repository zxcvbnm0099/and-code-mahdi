package com.yugahashimoto.andcode.core.storage

import kotlin.io.path.createTempDirectory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalArtifactStoreTest {
    @Test
    fun `creates patches documents and saves sanitized code files`() {
        val dir = createTempDirectory("mahdi-store-").toFile()
        try {
            val store = LocalArtifactStore(dir)
            val doc = store.createDocument("Notes", "hello world")
            val patched = store.patchDocument(doc.id, listOf(TextPatch("world", "blood")))
            assertEquals("hello blood", patched?.markdown)
            assertEquals(2, patched?.version)

            val saved = store.saveCodeFile("my/demo:file", "blood", "pub fn main() -> u8 { 0 }")
            assertTrue(saved.isFile)
            assertTrue(saved.name.endsWith(".blood"))
            assertEquals("pub fn main() -> u8 { 0 }", saved.readText())
        } finally {
            dir.deleteRecursively()
        }
    }
}
