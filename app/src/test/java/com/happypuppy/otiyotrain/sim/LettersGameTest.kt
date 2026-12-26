package com.happypuppy.otiyotrain.sim

import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LettersGameTest {
    private fun newGame(seed: Int = 1) = LettersGame(Random(seed)).apply { start() }

    /** Runs the game until a tappable bubble matching [wanted] exists, then returns it. */
    private fun LettersGame.waitFor(wanted: (Char) -> Boolean): Bubble {
        repeat(1200) {
            bubbles.firstOrNull { it.shake == 0f && it.y in 0f..playHeight && wanted(it.letter) }
                ?.let { return it }
            update(1f / 60f)
        }
        error("no matching bubble within 20 seconds")
    }

    private fun LettersGame.tapCorrect() {
        val bubble = waitFor { it == targetLetter }
        assertTrue(tap(bubble.x, bubble.y))
    }

    private fun LettersGame.tapWrong() {
        val bubble = waitFor { it != targetLetter }
        assertTrue(tap(bubble.x, bubble.y))
    }

    private fun LettersGame.spellWord() {
        while (phase == Phase.PLAYING) tapCorrect()
    }

    private fun LettersGame.finishCelebration() = update(LettersGame.CELEBRATION_SECONDS + 0.1f)

    @Test
    fun correctTapsFillTheWordInReadingOrder() {
        val game = newGame()
        val expected = game.word.hebrew
        val filledLetters = StringBuilder()

        while (game.phase == Phase.PLAYING) {
            game.tapCorrect()
            game.drainEvents().filterIsInstance<GameEvent.Correct>().forEach { filledLetters.append(it.letter) }
        }

        assertEquals(expected, filledLetters.toString())
        assertEquals(Phase.WORD_COMPLETE, game.phase)
        assertEquals(3, game.lastStars)
    }

    @Test
    fun wrongTapKeepsProgressAndResetsCombo() {
        val game = newGame()
        game.tapCorrect()
        assertEquals(1, game.combo)
        val scoreBefore = game.score

        game.tapWrong()

        assertEquals(1, game.filled)
        assertEquals(0, game.combo)
        assertEquals(scoreBefore, game.score)
        assertTrue(game.drainEvents().contains(GameEvent.Wrong))
    }

    @Test
    fun shakingBubbleIgnoresRepeatedTaps() {
        val game = newGame()
        val wrong = game.waitFor { it != game.targetLetter }
        assertTrue(game.tap(wrong.x, wrong.y))

        assertFalse(game.tap(wrong.x, wrong.y))
    }

    @Test
    fun twoWrongTapsTurnOnTheHint() {
        val game = newGame()
        game.tapWrong()
        assertFalse(game.hintActive)

        game.tapWrong()

        assertTrue(game.hintActive)
    }

    @Test
    fun starsDependOnMistakes() {
        assertEquals(3, LettersGame.starsFor(0))
        assertEquals(2, LettersGame.starsFor(1))
        assertEquals(2, LettersGame.starsFor(2))
        assertEquals(1, LettersGame.starsFor(3))
    }

    @Test
    fun scoreAddsComboAndStarBonus() {
        val game = newGame()

        game.spellWord()

        // Level 1 words have two letters: 10 + 12, then 3 stars * 20.
        assertEquals(82, game.score)
    }

    @Test
    fun fiveWordsFinishALevelAndWordsGetLonger() {
        val game = newGame()
        val seen = mutableSetOf<Word>()
        repeat(Levels.WORDS_PER_LEVEL) {
            seen += game.word
            game.spellWord()
            game.finishCelebration()
        }

        assertEquals(Levels.WORDS_PER_LEVEL, seen.size)
        assertEquals(Phase.LEVEL_COMPLETE, game.phase)
        assertEquals(15, game.levelStars)

        game.nextLevel()

        assertEquals(2, game.level)
        assertEquals(3, game.word.hebrew.length)
        assertEquals(Phase.PLAYING, game.phase)
    }

    @Test
    fun targetLetterKeepsComingBackWhenMissed() {
        val game = newGame()
        repeat(60 * 90) {
            game.update(1f / 60f)
            if (it % 600 == 599) game.waitFor { letter -> letter == game.targetLetter }
        }
        assertEquals(0, game.filled)
    }

    @Test
    fun bubblesNeverOverlap() {
        val game = newGame(7)
        repeat(60 * 120) {
            game.update(1f / 60f)
            val list = game.bubbles
            for (i in list.indices) for (j in i + 1 until list.size) {
                val dx = list[i].x - list[j].x
                val dy = list[i].y - list[j].y
                assertTrue(dx * dx + dy * dy >= 4f * LettersGame.RADIUS * LettersGame.RADIUS)
            }
        }
    }

    @Test
    fun pauseFreezesBubblesAndResumeContinues() {
        val game = newGame()
        game.pause()
        val before = game.bubbles.map { it.y }

        game.update(1f)

        assertEquals(before, game.bubbles.map { it.y })
        game.resume()
        assertEquals(Phase.PLAYING, game.phase)
    }

    @Test
    fun earlyLevelsAvoidLookalikeLetters() {
        repeat(30) { seed ->
            val game = newGame(seed)
            val inWord = game.word.hebrew.toSet()
            val confusing = inWord.flatMap { Alefbet.lookalikes(it) + listOfNotNull(Alefbet.otherForm(it)) } - inWord
            repeat(600) {
                game.update(1f / 60f)
                assertTrue(game.bubbles.none { it.letter in confusing })
            }
        }
    }

    @Test
    fun everyWordIsHebrewLettersWithAPictureAndFitsALevel() {
        val ids = WordCatalog.words.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(WordCatalog.words.size, WordCatalog.words.map { it.hebrew }.toSet().size)
        for (word in WordCatalog.words) {
            assertTrue(word.id, word.hebrew.all { it in Alefbet.LETTERS })
            assertTrue(word.id, word.hebrew.length in 2..5)
            assertTrue(word.id, File("src/main/assets/pictures/${word.id}.png").isFile)
        }
        for (level in 1..8) {
            val usable = WordCatalog.words.count { it.hebrew.length in Levels.config(level).wordLengths }
            assertTrue("level $level", usable >= Levels.WORDS_PER_LEVEL)
        }
    }

    @Test
    fun everyHebrewLetterAppearsInWordCatalog() {
        val used = WordCatalog.words.flatMap { it.hebrew.toList() }.toSet()
        for (letter in Alefbet.LETTERS) {
            assertTrue("missing $letter", letter in used)
        }
    }

    @Test
    fun finalFormsAppearOnlyAtTheEndOfWords() {
        val finals = "ךםןףץ"
        for (word in WordCatalog.words) {
            assertTrue(word.id, word.hebrew.dropLast(1).none { it in finals })
        }
    }

    @Test
    fun visualOrderPutsTheFirstLetterOnTheRight() {
        assertEquals("בלכ", Alefbet.visualOrder("כלב"))
    }

    @Test
    fun praiseHasHebrewTextWithSupportedGlyphs() {
        assertEquals(Praise("Perfect!", "מושלם!"), Praise.forStars(3))
        assertEquals(Praise("Great job!", "כל הכבוד!"), Praise.forStars(2))
        assertEquals(Praise("You did it!", "הצלחת!"), Praise.forStars(1))

        val allowed = Alefbet.LETTERS + " !"
        val hebrewLines = (1..3).map { Praise.forStars(it).hebrew } + Praise.LEVEL_COMPLETE_HEBREW
        for (line in hebrewLines) {
            assertTrue(line, line.all { it in allowed })
            assertEquals('!', Alefbet.visualOrder(line).first())
        }
    }

    @Test
    fun startAtSelectedLevelUsesThatLevelsWordLengthsAndSpeed() {
        val game = LettersGame(Random(1)).apply { start(4) }

        assertEquals(4, game.level)
        assertEquals(Phase.PLAYING, game.phase)
        assertTrue(game.word.hebrew.length in Levels.config(4).wordLengths)

        val clamped = LettersGame(Random(1)).apply { start(0) }
        assertEquals(1, clamped.level)
    }

    @Test
    fun settingsOpensFromTitleAndClosesBackToTitle() {
        val game = LettersGame(Random(1))
        assertEquals(Phase.TITLE, game.phase)

        game.openSettings()
        assertEquals(Phase.SETTINGS, game.phase)

        game.closeSettings()
        assertEquals(Phase.TITLE, game.phase)
    }

    @Test
    fun higherLevelsUseLongerWordsAndFasterBalloons() {
        var prev = Levels.config(1)
        for (level in 1..Levels.SELECTABLE_COUNT) {
            val cfg = Levels.config(level)
            if (level > 1) {
                assertTrue("min len level $level", cfg.wordLengths.first >= prev.wordLengths.first)
                assertTrue("max len level $level", cfg.wordLengths.last >= prev.wordLengths.last)
                assertTrue("speed level $level", cfg.fallSpeed > prev.fallSpeed)
            }
            val desc = Levels.description(level)
            assertTrue(desc, desc.isNotBlank() && desc.all { it in ' '..'~' })
            prev = cfg
        }
    }

    @Test
    fun alefbetInfoCoversEveryLetterInOrder() {
        assertEquals(Alefbet.LETTERS, Alefbet.info.map { it.char }.joinToString(""))
        val nikkud = '\u05B0'..'\u05C7'
        for (item in Alefbet.info) {
            assertTrue(item.char.toString(), item.name.isNotBlank())
            assertTrue(item.char.toString(), item.sound.isNotBlank())
            assertTrue(item.char.toString(), item.hebrewName.isNotBlank())
            assertTrue(item.hebrewName, item.hebrewName.any { it in Alefbet.LETTERS })
            assertTrue(
                item.hebrewName,
                item.hebrewName.all { it in Alefbet.LETTERS || it in nikkud || it == ' ' }
            )
        }
        assertEquals(setOf('ך', 'ם', 'ן', 'ף', 'ץ'), Alefbet.info.filter { it.isFinal }.map { it.char }.toSet())
    }

    @Test
    fun alefbetHebrewNamesAreVocalizedAndAvoidHomographs() {
        val nikkud = '\u05B0'..'\u05C7'
        val byChar = Alefbet.info.associateBy { it.char }

        for (item in Alefbet.info) {
            assertTrue(
                "Expected nikkud in ${item.char}: ${item.hebrewName}",
                item.hebrewName.any { it in nikkud }
            )
        }

        assertNotEquals("אלף", byChar.getValue('א').hebrewName)
        assertNotEquals("למד", byChar.getValue('ל').hebrewName)

        val oldAmbiguousUnvoweled = mapOf(
            'ב' to "בית",
            'ד' to "דלת",
            'ה' to "הא",
            'ח' to "חית",
            'ט' to "טית",
            'ס' to "סמך",
            'פ' to "פא",
            'ף' to "פא סופית",
            'צ' to "צדי",
            'ץ' to "צדי סופית",
            'ר' to "ריש",
        )
        for ((letter, oldName) in oldAmbiguousUnvoweled) {
            val stripped = byChar.getValue(letter).hebrewName.filterNot { it in nikkud }
            assertNotEquals("Expected phonetic override for $letter", oldName, stripped)
        }
    }

    @Test
    fun praiseForStarsReusesPreallocatedInstances() {
        assertTrue(Praise.forStars(3) === Praise.forStars(3))
        assertTrue(Praise.forStars(2) === Praise.forStars(2))
        assertTrue(Praise.forStars(1) === Praise.forStars(1))
    }

    @Test
    fun drainEventsReturnsSharedEmptyListWhenNoEventsQueued() {
        val game = newGame()
        assertTrue(game.drainEvents() === emptyList<GameEvent>())
    }

    @Test
    fun upcomingWordIdPeeksNextWordForAsyncPrefetching() {
        val game = newGame(seed = 3)
        for (wordNum in 1 until Levels.WORDS_PER_LEVEL) {
            val expectedNext = game.upcomingWordId
            assertTrue("Expected upcomingWordId for word $wordNum", expectedNext != null)
            assertNotEquals("upcomingWordId should differ from current word", game.word.id, expectedNext)
            game.spellWord()
            assertEquals("upcomingWordId should remain stable during WORD_COMPLETE", expectedNext, game.upcomingWordId)
            game.finishCelebration()
            assertEquals("Next active word should match prefetched upcomingWordId", expectedNext, game.word.id)
        }
        assertEquals("Last word in level has no upcoming word in this level", null, game.upcomingWordId)
    }
}
