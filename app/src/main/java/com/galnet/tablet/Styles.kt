package com.galnet.tablet

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

private val DVH = Regex("""(\d)dvh\b""")

/** WebView knows dvh from version 108, and Android 6 stops at 106. Full screen, vh is the same height. */
fun withoutDvh(css: String) = css.replace(DVH, "$1vh")

/** A style sheet that older WebViews understand, or null to let the WebView load it itself. */
fun stylesheet(url: String): String? {
    var connection: HttpURLConnection? = null
    return try {
        connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 3000
            readTimeout = 3000
            instanceFollowRedirects = false
        }
        if (connection.responseCode == 200) withoutDvh(connection.inputStream.bufferedReader().readText()) else null
    } catch (_: IOException) {
        null
    } finally {
        connection?.disconnect()
    }
}
