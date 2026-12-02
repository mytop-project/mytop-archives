package dev.droidtop.shared.archives

import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ArchivePathGuardTest {
    private fun temp(): File = Files.createTempDirectory("archive-guard").toFile().canonicalFile

    @Test fun rootedNamesAreUnsafe() {
        for (p in listOf("/etc/passwd", "\\win", "C:evil", "c:\\x", "  /x")) assertTrue(ArchivePathGuard.isUnsafe(p), p)
        for (p in listOf("a/b", "a\\b", "..", "x:", "ab:c")) assertFalse(ArchivePathGuard.isUnsafe(p), p)
    }

    @Test fun normalizeReadsBackslashAndDropsDots() {
        assertEquals("a/b/c", ArchivePathGuard.normalize("a\\b/./c"))
        assertEquals("a/b", ArchivePathGuard.normalize("/a//b/"))
        assertEquals("", ArchivePathGuard.normalize("./"))
    }

    @Test fun resolveKeepsNamesInside() {
        val d = temp()
        assertEquals(File(d, "a/b.txt"), ArchivePathGuard.resolve(d, "a\\b.txt"))
        assertEquals(File(d, "a"), ArchivePathGuard.resolve(d, "./a/"))
    }

    @Test fun resolveRefusesEscapes() {
        val d = temp()
        for (p in listOf("../x", "a/../../x", "/abs", "C:\\x", "", ".", "./", "a/..")) {
            assertFailsWith<IOException>(p) { ArchivePathGuard.resolve(d, p) }
        }
    }

    @Test fun resolveRefusesTooLongAndTooDeep() {
        val d = temp()
        assertFailsWith<IOException> { ArchivePathGuard.resolve(d, "a".repeat(1_025)) }
        ArchivePathGuard.resolve(d, List(65) { "d" }.joinToString("/"))
        assertFailsWith<IOException> { ArchivePathGuard.resolve(d, List(66) { "d" }.joinToString("/")) }
    }

    @Test fun resolveRefusesALinkOutOfTheFolder() {
        val d = temp()
        val outside = temp()
        Files.createSymbolicLink(File(d, "link").toPath(), outside.toPath())
        assertFailsWith<IOException> { ArchivePathGuard.resolve(d, "link/x") }
    }

    @Test fun sanitizeFileNameKeepsTheLastSegment() {
        assertEquals("setup.exe", ArchivePathGuard.sanitizeFileName("dir\\sub/setup.exe"))
        assertNull(ArchivePathGuard.sanitizeFileName(null))
        assertNull(ArchivePathGuard.sanitizeFileName("dir/"))
        assertNull(ArchivePathGuard.sanitizeFileName("C:x"))
    }
}
