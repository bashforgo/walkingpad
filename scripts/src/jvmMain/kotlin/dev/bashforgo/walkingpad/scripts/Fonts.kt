package dev.bashforgo.walkingpad.scripts

import java.net.URI
import java.net.http.HttpClient
import kotlin.io.path.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.writeBytes

/**
 * Downloads font files from Google's font repository as Android font resources:
 * `<resource directory> <source:resource file name;source:resource file name;…>`, each source a
 * file's path in the repository. Each lands in the resource directory under its resource file
 * name, replacing the one there. Every file is downloaded before any is written, so a wrong
 * source changes nothing.
 */
fun main(args: Array<String>) {
    require(args.size == 2) {
        "Usage: <resource directory> <source:resource file name;source:resource file name;…>"
    }
    val resourceDirectory = Path(args[0])
    val fonts = HttpClient.newHttpClient().use { client ->
        entriesOf(args[1])
            .map(FontFile::fromMapping)
            .associateWith { fontFile -> download(client, fontFile.url) }
    }
    resourceDirectory.createDirectories()
    fonts.forEach { (fontFile, font) ->
        resourceDirectory.resolve(fontFile.resourceFileName).writeBytes(font)
    }
}

/** A font file at [source] in Google's font repository, vendored as [resourceFileName]. */
data class FontFile(val source: String, val resourceFileName: String) {
    /** Where the repository keeps it, the characters a URL can't hold encoded. */
    val url: URI
        get() = URI("https", "raw.githubusercontent.com", "/google/fonts/main/$source", null)

    companion object {
        /**
         * The font file a `source:resource file name` [mapping] names. Fails on a resource file
         * name Android refuses, before anything is downloaded.
         */
        fun fromMapping(mapping: String): FontFile {
            val parts = mapping.split(':')
            require(parts.size == 2 && parts[0].isNotBlank()) {
                "$mapping: not source:resource file name"
            }
            require(parts[1].matches(RESOURCE_FILE_NAME)) { "${parts[1]}: no valid resource name" }
            return FontFile(parts[0], parts[1])
        }
    }
}

/** What Android takes as a font resource's file name. */
private val RESOURCE_FILE_NAME = Regex("""[a-z][a-z0-9_]*\.(ttf|otf)""")
