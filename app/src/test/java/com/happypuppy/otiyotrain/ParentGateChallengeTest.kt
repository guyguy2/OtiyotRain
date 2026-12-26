package com.happypuppy.otiyotrain

import com.happypuppy.otiyotrain.sim.ParentGateChallenge
import com.happypuppy.otiyotrain.sim.ParentGateOutcome
import com.happypuppy.otiyotrain.sim.ParentGateSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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
            assertTrue(challenge.isCorrectInput(" ${challenge.answer} "))
            assertFalse(challenge.isCorrectInput(""))
            assertFalse(challenge.isCorrectInput("abc"))
            assertFalse(challenge.isCorrectInput("${challenge.answer - 1}"))
            challenge.choices.filter { it != challenge.answer }.forEach { distractor ->
                assertFalse(challenge.isCorrect(distractor))
            }
        }
    }

    @Test
    fun generateDistinctProducesDifferentChallengeAndAnswer() {
        repeat(50) { seed ->
            val rng = Random(seed)
            val first = ParentGateChallenge.generate(rng)
            val second = ParentGateChallenge.generateDistinct(first, rng)
            assertNotEquals("Retry challenge must have a distinct answer", first.answer, second.answer)
            val sameFactors = (first.left == second.left && first.right == second.right) ||
                (first.left == second.right && first.right == second.left)
            assertFalse("Retry challenge must not reuse the same factors", sameFactors)
        }
    }

    @Test
    fun sessionRejectsBlankOrNonNumericWithoutBypassingOrCountingCrash() {
        val initial = ParentGateChallenge.fromFactors(7, 8)
        val session = ParentGateSession(initialChallenge = initial, random = Random(1))

        assertEquals(ParentGateOutcome.InvalidInput, session.submit("", nowMs = 1_000L))
        assertEquals(ParentGateOutcome.InvalidInput, session.submit("  ", nowMs = 1_000L))
        assertEquals(ParentGateOutcome.InvalidInput, session.submit("seven", nowMs = 1_000L))
        assertEquals(0, session.wrongAttempts)
        assertEquals(ParentGateOutcome.Passed, session.submit("56", nowMs = 1_000L))
    }

    @Test
    fun sessionRegeneratesDistinctChallengeEnforcesCooldownAndLocksOutOnRepeatedMiss() {
        val initial = ParentGateChallenge.fromFactors(7, 8)
        val session = ParentGateSession(
            initialChallenge = initial,
            maxWrongAttempts = 2,
            cooldownMs = 1_500L,
            random = Random(42),
        )

        // First wrong answer triggers distinct regeneration and 1500ms cooldown.
        val firstOutcome = session.submit("55", nowMs = 10_000L)
        assertTrue(firstOutcome is ParentGateOutcome.Retry)
        val retry = firstOutcome as ParentGateOutcome.Retry
        assertEquals(1, retry.wrongAttempts)
        assertEquals(11_500L, retry.cooldownUntilMs)
        assertNotEquals(initial.answer, retry.nextChallenge.answer)

        // Submitting even the right answer during cooldown is blocked.
        val duringCooldown = session.submit(retry.nextChallenge.answer.toString(), nowMs = 10_500L)
        assertTrue(duringCooldown is ParentGateOutcome.CoolingDown)
        assertEquals(1_000L, (duringCooldown as ParentGateOutcome.CoolingDown).remainingMs)

        // Second wrong answer after cooldown triggers LockedOut (auto-dismiss).
        val secondWrong = session.submit("${retry.nextChallenge.answer + 1}", nowMs = 11_500L)
        assertEquals(ParentGateOutcome.LockedOut, secondWrong)
        assertEquals(2, session.wrongAttempts)
    }

    @Test
    fun sessionPassesAfterCooldownWithCorrectAnswerOnNewChallenge() {
        val initial = ParentGateChallenge.fromFactors(6, 9)
        val session = ParentGateSession(
            initialChallenge = initial,
            maxWrongAttempts = 2,
            cooldownMs = 1_500L,
            random = Random(7),
        )

        val retry = session.submit("50", nowMs = 5_000L) as ParentGateOutcome.Retry
        assertEquals(
            ParentGateOutcome.Passed,
            session.submit(retry.nextChallenge.answer.toString(), nowMs = 6_500L),
        )
    }
}
