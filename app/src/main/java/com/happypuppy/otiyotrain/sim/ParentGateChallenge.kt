package com.happypuppy.otiyotrain.sim

import kotlin.random.Random

/**
 * Simple multiplication challenge for a Families-compliant parent gate
 * protecting outbound store links.
 */
data class ParentGateChallenge(
    val left: Int,
    val right: Int,
    val answer: Int,
    val choices: List<Int>,
) {
    fun isCorrect(choice: Int): Boolean = choice == answer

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
    }
}
