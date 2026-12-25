package com.happypuppy.otiyotrain.ui

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.utils.Disposable
import com.badlogic.gdx.utils.viewport.Viewport
import com.happypuppy.otiyotrain.sim.Alefbet
import com.happypuppy.otiyotrain.sim.Bubble
import com.happypuppy.otiyotrain.sim.GameEvent
import com.happypuppy.otiyotrain.sim.LettersGame
import com.happypuppy.otiyotrain.sim.Levels
import com.happypuppy.otiyotrain.sim.Phase
import com.happypuppy.otiyotrain.sim.Praise
import com.happypuppy.otiyotrain.sim.WordCatalog

enum class Action {
    PLAY,
    LEARN,
    OPEN_SETTINGS,
    CLOSE_SETTINGS,
    LEVEL_1,
    LEVEL_2,
    LEVEL_3,
    LEVEL_4,
    LEVEL_5,
    PAUSE,
    RESUME,
    HOME,
    NEXT_LEVEL,
    SAY_WORD,
    TOGGLE_SOUND,
    ABOUT,
}

private class Button(val action: Action, val bounds: Rectangle = Rectangle())

private class Flight(val letter: Char, val slot: Int, val fromX: Float, val fromY: Float) {
    var toX = Float.NaN
    var t = 0f
}

private class Confetti {
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var life = 0f
    var color: Color = Color.WHITE
}

private class Fonts(scale: Float) : Disposable {
    private val print = FreeTypeFontGenerator(Gdx.files.internal("fonts/print.ttf"))
    private val cursive = FreeTypeFontGenerator(Gdx.files.internal("fonts/cursive.ttf"))

    val small = make(print, 28, scale)
    val medium = make(print, 40, scale)
    val big = make(print, 62, scale)
    val tile = make(print, 54, scale)
    val bubble = make(cursive, 66, scale)
    val slot = make(cursive, 74, scale)

    private fun make(generator: FreeTypeFontGenerator, size: Int, scale: Float): BitmapFont {
        val parameter = FreeTypeFontGenerator.FreeTypeFontParameter().apply {
            this.size = (size * scale).toInt()
            characters = FreeTypeFontGenerator.DEFAULT_CHARS + Alefbet.LETTERS
            minFilter = Texture.TextureFilter.Linear
            magFilter = Texture.TextureFilter.Linear
        }
        return generator.generateFont(parameter).apply {
            data.setScale(1f / scale)
            setUseIntegerPositions(false)
        }
    }

    override fun dispose() {
        listOf(small, medium, big, tile, bubble, slot).forEach { it.dispose() }
        print.dispose()
        cursive.dispose()
    }
}

/** Draws every screen and knows where the buttons are. Holds only visual state. */
class GameRenderer(private val reducedMotion: Boolean) : Disposable {
    /** Left edge of the 540-wide column, for screens wider than the design width. */
    var offsetX = 0f
        private set
    var playHeight = 600f
        private set

    private val batch = SpriteBatch()
    private val shapes = ShapeRenderer()
    private val layout = GlyphLayout()
    private var fonts: Fonts? = null
    private var fontScale = 0f
    private val pictures = mutableMapOf<String, Texture>()
    private var happyPuppyLogo: Texture? = null
    private var happyPuppyLogoChecked = false
    private val splashSkyBottom = Color()
    private val splashSkyTop = Color()
    private val splashHaloColor = Color()
    private val splashAccentColor = Color()
    private val splashTrackColor = Color()
    private val splashInkColor = Color()
    private val splashSubInkColor = Color()

    private fun picture(id: String): Texture = pictures.getOrPut(id) {
        Texture(Gdx.files.internal("pictures/$id.png"), true).apply {
            setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
        }
    }

    private var worldWidth = LettersGame.WIDTH
    private var worldHeight = 960f
    private var top = 960f
    private var cardSize = 220f

    private val buttons = mutableListOf<Button>()
    private val flights = mutableListOf<Flight>()
    private val confetti = Array(90) { Confetti() }
    private var clock = 0f

    fun resize(viewport: Viewport, safeInsetTopPx: Int, screenHeightPx: Int) {
        worldWidth = viewport.worldWidth
        worldHeight = viewport.worldHeight
        offsetX = (worldWidth - LettersGame.WIDTH) / 2f
        top = worldHeight - safeInsetTopPx * worldHeight / screenHeightPx.coerceAtLeast(1)
        cardSize = minOf(240f, worldHeight * 0.2f)
        playHeight = slotBottom() - 16f

        val scale = viewport.screenWidth / worldWidth
        if (scale > 0f && scale != fontScale) {
            fonts?.dispose()
            fonts = Fonts(scale)
            fontScale = scale
        }
    }

    private fun cardBottom() = top - HUD_HEIGHT - cardSize
    private fun printBottom() = cardBottom() - 12f - TILE_HEIGHT
    private fun slotBottom() = printBottom() - 8f - SLOT_HEIGHT

    /** Centre x of letter [index], counting from the right as Hebrew is read. */
    private fun letterX(index: Int, length: Int): Float {
        val total = length * TILE_WIDTH + (length - 1) * TILE_GAP
        val right = worldWidth / 2f + total / 2f
        return right - TILE_WIDTH / 2f - index * (TILE_WIDTH + TILE_GAP)
    }

    fun actionAt(x: Float, y: Float): Action? = buttons.firstOrNull { it.bounds.contains(x, y) }?.action

    fun reset() {
        flights.clear()
        confetti.forEach { it.life = 0f }
    }

    fun onEvent(event: GameEvent) {
        when (event) {
            is GameEvent.Correct -> flights += Flight(event.letter, event.slot, event.fromX + offsetX, event.fromY)
            is GameEvent.WordComplete -> burst()
            is GameEvent.LevelComplete -> burst()
            GameEvent.Wrong -> Unit
        }
    }

    private fun burst() {
        if (reducedMotion) return
        for (piece in confetti) {
            piece.x = worldWidth / 2f
            piece.y = slotBottom()
            piece.vx = MathUtils.random(-260f, 260f)
            piece.vy = MathUtils.random(-80f, 520f)
            piece.life = MathUtils.random(1f, 2.2f)
            piece.color = BUBBLE_COLORS[MathUtils.random(BUBBLE_COLORS.lastIndex)]
        }
    }

    fun render(game: LettersGame, dt: Float, projection: Matrix4, soundOn: Boolean, bestScore: Int, startLevel: Int) {
        val f = fonts ?: return
        if (game.phase != Phase.PAUSED) {
            clock += dt
            animate(dt)
        }
        buttons.clear()
        shapes.projectionMatrix = projection
        batch.projectionMatrix = projection

        Gdx.gl.glClearColor(SKY_TOP.r, SKY_TOP.g, SKY_TOP.b, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        drawBackground()

        when (game.phase) {
            Phase.TITLE -> {
                drawTitle(f, startLevel, bestScore)
                return
            }
            Phase.SETTINGS -> {
                drawSettings(f, soundOn, startLevel)
                return
            }
            else -> Unit
        }

        flights.forEach { it.toX = letterX(it.slot, game.word.hebrew.length) }
        drawBubbles(f, game)
        drawWordPanel(f, game)
        drawFlights(f)
        drawConfetti()

        when (game.phase) {
            Phase.WORD_COMPLETE -> drawStarsBanner(f, game)
            Phase.PAUSED -> drawPause(f, soundOn)
            Phase.LEVEL_COMPLETE -> drawLevelComplete(f, game)
            else -> Unit
        }
    }

    fun renderStartupSplash(
        projection: Matrix4,
        backdropAlpha: Float,
        contentAlpha: Float,
        contentScale: Float,
        progress: Float,
    ) {
        val f = fonts ?: return
        val bgAlpha = backdropAlpha.coerceIn(0f, 1f)
        val fgAlpha = contentAlpha.coerceIn(0f, 1f)
        if (bgAlpha <= 0.001f && fgAlpha <= 0.001f) return

        shapes.projectionMatrix = projection
        batch.projectionMatrix = projection

        if (bgAlpha >= 0.999f) {
            Gdx.gl.glClearColor(SKY_BOTTOM.r, SKY_BOTTOM.g, SKY_BOTTOM.b, 1f)
            Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        }

        val cx = worldWidth * 0.5f
        val topEdge = top - 24f
        val bottomEdge = 24f
        val cy = bottomEdge + (topEdge - bottomEdge) * 0.5f
        val scale = contentScale.coerceIn(0.85f, 1.05f)

        val mascotY = cy + 165f
        val studioTitleY = cy + 50f
        val presentsY = cy + 12f
        val dividerY = cy - 22f
        val emblemY = cy - 82f
        val gameTitleY = cy - 150f
        val taglineY = cy - 212f
        val barW = 200f
        val barH = 6f
        val barY = 86f
        val skipHintY = 54f

        beginShapes()
        if (bgAlpha > 0.001f) {
            splashSkyBottom.set(SKY_BOTTOM).apply { a = bgAlpha }
            splashSkyTop.set(SKY_TOP).apply { a = bgAlpha }
            shapes.rect(0f, 0f, worldWidth, worldHeight, splashSkyBottom, splashSkyBottom, splashSkyTop, splashSkyTop)
        }

        if (fgAlpha > 0.001f) {
            // Soft white and sky halos behind the studio mascot
            splashHaloColor.set(1f, 1f, 1f, 0.36f * fgAlpha)
            shapes.color = splashHaloColor
            shapes.circle(cx, mascotY, 132f * scale, 36)
            splashHaloColor.set(1f, 1f, 1f, 0.68f * fgAlpha)
            shapes.color = splashHaloColor
            shapes.circle(cx, mascotY, 92f * scale, 32)

            // Sky-blue divider pill
            splashAccentColor.set(SPLASH_DIVIDER).apply { a = 0.85f * fgAlpha }
            shapes.color = splashAccentColor
            roundRect(cx - 32f, dividerY - 2f, 64f, 4f, 2f)

            // Cheerful Otiyot Rain bubble emblem matching launcher icon
            val bubbleRadius = 29f * scale
            splashHaloColor.set(1f, 1f, 1f, fgAlpha)
            shapes.color = splashHaloColor
            shapes.circle(cx, emblemY, bubbleRadius, 36)
            splashAccentColor.set(SPLASH_BUBBLE_PINK).apply { a = fgAlpha }
            shapes.color = splashAccentColor
            shapes.circle(cx, emblemY, bubbleRadius - 3f, 36)
            splashHaloColor.set(1f, 1f, 1f, 0.85f * fgAlpha)
            shapes.color = splashHaloColor
            shapes.circle(cx - bubbleRadius * 0.42f, emblemY + bubbleRadius * 0.44f, 4f * scale, 16)

            // Warm/sky progress track and fill
            splashTrackColor.set(1f, 1f, 1f, 0.78f * fgAlpha)
            shapes.color = splashTrackColor
            roundRect(cx - barW * 0.5f, barY, barW, barH, barH * 0.5f)
            val fillW = (barW * progress.coerceIn(0f, 1f)).coerceAtLeast(if (progress > 0f) barH else 0f)
            if (fillW > 0f) {
                splashAccentColor.set(SPLASH_PROGRESS_FILL).apply { a = fgAlpha }
                shapes.color = splashAccentColor
                roundRect(cx - barW * 0.5f, barY, fillW, barH, barH * 0.5f)
            }
        }
        shapes.end()

        if (fgAlpha <= 0.001f) return

        val logoTexture = loadHappyPuppyLogoIfAvailable()
        splashInkColor.set(SPLASH_INK).apply { a = fgAlpha }
        splashSubInkColor.set(SPLASH_SUB_INK).apply { a = fgAlpha }
        val emblemInk = splashAccentColor.set(FILLED).apply { a = fgAlpha }

        batch.begin()
        if (logoTexture != null) {
            val aspect = logoTexture.width.toFloat() / logoTexture.height.coerceAtLeast(1).toFloat()
            val drawW = 216f * scale
            val drawH = drawW / aspect
            batch.setColor(1f, 1f, 1f, fgAlpha)
            batch.draw(logoTexture, cx - drawW * 0.5f, mascotY - drawH * 0.5f, drawW, drawH)
            batch.setColor(1f, 1f, 1f, 1f)
        }

        letter(f.bubble, 'א', cx, emblemY, emblemInk)
        centred(f.medium, "Happy Puppy Apps", cx, studioTitleY, splashInkColor)
        centred(f.small, "presents", cx, presentsY, splashSubInkColor)
        centred(f.big, "Otiyot Rain", cx, gameTitleY, splashInkColor)
        centred(f.small, "Catch the Hebrew letters", cx, taglineY, splashSubInkColor)
        centred(f.small, "Tap to skip", cx, skipHintY, splashSubInkColor)
        batch.end()

        f.small.color = Color.WHITE
        f.medium.color = Color.WHITE
        f.big.color = Color.WHITE
        f.bubble.color = Color.WHITE
    }

    private fun loadHappyPuppyLogoIfAvailable(): Texture? {
        if (!happyPuppyLogoChecked) {
            happyPuppyLogoChecked = true
            val file = Gdx.files?.internal("images/happy_puppy_logo.png")
            if (file != null && file.exists()) {
                happyPuppyLogo = Texture(file).apply {
                    setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
                }
            }
        }
        return happyPuppyLogo
    }

    private fun animate(dt: Float) {
        flights.forEach { it.t += dt / FLIGHT_SECONDS }
        flights.removeAll { it.t >= 1f }
        for (piece in confetti) {
            if (piece.life <= 0f) continue
            piece.life -= dt
            piece.vy -= 600f * dt
            piece.x += piece.vx * dt
            piece.y += piece.vy * dt
        }
    }

    private fun drawBackground() {
        beginShapes()
        shapes.rect(0f, 0f, worldWidth, worldHeight, SKY_BOTTOM, SKY_BOTTOM, SKY_TOP, SKY_TOP)
        shapes.color = Color.WHITE
        cloud(worldWidth * 0.2f, worldHeight * 0.33f, 1f)
        cloud(worldWidth * 0.8f, worldHeight * 0.18f, 0.8f)
        shapes.color = GRASS
        shapes.ellipse(-worldWidth * 0.25f, -90f, worldWidth, 170f)
        shapes.ellipse(worldWidth * 0.35f, -100f, worldWidth, 170f)
        shapes.end()
    }

    private fun cloud(x: Float, y: Float, size: Float) {
        shapes.circle(x, y, 34f * size)
        shapes.circle(x + 36f * size, y + 12f * size, 44f * size)
        shapes.circle(x + 76f * size, y, 30f * size)
    }

    private fun bubbleX(bubble: Bubble): Float {
        val shake = if (bubble.shake > 0f && !reducedMotion) MathUtils.sin(bubble.shake * 50f) * 10f else 0f
        return offsetX + bubble.x + shake
    }

    private fun drawBubbles(f: Fonts, game: LettersGame) {
        val pulse = if (reducedMotion) 1f else 0.5f + 0.5f * MathUtils.sin(clock * 6f)
        beginShapes()
        for (bubble in game.bubbles) {
            val x = bubbleX(bubble)
            if (game.hintActive && bubble.letter == game.targetLetter) {
                shapes.color = HINT
                shapes.circle(x, bubble.y, LettersGame.RADIUS + 6f + 8f * pulse)
            }
            shapes.color = if (bubble.shake > 0f) WRONG else BUBBLE_RIM
            shapes.circle(x, bubble.y, LettersGame.RADIUS, 48)
            shapes.color = BUBBLE_COLORS[bubble.colorIndex]
            shapes.circle(x, bubble.y, LettersGame.RADIUS - 5f, 48)
            shapes.color = SHINE
            shapes.circle(x - 24f, bubble.y + 28f, 9f)
        }
        shapes.end()

        batch.begin()
        for (bubble in game.bubbles) {
            letter(f.bubble, bubble.letter, bubbleX(bubble), bubble.y, INK)
        }
        batch.end()
    }

    private fun drawWordPanel(f: Fonts, game: LettersGame) {
        val length = game.word.hebrew.length
        val centre = worldWidth / 2f
        val cardX = centre - cardSize / 2f - 20f
        val pause = button(Action.PAUSE, offsetX + LettersGame.WIDTH - 84f, top - 74f, 68f, 68f)

        beginShapes()
        shapes.color = PANEL
        shapes.rect(0f, playHeight, worldWidth, worldHeight - playHeight)
        shapes.color = CARD
        roundRect(cardX, cardBottom(), cardSize + 40f, cardSize, 28f)
        for (i in 0 until length) {
            val x = letterX(i, length) - TILE_WIDTH / 2f
            val isTarget = i == game.filled && game.phase == Phase.PLAYING
            // The target tile is raised and outlined so the cue does not rely on colour alone.
            val lift = if (isTarget) 5f else 0f
            if (isTarget) {
                shapes.color = INK
                roundRect(x - 4f, printBottom() - 4f + lift, TILE_WIDTH + 8f, TILE_HEIGHT + 8f, 18f)
            }
            shapes.color = if (isTarget) HINT else CARD
            roundRect(x, printBottom() + lift, TILE_WIDTH, TILE_HEIGHT, 16f)
            shapes.color = SLOT
            roundRect(x, slotBottom(), TILE_WIDTH, SLOT_HEIGHT, 16f)
            if (i >= game.filled) {
                shapes.color = MUTED
                shapes.rectLine(x + 16f, slotBottom() + 26f, x + TILE_WIDTH - 16f, slotBottom() + 26f, 4f)
            }
        }
        shapes.color = CARD
        roundRect(pause.x, pause.y, pause.width, pause.height, 18f)
        OtiyotUiIcons.drawPauseIcon(
            shapes,
            pause.x + pause.width * 0.5f,
            pause.y + pause.height * 0.5f,
            INK,
            scale = 1.0f,
        )
        shapes.end()

        // Tapping the picture says the word again.
        button(Action.SAY_WORD, cardX, cardBottom(), cardSize + 40f, cardSize)

        batch.begin()
        val picture = cardSize - 24f
        batch.draw(picture(game.word.id), centre - picture / 2f, cardBottom() + 12f, picture, picture)
        for (i in 0 until length) {
            val x = letterX(i, length)
            val lift = if (i == game.filled && game.phase == Phase.PLAYING) 5f else 0f
            centred(f.tile, game.word.hebrew[i].toString(), x, printBottom() + TILE_HEIGHT / 2f + lift, INK)
            val stillFlying = flights.any { it.slot == i }
            if (i < game.filled && !stillFlying) {
                letter(f.slot, game.word.hebrew[i], x, slotBottom() + SLOT_HEIGHT / 2f, FILLED)
            }
        }
        left(f.small, "Level ${game.level}  -  ${game.wordNumber}/${Levels.WORDS_PER_LEVEL}", offsetX + 18f, top - 24f)
        left(f.small, "Score ${game.score}", offsetX + 18f, top - 54f)
        if (game.combo >= 3) centred(f.small, "x${game.combo} combo!", centre + 60f, top - 40f, FILLED)
        batch.end()
    }

    private fun drawFlights(f: Fonts) {
        if (flights.isEmpty()) return
        batch.begin()
        for (flight in flights) {
            val t = if (reducedMotion) 1f else flight.t
            val ease = 1f - (1f - t) * (1f - t)
            val toY = slotBottom() + SLOT_HEIGHT / 2f
            letter(
                f.slot,
                flight.letter,
                MathUtils.lerp(flight.fromX, flight.toX, ease),
                MathUtils.lerp(flight.fromY, toY, ease),
                FILLED,
            )
        }
        batch.end()
    }

    private fun drawConfetti() {
        beginShapes()
        for (piece in confetti) {
            if (piece.life <= 0f) continue
            shapes.color = piece.color
            shapes.rect(piece.x, piece.y, 6f, 6f, 12f, 12f, 1f, 1f, piece.life * 300f)
        }
        shapes.end()
    }

    private fun drawStarsBanner(f: Fonts, game: LettersGame) {
        val centre = worldWidth / 2f
        val y = playHeight * 0.62f
        beginShapes()
        shapes.color = CARD
        roundRect(centre - 200f, y - 140f, 400f, 260f, 32f)
        stars(centre, y + 42f, game.lastStars)
        shapes.end()
        batch.begin()
        val praise = Praise.forStars(game.lastStars)
        centred(f.medium, praise.english, centre, y - 46f, INK)
        centred(f.medium, Alefbet.visualOrder(praise.hebrew), centre, y - 98f, FILLED)
        batch.end()
    }

    private fun drawTitle(f: Fonts, startLevel: Int, bestScore: Int) {
        val centre = worldWidth / 2f
        val play = button(Action.PLAY, centre - 160f, worldHeight * 0.27f, 320f, 104f)
        val learn = button(Action.LEARN, centre - 160f, play.y - 92f, 320f, 76f)
        val settingsSpec = OtiyotUiControls.titleSettingsBounds(centre, learn.y - 82f)
        val aboutSpec = OtiyotUiControls.titleAboutBounds(centre, settingsSpec.y)
        val settings = button(Action.OPEN_SETTINGS, settingsSpec.x, settingsSpec.y, settingsSpec.width, settingsSpec.height)
        val about = button(Action.ABOUT, aboutSpec.x, aboutSpec.y, aboutSpec.width, aboutSpec.height)

        val settingsIconScale = 0.88f
        val aboutIconScale = 0.88f
        val settingsPair = iconLabelStart(f.small, "Settings", settings.x + settings.width * 0.5f, 22f, 9f)
        val aboutPair = iconLabelStart(f.small, "About", about.x + about.width * 0.5f, 22f, 9f)
        val settingsTextX = settingsPair + 22f + 9f
        val aboutTextX = aboutPair + 22f + 9f

        beginShapes()
        shapes.color = CARD
        roundRect(centre - 230f, worldHeight * 0.68f, 460f, 190f, 36f)
        shapes.color = PRIMARY
        roundRect(play.x, play.y, play.width, play.height, 52f)
        shapes.color = FILLED
        roundRect(learn.x, learn.y, learn.width, learn.height, 38f)
        shapes.color = CARD
        roundRect(settings.x, settings.y, settings.width, settings.height, 33f)
        roundRect(about.x, about.y, about.width, about.height, 33f)
        OtiyotUiIcons.drawSettingsGearIcon(
            shapes,
            settingsPair + 11f,
            settings.y + settings.height * 0.5f,
            FILLED,
            CARD,
            scale = settingsIconScale,
        )
        OtiyotUiIcons.drawInfoIcon(
            shapes,
            aboutPair + 11f,
            about.y + about.height * 0.5f,
            FILLED,
            CARD,
            scale = aboutIconScale,
        )
        shapes.end()

        batch.begin()
        centred(f.big, Alefbet.visualOrder("גשם אותיות"), centre, worldHeight * 0.68f + 130f, FILLED)
        centred(f.medium, "Otiyot Rain", centre, worldHeight * 0.68f + 52f, INK)
        val puppy = picture("puppy")
        val width = 280f
        val height = width * puppy.height / puppy.width
        val bob = if (reducedMotion) 0f else MathUtils.sin(clock * 2.5f) * 8f
        val puppyY = (play.y + play.height + worldHeight * 0.68f - height) / 2f + bob
        batch.draw(puppy, centre - width / 2f, puppyY, width, height)
        centred(f.big, "PLAY", centre, play.y + play.height / 2f, Color.WHITE)
        centred(f.medium, "Learn Letters", centre, learn.y + learn.height / 2f, Color.WHITE)
        left(f.small, "Settings", settingsTextX, settings.y + settings.height * 0.5f, INK)
        left(f.small, "About", aboutTextX, about.y + about.height * 0.5f, INK)
        val status = if (bestScore > 0) "Level $startLevel  -  Best score: $bestScore" else "Starting level: $startLevel"
        centred(f.small, status, centre, settings.y - 34f, INK)
        batch.end()
    }

    private fun drawSettings(f: Fonts, soundOn: Boolean, startLevel: Int) {
        val centre = worldWidth / 2f
        val middle = worldHeight / 2f
        val cardBottom = (middle - 390f).coerceAtMost(top - 804f).coerceAtLeast(24f)
        val cardTop = cardBottom + OtiyotUiControls.SETTINGS_CARD_HEIGHT
        val closeSpec = OtiyotUiControls.settingsCloseBounds(centre, cardTop)
        val closeBtn = button(Action.CLOSE_SETTINGS, closeSpec.x, closeSpec.y, closeSpec.width, closeSpec.height)
        val sound = button(Action.TOGGLE_SOUND, centre - 214f, cardTop - 156f, 428f, 68f)
        val levelActions = listOf(
            Action.LEVEL_1, Action.LEVEL_2, Action.LEVEL_3, Action.LEVEL_4, Action.LEVEL_5,
        )
        val levelButtons = levelActions.mapIndexed { index, action ->
            val lvl = index + 1
            lvl to button(action, centre - 214f, cardTop - 294f - index * 86f, 428f, 72f)
        }
        val done = button(Action.CLOSE_SETTINGS, centre - 140f, cardBottom + 32f, 280f, 78f)
        val soundLabel = if (soundOn) "Sound: ON" else "Sound: OFF"
        val soundPair = iconLabelStart(f.medium, soundLabel, centre, 28f, 12f)
        val soundIconColor = if (soundOn) FILLED else WRONG

        beginShapes()
        shapes.color = CARD
        roundRect(centre - OtiyotUiControls.SETTINGS_CARD_WIDTH * 0.5f, cardBottom, OtiyotUiControls.SETTINGS_CARD_WIDTH, OtiyotUiControls.SETTINGS_CARD_HEIGHT, 36f)
        shapes.color = SLOT
        roundRect(closeBtn.x, closeBtn.y, closeBtn.width, closeBtn.height, 24f)
        OtiyotUiIcons.drawCloseIcon(
            shapes,
            closeBtn.x + closeBtn.width * 0.5f,
            closeBtn.y + closeBtn.height * 0.5f,
            INK,
            scale = 0.92f,
        )
        shapes.color = SLOT
        roundRect(sound.x, sound.y, sound.width, sound.height, 34f)
        OtiyotUiIcons.drawSpeakerIcon(
            shapes,
            soundPair + 14f,
            sound.y + sound.height * 0.5f,
            soundIconColor,
            muted = !soundOn,
            scale = 1.25f,
        )
        for ((lvl, rect) in levelButtons) {
            val selected = lvl == startLevel
            if (selected) {
                shapes.color = INK
                roundRect(rect.x - 4f, rect.y - 4f, rect.width + 8f, rect.height + 8f, 22f)
            }
            shapes.color = if (selected) FILLED else SLOT
            roundRect(rect.x, rect.y, rect.width, rect.height, 20f)
        }
        shapes.color = PRIMARY
        roundRect(done.x, done.y, done.width, done.height, 39f)
        shapes.end()

        batch.begin()
        centred(f.big, "Settings", centre, cardTop - OtiyotUiControls.SETTINGS_TITLE_OFFSET_FROM_TOP, INK)
        left(f.medium, soundLabel, soundPair + 28f + 12f, sound.y + sound.height * 0.5f, INK)
        centred(f.small, "Starting level", centre, cardTop - 196f, INK)
        for ((lvl, rect) in levelButtons) {
            val textColor = if (lvl == startLevel) Color.WHITE else INK
            centred(f.small, "Level $lvl - ${Levels.description(lvl)}", centre, rect.y + rect.height / 2f, textColor)
        }
        centred(f.medium, "Done", centre, done.y + done.height / 2f, Color.WHITE)
        batch.end()
    }

    private fun drawPause(f: Fonts, soundOn: Boolean) {
        val centre = worldWidth / 2f
        val middle = worldHeight / 2f
        buttons.clear()
        val resume = button(Action.RESUME, centre - 150f, middle + 10f, 300f, 90f)
        val sound = button(Action.TOGGLE_SOUND, centre - 150f, middle - 95f, 300f, 80f)
        val home = button(Action.HOME, centre - 150f, middle - 190f, 300f, 80f)
        val soundLabel = if (soundOn) "Sound: ON" else "Sound: OFF"
        val soundPair = iconLabelStart(f.medium, soundLabel, centre, 28f, 10f)
        val homePair = iconLabelStart(f.medium, "Home", centre, 26f, 10f)
        val soundIconColor = if (soundOn) FILLED else WRONG

        modal(middle - 220f, 440f)
        beginShapes()
        shapes.color = PRIMARY
        roundRect(resume.x, resume.y, resume.width, resume.height, 45f)
        shapes.color = SLOT
        roundRect(sound.x, sound.y, sound.width, sound.height, 40f)
        roundRect(home.x, home.y, home.width, home.height, 40f)
        OtiyotUiIcons.drawSpeakerIcon(
            shapes,
            soundPair + 14f,
            sound.y + sound.height * 0.5f,
            soundIconColor,
            muted = !soundOn,
            scale = 1.2f,
        )
        OtiyotUiIcons.drawHomeIcon(
            shapes,
            homePair + 13f,
            home.y + home.height * 0.5f,
            FILLED,
            SLOT,
            scale = 1.0f,
        )
        shapes.end()
        batch.begin()
        centred(f.big, "Paused", centre, middle + 165f, INK)
        centred(f.medium, "Keep playing", centre, resume.y + resume.height / 2f, Color.WHITE)
        left(f.medium, soundLabel, soundPair + 28f + 10f, sound.y + sound.height * 0.5f, INK)
        left(f.medium, "Home", homePair + 26f + 10f, home.y + home.height * 0.5f, INK)
        batch.end()
    }

    private fun drawLevelComplete(f: Fonts, game: LettersGame) {
        val centre = worldWidth / 2f
        val middle = worldHeight / 2f
        buttons.clear()
        val next = button(Action.NEXT_LEVEL, centre - 150f, middle - 205f, 300f, 90f)
        val home = button(Action.HOME, centre - 150f, middle - 305f, 300f, 80f)
        val homePair = iconLabelStart(f.medium, "Home", centre, 26f, 10f)
        modal(middle - 340f, 700f)
        beginShapes()
        val earned = Math.round(game.levelStars / Levels.WORDS_PER_LEVEL.toFloat())
        stars(centre, middle + 4f, earned)
        shapes.color = PRIMARY
        roundRect(next.x, next.y, next.width, next.height, 45f)
        shapes.color = SLOT
        roundRect(home.x, home.y, home.width, home.height, 40f)
        OtiyotUiIcons.drawHomeIcon(
            shapes,
            homePair + 13f,
            home.y + home.height * 0.5f,
            FILLED,
            SLOT,
            scale = 1.0f,
        )
        shapes.end()
        batch.begin()
        val puppy = picture("puppy")
        val height = 170f
        val width = height * puppy.width / puppy.height
        batch.draw(puppy, centre - width / 2f, middle + 165f, width, height)
        centred(f.medium, "Level ${game.level} complete!", centre, middle + 128f, INK)
        centred(f.medium, Alefbet.visualOrder(Praise.LEVEL_COMPLETE_HEBREW), centre, middle + 80f, FILLED)
        centred(f.small, "${game.levelStars} stars  -  Score ${game.score}", centre, middle - 72f, INK)
        centred(f.medium, "Next level", centre, next.y + next.height / 2f, Color.WHITE)
        left(f.medium, "Home", homePair + 26f + 10f, home.y + home.height * 0.5f, INK)
        batch.end()
    }

    private fun modal(bottom: Float, height: Float) {
        beginShapes()
        shapes.color = SCRIM
        shapes.rect(0f, 0f, worldWidth, worldHeight)
        shapes.color = CARD
        roundRect(worldWidth / 2f - 200f, bottom, 400f, height, 36f)
        shapes.end()
    }

    /** Three stars; earned ones are bigger and filled, the rest small and grey. */
    private fun stars(centre: Float, y: Float, earned: Int) {
        for (i in 0 until 3) {
            val won = i < earned
            shapes.color = if (won) STAR else SLOT
            star(centre + (i - 1) * 105f, y, if (won) 50f else 32f)
        }
    }

    private fun star(x: Float, y: Float, radius: Float) {
        val inner = radius * 0.48f
        for (i in 0 until 10) {
            val a = 90f + i * 36f
            val b = a + 36f
            val ra = if (i % 2 == 0) radius else inner
            val rb = if (i % 2 == 0) inner else radius
            shapes.triangle(
                x, y,
                x + ra * MathUtils.cosDeg(a), y + ra * MathUtils.sinDeg(a),
                x + rb * MathUtils.cosDeg(b), y + rb * MathUtils.sinDeg(b),
            )
        }
    }

    private fun button(action: Action, x: Float, y: Float, width: Float, height: Float): Rectangle {
        val button = Button(action, Rectangle(x, y, width, height))
        buttons += button
        return button.bounds
    }

    private fun beginShapes() {
        // SpriteBatch.end() disables blending, so turn it back on for translucent shapes.
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
        shapes.begin(ShapeRenderer.ShapeType.Filled)
    }

    private fun roundRect(x: Float, y: Float, width: Float, height: Float, radius: Float) {
        val r = minOf(radius, width / 2f, height / 2f)
        shapes.rect(x + r, y, width - 2f * r, height)
        shapes.rect(x, y + r, r, height - 2f * r)
        shapes.rect(x + width - r, y + r, r, height - 2f * r)
        shapes.arc(x + r, y + r, r, 180f, 90f, 12)
        shapes.arc(x + width - r, y + r, r, 270f, 90f, 12)
        shapes.arc(x + width - r, y + height - r, r, 0f, 90f, 12)
        shapes.arc(x + r, y + height - r, r, 90f, 90f, 12)
    }

    /**
     * Draws a letter on a shared baseline so that descenders and ascenders stay visible. That is
     * what tells apart pairs such as vav and final nun.
     */
    private fun letter(font: BitmapFont, letter: Char, x: Float, centreY: Float, color: Color) {
        val body = font.data.getGlyph('ב').height * font.data.scaleY
        val baseline = centreY - body / 2f
        font.color = color
        layout.setText(font, letter.toString())
        font.draw(batch, layout, x - layout.width / 2f, baseline + font.capHeight)
    }

    private fun centred(font: BitmapFont, text: String, x: Float, y: Float, color: Color) {
        font.color = color
        layout.setText(font, text)
        font.draw(batch, layout, x - layout.width / 2f, y + layout.height / 2f)
    }

    private fun iconLabelStart(font: BitmapFont, text: String, centerX: Float, iconWidth: Float, gap: Float): Float {
        layout.setText(font, text)
        return centerX - (iconWidth + gap + layout.width) * 0.5f
    }

    private fun left(font: BitmapFont, text: String, x: Float, y: Float, color: Color = INK) {
        font.color = color
        layout.setText(font, text)
        font.draw(batch, layout, x, y + layout.height / 2f)
    }

    override fun dispose() {
        fonts?.dispose()
        pictures.values.forEach { it.dispose() }
        happyPuppyLogo?.dispose()
        happyPuppyLogo = null
        happyPuppyLogoChecked = false
        batch.dispose()
        shapes.dispose()
    }

    private companion object {
        const val HUD_HEIGHT = 82f
        const val TILE_WIDTH = 86f
        const val TILE_HEIGHT = 74f
        const val TILE_GAP = 10f
        const val SLOT_HEIGHT = 116f
        const val FLIGHT_SECONDS = 0.35f

        val SKY_TOP: Color = Color.valueOf("9ED8FF")
        val SKY_BOTTOM: Color = Color.valueOf("E8F7FF")
        val SPLASH_INK: Color = Color.valueOf("16243D")
        val SPLASH_SUB_INK: Color = Color.valueOf("334155")
        val SPLASH_DIVIDER: Color = Color.valueOf("38BDF8")
        val SPLASH_BUBBLE_PINK: Color = Color.valueOf("FFC2D4")
        val SPLASH_PROGRESS_FILL: Color = Color.valueOf("F59E0B")
        val GRASS: Color = Color.valueOf("A8E08A")
        val PANEL: Color = Color.valueOf("FFF4E0")
        val CARD: Color = Color.valueOf("FFFFFF")
        val SLOT: Color = Color.valueOf("F1E4FF")
        val INK: Color = Color.valueOf("2B2250")
        val MUTED: Color = Color.valueOf("8A7FB0")
        val FILLED: Color = Color.valueOf("6A2FB8")
        val PRIMARY: Color = Color.valueOf("C2306E")
        val HINT: Color = Color.valueOf("FFE066")
        val STAR: Color = Color.valueOf("FFC31F")
        val WRONG: Color = Color.valueOf("D9364C")
        val BUBBLE_RIM: Color = Color.valueOf("FFFFFF")
        val SHINE: Color = Color(1f, 1f, 1f, 0.75f)
        val SCRIM: Color = Color(0.1f, 0.08f, 0.25f, 0.6f)
        val BUBBLE_COLORS: List<Color> =
            listOf("FFC2D4", "FFD9A8", "FFF1A6", "C9F2B4", "B8E4FF", "DCC8FF").map { Color.valueOf(it) }
    }
}
