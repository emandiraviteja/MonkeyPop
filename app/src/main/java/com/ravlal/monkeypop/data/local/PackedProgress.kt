package com.ravlal.monkeypop.data.local

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** Bounded-memory cloud format. Records must be sorted by level. */
internal object PackedProgress {
    const val PREFIX = "packed:"
    private const val MAGIC = 0x4D505032

    fun write(output: OutputStream, pages: (Int) -> List<LevelProgress>) {
        DataOutputStream(GZIPOutputStream(output)).use { stream ->
            stream.writeInt(MAGIC)
            var after = 0
            while (true) {
                val page = pages(after)
                if (page.isEmpty()) break
                for (entry in page) {
                    require(entry.level > after && entry.stars in 0..3 && entry.score >= 0)
                    stream.writeInt(entry.level)
                    stream.writeByte(entry.stars)
                    stream.writeInt(entry.score)
                    after = entry.level
                }
            }
            stream.writeInt(0)
        }
    }

    fun read(input: InputStream, accept: (List<LevelProgress>) -> Unit): Int {
        var count = 0
        DataInputStream(GZIPInputStream(input)).use { stream ->
            require(stream.readInt() == MAGIC)
            var previous = 0
            val batch = ArrayList<LevelProgress>(1000)
            while (true) {
                val level = stream.readInt()
                if (level == 0) break
                val stars = stream.readUnsignedByte()
                val score = stream.readInt()
                require(level > previous && level <= UserProfileEntity.MAX_STORED_LEVEL && stars in 0..3 && score >= 0)
                batch.add(LevelProgress(level, stars, score))
                previous = level
                count++
                if (batch.size == 1000) { accept(batch); batch.clear() }
            }
            require(stream.read() == -1)
            if (batch.isNotEmpty()) accept(batch)
        }
        return count
    }
}
