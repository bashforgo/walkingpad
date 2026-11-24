package dev.bashforgo.walkingpad.scripts

import java.net.HttpURLConnection.HTTP_OK
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

/** Returns the body at [url], failing on any status but OK. */
fun download(client: HttpClient, url: URI): ByteArray {
    val request = HttpRequest.newBuilder(url).build()
    val response = client.send(request, HttpResponse.BodyHandlers.ofByteArray())
    check(response.statusCode() == HTTP_OK) { "$url: HTTP ${response.statusCode()}" }
    return response.body()
}
