package com.happypuppy.otiyotrain.sim

import kotlin.math.sin
import kotlin.random.Random

enum class Phase { TITLE, SETTINGS, PLAYING, WORD_COMPLETE, LEVEL_COMPLETE, PAUSED }

class Bubble(val id: Int, val letter: Char, val lane: Int, var y: Float, val colorIndex: Int) {
    var x: Float = LettersGame.laneX(lane)

    /** Seconds left of the "wrong letter" wiggle; taps are ignored while it runs. */
    var shake: Float = 0f
}

sealed interface GameEvent {
    data class Correct(val letter: Char, val slot: Int, val fromX: Float, val fromY: Float) : GameEvent
    data object Wrong : GameEvent
    data class WordComplete(val word: Word, val stars: Int) : GameEvent
    data class LevelComplete(val level: Int) : GameEvent
}

/**
 * All game rules. Coordinates are Y-up inside the play area: x in 0..[WIDTH], y in 0..playHeight.
 * Bubbles spawn just above the top and fall until they leave the bottom.
 */
class LettersGame(
    private val random: Random = Random.Default,
    private val catalog: List<Word> = WordCatalog.words,
) {
    var phase = Phase.TITLE
        private set
    var level = 1
        private set
    var score = 0
        private set
    var combo = 0
        private set

    /** 1-based position of the current word within the level. */
    var wordNumber = 1
        private set
    var word: Word = catalog.first()
        private set

    /** Number of letters already filled in, which is also the index of the target letter. */
    var filled = 0
        private set
    var lastStars = 0
        private set
    var levelStars = 0
        private set
    var time = 0f
        private set
    var playHeight = 600f

    val bubbles = mutableListOf<Bubble>()
    val config: LevelConfig get() = Levels.config(level)
    val targetLetter: Char? get() = word.hebrew.getOrNull(filled)
    val upcomingWordId: String?
        get() = if (wordNumber < Levels.WORDS_PER_LEVEL) wordQueue.firstOrNull()?.id else null
    val hintActive: Boolean get() = wrongOnLetter >= HINT_AFTER_WRONG || idle >= HINT_AFTER_SECONDS

    private val events = mutableListOf<GameEvent>()
    private val wordQueue = ArrayDeque<Word>()
    private var distractors: List<Char> = emptyList()
    private var mistakes = 0
    private var wrongOnLetter = 0
    private var idle = 0f
    private var sinceSpawn = 0f
    private var celebration = 0f
    private var nextBubbleId = 0
    private var pausedFrom = Phase.PLAYING

    fun start(startLevel: Int = 1) {
        score = 0
        startLevel(startLevel.coerceAtLeast(1))
    }

    fun openSettings() {
        if (phase == Phase.TITLE) phase = Phase.SETTINGS
    }

    fun closeSettings() {
        if (phase == Phase.SETTINGS) phase = Phase.TITLE
    }

    fun pause() {
        if (phase == Phase.PLAYING || phase == Phase.WORD_COMPLETE) {
            pausedFrom = phase
            phase = Phase.PAUSED
        }
    }

    fun resume() {
        if (phase == Phase.PAUSED) phase = pausedFrom
    }

    fun goHome() {
        phase = Phase.TITLE
        bubbles.clear()
        events.clear()
    }

    fun nextLevel() {
        if (phase == Phase.LEVEL_COMPLETE) startLevel(level + 1)
    }

    fun drainEvents(): List<GameEvent> {
        if (events.isEmpty()) return emptyList()
        return events.toList().also { events.clear() }
    }

    fun update(dt: Float) {
        when (phase) {
            Phase.PLAYING -> updatePlaying(dt)
            Phase.WORD_COMPLETE -> {
                time += dt
                celebration -= dt
                if (celebration <= 0f) advanceAfterWord()
            }
            else -> Unit
        }
    }

    /** Taps the bubble under the point, if any. Returns true when a bubble reacted. */
    fun tap(x: Float, y: Float): Boolean {
        if (phase != Phase.PLAYING || y > playHeight) return false
        val bubble = bubbles.firstOrNull {
            val dx = it.x - x
            val dy = it.y - y
            dx * dx + dy * dy <= TOUCH_RADIUS * TOUCH_RADIUS
        } ?: return false
        if (bubble.shake > 0f) return false

        if (bubble.letter == targetLetter) accept(bubble) else reject(bubble)
        return true
    }

    private fun accept(bubble: Bubble) {
        bubbles.remove(bubble)
        events += GameEvent.Correct(bubble.letter, filled, bubble.x, bubble.y)
        combo++
        score += LETTER_POINTS + COMBO_BONUS * minOf(combo - 1, MAX_COMBO_STEPS)
        filled++
        wrongOnLetter = 0
        idle = 0f
        if (filled == word.hebrew.length) completeWord()
    }

    private fun reject(bubble: Bubble) {
        bubble.shake = SHAKE_SECONDS
        combo = 0
        mistakes++
        wrongOnLetter++
        events += GameEvent.Wrong
    }

    private fun completeWord() {
        lastStars = starsFor(mistakes)
        levelStars += lastStars
        score += STAR_POINTS * lastStars
        bubbles.clear()
        celebration = CELEBRATION_SECONDS
        phase = Phase.WORD_COMPLETE
        events += GameEvent.WordComplete(word, lastStars)
    }

    private fun advanceAfterWord() {
        if (wordNumber >= Levels.WORDS_PER_LEVEL) {
            phase = Phase.LEVEL_COMPLETE
            events += GameEvent.LevelComplete(level)
        } else {
            wordNumber++
            startWord()
        }
    }

    private fun startLevel(newLevel: Int) {
        level = newLevel
        wordNumber = 1
        levelStars = 0
        combo = 0
        wordQueue.clear()
        startWord()
    }

    private fun startWord() {
        if (wordQueue.isEmpty()) {
            wordQueue.addAll(catalog.filter { it.hebrew.length in config.wordLengths }.shuffled(random))
        }
        word = wordQueue.removeFirst()
        filled = 0
        mistakes = 0
        wrongOnLetter = 0
        idle = 0f
        sinceSpawn = 0f
        distractors = pickDistractors()
        phase = Phase.PLAYING
        prefill()
    }

    private fun pickDistractors(): List<Char> {
        val inWord = word.hebrew.toSet()
        val candidates = Alefbet.LETTERS.toList().filter { it !in inWord }
        val lookalikes = inWord.flatMap { Alefbet.lookalikes(it) }.toSet()
        val otherForms = inWord.mapNotNull { Alefbet.otherForm(it) }.toSet()
        val ordered = if (config.useLookalikes) {
            candidates.shuffled(random).sortedByDescending { it in lookalikes }
        } else {
            candidates.filter { it !in lookalikes && it !in otherForms }.shuffled(random)
        }
        return ordered.take(config.distractorCount)
    }

    /** Puts bubbles on screen right away so there is no wait at the start of a word. */
    private fun prefill() {
        bubbles.clear()
        val count = config.maxBubbles - 1
        val targetAt = random.nextInt(count)
        val lanes = (0 until LANES).shuffled(random)
        val step = playHeight * 0.65f / count
        for (i in 0 until count) {
            val letter = if (i == targetAt) word.hebrew[0] else randomOtherLetter()
            addBubble(letter, lanes[i % LANES], playHeight * 0.35f + step * i)
        }
    }

    private fun updatePlaying(dt: Float) {
        time += dt
        idle += dt
        sinceSpawn += dt
        val speed = config.fallSpeed
        for (bubble in bubbles) {
            bubble.y -= speed * dt
            bubble.x = laneX(bubble.lane) + SWAY * sin(time * 2f + bubble.id)
            bubble.shake = (bubble.shake - dt).coerceAtLeast(0f)
        }
        bubbles.removeAll { it.y < -RADIUS }
        spawn(speed)
    }

    private fun spawn(speed: Float) {
        val target = targetLetter ?: return
        val targetMissing = bubbles.none { it.letter == target && it.y > RADIUS * 2f }
        val interval = (playHeight + RADIUS * 2f) / config.maxBubbles / speed
        val due = sinceSpawn >= interval && bubbles.size < config.maxBubbles
        if (!targetMissing && !due) return

        val spawnY = playHeight + RADIUS
        val freeLanes = (0 until LANES).filter { lane ->
            bubbles.none { it.lane == lane && it.y > spawnY - MIN_GAP }
        }
        if (freeLanes.isEmpty()) return

        val letter = when {
            targetMissing || random.nextFloat() < TARGET_CHANCE -> target
            else -> randomOtherLetter()
        }
        addBubble(letter, freeLanes[random.nextInt(freeLanes.size)], spawnY)
        sinceSpawn = 0f
    }

    private fun randomOtherLetter(): Char {
        val later = word.hebrew.drop(filled + 1).toList()
        val pool = (distractors + later).filter { it != targetLetter }
        return pool[random.nextInt(pool.size)]
    }

    private fun addBubble(letter: Char, lane: Int, y: Float) {
        bubbles += Bubble(nextBubbleId, letter, lane, y, nextBubbleId % COLOR_COUNT)
        nextBubbleId++
    }

    companion object {
        const val WIDTH = 540f
        const val LANES = 4
        const val RADIUS = 58f
        const val TOUCH_RADIUS = 66f
        const val SWAY = 6f
        const val COLOR_COUNT = 6
        const val SHAKE_SECONDS = 0.5f
        const val CELEBRATION_SECONDS = 2.8f
        const val HINT_AFTER_WRONG = 2
        const val HINT_AFTER_SECONDS = 9f
        const val LETTER_POINTS = 10
        const val COMBO_BONUS = 2
        const val MAX_COMBO_STEPS = 5
        const val STAR_POINTS = 20
        private const val TARGET_CHANCE = 0.25f
        private const val MIN_GAP = RADIUS * 2f + 24f

        fun laneX(lane: Int): Float = WIDTH / LANES * (lane + 0.5f)

        fun starsFor(mistakes: Int): Int = when {
            mistakes == 0 -> 3
            mistakes <= 2 -> 2
            else -> 1
        }
    }
}
