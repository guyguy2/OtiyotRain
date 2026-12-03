package com.happypuppy.otiyotrain

import com.happypuppy.otiyotrain.sim.ParentGateChallenge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ParentGateChallengeTest {
    @Test
    fun generatesValidUniqueChoicesAcrossSeeds() {
        repeat(100) { seed ->
            val challenge = ParentGateChallenge.generate(Random(seed))
            assertTrue(challenge.left in 6..9)
            assertTrue(challenge.right in 6..9)
            assertEquals(challenge.left * challenge.right, challenge.answer)
            assertEquals(3, challenge.choices.size)
            assertEquals(3, challenge.choices.distinct().size)
            assertTrue(challenge.choices.all { it > 0 })
            assertTrue(challenge.answer in challenge.choices)
            assertTrue(challenge.isCorrect(challenge.answer))
            challenge.choices.filter { it != challenge.answer }.forEach { distractor ->
                assertFalse(challenge.isCorrect(distractor))
            }
        }
    }
}
