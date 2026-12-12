package com.zirakusa.stone.nativeapp

import com.zirakusa.stone.nativeapp.ui.components.FloatingHeart
import com.zirakusa.stone.nativeapp.ui.components.SegmentBarRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** La barra de segmentos y el corazón con estallido: reglas puras. */
class SegmentBarTest {
    @Test fun theBarNeverClaimsMoreThanWasDone() {
        assertEquals(1, SegmentBarRules.fixedFor(0f, 20))
        assertEquals(9, SegmentBarRules.fixedFor(0.49f, 20))
        assertEquals(20, SegmentBarRules.fixedFor(1f, 20))
        assertEquals(20, SegmentBarRules.fixedFor(3f, 20))
        assertEquals(18, SegmentBarRules.waitingCap(20))
        assertEquals(listOf(3, 4, 2, 3), (0..3).map { SegmentBarRules.burstSpan(it, 5, 20) })
        assertEquals(1, SegmentBarRules.burstSpan(1, 19, 20))
        assertEquals(0, SegmentBarRules.burstSpan(0, 20, 20))
        assertTrue(SegmentBarRules.burstAlpha(0, 3, 1f) > SegmentBarRules.burstAlpha(2, 3, 1f))
        assertEquals(0f, SegmentBarRules.burstAlpha(0, 3, 0f))
    }

    @Test fun theHeartsFlyUpAndFade() {
        val hearts = FloatingHeart.burst(Random(7))
        assertEquals(10, hearts.size)
        assertTrue(hearts.all { it.vy < 0 })
        val one = hearts.first()
        val steps = generateSequence { one.step() }.takeWhile { it }.count()
        assertEquals(one.maxAge - 1, steps)
        assertTrue(one.alpha in 0f..0.1f)
    }
}
