package com.happypuppy.otiyotrain.ui

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.assets.loaders.TextureLoader
import com.badlogic.gdx.assets.loaders.resolvers.InternalFileHandleResolver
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

private class Button {
    var action: Action = Action.PLAY
    val bounds: Rectangle = Rectangle()
}

private class Flight {
    var active: Boolean = false
    var letter: Char = 'א'
    var slot: Int = 0
    var fromX: Float = 0f
    var fromY: Float = 0f
    var toX: Float = Float.NaN
    var t: Float = 0f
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
        small.dispose()
        medium.dispose()
        big.dispose()
        tile.dispose()
        bubble.dispose()
        slot.dispose()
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

    private val wordAssets = AssetManager(InternalFileHandleResolver(), false).apply {
        setLoader(Texture::class.java, TextureLoader(fileHandleResolver))
    }
    private val wordTextureParams = TextureLoader.TextureParameter().apply {
        genMipMaps = true
        minFilter = Texture.TextureFilter.MipMapLinearLinear
        magFilter = Texture.TextureFilter.Linear
    }
    private val wordAssetPaths = HashMap<String, String>(WordCatalog.words.size)

    // Preloaded once during initialization so Frame 1 and splash-to-Title reveal never decode PNGs mid-animation.
    private var happyPuppyLogo: Texture? = null
    private val puppyTexture: Texture

    private val splashSkyBottom = Color()
    private val splashSkyTop = Color()
    private val splashHaloColor = Color()
    private val splashAccentColor = Color()
    private val splashTrackColor = Color()
    private val splashInkColor = Color()
    private val splashSubInkColor = Color()

    private var worldWidth = LettersGame.WIDTH
    private var worldHeight = 960f
    private var top = 960f
    private var cardSize = 220f

    private val buttonPool = Array(MAX_BUTTONS) { Button() }
    private var activeButtonCount = 0
    private val settingsLevelRects = arrayOfNulls<Rectangle>(Levels.SELECTABLE_COUNT)
    private val flights = Array(MAX_FLIGHTS) { Flight() }
    private val confetti = Array(90) { Confetti() }
    private var clock = 0f

    // Dirty-checked HUD and status labels to avoid per-frame String allocations in render().
    private var cachedHudLevel = -1
    private var cachedHudWordNumber = -1
    private var cachedHudLevelText = ""
    private var cachedScore = Int.MIN_VALUE
    private var cachedScoreText = ""
    private var cachedCombo = -1
    private var cachedComboText = ""
    private var cachedTitleStartLevel = -1
    private var cachedTitleBestScore = Int.MIN_VALUE
    private var cachedTitleStatusText = ""
    private var cachedCompleteLevel = -1
    private var cachedCompleteLevelText = ""
    private var cachedCompleteStars = -1
    private var cachedCompleteScore = Int.MIN_VALUE
    private var cachedCompleteSummaryText = ""

    init {
        val words = WordCatalog.words
        for (i in 0 until words.size) {
            val id = words[i].id
            wordAssetPaths[id] = "pictures/$id.png"
        }
        val logoFile = Gdx.files.internal("images/happy_puppy_logo.png")
        if (logoFile.exists()) {
            happyPuppyLogo = Texture(logoFile).apply {
                setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
            }
        }
        puppyTexture = Texture(Gdx.files.internal("pictures/puppy.png"), true).apply {
            setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
        }
    }

    /** Queues a word picture for background decode and incremental GL upload. */
    fun prefetchPicture(id: String?) {
        if (id == null || id == PUPPY_ID) return
        val path = wordAssetPaths[id] ?: return
        if (!wordAssets.isLoaded(path, Texture::class.java) && !wordAssets.contains(path, Texture::class.java)) {
            wordAssets.load(path, Texture::class.java, wordTextureParams)
        }
    }

    /** Advances background word-picture decoding/uploading within a small frame-time budget. */
    fun stepAssetLoading(budgetMillis: Int = 4) {
        if (!wordAssets.isFinished) {
            wordAssets.update(budgetMillis)
        }
    }

    private fun picture(id: String): Texture {
        if (id == PUPPY_ID) return puppyTexture
        val path = wordAssetPaths[id] ?: "pictures/$id.png"
        if (!wordAssets.isLoaded(path, Texture::class.java)) {
            if (!wordAssets.contains(path, Texture::class.java)) {
                wordAssets.load(path, Texture::class.java, wordTextureParams)
            }
            wordAssets.finishLoadingAsset<Texture>(path)
        }
        return wordAssets.get(path, Texture::class.java)
    }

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

    fun actionAt(x: Float, y: Float): Action? {
        for (i in 0 until activeButtonCount) {
            val button = buttonPool[i]
            if (button.bounds.contains(x, y)) return button.action
        }
        return null
    }

    fun reset() {
        for (i in 0 until flights.size) {
            flights[i].active = false
        }
        for (i in 0 until confetti.size) {
            confetti[i].life = 0f
        }
    }

    fun onEvent(event: GameEvent) {
        when (event) {
            is GameEvent.Correct -> startFlight(event.letter, event.slot, event.fromX + offsetX, event.fromY)
            is GameEvent.WordComplete -> burst()
            is GameEvent.LevelComplete -> burst()
            GameEvent.Wrong -> Unit
        }
    }

    private fun startFlight(letter: Char, slot: Int, fromX: Float, fromY: Float) {
        var target: Flight? = null
        for (i in 0 until flights.size) {
            if (!flights[i].active) {
                target = flights[i]
                break
            }
        }
        val f = target ?: flights[0]
        f.active = true
        f.letter = letter
        f.slot = slot
        f.fromX = fromX
        f.fromY = fromY
        f.toX = Float.NaN
        f.t = 0f
    }

    private fun hasActiveFlightForSlot(slot: Int): Boolean {
        for (i in 0 until flights.size) {
            val flight = flights[i]
            if (flight.active && flight.slot == slot) return true
        }
        return false
    }

    private fun burst() {
        if (reducedMotion) return
        for (i in 0 until confetti.size) {
            val piece = confetti[i]
            piece.x = worldWidth / 2f
            piece.y = slotBottom()
            piece.vx = MathUtils.random(-260f, 260f)
            piece.vy = MathUtils.random(-80f, 520f)
            piece.life = MathUtils.random(1f, 2.2f)
            piece.color = BUBBLE_COLORS[MathUtils.random(BUBBLE_COLORS.size - 1)]
        }
    }

    fun render(game: LettersGame, dt: Float, projection: Matrix4, soundOn: Boolean, bestScore: Int, startLevel: Int) {
        val f = fonts ?: return
        if (game.phase != Phase.PAUSED) {
            clock += dt
            animate(dt)
        }
        activeButtonCount = 0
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

        val wordLength = game.word.hebrew.length
        for (i in 0 until flights.size) {
            val flight = flights[i]
            if (flight.active) {
                flight.toX = letterX(flight.slot, wordLength)
            }
        }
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
            splashSkyBottom.set(SKY_BOTTOM).a = bgAlpha
            splashSkyTop.set(SKY_TOP).a = bgAlpha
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
            splashAccentColor.set(SPLASH_DIVIDER).a = 0.85f * fgAlpha
            shapes.color = splashAccentColor
            roundRect(cx - 32f, dividerY - 2f, 64f, 4f, 2f)

            // Cheerful Otiyot Rain bubble emblem matching launcher icon
            val bubbleRadius = 29f * scale
            splashHaloColor.set(1f, 1f, 1f, fgAlpha)
            shapes.color = splashHaloColor
            shapes.circle(cx, emblemY, bubbleRadius, 36)
            splashAccentColor.set(SPLASH_BUBBLE_PINK).a = fgAlpha
            shapes.color = splashAccentColor
            shapes.circle(cx, emblemY, bubbleRadius - 3f, 36)
            splashHaloColor.set(1f, 1f, 1f, 0.85f * fgAlpha)
            shapes.color = splashHaloColor
            shapes.circle(cx - bubbleRadius * 0.42f, emblemY + bubbleRadius * 0.44f, 4f * scale, 16)

            // Warm/sky progress track and high-contrast amber fill
            splashTrackColor.set(1f, 1f, 1f, 0.85f * fgAlpha)
            shapes.color = splashTrackColor
            roundRect(cx - barW * 0.5f, barY, barW, barH, barH * 0.5f)
            val fillW = (barW * progress.coerceIn(0f, 1f)).coerceAtLeast(if (progress > 0f) barH else 0f)
            if (fillW > 0f) {
                splashAccentColor.set(SPLASH_PROGRESS_FILL).a = fgAlpha
                shapes.color = splashAccentColor
                roundRect(cx - barW * 0.5f, barY, fillW, barH, barH * 0.5f)
            }
        }
        shapes.end()

        if (fgAlpha <= 0.001f) return

        val logoTexture = happyPuppyLogo
        splashInkColor.set(SPLASH_INK).a = fgAlpha
        splashSubInkColor.set(SPLASH_SUB_INK).a = fgAlpha
        splashAccentColor.set(FILLED).a = fgAlpha

        batch.begin()
        if (logoTexture != null) {
            val aspect = logoTexture.width.toFloat() / logoTexture.height.coerceAtLeast(1).toFloat()
            val drawW = 216f * scale
            val drawH = drawW / aspect
            batch.setColor(1f, 1f, 1f, fgAlpha)
            batch.draw(logoTexture, cx - drawW * 0.5f, mascotY - drawH * 0.5f, drawW, drawH)
            batch.setColor(1f, 1f, 1f, 1f)
        }

        letter(f.bubble, 'א', cx, emblemY, splashAccentColor)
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

    private fun animate(dt: Float) {
        val flightStep = dt / FLIGHT_SECONDS
        for (i in 0 until flights.size) {
            val flight = flights[i]
            if (!flight.active) continue
            flight.t += flightStep
            if (flight.t >= 1f) {
                flight.active = false
            }
        }
        for (i in 0 until confetti.size) {
            val piece = confetti[i]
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
        val bubbles = game.bubbles
        val targetLetter = game.targetLetter
        val hintActive = game.hintActive
        beginShapes()
        for (i in 0 until bubbles.size) {
            val bubble = bubbles[i]
            val x = bubbleX(bubble)
            if (hintActive && bubble.letter == targetLetter) {
                val haloRadius = LettersGame.RADIUS + 6f + 8f * pulse
                // High-contrast outer ring behind the sunny hint halo (>= 3.0:1 on sky).
                shapes.color = HINT_OUTLINE
                shapes.circle(x, bubble.y, haloRadius + 3.5f, 48)
                shapes.color = HINT
                shapes.circle(x, bubble.y, haloRadius, 48)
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
        for (i in 0 until bubbles.size) {
            val bubble = bubbles[i]
            letter(f.bubble, bubble.letter, bubbleX(bubble), bubble.y, INK)
        }
        batch.end()
    }

    private fun drawWordPanel(f: Fonts, game: LettersGame) {
        val hebrew = game.word.hebrew
        val length = hebrew.length
        val centre = worldWidth / 2f
        val cardX = centre - cardSize / 2f - 20f
        val pause = button(
            Action.PAUSE,
            offsetX + LettersGame.WIDTH - 86f,
            top - 78f,
            OtiyotUiControls.PAUSE_SIZE,
            OtiyotUiControls.PAUSE_SIZE,
        )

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
        roundRect(pause.x, pause.y, pause.width, pause.height, 20f)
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
            val ch = hebrew[i]
            centred(f.tile, letterText(ch), x, printBottom() + TILE_HEIGHT / 2f + lift, INK)
            if (i < game.filled && !hasActiveFlightForSlot(i)) {
                letter(f.slot, ch, x, slotBottom() + SLOT_HEIGHT / 2f, FILLED)
            }
        }
        left(f.small, hudLevelText(game.level, game.wordNumber), offsetX + 18f, top - 24f)
        left(f.small, scoreText(game.score), offsetX + 18f, top - 54f)
        if (game.combo >= 3) centred(f.small, comboText(game.combo), centre + 60f, top - 40f, FILLED)
        batch.end()
    }

    private fun drawFlights(f: Fonts) {
        var anyActive = false
        for (i in 0 until flights.size) {
            if (flights[i].active) {
                anyActive = true
                break
            }
        }
        if (!anyActive) return
        val toY = slotBottom() + SLOT_HEIGHT / 2f
        batch.begin()
        for (i in 0 until flights.size) {
            val flight = flights[i]
            if (!flight.active) continue
            val t = if (reducedMotion) 1f else flight.t
            val ease = 1f - (1f - t) * (1f - t)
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
        for (i in 0 until confetti.size) {
            val piece = confetti[i]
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
        val visualIdx = (game.lastStars - 1).coerceIn(0, PRAISE_HEBREW_VISUAL.size - 1)
        centred(f.medium, praise.english, centre, y - 46f, INK)
        centred(f.medium, PRAISE_HEBREW_VISUAL[visualIdx], centre, y - 98f, FILLED)
        batch.end()
    }

    private fun drawTitle(f: Fonts, startLevel: Int, bestScore: Int) {
        val centre = worldWidth / 2f
        val play = button(Action.PLAY, centre - 160f, worldHeight * 0.27f, 320f, 104f)
        val learn = button(Action.LEARN, centre - 160f, play.y - 92f, 320f, 76f)
        val secondaryY = learn.y - 88f
        val settings = button(
            Action.OPEN_SETTINGS,
            OtiyotUiControls.titleSettingsX(centre),
            secondaryY,
            OtiyotUiControls.TITLE_SETTINGS_WIDTH,
            OtiyotUiControls.TITLE_SECONDARY_HEIGHT,
        )
        val about = button(
            Action.ABOUT,
            OtiyotUiControls.titleAboutX(centre),
            secondaryY,
            OtiyotUiControls.TITLE_ABOUT_WIDTH,
            OtiyotUiControls.TITLE_SECONDARY_HEIGHT,
        )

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
        roundRect(settings.x, settings.y, settings.width, settings.height, 36f)
        roundRect(about.x, about.y, about.width, about.height, 36f)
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
        centred(f.big, TITLE_HEBREW_VISUAL, centre, worldHeight * 0.68f + 130f, FILLED)
        centred(f.medium, "Otiyot Rain", centre, worldHeight * 0.68f + 52f, INK)
        val puppy = puppyTexture
        val width = 280f
        val height = width * puppy.height / puppy.width
        val bob = if (reducedMotion) 0f else MathUtils.sin(clock * 2.5f) * 8f
        val puppyY = (play.y + play.height + worldHeight * 0.68f - height) / 2f + bob
        batch.draw(puppy, centre - width / 2f, puppyY, width, height)
        centred(f.big, "PLAY", centre, play.y + play.height / 2f, Color.WHITE)
        centred(f.medium, "Learn Letters", centre, learn.y + learn.height / 2f, Color.WHITE)
        left(f.small, "Settings", settingsTextX, settings.y + settings.height * 0.5f, INK)
        left(f.small, "About", aboutTextX, about.y + about.height * 0.5f, INK)
        centred(f.small, titleStatusText(startLevel, bestScore), centre, settings.y - 34f, INK)
        batch.end()
    }

    private fun drawSettings(f: Fonts, soundOn: Boolean, startLevel: Int) {
        val centre = worldWidth / 2f
        val middle = worldHeight / 2f
        val cardBottom = (middle - 390f).coerceAtMost(top - 804f).coerceAtLeast(24f)
        val cardTop = cardBottom + OtiyotUiControls.SETTINGS_CARD_HEIGHT
        val closeBtn = button(
            Action.CLOSE_SETTINGS,
            OtiyotUiControls.settingsCloseX(centre),
            OtiyotUiControls.settingsCloseY(cardTop),
            OtiyotUiControls.CLOSE_SIZE,
            OtiyotUiControls.CLOSE_SIZE,
        )
        val sound = button(
            Action.TOGGLE_SOUND,
            centre - OtiyotUiControls.SETTINGS_SOUND_WIDTH * 0.5f,
            cardTop - OtiyotUiControls.SETTINGS_SOUND_OFFSET_FROM_TOP,
            OtiyotUiControls.SETTINGS_SOUND_WIDTH,
            OtiyotUiControls.SETTINGS_SOUND_HEIGHT,
        )
        for (index in 0 until LEVEL_ACTIONS.size) {
            settingsLevelRects[index] = button(
                LEVEL_ACTIONS[index],
                centre - OtiyotUiControls.SETTINGS_LEVEL_WIDTH * 0.5f,
                cardTop - OtiyotUiControls.SETTINGS_LEVEL_TOP_OFFSET - index * OtiyotUiControls.SETTINGS_LEVEL_STRIDE,
                OtiyotUiControls.SETTINGS_LEVEL_WIDTH,
                OtiyotUiControls.SETTINGS_LEVEL_HEIGHT,
            )
        }
        val done = button(
            Action.CLOSE_SETTINGS,
            centre - OtiyotUiControls.SETTINGS_DONE_WIDTH * 0.5f,
            cardBottom + OtiyotUiControls.SETTINGS_DONE_BOTTOM_OFFSET,
            OtiyotUiControls.SETTINGS_DONE_WIDTH,
            OtiyotUiControls.SETTINGS_DONE_HEIGHT,
        )
        val soundLabel = if (soundOn) SOUND_ON_LABEL else SOUND_OFF_LABEL
        val soundPair = iconLabelStart(f.medium, soundLabel, centre, 28f, 12f)
        val soundIconColor = if (soundOn) FILLED else WRONG

        beginShapes()
        shapes.color = CARD
        roundRect(
            centre - OtiyotUiControls.SETTINGS_CARD_WIDTH * 0.5f,
            cardBottom,
            OtiyotUiControls.SETTINGS_CARD_WIDTH,
            OtiyotUiControls.SETTINGS_CARD_HEIGHT,
            36f,
        )
        shapes.color = SLOT
        roundRect(closeBtn.x, closeBtn.y, closeBtn.width, closeBtn.height, 36f)
        OtiyotUiIcons.drawCloseIcon(
            shapes,
            closeBtn.x + closeBtn.width * 0.5f,
            closeBtn.y + closeBtn.height * 0.5f,
            INK,
            scale = 1.0f,
        )
        shapes.color = SLOT
        roundRect(sound.x, sound.y, sound.width, sound.height, 36f)
        OtiyotUiIcons.drawSpeakerIcon(
            shapes,
            soundPair + 14f,
            sound.y + sound.height * 0.5f,
            soundIconColor,
            muted = !soundOn,
            scale = 1.25f,
        )
        for (index in 0 until LEVEL_ACTIONS.size) {
            val rect = settingsLevelRects[index] ?: continue
            val selected = (index + 1) == startLevel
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
        centred(f.small, "Starting level", centre, cardTop - 200f, INK)
        for (index in 0 until LEVEL_ACTIONS.size) {
            val rect = settingsLevelRects[index] ?: continue
            val textColor = if ((index + 1) == startLevel) Color.WHITE else INK
            centred(f.small, LEVEL_LABELS[index], centre, rect.y + rect.height / 2f, textColor)
        }
        centred(f.medium, "Done", centre, done.y + done.height / 2f, Color.WHITE)
        batch.end()
    }

    private fun drawPause(f: Fonts, soundOn: Boolean) {
        val centre = worldWidth / 2f
        val middle = worldHeight / 2f
        activeButtonCount = 0
        val resume = button(Action.RESUME, centre - 150f, middle + 10f, 300f, 90f)
        val sound = button(Action.TOGGLE_SOUND, centre - 150f, middle - 95f, 300f, 80f)
        val home = button(Action.HOME, centre - 150f, middle - 190f, 300f, 80f)
        val soundLabel = if (soundOn) SOUND_ON_LABEL else SOUND_OFF_LABEL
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
        activeButtonCount = 0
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
        val puppy = puppyTexture
        val height = 170f
        val width = height * puppy.width / puppy.height
        batch.draw(puppy, centre - width / 2f, middle + 165f, width, height)
        centred(f.medium, levelCompleteText(game.level), centre, middle + 128f, INK)
        centred(f.medium, LEVEL_COMPLETE_HEBREW_VISUAL, centre, middle + 80f, FILLED)
        centred(f.small, levelSummaryText(game.levelStars, game.score), centre, middle - 72f, INK)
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

    /** Three stars with high-contrast backing outlines so both earned and unearned stars pass WCAG >= 3:1. */
    private fun stars(centre: Float, y: Float, earned: Int) {
        for (i in 0 until 3) {
            val won = i < earned
            val sx = centre + (i - 1) * 105f
            val radius = if (won) 50f else 32f
            shapes.color = if (won) STAR_OUTLINE else UNEARNED_STAR_OUTLINE
            star(sx, y, radius + 4f)
            shapes.color = if (won) STAR else SLOT
            star(sx, y, radius)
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
        val slot = buttonPool[activeButtonCount]
        activeButtonCount++
        slot.action = action
        slot.bounds.set(x, y, width, height)
        return slot.bounds
    }

    private fun hudLevelText(level: Int, wordNumber: Int): String {
        if (level != cachedHudLevel || wordNumber != cachedHudWordNumber) {
            cachedHudLevel = level
            cachedHudWordNumber = wordNumber
            cachedHudLevelText = "Level $level  -  $wordNumber/${Levels.WORDS_PER_LEVEL}"
        }
        return cachedHudLevelText
    }

    private fun scoreText(score: Int): String {
        if (score != cachedScore) {
            cachedScore = score
            cachedScoreText = "Score $score"
        }
        return cachedScoreText
    }

    private fun comboText(combo: Int): String {
        if (combo != cachedCombo) {
            cachedCombo = combo
            cachedComboText = "x$combo combo!"
        }
        return cachedComboText
    }

    private fun titleStatusText(startLevel: Int, bestScore: Int): String {
        if (startLevel != cachedTitleStartLevel || bestScore != cachedTitleBestScore) {
            cachedTitleStartLevel = startLevel
            cachedTitleBestScore = bestScore
            cachedTitleStatusText = if (bestScore > 0) {
                "Level $startLevel  -  Best score: $bestScore"
            } else {
                "Starting level: $startLevel"
            }
        }
        return cachedTitleStatusText
    }

    private fun levelCompleteText(level: Int): String {
        if (level != cachedCompleteLevel) {
            cachedCompleteLevel = level
            cachedCompleteLevelText = "Level $level complete!"
        }
        return cachedCompleteLevelText
    }

    private fun levelSummaryText(levelStars: Int, score: Int): String {
        if (levelStars != cachedCompleteStars || score != cachedCompleteScore) {
            cachedCompleteStars = levelStars
            cachedCompleteScore = score
            cachedCompleteSummaryText = "$levelStars stars  -  Score $score"
        }
        return cachedCompleteSummaryText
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
        layout.setText(font, letterText(letter))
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
        wordAssets.dispose()
        puppyTexture.dispose()
        happyPuppyLogo?.dispose()
        happyPuppyLogo = null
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
        const val MAX_BUTTONS = 16
        const val MAX_FLIGHTS = 12
        const val PUPPY_ID = "puppy"
        const val SOUND_ON_LABEL = "Sound: ON"
        const val SOUND_OFF_LABEL = "Sound: OFF"

        val LEVEL_ACTIONS = arrayOf(
            Action.LEVEL_1, Action.LEVEL_2, Action.LEVEL_3, Action.LEVEL_4, Action.LEVEL_5,
        )
        val LEVEL_LABELS = Array(Levels.SELECTABLE_COUNT) { idx ->
            "Level ${idx + 1} - ${Levels.description(idx + 1)}"
        }
        val TITLE_HEBREW_VISUAL: String = Alefbet.visualOrder("גשם אותיות")
        val LEVEL_COMPLETE_HEBREW_VISUAL: String = Alefbet.visualOrder(Praise.LEVEL_COMPLETE_HEBREW)
        val PRAISE_HEBREW_VISUAL = arrayOf(
            Alefbet.visualOrder(Praise.forStars(1).hebrew),
            Alefbet.visualOrder(Praise.forStars(2).hebrew),
            Alefbet.visualOrder(Praise.forStars(3).hebrew),
        )

        private const val HEBREW_BASE = '\u05D0'.code
        private val HEBREW_CHAR_STRINGS = Array(27) { i -> (HEBREW_BASE + i).toChar().toString() }

        fun letterText(letter: Char): String {
            val idx = letter.code - HEBREW_BASE
            return if (idx in 0 until HEBREW_CHAR_STRINGS.size) HEBREW_CHAR_STRINGS[idx] else letter.toString()
        }

        val SKY_TOP: Color = Color.valueOf(OtiyotPalette.SKY_TOP)
        val SKY_BOTTOM: Color = Color.valueOf(OtiyotPalette.SKY_BOTTOM)
        val SPLASH_INK: Color = Color.valueOf(OtiyotPalette.SPLASH_INK)
        val SPLASH_SUB_INK: Color = Color.valueOf(OtiyotPalette.SPLASH_SUB_INK)
        val SPLASH_DIVIDER: Color = Color.valueOf(OtiyotPalette.SPLASH_DIVIDER)
        val SPLASH_BUBBLE_PINK: Color = Color.valueOf(OtiyotPalette.SPLASH_BUBBLE_PINK)
        val SPLASH_PROGRESS_FILL: Color = Color.valueOf(OtiyotPalette.SPLASH_PROGRESS_FILL)
        val GRASS: Color = Color.valueOf(OtiyotPalette.GRASS)
        val PANEL: Color = Color.valueOf(OtiyotPalette.PANEL)
        val CARD: Color = Color.valueOf(OtiyotPalette.CARD)
        val SLOT: Color = Color.valueOf(OtiyotPalette.SLOT)
        val INK: Color = Color.valueOf(OtiyotPalette.INK)
        val MUTED: Color = Color.valueOf(OtiyotPalette.MUTED)
        val FILLED: Color = Color.valueOf(OtiyotPalette.FILLED)
        val PRIMARY: Color = Color.valueOf(OtiyotPalette.PRIMARY)
        val HINT: Color = Color.valueOf(OtiyotPalette.HINT)
        val HINT_OUTLINE: Color = Color.valueOf(OtiyotPalette.HINT_OUTLINE)
        val STAR: Color = Color.valueOf(OtiyotPalette.STAR)
        val STAR_OUTLINE: Color = Color.valueOf(OtiyotPalette.STAR_OUTLINE)
        val UNEARNED_STAR_OUTLINE: Color = Color.valueOf(OtiyotPalette.UNEARNED_STAR_OUTLINE)
        val WRONG: Color = Color.valueOf(OtiyotPalette.WRONG)
        val BUBBLE_RIM: Color = Color.valueOf(OtiyotPalette.BUBBLE_RIM)
        val SHINE: Color = Color(1f, 1f, 1f, 0.75f)
        val SCRIM: Color = Color(0.1f, 0.08f, 0.25f, 0.6f)
        val BUBBLE_COLORS: Array<Color> = Array(OtiyotPalette.BUBBLE_COLORS.size) { i ->
            Color.valueOf(OtiyotPalette.BUBBLE_COLORS[i])
        }
    }
}
