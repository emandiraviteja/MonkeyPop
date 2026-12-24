package com.ravlal.monkeypop.game.level

import android.content.Context
import android.util.Xml
import com.ravlal.monkeypop.game.bubble.type.LargeItemBubble
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.ravlal_gameengine.level.Level
import com.ravlal.ravlal_gameengine.level.LevelManager
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import java.io.IOException
import java.io.InputStream

class MyLevelManager(private val context: Context) : LevelManager() {

    private var levelTagName: String = ""
    private var currentLevel: MyLevel? = null
    private var levelFound: Boolean = false

    @Synchronized
    override fun getLevel(level: Int): Level {
        require(level in UserProfileEntity.STARTING_LEVEL..UserProfileEntity.TOTAL_LEVELS) {
            "Level $level is outside the available range"
        }
        levelTagName = "level$level"
        levelFound = false
        val myLevel = MyLevel(level)
        currentLevel = myLevel
        try {
            context.assets.open(FILE_NAME).use { input ->
                parse(input)
            }
        } catch (e: IOException) {
            throw IllegalStateException("Could not load $FILE_NAME for level $level", e)
        } catch (e: XmlPullParserException) {
            throw IllegalStateException("Invalid $FILE_NAME data for level $level", e)
        }
        require(levelFound) { "Level $level is missing from $FILE_NAME" }
        validateLevel(myLevel)
        return myLevel
    }

    private fun validateLevel(level: MyLevel) {
        require(level.mLevelType != null) { "Level ${level.mLevel} has no supported level_type" }
        require(level.mTarget > 0) { "Level ${level.mLevel} has an invalid target" }
        require(level.mPlayer.isNotBlank()) { "Level ${level.mLevel} has an empty player queue" }
        require(level.mPlayer.all { it in "rybgpk" }) { "Level ${level.mLevel} has an invalid player queue" }
        require(level.mBubble.isNotBlank()) { "Level ${level.mLevel} has an empty bubble board" }

        val rows = level.mBubble.filterNot(Char::isWhitespace)
        require(rows.length % BOARD_COLUMNS == 0) {
            "Level ${level.mLevel} bubble board is not $BOARD_COLUMNS columns wide"
        }
        require(rows.all { it in BOARD_SYMBOLS }) {
            "Level ${level.mLevel} bubble board contains an unsupported symbol"
        }
        if (level.mLevelType == LevelType.COLLECT_ITEM) {
            val target = rows.count { it == 'x' } +
                rows.count { it == 'X' } * LargeItemBubble.ITEMS_PER_BUBBLE
            require(target == level.mTarget) { "Incorrect collection target in level ${level.mLevel}" }
            val frame = mutableSetOf<Int>()
            for (i in rows.indices) {
                if (rows[i] != 'X') continue
                val offset = (i / BOARD_COLUMNS) % 2 - 1
                val above = i - BOARD_COLUMNS + offset
                val below = i + BOARD_COLUMNS + offset
                require(i % BOARD_COLUMNS in 1..BOARD_COLUMNS - 2 &&
                    listOf(i - 1, i + 1, above, above + 1, below, below + 1).all {
                        rows.getOrNull(it) == '+' && frame.add(it)
                    }) { "Invalid large item in level ${level.mLevel}" }
            }
            require(frame.size == rows.count { it == '+' }) { "Orphan frame in level ${level.mLevel}" }
            require(level.mPlayer.all { it in rows }) { "Shooter color missing from level ${level.mLevel}" }
        }
        if (level.mLevelType == LevelType.POP_BUBBLE) {
            require(rows.all { it in POP_LEVEL_SYMBOLS }) {
                "Level ${level.mLevel} pop board contains an unsupported obstacle or item"
            }
            val poppableBubbleCount = rows.count { it in NORMAL_BUBBLE_SYMBOLS }
            require(poppableBubbleCount > 0 && poppableBubbleCount == level.mTarget) {
                "Level ${level.mLevel} target does not match its poppable bubbles"
            }
            val boardColors = rows.filter { it in NORMAL_BUBBLE_SYMBOLS }.toSet()
            require(level.mPlayer.all { it in boardColors }) {
                "Level ${level.mLevel} shooter queue contains a color absent from its board"
            }
        }
    }

    @Throws(XmlPullParserException::class, IOException::class)
    private fun parse(input: InputStream) {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(input, null)
        parser.nextTag()
        read(parser)
    }

    @Throws(IOException::class, XmlPullParserException::class)
    private fun read(parser: XmlPullParser) {
        parser.require(XmlPullParser.START_TAG, null, FILE_TAG)
        while (true) {
            val event = parser.next()
            if (event == XmlPullParser.END_TAG) break
            if (event == XmlPullParser.END_DOCUMENT) {
                throw XmlPullParserException("Unexpected end of $FILE_NAME")
            }
            if (parser.eventType != XmlPullParser.START_TAG) continue
            if (parser.name == levelTagName) {
                require(!levelFound) { "Duplicate $levelTagName entry in $FILE_NAME" }
                levelFound = true
                readLevel(parser)
            } else {
                skip(parser)
            }
        }
    }

    @Throws(XmlPullParserException::class, IOException::class)
    private fun readLevel(parser: XmlPullParser) {
        parser.require(XmlPullParser.START_TAG, null, levelTagName)
        val seenFields = HashSet<String>()
        while (true) {
            val event = parser.next()
            if (event == XmlPullParser.END_TAG) break
            if (event == XmlPullParser.END_DOCUMENT) {
                throw XmlPullParserException("Unexpected end inside $levelTagName")
            }
            if (parser.eventType != XmlPullParser.START_TAG) continue
            val field = parser.name
            require(field in LEVEL_FIELDS) { "Unknown $field field in $levelTagName" }
            require(seenFields.add(field)) { "Duplicate $field field in $levelTagName" }
            setLevelInfo(field, parser.nextText())
        }
        require("level_type" in seenFields && "target" in seenFields &&
            "player" in seenFields && "bubble" in seenFields) {
            "$levelTagName is missing required level data"
        }
    }

    @Throws(XmlPullParserException::class, IOException::class)
    private fun skip(parser: XmlPullParser) {
        check(parser.eventType == XmlPullParser.START_TAG)
        var depth = 1
        while (depth != 0) {
            when (parser.next()) {
                XmlPullParser.END_TAG -> depth--
                XmlPullParser.START_TAG -> depth++
                XmlPullParser.END_DOCUMENT -> throw XmlPullParserException("Unexpected end while skipping level data")
            }
        }
    }

    protected fun setLevelInfo(name: String, text: String) {
        val lvl = currentLevel ?: return
        val value = if (name == "bubble") text else text.trim()
        when (name) {
            "level_type" -> lvl.setLevelType(value)
            "level_tutorial" -> lvl.setLevelTutorial(value)
            "target" -> lvl.mTarget = value.toInt()
            "player" -> {
                lvl.mPlayer = value
                lvl.mMove = value.length
            }
            "bubble" -> lvl.mBubble = value
        }
    }

    companion object {
        private const val FILE_NAME = "data.xml"
        private const val FILE_TAG = "level"
        private const val BOARD_COLUMNS = 11
        private const val BOARD_SYMBOLS = "0rybgpkxXoOBRYG+"
        private const val NORMAL_BUBBLE_SYMBOLS = "rybgpk"
        private const val POP_LEVEL_SYMBOLS = "0rybgpk"
        private val LEVEL_FIELDS = setOf("level_type", "level_tutorial", "target", "player", "bubble")
    }
}
