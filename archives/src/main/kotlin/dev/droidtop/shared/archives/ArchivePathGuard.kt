package dev.droidtop.shared.archives

import java.io.File
import java.io.IOException

/**
 * The one check that an entry name from an untrusted archive stays inside the folder it is unpacked into.
 *
 * Platform-neutral: plain `java.io.File`, no Android types. The unpackers (droidtop's libarchive reader, a tar
 * reader, a zip reader) read entries however their platform allows and ask this object where each one may go.
 *
 * Migrated from droidtop `ArchiveExtractor` (`runtime-common`, commit c469d67b8 of mytop-project/droidtop): the
 * rules and limits are unchanged.
 */
object ArchivePathGuard {
    /** Longest entry name, before and after normalising. */
    const val MAX_RELATIVE_PATH_LENGTH = 1_024

    /** Directory levels (64) plus a file name. */
    const val MAX_PATH_SEGMENTS = 64 + 1

    /** True for a name that starts at a root: `/x`, `\x` or a drive such as `C:x`. */
    fun isUnsafe(path: String): Boolean {
        val trimmed = path.trim()
        return trimmed.startsWith("/") ||
            trimmed.startsWith("\\") ||
            Regex("^[A-Za-z]:.*").containsMatchIn(trimmed)
    }

    /** [path] with `\` read as `/`, and empty and `.` segments dropped. */
    fun normalize(path: String): String =
        path.replace('\\', '/')
            .split('/')
            .filter { it.isNotBlank() && it != "." }
            .joinToString("/")

    /**
     * The file [rawName] names inside [destination], canonicalised.
     *
     * @throws IOException when the name is rooted, empty, too long, too deep, holds a `..` segment, or resolves
     * outside [destination] (for example through a link already on disk).
     */
    fun resolve(destination: File, rawName: String): File {
        if (rawName.length > MAX_RELATIVE_PATH_LENGTH || isUnsafe(rawName)) {
            throw IOException("Unsafe archive path: $rawName")
        }
        val normalized = normalize(rawName)
        val segments = normalized.split('/')
        if (
            normalized.isBlank() ||
            normalized.length > MAX_RELATIVE_PATH_LENGTH ||
            segments.size > MAX_PATH_SEGMENTS ||
            segments.any { it == ".." }
        ) {
            throw IOException("Unsafe archive path: $rawName")
        }
        val outFile = File(destination, normalized).canonicalFile
        val destCanonical = destination.canonicalFile
        if (!outFile.path.startsWith(destCanonical.path + File.separator) && outFile != destCanonical) {
            throw IOException("Archive entry escapes extraction directory: $rawName")
        }
        return outFile
    }

    /** The last segment of [name] as a plain file name, or null when blank or rooted. */
    fun sanitizeFileName(name: String?): String? =
        name
            ?.replace('\\', '/')
            ?.substringAfterLast('/')
            ?.takeIf { it.isNotBlank() && !isUnsafe(it) }
}
