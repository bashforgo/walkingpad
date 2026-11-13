package dev.bashforgo.walkingpad.scripts

import java.net.HttpURLConnection.HTTP_OK
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import kotlin.io.path.Path
import kotlin.io.path.writeText

/**
 * Downloads Material Symbols icons, Outlined with fill off, as Android vector drawables:
 * `<destination> <name,name,…>`. Each lands in the destination as `ic_<name>.xml`, replacing the
 * one there. Every icon is downloaded before any is written, so a wrong name changes nothing.
 */
fun main(args: Array<String>) {
    require(args.size == 2) { "Usage: <destination> <name,name,…>" }
    val destination = Path(args[0])
    val drawables = HttpClient.newHttpClient().use { client ->
        iconNamesOf(args[1]).associateWith { name -> download(client, drawableUrlOf(name)) }
    }
    drawables.forEach { (name, drawable) ->
        destination.resolve(drawableFileNameOf(name)).writeText(withFrameworkTint(drawable))
    }
}

/**
 * The [drawable] tinted by the platform's `colorControlNormal`: Google's drawables take
 * AppCompat's, and the app has no AppCompat.
 */
internal fun withFrameworkTint(drawable: String): String =
    drawable.replace("?attr/colorControlNormal", "?android:attr/colorControlNormal")

/** The icon names in a comma-separated [list], blanks dropped. */
internal fun iconNamesOf(list: String): List<String> =
    list.split(',').map(String::trim).filter(String::isNotEmpty)

/** Where Google's icon repository keeps an icon as a drawable; a bot keeps it current. */
internal fun drawableUrlOf(name: String): URI =
    URI("$SYMBOLS_URL/$name/materialsymbolsoutlined/${name}_24px.xml")

private const val SYMBOLS_URL =
    "https://raw.githubusercontent.com/google/material-design-icons/master/symbols/android"

/** The resource file for the icon [name], `ic_` as Android names icons. */
internal fun drawableFileNameOf(name: String) = "ic_$name.xml"

private fun download(client: HttpClient, url: URI): String {
    val request = HttpRequest.newBuilder(url).build()
    val response = client.send(request, HttpResponse.BodyHandlers.ofString())
    check(response.statusCode() == HTTP_OK) { "$url: HTTP ${response.statusCode()}" }
    return response.body()
}
