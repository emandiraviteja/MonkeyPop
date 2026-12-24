package com.ravlal.monkeypop

import com.ravlal.monkeypop.data.local.LevelProgress
import com.ravlal.monkeypop.data.local.PackedProgress
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PackedProgressTest {
    @Test fun roundTripsLargeProgressInBatches() {
        val output = ByteArrayOutputStream()
        val total = 1_000_000
        PackedProgress.write(output) { after ->
            val end = minOf(after + 1000, total)
            if (after >= end) emptyList() else (after + 1..end).map { LevelProgress(it, it % 4, it * 7) }
        }
        var next = 1
        val count = PackedProgress.read(output.toByteArray().inputStream()) { batch ->
            assertTrue(batch.size <= 1000)
            for (entry in batch) {
                assertEquals(next, entry.level)
                assertEquals(next * 7, entry.score)
                next++
            }
        }
        assertEquals(total, count)
        assertEquals(total + 1, next)
    }

    @Test(expected = Exception::class)
    fun rejectsTruncatedData() {
        val output = ByteArrayOutputStream()
        PackedProgress.write(output) { after -> if (after == 0) listOf(LevelProgress(1, 3, 10)) else emptyList() }
        PackedProgress.read(output.toByteArray().copyOf(8).inputStream()) {}
    }
}
