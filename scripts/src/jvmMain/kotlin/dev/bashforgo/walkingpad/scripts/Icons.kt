package dev.bashforgo.walkingpad.scripts

import java.net.URI
import java.net.http.HttpClient
import kotlin.io.path.Path
import kotlin.io.path.writeText

/**
 * Downloads Material Symbols icons, Outlined, as Android vector drawables:
 * `<resource directory> <source:resource name;source:resource name;…>`, each source an icon's
 * name, or its name and a variant (`star/fill1`, fill on). Each lands in the resource directory as
 * `ic_<resource name>.xml`, as Android names icons, replacing the one there. Every icon is
 * downloaded before any is written, so a wrong source changes nothing.
 */
fun main(args: Array<String>) {
    require(args.size == 2) {
        "Usage: <resource directory> <source:resource name;source:resource name;…>"
    }
    val resourceDirectory = Path(args[0])
    val drawables = HttpClient.newHttpClient().use { client ->
        entriesOf(args[1])
            .map(IconFile::fromMapping)
            .associateWith { iconFile -> download(client, iconFile.url).decodeToString() }
    }
    drawables.forEach { (iconFile, drawable) ->
        resourceDirectory.resolve(iconFile.resourceFileName).writeText(withFrameworkTint(drawable))
    }
}

/**
 * The [drawable] tinted by the platform's `colorControlNormal`: Google's drawables take
 * AppCompat's, and the app has no AppCompat.
 */
fun withFrameworkTint(drawable: String): String =
    drawable.replace("?attr/colorControlNormal", "?android:attr/colorControlNormal")

/**
 * The Material Symbol [name], in its [variant] if any (`fill1`, fill on), vendored as the drawable
 * [resourceName].
 */
data class IconFile(val name: String, val variant: String?, val resourceName: String) {
    /**
     * Where Google's icon repository keeps it as a drawable: its file name is the icon's name, its
     * variant and its size; a bot keeps it current.
     */
    val url: URI
        get() {
            val fileName = listOfNotNull(name, variant, SIZE_SUFFIX).joinToString("_")
            return URI("$SYMBOLS_URL/$name/materialsymbolsoutlined/$fileName.xml")
        }

    /** The drawable's file name in the resource directory, `ic_` as Android names icons. */
    val resourceFileName: String get() = "ic_$resourceName.xml"

    companion object {
        /**
         * The icon file a `name:resource name` or `name/variant:resource name` [mapping] names.
         * Fails on a resource name Android refuses, before anything is downloaded.
         */
        fun fromMapping(mapping: String): IconFile {
            val parts = mapping.split(':')
            require(parts.size == 2) { "$mapping: not source:resource name" }
            val source = parts[0].split('/')
            require(source.size in 1..2 && source.all(String::isNotBlank)) {
                "${parts[0]}: not name or name/variant"
            }
            require(parts[1].matches(RESOURCE_NAME)) { "${parts[1]}: no valid resource name" }
            return IconFile(source[0], source.getOrNull(1), parts[1])
        }
    }
}

private const val SYMBOLS_URL =
    "https://raw.githubusercontent.com/google/material-design-icons/master/symbols/android"

/** The size of the drawables downloaded, as Google's file names give it. */
private const val SIZE_SUFFIX = "24px"

/** What Android takes as a resource's name. */
private val RESOURCE_NAME = Regex("""[a-z][a-z0-9_]*""")
