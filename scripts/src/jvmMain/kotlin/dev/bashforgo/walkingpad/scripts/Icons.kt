package dev.bashforgo.walkingpad.scripts

import java.net.URI
import java.net.http.HttpClient
import kotlin.io.path.Path
import kotlin.io.path.writeText

/**
 * Downloads Material Symbols icons, Outlined with fill off, as Android vector drawables:
 * `<resource directory> <name;name;…>`. Each lands in the resource directory as `ic_<name>.xml`,
 * replacing the one there. Every icon is downloaded before any is written, so a wrong name changes
 * nothing.
 */
fun main(args: Array<String>) {
    require(args.size == 2) { "Usage: <resource directory> <name;name;…>" }
    val resourceDirectory = Path(args[0])
    val drawables = HttpClient.newHttpClient().use { client ->
        entriesOf(args[1]).associateWith { name ->
            download(client, drawableUrlOf(name)).decodeToString()
        }
    }
    drawables.forEach { (name, drawable) ->
        resourceDirectory.resolve(drawableFileNameOf(name)).writeText(withFrameworkTint(drawable))
    }
}

/**
 * The [drawable] tinted by the platform's `colorControlNormal`: Google's drawables take
 * AppCompat's, and the app has no AppCompat.
 */
fun withFrameworkTint(drawable: String): String =
    drawable.replace("?attr/colorControlNormal", "?android:attr/colorControlNormal")

/** Where Google's icon repository keeps an icon as a drawable; a bot keeps it current. */
fun drawableUrlOf(name: String): URI =
    URI("$SYMBOLS_URL/$name/materialsymbolsoutlined/${name}_24px.xml")

private const val SYMBOLS_URL =
    "https://raw.githubusercontent.com/google/material-design-icons/master/symbols/android"

/** The resource file for the icon [name], `ic_` as Android names icons. */
fun drawableFileNameOf(name: String) = "ic_$name.xml"
