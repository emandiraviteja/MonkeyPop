package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.bubble.type.LargeItemBubble
import com.ravlal.monkeypop.game.level.BoardConnectivity
import com.ravlal.monkeypop.game.level.GeneratedLevels
import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.level.MyLevel
import java.io.File
import java.util.Random
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class GeneratedCatalogSamplingTest {
    @Test fun generatedCatalogSampleKeepsObjectivesConnectedAndVaried() {
        val file = listOf(File("src/main/assets/data.xml"), File("app/src/main/assets/data.xml"))
            .first(File::isFile)
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        val templates = (1..2230).map { number ->
            val element = root.getElementsByTagName("level$number").item(0) as Element
            fun field(name: String): String = element.getElementsByTagName(name).item(0)?.textContent?.trim() ?: ""
            MyLevel(number).apply {
                setLevelType(field("level_type"))
                mTarget = field("target").toInt()
                mPlayer = field("player")
                mBubble = field("bubble")
                mTimeLimitSeconds = field("time_limit").toIntOrNull() ?: 0
                mAimPercent = field("aim_percent").toIntOrNull() ?: 100
            }
        }
        val silhouettes = HashSet<String>()
        val types = HashSet<LevelType>()
        for (number in 2231..3230) {
            val random = Random(number.toLong() * 6364136223846793005L + 1442695040888963407L)
            var template: MyLevel
            do { template = templates[random.nextInt(templates.size)] }
            while (template.mLevelType?.isBalance == true)
            val generated = GeneratedLevels.create(number, template, random)
            val board = generated.mBubble
            assertTrue("Floating generated board $number", BoardConnectivity.isConnected(board))
            assertTrue("Shooter color absent in $number", generated.mPlayer.all { it in board })
            assertEquals(if (generated.mLevelType?.hasDoubleShooter == true) generated.mPlayer.length / 2
                else generated.mPlayer.length, generated.mMove)
            if (generated.mLevelType?.isCollect == true) {
                assertEquals(generated.mTarget, board.count { it == 'x' } +
                    board.count { it == 'X' } * LargeItemBubble.ITEMS_PER_BUBBLE)
            } else if (generated.mLevelType == LevelType.KEY_COLLECTION) {
                assertEquals(generated.mTarget, board.count { it != '0' })
            } else {
                assertEquals(generated.mTarget, board.count { it in "rybgpk" })
            }
            silhouettes.add(board.map { if (it == '0') '0' else '1' }.joinToString(""))
            generated.mLevelType?.let(types::add)
        }
        assertTrue("Generated outlines repeat too often: ${silhouettes.size}", silhouettes.size >= 850)
        assertTrue("Too few mechanics: ${types.size}", types.size >= 15)
    }
}
