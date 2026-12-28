package com.galnet.tablet

import org.junit.Assert.*
import org.junit.Test

class AddressTest {
    @Test fun acceptsWhatPeopleTypeOrPaste() {
        assertEquals(Address("192.168.1.20", 8474), Address.parse("192.168.1.20"))
        assertEquals(Address("192.168.1.20", 8480), Address.parse(" 192.168.1.20:8480 "))
        assertEquals(Address("192.168.1.20", 8474), Address.parse("http://192.168.1.20:8474/"))
        assertEquals(Address("localhost", 8474), Address.parse("LocalHost"))
    }

    @Test fun rejectsEverythingElse() {
        for (text in listOf("", " ", "https://192.168.1.20", "192.168.1.20/map", "user@192.168.1.20", "192.168.1.20:0",
            "192.168.1.20:70000", "192.168.1.20:80", "192.168.1", "192.168.1.300", "192.168.01.20", "a b", "javascript:alert(1)", "::1"))
            assertNull(text, Address.parse(text))
    }

    @Test fun savedFormReadsBack() = Address("10.0.0.5", 8480).let { assertEquals(it, Address.parse(it.toString())) }

    @Test fun ownsOnlyItsOwnPages() {
        val a = Address("192.168.1.2", 8474)
        assertTrue(a.owns("http://192.168.1.2:8474/map#x"))
        for (url in listOf("http://192.168.1.2:84741/", "http://192.168.1.2:8474.evil.com/", "http://192.168.1.2:8474@evil.com/",
            "https://192.168.1.2:8474/", "http://192.168.1.20:8474/")) assertFalse(url, a.owns(url))
    }
}
