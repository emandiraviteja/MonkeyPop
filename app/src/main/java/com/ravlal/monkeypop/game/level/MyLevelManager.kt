package com.ravlal.monkeypop.game.level

import android.content.Context
import com.ravlal.monkeypop.game.bubble.type.LargeItemBubble
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.ravlal_gameengine.level.Level
import com.ravlal.ravlal_gameengine.level.LevelManager
import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import com.ravlal.monkeypop.generated.GeneratedLevelCatalog

class MyLevelManager(private val context: Context) : LevelManager() {

    private val cache = object : LinkedHashMap<Int, MyLevel>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, MyLevel>?): Boolean = size > 4
    }

    @Synchronized
    override fun getLevel(level: Int): Level {
        cache[level]?.let { return it.freshCopy() }
        require(level in UserProfileEntity.STARTING_LEVEL..UserProfileEntity.TOTAL_LEVELS) {
            "Level $level is outside the available range"
        }
        val loaded = if (level > GeneratedLevelCatalog.COUNT) {
            val seed = level.toLong() * 6364136223846793005L + 1442695040888963407L
            val random = java.util.Random(seed)
            var template: MyLevel
            do {
                template = loadAuthored(1 + random.nextInt(GeneratedLevelCatalog.COUNT))
            } while (template.mLevelType?.isBalance == true)
            GeneratedLevels.create(level, template, random).also(::validateLevel)
        } else loadAuthored(level)
        cache[level] = loaded
        return loaded.freshCopy()
    }

    private fun loadAuthored(level: Int): MyLevel {
        val myLevel = try {
            context.assets.openFd(INDEX_FILE).use { asset ->
                asset.createInputStream().channel.use { channel ->
                    val header = readAt(channel, asset.startOffset, HEADER_BYTES)
                    require(header.int == MAGIC && header.int == VERSION) { "Invalid level index" }
                    val count = header.int
                    require(level <= count) { "Level $level is missing" }
                    val entryOffset = HEADER_BYTES + (level - 1L) * ENTRY_BYTES
                    val entry = readAt(channel, asset.startOffset + entryOffset, ENTRY_BYTES)
                    val offset = entry.long
                    val length = entry.int
                    val dataOffset = HEADER_BYTES + count * ENTRY_BYTES.toLong()
                    require(offset >= 0 && length in 1..MAX_RECORD_BYTES &&
                        offset <= asset.length - dataOffset - length) { "Invalid level entry $level" }
                    val bytes = readAt(channel, asset.startOffset + dataOffset + offset, length).array()
                    DataInputStream(ByteArrayInputStream(bytes)).use { record ->
                        MyLevel(level).apply {
                            setLevelType(record.readUTF())
                            record.readUTF().takeIf { it.isNotEmpty() }?.let(::setLevelTutorial)
                            mTarget = record.readInt()
                            mTimeLimitSeconds = record.readInt()
                            mAimPercent = record.readInt()
                            mPlayer = record.readUTF()
                            mMove = if (mLevelType?.hasDoubleShooter == true) mPlayer.length / 2 else mPlayer.length
                            mBubble = record.readUTF()
                        }
                    }
                }
            }
        } catch (e: IOException) {
            com.ravlal.monkeypop.services.diagnostics.CrashReporter.recordNonFatal(
                "level_index_io_error",
                e,
                mapOf("level" to level.toString(), "index_file" to INDEX_FILE)
            )
            throw IllegalStateException("Could not load level $level (level asset may be corrupted or truncated)", e)
        }
        validateLevel(myLevel)
        return myLevel
    }

    private fun readAt(channel: FileChannel, position: Long, size: Int): ByteBuffer {
        val buffer = ByteBuffer.allocate(size)
        while (buffer.hasRemaining()) {
            val read = channel.read(buffer, position + buffer.position())
            if (read <= 0) throw IOException("Truncated level index")
        }
        buffer.flip()
        return buffer
    }

    private fun validateLevel(level: MyLevel) {
        require(level.mLevelType != null) { "Level ${level.mLevel} has no supported level_type" }
        require(level.mTarget > 0) { "Level ${level.mLevel} has an invalid target" }
        if (level.mAimPercent !in SUPPORTED_AIM_PERCENTS) {
            val snapped = SUPPORTED_AIM_PERCENTS.minByOrNull { kotlin.math.abs(it - level.mAimPercent) } ?: 60
            com.ravlal.monkeypop.services.diagnostics.CrashReporter.recordNonFatalMessage(
                "level_aim_percent_snapped",
                "Snapped unsupported aim_percent ${level.mAimPercent} -> $snapped",
                mapOf("level" to level.mLevel.toString())
            )
            level.mAimPercent = snapped
        }
        require(level.mTimeLimitSeconds >= 0) { "Level ${level.mLevel} has an invalid time_limit" }
        if (level.mLevelType == LevelType.TIMED) {
            require(level.mTimeLimitSeconds > 0) { "Timed level ${level.mLevel} has no time_limit" }
        }
        if (level.mLevelType == LevelType.DECOY_GATE_TIMED || level.mLevelType == LevelType.COLLECT_GATE_TIMED) {
            require(level.mTimeLimitSeconds > 0) { "Mixed timed level ${level.mLevel} has no time_limit" }
        }
        if (level.mLevelType?.hasDoubleShooter == true) {
            require(level.mPlayer.length >= 2 && level.mPlayer.length % 2 == 0) {
                "Double Shooter level ${level.mLevel} requires complete pairs"
            }
        }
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
        if (level.mLevelType?.isCollect == true) {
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
            if (level.mLevelType == LevelType.COLLECT_GATE_TIMED) {
                require('o' in rows) { "Collect/gate level ${level.mLevel} has no moving gate" }
            }
        }
        if (level.mLevelType == LevelType.KEY_COLLECTION) {
            require(rows.all { it in "0rybgpkzZ" } && rows.count { it == 'z' } > 0 &&
                rows.count { it == 'Z' } > 0) { "Invalid key board ${level.mLevel}" }
            require(rows.count { it != '0' } == level.mTarget &&
                level.mPlayer.all { it in rows }) { "Invalid key objective ${level.mLevel}" }
        } else if (level.mLevelType?.isCollect != true) {
            require(rows.all { it in SPECIAL_LEVEL_SYMBOLS }) {
                "Level ${level.mLevel} board contains an unsupported obstacle or item"
            }
            val poppableBubbleCount = rows.count { it in NORMAL_BUBBLE_SYMBOLS }
            require(poppableBubbleCount > 0 && poppableBubbleCount == level.mTarget) {
                "Level ${level.mLevel} target does not match its normal bubbles"
            }
            if (level.mLevelType?.isBalance == true) {
                require(rows.all { it in "0" + NORMAL_BUBBLE_SYMBOLS }) { "Invalid balance board ${level.mLevel}" }
                val left = rows.chunked(BOARD_COLUMNS).sumOf { row -> row.take(5).count { it != '0' } }
                val right = rows.chunked(BOARD_COLUMNS).sumOf { row -> row.drop(6).count { it != '0' } }
                require(left == right) { "Unbalanced starting board ${level.mLevel}" }
            }
            val boardColors = rows.filter { it in NORMAL_BUBBLE_SYMBOLS }.toSet()
            require(level.mPlayer.all { it in boardColors }) {
                "Level ${level.mLevel} shooter queue contains a color absent from its board"
            }
            if (level.mLevelType == LevelType.DECOY_GATE_TIMED) {
                require('o' in rows) { "Mixed decoy/gate level ${level.mLevel} has no moving gate" }
            }
        }
    }

    companion object {
        private const val INDEX_FILE = "levels.mpidx"
        private const val MAGIC = 0x4D504C56
        private const val VERSION = 1
        private const val HEADER_BYTES = 12
        private const val ENTRY_BYTES = 12
        private const val MAX_RECORD_BYTES = 65536
        private const val BOARD_COLUMNS = 11
        private const val BOARD_SYMBOLS = "0rybgpkxXoOBRYGPK+zZ"
        private const val NORMAL_BUBBLE_SYMBOLS = "rybgpk"
        private const val SPECIAL_LEVEL_SYMBOLS = "0rybgpkRYBGPKoOx+"
        private val SUPPORTED_AIM_PERCENTS = setOf(10, 20, 40, 60, 100)
    }
}
