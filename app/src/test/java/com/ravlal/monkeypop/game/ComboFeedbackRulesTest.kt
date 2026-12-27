package com.ravlal.monkeypop.game

import com.ravlal.monkeypop.game.effect.ComboFeedbackRules
import com.ravlal.monkeypop.game.effect.ComboFeedbackRules.PraiseKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ComboFeedbackRulesTest {

    @Test
    fun popPitchRate_escalatesAndClamps() {
        assertEquals(1.0f, ComboFeedbackRules.popPitchRate(-2), 0.0001f)
        assertEquals(1.0f, ComboFeedbackRules.popPitchRate(0), 0.0001f)
        assertTrue(ComboFeedbackRules.popPitchRate(1) > ComboFeedbackRules.popPitchRate(0))
        assertTrue(ComboFeedbackRules.popPitchRate(5) > ComboFeedbackRules.popPitchRate(4))
        assertEquals(1.6f, ComboFeedbackRules.popPitchRate(12), 0.0001f)
        assertEquals(1.6f, ComboFeedbackRules.popPitchRate(50), 0.0001f)
    }

    @Test
    fun praiseForCluster_matchesExpectedTiers() {
        assertNull(ComboFeedbackRules.praiseForCluster(3))
        assertNull(ComboFeedbackRules.praiseForCluster(4))
        assertEquals(PraiseKind.GREAT, ComboFeedbackRules.praiseForCluster(5))
        assertEquals(PraiseKind.GREAT, ComboFeedbackRules.praiseForCluster(6))
        assertEquals(PraiseKind.AMAZING, ComboFeedbackRules.praiseForCluster(7))
        assertEquals(PraiseKind.AMAZING, ComboFeedbackRules.praiseForCluster(9))
        assertEquals(PraiseKind.POPTASTIC, ComboFeedbackRules.praiseForCluster(10))
        assertEquals(PraiseKind.POPTASTIC, ComboFeedbackRules.praiseForCluster(18))
    }

    @Test
    fun praiseForDrop_matchesExpectedTiers() {
        assertNull(ComboFeedbackRules.praiseForDrop(4))
        assertEquals(PraiseKind.GREAT, ComboFeedbackRules.praiseForDrop(5))
        assertEquals(PraiseKind.AMAZING, ComboFeedbackRules.praiseForDrop(8))
        assertEquals(PraiseKind.POPTASTIC, ComboFeedbackRules.praiseForDrop(12))
    }

    @Test
    fun scorePoints_matchesRealPointsPerBubble() {
        assertEquals(30, ComboFeedbackRules.scorePoints(3))
        assertEquals(50, ComboFeedbackRules.scorePoints(5))
        assertEquals(120, ComboFeedbackRules.scorePoints(12))
    }

    @Test
    fun shakeSpecs_triggerAtBigDropAndScaleUp() {
        assertNull(ComboFeedbackRules.shakeSpecForDrop(0))
        assertNull(ComboFeedbackRules.shakeSpecForDrop(4))
        val small = ComboFeedbackRules.shakeSpecForDrop(5)
        val medium = ComboFeedbackRules.shakeSpecForDrop(7)
        val large = ComboFeedbackRules.shakeSpecForDrop(10)
        assertNotNull(small)
        assertNotNull(medium)
        assertNotNull(large)
        assertTrue(medium!!.intensityDp > small!!.intensityDp)
        assertTrue(large!!.intensityDp > medium.intensityDp)
        assertTrue(ComboFeedbackRules.shakeSpecForBomb().intensityDp >= large.intensityDp)
    }

    @Test
    fun cascadeSoundCount_isCapped() {
        assertEquals(0, ComboFeedbackRules.cascadeSoundCount(-1))
        assertEquals(3, ComboFeedbackRules.cascadeSoundCount(3))
        assertEquals(ComboFeedbackRules.MAX_CASCADE_SOUNDS, ComboFeedbackRules.cascadeSoundCount(20))
    }

    @Test
    fun isBigCombo_matchesThreshold() {
        assertFalse(ComboFeedbackRules.isBigCombo(4))
        assertTrue(ComboFeedbackRules.isBigCombo(5))
    }
}
