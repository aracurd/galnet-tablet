package com.galnet.tablet

import com.galnet.tablet.Link.Action.*
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread
import org.junit.Assert.assertEquals
import org.junit.Test

class LinkTest {
    @Test fun loadsOnceThenLeavesThePageAlone() = Link().run {
        assertEquals(LOAD, on(Probe.OK)); assertEquals(NONE, on(Probe.OK))
    }

    @Test fun oneMissedAnswerKeepsThePage() = Link().run {
        on(Probe.OK)
        assertEquals(NONE, on(Probe.UNREACHABLE)); assertEquals(NONE, on(Probe.OK))
        assertEquals(NONE, on(Probe.UNREACHABLE)); assertEquals(WAIT, on(Probe.UNREACHABLE))
        assertEquals(LOAD, on(Probe.OK))
    }

    @Test fun waitsAtOnceWhenNeverConnected() = assertEquals(WAIT, Link().on(Probe.REFUSED))

    @Test fun failedPageLoadsAgain() = Link().run {
        on(Probe.OK); pageFailed(); assertEquals(LOAD, on(Probe.OK))
    }

    @Test fun probeTellsAnswersApart() {
        assertEquals(Probe.OK, answer("200 OK", "image/svg+xml; charset=utf-8"))
        assertEquals(Probe.NOT_GALNET, answer("200 OK", "text/html"))
        assertEquals(Probe.NOT_GALNET, answer("302 Found", "text/html"))
        assertEquals(Probe.REFUSED, answer("403 Forbidden", "text/html"))
    }

    @Test fun probeReportsAClosedPort() {
        val port = ServerSocket(0).use { it.localPort }
        assertEquals(Probe.UNREACHABLE, probe(Address("127.0.0.1", port), 1000))
    }

    private fun answer(status: String, type: String) = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
        thread { runCatching {
            server.accept().use { s ->
                val lines = s.getInputStream().bufferedReader()
                while (!lines.readLine().isNullOrEmpty()) Unit
                s.getOutputStream().write("HTTP/1.1 $status\r\nContent-Type: $type\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
            }
        } }
        probe(Address("127.0.0.1", server.localPort))
    }
}
