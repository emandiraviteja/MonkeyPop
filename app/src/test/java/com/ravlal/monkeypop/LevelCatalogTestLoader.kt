package com.ravlal.monkeypop

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/**
 * Loads authored levels from both chunked JSON files (`app/levels/levels_*.json`)
 * and remaining legacy XML (`app/src/main/assets/data.xml`) for unit tests.
 */
object LevelCatalogTestLoader {
    data class RawLevel(
        val number: Int,
        val levelType: String,
        val levelTutorial: String,
        val target: Int,
        val timeLimitSeconds: Int,
        val aimPercent: Int,
        val player: String,
        val rows: List<String>
    ) {
        val board: String get() = rows.joinToString("")
    }

    private fun resolveDir(vararg candidates: String): File? =
        candidates.map(::File).firstOrNull(File::isDirectory)

    private fun resolveFile(vararg candidates: String): File? =
        candidates.map(::File).firstOrNull(File::isFile)

    /** Loads strictly the shipped JSON-only level catalog (`app/levels/levels_*.json`). */
    fun loadJsonOnly(): List<RawLevel> {
        val result = ArrayList<RawLevel>()
        val jsonDir = resolveDir("levels", "app/levels")
            ?: error("Missing JSON levels directory")
        val files = jsonDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.sortedBy(File::getName)
            .orEmpty()
        for (file in files) {
            result.addAll(parseJsonChunk(file.readText(Charsets.UTF_8)))
        }
        return result.sortedBy(RawLevel::number)
    }

    fun loadAll(): List<RawLevel> {
        val result = ArrayList<RawLevel>(loadJsonOnly())
        val xmlFile = resolveFile("src/main/assets/data.xml", "app/src/main/assets/data.xml")
        if (xmlFile != null) {
            val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xmlFile).documentElement
            for (i in 0 until root.childNodes.length) {
                val el = root.childNodes.item(i) as? Element ?: continue
                if (!el.tagName.startsWith("level")) continue
                val number = el.tagName.removePrefix("level").toIntOrNull() ?: continue
                fun field(name: String): String = el.getElementsByTagName(name).item(0)?.textContent?.trim().orEmpty()
                result.add(
                    RawLevel(
                        number = number,
                        levelType = field("level_type"),
                        levelTutorial = field("level_tutorial"),
                        target = field("target").toInt(),
                        timeLimitSeconds = field("time_limit").toIntOrNull() ?: 0,
                        aimPercent = field("aim_percent").toIntOrNull() ?: 100,
                        player = field("player"),
                        rows = field("bubble").split(Regex("\\s+")).filter(String::isNotEmpty)
                    )
                )
            }
        }
        return result.sortedBy(RawLevel::number)
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseJsonChunk(text: String): List<RawLevel> {
        val parsed = MiniJsonParser(text).parse() as List<Map<String, Any?>>
        return parsed.map { map ->
            val bubble = map["bubble"]
            val rows = when (bubble) {
                is List<*> -> bubble.map { it.toString() }
                is String -> bubble.split(Regex("\\s+")).filter(String::isNotEmpty)
                else -> error("Invalid bubble field for level ${map["level"]}")
            }
            RawLevel(
                number = (map["level"] as Number).toInt(),
                levelType = map["level_type"].toString(),
                levelTutorial = map["level_tutorial"]?.toString().orEmpty(),
                target = (map["target"] as Number).toInt(),
                timeLimitSeconds = (map["time_limit"] as? Number)?.toInt() ?: 0,
                aimPercent = (map["aim_percent"] as? Number)?.toInt() ?: 100,
                player = map["player"].toString(),
                rows = rows
            )
        }
    }

    private class MiniJsonParser(private val src: String) {
        private var pos = 0

        fun parse(): Any? {
            skipWhitespace()
            val value = parseValue()
            skipWhitespace()
            return value
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            require(pos < src.length) { "Unexpected end of JSON" }
            return when (src[pos]) {
                '[' -> parseArray()
                '{' -> parseObject()
                '"' -> parseString()
                't' -> { expect("true"); true }
                'f' -> { expect("false"); false }
                'n' -> { expect("null"); null }
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected char '${src[pos]}' at $pos")
            }
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') { pos++; return list }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                when (src[pos++]) {
                    ',' -> continue
                    ']' -> return list
                    else -> error("Expected ',' or ']' at ${pos - 1}")
                }
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') { pos++; return map }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                require(src[pos++] == ':') { "Expected ':' at ${pos - 1}" }
                map[key] = parseValue()
                skipWhitespace()
                when (src[pos++]) {
                    ',' -> continue
                    '}' -> return map
                    else -> error("Expected ',' or '}' at ${pos - 1}")
                }
            }
        }

        private fun parseString(): String {
            require(src[pos++] == '"') { "Expected '\"' at ${pos - 1}" }
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        val esc = src[pos++]
                        when (esc) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> error("Invalid escape \\$esc at $pos")
                        }
                    }
                    else -> sb.append(c)
                }
            }
            error("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true; pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true; pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }

        private fun expect(literal: String) {
            require(src.startsWith(literal, pos)) { "Expected '$literal' at $pos" }
            pos += literal.length
        }
    }
}
