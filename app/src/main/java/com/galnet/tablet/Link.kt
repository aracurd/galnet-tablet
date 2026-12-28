package com.galnet.tablet

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

enum class Probe { OK, UNREACHABLE, REFUSED, NOT_GALNET }

/** Asks for a small file, because reading the news would make GalNet prepare pages nobody looks at. */
fun probe(address: Address, timeoutMs: Int = 3000): Probe {
    var connection: HttpURLConnection? = null
    return try {
        connection = (URL(address.origin + "/favicon.svg").openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            instanceFollowRedirects = false
            useCaches = false
        }
        when (connection.responseCode) {
            200 -> if (connection.contentType.orEmpty().startsWith("image/svg")) Probe.OK else Probe.NOT_GALNET
            403 -> Probe.REFUSED
            else -> Probe.NOT_GALNET
        }
    } catch (_: IOException) {
        Probe.UNREACHABLE
    } finally {
        connection?.disconnect()
    }
}

/** Turns probe answers into what the screen should do. */
class Link {
    enum class Action { NONE, LOAD, WAIT }

    private var online = false
    private var failures = 0

    fun on(result: Probe): Action {
        if (result == Probe.OK) {
            failures = 0
            if (online) return Action.NONE
            online = true
            return Action.LOAD
        }
        failures++
        // One missed answer while the game is busy must not hide the page.
        if (online && failures < 2) return Action.NONE
        online = false
        return Action.WAIT
    }

    /** The page itself failed to load, so the next good probe loads it again. */
    fun pageFailed() { online = false }
}
