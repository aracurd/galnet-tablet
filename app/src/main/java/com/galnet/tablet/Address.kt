package com.galnet.tablet

/** Where GalNet answers on the PC. */
data class Address(val host: String, val port: Int) {
    val origin get() = "http://$host:$port"

    override fun toString() = "$host:$port"

    fun owns(url: String) = url == origin || url.startsWith("$origin/")

    companion object {
        const val DEFAULT_PORT = 8474
        private val PATTERN = Regex("""(?:http://)?([a-z0-9](?:[a-z0-9.-]*[a-z0-9])?)(?::(\d{1,5}))?/?""")

        /** The address in what the user typed or pasted, or null. */
        fun parse(text: String): Address? {
            val (host, port) = PATTERN.matchEntire(text.trim().lowercase())?.destructured ?: return null
            // Chromium rewrites these forms, so the page's own links would no longer match the address.
            if (host.all { it.isDigit() || it == '.' } && !isIpv4(host)) return null
            val number = if (port.isEmpty()) DEFAULT_PORT else port.toInt()
            // Chromium drops port 80 from links.
            return if (number in 1..65535 && number != 80) Address(host, number) else null
        }

        private fun isIpv4(host: String) = host.split('.').let { parts ->
            parts.size == 4 && parts.all { p -> p.toIntOrNull()?.let { it in 0..255 && it.toString() == p } == true }
        }
    }
}
