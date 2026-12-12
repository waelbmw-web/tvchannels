package com.example.tvchannels

data class Channel(
    val name: String,
    val url: String,
    val logo: String?,
    val group: String
)

object M3uParser {
    private val attrRegex = Regex("""([\w-]+)="([^"]*)"""")

    fun parse(text: String): List<Channel> {
        val result = ArrayList<Channel>()
        var name: String? = null
        var logo: String? = null
        var group = "أخرى"

        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    val attrs = attrRegex.findAll(line).associate { it.groupValues[1] to it.groupValues[2] }
                    logo = attrs["tvg-logo"]?.takeIf { it.isNotBlank() }
                    group = attrs["group-title"]?.takeIf { it.isNotBlank() } ?: "أخرى"
                    // الاسم بعد آخر فاصلة خارج علامات الاقتباس
                    val lastQuote = line.lastIndexOf('"')
                    val comma = line.indexOf(',', if (lastQuote >= 0) lastQuote else 0)
                    name = if (comma >= 0) line.substring(comma + 1).trim() else null
                }
                line.startsWith("#") -> Unit
                else -> {
                    val n = name
                    if (n != null && (line.startsWith("http://") || line.startsWith("https://"))) {
                        result.add(Channel(n.ifBlank { "قناة" }, line, logo, group))
                    }
                    name = null
                    logo = null
                    group = "أخرى"
                }
            }
        }
        return result
    }
}
