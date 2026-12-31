package com.example.data.parser

import com.example.data.model.IptvChannel
import java.io.BufferedReader
import java.security.MessageDigest

object M3uParser {

    private val HEX_DIGITS = "0123456789abcdef".toCharArray()

    /**
     * Parses standard and extended M3U/M3U8 playlists.
     * Supports playlists with or without #EXTM3U header, #EXTINF attributes (tvg-logo, group-title,
     * tvg-name), and #EXTVLCOPT directives (http-user-agent, http-referrer).
     */
    fun parse(rawContent: String): List<IptvChannel> {
        if (rawContent.isBlank()) return emptyList()
        return parseLines(rawContent.removePrefix("\uFEFF").lineSequence())
    }

    /**
     * Streaming overload avoids allocating a full-file String copy in RAM on 1 GB TV boxes.
     */
    fun parseStream(reader: BufferedReader): List<IptvChannel> {
        return reader.useLines { lines ->
            parseLines(lines)
        }
    }

    private fun parseLines(lineSeq: Sequence<String>): List<IptvChannel> {
        val channels = ArrayList<IptvChannel>(1536)
        val digest = MessageDigest.getInstance("SHA-256")
        val stringPool = HashMap<String, String>(64)
        fun intern(value: String): String = stringPool.getOrPut(value) { value }

        var pendingName: String? = null
        var pendingLogo: String? = null
        var pendingGroup: String? = null
        var pendingCountry: String? = null
        var pendingUserAgent: String? = null
        var pendingReferrer: String? = null
        var isFirstLine = true

        for (rawLine in lineSeq) {
            val trimmed = if (isFirstLine) {
                isFirstLine = false
                rawLine.removePrefix("\uFEFF").trim()
            } else {
                rawLine.trim()
            }
            val line = trimmed
            if (line.isEmpty() || line.equals("#EXTM3U", ignoreCase = true)) continue

            when {
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    val attrs = parseAttributes(line)
                    val commaIndex = line.lastIndexOf(',')
                    val trailingName = if (commaIndex != -1 && commaIndex < line.lastIndex) {
                        line.substring(commaIndex + 1).trim()
                    } else {
                        ""
                    }
                    pendingName = trailingName.ifBlank {
                        attrs["tvg-name"]?.trim().orEmpty()
                    }
                    pendingLogo = attrs["tvg-logo"]?.trim()?.takeIf {
                        it.startsWith("http://", ignoreCase = true) ||
                            it.startsWith("https://", ignoreCase = true)
                    }
                    pendingGroup = normalizeGroupTitle(attrs["group-title"]?.trim().orEmpty())
                    pendingCountry = attrs["tvg-country"]?.trim()?.takeIf { it.isNotEmpty() }
                    pendingUserAgent = null
                    pendingReferrer = null
                }

                line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                    val directive = line.substringAfter(':', "").trim()
                    when {
                        directive.startsWith("http-user-agent=", ignoreCase = true) -> {
                            pendingUserAgent = directive.substringAfter('=').trim().takeIf { it.isNotEmpty() }
                        }
                        directive.startsWith("http-referrer=", ignoreCase = true) -> {
                            pendingReferrer = directive.substringAfter('=').trim().takeIf { it.isNotEmpty() }
                        }
                        directive.startsWith("http-referer=", ignoreCase = true) -> {
                            pendingReferrer = directive.substringAfter('=').trim().takeIf { it.isNotEmpty() }
                        }
                    }
                }

                line.startsWith("#") -> {
                    // Ignore other comments or metadata directives
                }

                isValidStreamUrl(line) -> {
                    val name = pendingName?.takeIf { it.isNotBlank() }
                        ?: deriveNameFromUrl(line, channels.size + 1)
                    val rawGroup = intern(pendingGroup?.takeIf { it.isNotBlank() } ?: "Ümumi")
                    val category = intern(inferCategory(name, rawGroup))
                    val country = intern(pendingCountry ?: inferCountry(rawGroup, line))
                    val searchIndex = "$name $category $country".lowercase()

                    channels.add(
                        IptvChannel(
                            id = stableId(digest, name, line),
                            number = channels.size + 1,
                            name = name,
                            streamUrl = line,
                            logoUrl = pendingLogo,
                            rawGroup = rawGroup,
                            category = category,
                            country = country,
                            userAgent = pendingUserAgent,
                            referrer = pendingReferrer,
                            searchIndex = searchIndex,
                        )
                    )
                    pendingName = null
                    pendingLogo = null
                    pendingGroup = null
                    pendingCountry = null
                    pendingUserAgent = null
                    pendingReferrer = null
                }
            }
        }

        return channels
    }

    private fun parseAttributes(extInfLine: String): Map<String, String> {
        val commaIndex = extInfLine.lastIndexOf(',')
        val end = if (commaIndex > 0) commaIndex else extInfLine.length
        val result = HashMap<String, String>(6)
        var i = 0
        while (i < end) {
            val eqIdx = extInfLine.indexOf('=', i)
            if (eqIdx == -1 || eqIdx >= end) break

            // Walk backward to find the start of the attribute key
            var keyEnd = eqIdx
            while (keyEnd > i && extInfLine[keyEnd - 1].isWhitespace()) keyEnd--
            var keyStart = keyEnd
            while (keyStart > i) {
                val c = extInfLine[keyStart - 1]
                if ((c in 'a'..'z') || (c in 'A'..'Z') || (c in '0'..'9') || c == '-' || c == '_') {
                    keyStart--
                } else {
                    break
                }
            }

            // Find opening quote after '='
            var valPos = eqIdx + 1
            while (valPos < end && extInfLine[valPos].isWhitespace()) valPos++
            if (valPos < end && extInfLine[valPos] == '"') {
                val valStart = valPos + 1
                val valEnd = extInfLine.indexOf('"', valStart)
                if (valEnd != -1 && valEnd <= end) {
                    if (keyStart < keyEnd) {
                        result[extInfLine.substring(keyStart, keyEnd).lowercase()] =
                            extInfLine.substring(valStart, valEnd).trim()
                    }
                    i = valEnd + 1
                    continue
                }
            }
            i = eqIdx + 1
        }
        return result
    }

    private fun normalizeGroupTitle(group: String): String {
        if (group.isBlank()) return "Azərbaycan Kanalları"
        // Fix Cyrillic homoglyph 'А' (U+0410) appearing in some M3U files ("Аzərbaycan")
        val normalized = group
            .replace('\u0410', 'A')
            .replace('\u0430', 'a')
            .replace('\u0435', 'e')
            .replace('\u043E', 'o')
            .trim()
        return if (
            normalized.equals("Azerbaycan", ignoreCase = true) ||
            normalized.equals("Azərbaycan", ignoreCase = true)
        ) {
            "Azərbaycan Kanalları"
        } else {
            normalized
        }
    }

    private fun inferCategory(channelName: String, groupTitle: String): String {
        val lowerName = channelName.lowercase()
        val lowerGroup = groupTitle.lowercase()

        // If an imported M3U already specifies a specific category (not generic Azerbaijan), respect it
        val isGenericAzGroup = lowerGroup.contains("azərbaycan") || lowerGroup.contains("azerbaycan")
        if (!isGenericAzGroup && groupTitle.isNotBlank()) {
            return groupTitle
        }

        return when {
            lowerName.contains("idman") || lowerName.contains("sport") || lowerName.contains("cbc sport") -> "İdman"
            lowerName.contains("24") || lowerName.contains("real tv") || lowerName.contains("xəbər") || lowerName.contains("news") || lowerName.contains("baku.tv") -> "Xəbər"
            lowerName.contains("günəş") || lowerName.contains("gunes") || lowerName.contains("uşaq") || lowerName.contains("kids") -> "Uşaq"
            lowerName.contains("mədəniyyət") || lowerName.contains("medeniyyet") -> "Mədəniyyət"
            lowerName.contains("mtv") || lowerName.contains("muz") || lowerName.contains("musiqi") || lowerName.contains("music") -> "Musiqi"
            else -> "Ümumi"
        }
    }

    private fun inferCountry(groupTitle: String, streamUrl: String): String {
        val g = groupTitle.lowercase()
        val u = streamUrl.lowercase()
        return when {
            g.contains("azərbaycan") || g.contains("azerbaycan") || u.contains(".az/") || u.contains("izone.az") -> "Azərbaycan"
            g.contains("türkiyə") || g.contains("turkiye") || u.contains(".tr/") || u.contains("daioncdn.net") || u.contains("ercdn.net") -> "Türkiyə"
            g.contains("rus") || u.contains(".ru/") -> "Rusiya"
            else -> "Beynəlxalq"
        }
    }

    private fun isValidStreamUrl(value: String): Boolean {
        return value.startsWith("http://", ignoreCase = true) ||
            value.startsWith("https://", ignoreCase = true) ||
            value.startsWith("rtmp://", ignoreCase = true) ||
            value.startsWith("rtsp://", ignoreCase = true)
    }

    private fun deriveNameFromUrl(url: String, fallbackIndex: Int): String {
        val lastSegment = url
            .substringBefore('?')
            .trimEnd('/')
            .substringAfterLast('/')
            .removeSuffix(".m3u8")
            .removeSuffix(".m3u")
        return if (lastSegment.isNotBlank() && !lastSegment.equals("index", ignoreCase = true)) {
            lastSegment.replaceFirstChar { it.uppercase() }
        } else {
            "Kanal $fallbackIndex"
        }
    }

    private fun stableId(digest: MessageDigest, name: String, url: String): String {
        digest.reset()
        digest.update(name.lowercase().toByteArray(Charsets.UTF_8))
        digest.update('|'.code.toByte())
        val hash = digest.digest(url.toByteArray(Charsets.UTF_8))
        val hex = CharArray(16)
        for (i in 0 until 8) {
            val v = hash[i].toInt() and 0xFF
            hex[i * 2] = HEX_DIGITS[v ushr 4]
            hex[i * 2 + 1] = HEX_DIGITS[v and 0x0F]
        }
        return String(hex)
    }
}
