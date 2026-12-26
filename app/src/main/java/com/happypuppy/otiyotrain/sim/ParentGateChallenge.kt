package com.happypuppy.otiyotrain.sim

import kotlin.random.Random

/**
 * Multiplication challenge for a Families-compliant parent gate protecting outbound store links.
 */
data class ParentGateChallenge(
    val left: Int,
    val right: Int,
    val answer: Int,
    val choices: List<Int>,
) {
    fun isCorrect(choice: Int): Boolean = choice == answer

    fun isCorrectInput(rawInput: String): Boolean = rawInput.trim().toIntOrNull() == answer

    companion object {
        fun generate(random: Random = Random.Default): ParentGateChallenge {
            val left = random.nextInt(6, 10)
            val right = random.nextInt(6, 10)
            val answer = left * right
            val distractors = mutableSetOf<Int>()
            while (distractors.size < 2) {
                val delta = random.nextInt(-6, 7)
                val candidate = answer + delta
                if (candidate > 0 && candidate != answer) {
                    distractors.add(candidate)
                }
            }
            return ParentGateChallenge(
                left = left,
                right = right,
                answer = answer,
                choices = (distractors + answer).shuffled(random),
            )
        }

        /** Generates a challenge with distinct factors and answer from [previous]. */
        fun generateDistinct(
            previous: ParentGateChallenge,
            random: Random = Random.Default,
        ): ParentGateChallenge {
            repeat(32) {
                val candidate = generate(random)
                val sameFactors = (candidate.left == previous.left && candidate.right == previous.right) ||
                    (candidate.left == previous.right && candidate.right == previous.left)
                if (!sameFactors && candidate.answer != previous.answer) {
                    return candidate
                }
            }
            val nextLeft = if (previous.left < 9) previous.left + 1 else 6
            val nextRight = if (previous.right < 9) previous.right + 1 else 7
            val answer = nextLeft * nextRight
            return ParentGateChallenge(
                left = nextLeft,
                right = nextRight,
                answer = answer,
                choices = listOf(answer, answer + 2, (answer - 2).coerceAtLeast(1)),
            )
        }

        fun fromFactors(left: Int, right: Int): ParentGateChallenge {
            val clampedLeft = left.coerceIn(6, 9)
            val clampedRight = right.coerceIn(6, 9)
            val answer = clampedLeft * clampedRight
            return ParentGateChallenge(
                left = clampedLeft,
                right = clampedRight,
                answer = answer,
                choices = listOf(answer, answer + 2, (answer - 2).coerceAtLeast(1)),
            )
        }
    }
}

sealed interface ParentGateOutcome {
    data object Passed : ParentGateOutcome
    data object InvalidInput : ParentGateOutcome
    data class CoolingDown(val remainingMs: Long) : ParentGateOutcome
    data class Retry(
        val nextChallenge: ParentGateChallenge,
        val cooldownUntilMs: Long,
        val wrongAttempts: Int,
    ) : ParentGateOutcome
    data object LockedOut : ParentGateOutcome
}

/**
 * Pure-Kotlin state machine enforcing parent-gate retry hardening:
 * typed numeric answer verification, distinct challenge regeneration, retry cooldown,
 * and automatic dismissal after repeated misses.
 */
class ParentGateSession(
    initialChallenge: ParentGateChallenge = ParentGateChallenge.generate(),
    initialWrongAttempts: Int = 0,
    initialCooldownUntilMs: Long = 0L,
    private val maxWrongAttempts: Int = DEFAULT_MAX_WRONG_ATTEMPTS,
    private val cooldownMs: Long = DEFAULT_COOLDOWN_MS,
    private val random: Random = Random.Default,
) {
    var challenge: ParentGateChallenge = initialChallenge
        private set
    var wrongAttempts: Int = initialWrongAttempts.coerceAtLeast(0)
        private set
    var cooldownUntilMs: Long = initialCooldownUntilMs
        private set

    fun remainingCooldownMs(nowMs: Long): Long = (cooldownUntilMs - nowMs).coerceAtLeast(0L)

    fun submit(rawInput: String, nowMs: Long): ParentGateOutcome {
        val remaining = remainingCooldownMs(nowMs)
        if (remaining > 0L) {
            return ParentGateOutcome.CoolingDown(remaining)
        }
        val parsed = rawInput.trim().toIntOrNull() ?: return ParentGateOutcome.InvalidInput
        if (challenge.isCorrect(parsed)) {
            return ParentGateOutcome.Passed
        }
        wrongAttempts++
        if (wrongAttempts >= maxWrongAttempts) {
            return ParentGateOutcome.LockedOut
        }
        challenge = ParentGateChallenge.generateDistinct(challenge, random)
        cooldownUntilMs = nowMs + cooldownMs
        return ParentGateOutcome.Retry(challenge, cooldownUntilMs, wrongAttempts)
    }

    companion object {
        const val DEFAULT_MAX_WRONG_ATTEMPTS = 2
        const val DEFAULT_COOLDOWN_MS = 1_500L
    }
}
