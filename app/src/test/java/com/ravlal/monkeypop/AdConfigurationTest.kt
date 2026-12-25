package com.ravlal.monkeypop

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import com.ravlal.monkeypop.services.ads.AdManager
import org.junit.Test

class AdConfigurationTest {
    @Test fun adsAreOffDuringTestingBuilds() {
        assertFalse(AdManager.ADS_ENABLED)
    }

    private fun resources(path: String): Map<String, String> {
        val file = listOf(File(path), File("app/$path")).first { it.exists() }
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
            .getElementsByTagName("string")
        return (0 until nodes.length).associate { index ->
            val node = nodes.item(index) as org.w3c.dom.Element
            node.getAttribute("name") to node.textContent.trim()
        }
    }

    @Test fun debugUsesOnlyGoogleTestAdsAndReleaseUsesProvidedUnits() {
        val debug = resources("src/debug/res/values/ad_ids.xml")
        val release = resources("src/main/res/values/ad_ids.xml")
        assertEquals(release.keys, debug.keys)
        assertEquals(8, debug.size)
        assertTrue(debug.values.all { it.startsWith("ca-app-pub-3940256099942544") })
        assertTrue(release.values.all { it.startsWith("ca-app-pub-4121966223103572") })
        assertEquals("ca-app-pub-4121966223103572~8985491731", release["admob_app_id"])
        assertEquals("ca-app-pub-4121966223103572/2532277375", release["ad_reward_moves"])
        assertEquals("ca-app-pub-3940256099942544/5354046379", debug["ad_reward_moves"])
    }
}
