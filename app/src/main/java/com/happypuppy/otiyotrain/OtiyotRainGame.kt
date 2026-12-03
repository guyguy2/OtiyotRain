package com.happypuppy.otiyotrain

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.Preferences
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.viewport.ExtendViewport
import com.happypuppy.otiyotrain.sim.GameEvent
import com.happypuppy.otiyotrain.sim.LettersGame
import com.happypuppy.otiyotrain.sim.Levels
import com.happypuppy.otiyotrain.sim.Phase
import com.happypuppy.otiyotrain.ui.Action
import com.happypuppy.otiyotrain.ui.GameRenderer

fun interface WordSpeaker {
    fun speak(word: String)
}

/** Thin shell: owns the viewport, input, audio and preferences. Rules live in [LettersGame]. */
class OtiyotRainGame(
    private val speaker: WordSpeaker,
    private val reducedMotion: Boolean,
    private val openAbout: () -> Unit,
    private val openLearn: (Boolean) -> Unit,
) : ApplicationAdapter() {
    private val game = LettersGame()
    private val viewport = ExtendViewport(LettersGame.WIDTH, MIN_HEIGHT)
    private val touch = Vector2()
    private val sounds = mutableMapOf<String, Sound>()
    private lateinit var renderer: GameRenderer
    private lateinit var prefs: Preferences
    private var soundOn = true
    private var bestScore = 0
    private var startLevel = 1

    override fun create() {
        prefs = Gdx.app.getPreferences("otiyot_rain")
        soundOn = prefs.getBoolean("sound_on", true)
        bestScore = prefs.getInteger("best_score", 0)
        startLevel = prefs.getInteger("start_level", 1).coerceIn(1, Levels.SELECTABLE_COUNT)
        renderer = GameRenderer(reducedMotion)
        for (name in listOf("pop", "boing", "word", "level", "click")) {
            sounds[name] = Gdx.audio.newSound(Gdx.files.internal("sfx/$name.wav"))
        }
        Gdx.input.setCatchKey(Input.Keys.BACK, true)
        Gdx.input.inputProcessor = object : InputAdapter() {
            override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                viewport.unproject(touch.set(screenX.toFloat(), screenY.toFloat()))
                onTouch(touch.x, touch.y)
                return true
            }

            override fun keyDown(keycode: Int): Boolean {
                if (keycode != Input.Keys.BACK) return false
                when (game.phase) {
                    Phase.PLAYING, Phase.WORD_COMPLETE -> game.pause()
                    Phase.PAUSED -> game.resume()
                    Phase.LEVEL_COMPLETE -> game.goHome()
                    Phase.SETTINGS -> game.closeSettings()
                    Phase.TITLE -> Gdx.app.exit()
                }
                return true
            }
        }
    }

    private fun onTouch(x: Float, y: Float) {
        val action = renderer.actionAt(x, y)
        if (action == null) {
            game.tap(x - renderer.offsetX, y)
            return
        }
        when (action) {
            Action.PLAY -> {
                renderer.reset()
                game.start(startLevel)
            }
            Action.OPEN_SETTINGS -> game.openSettings()
            Action.CLOSE_SETTINGS -> game.closeSettings()
            Action.LEVEL_1, Action.LEVEL_2, Action.LEVEL_3, Action.LEVEL_4, Action.LEVEL_5 -> {
                startLevel = action.ordinal - Action.LEVEL_1.ordinal + 1
                prefs.putInteger("start_level", startLevel).flush()
            }
            Action.PAUSE -> game.pause()
            Action.RESUME -> game.resume()
            Action.HOME -> {
                saveBestScore()
                game.goHome()
            }
            Action.NEXT_LEVEL -> game.nextLevel()
            Action.ABOUT -> openAbout()
            Action.LEARN -> openLearn(soundOn)
            Action.SAY_WORD -> if (soundOn) speaker.speak(game.word.hebrew)
            Action.TOGGLE_SOUND -> {
                soundOn = !soundOn
                prefs.putBoolean("sound_on", soundOn).flush()
            }
        }
        if (action != Action.SAY_WORD) play("click")
    }

    override fun resize(width: Int, height: Int) {
        viewport.update(width, height, true)
        renderer.resize(viewport, Gdx.graphics.safeInsetTop, height)
        game.playHeight = renderer.playHeight
    }

    override fun render() {
        val dt = minOf(Gdx.graphics.deltaTime, 0.05f)
        game.update(dt)
        for (event in game.drainEvents()) {
            renderer.onEvent(event)
            when (event) {
                is GameEvent.Correct -> play("pop")
                GameEvent.Wrong -> play("boing")
                is GameEvent.WordComplete -> {
                    play("word")
                    if (soundOn) speaker.speak(event.word.hebrew)
                    saveBestScore()
                }
                is GameEvent.LevelComplete -> play("level")
            }
        }
        viewport.apply()
        renderer.render(game, dt, viewport.camera.combined, soundOn, bestScore, startLevel)
    }

    override fun pause() {
        game.pause()
        saveBestScore()
    }

    private fun saveBestScore() {
        if (game.score > bestScore) {
            bestScore = game.score
            prefs.putInteger("best_score", bestScore).flush()
        }
    }

    private fun play(name: String) {
        if (soundOn) sounds[name]?.play()
    }

    override fun dispose() {
        sounds.values.forEach { it.dispose() }
        renderer.dispose()
    }

    private companion object {
        const val MIN_HEIGHT = 960f
    }
}
