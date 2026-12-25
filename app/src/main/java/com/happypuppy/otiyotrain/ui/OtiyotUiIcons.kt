package com.happypuppy.otiyotrain.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Zero-allocation ShapeRenderer vector iconography for Otiyot Rain.
 *
 * Caller must have an active ShapeRenderer.begin(ShapeType.Filled) pass
 * with alpha blending enabled.
 */
object OtiyotUiIcons {
    private const val DEG_TO_RAD = (PI / 180.0).toFloat()

    // Precomputed 8-tooth gear unit vectors (zero per-frame trig)
    private val GEAR_COS = FloatArray(8) { i -> cos(i * 45.0 * PI / 180.0).toFloat() }
    private val GEAR_SIN = FloatArray(8) { i -> sin(i * 45.0 * PI / 180.0).toFloat() }

    fun drawPauseIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        val barW = 7.4f * scale
        val barH = 26.0f * scale
        val gap = 8.4f * scale
        val corner = 3.0f * scale
        val bottomY = cy - barH * 0.5f
        drawRoundedRectFilled(shapes, cx - gap * 0.5f - barW, bottomY, barW, barH, corner, color)
        drawRoundedRectFilled(shapes, cx + gap * 0.5f, bottomY, barW, barH, corner, color)
    }

    fun drawSpeakerIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, muted: Boolean, scale: Float = 1f) {
        shapes.color = color
        // Speaker rear box
        shapes.rect(cx - 9.0f * scale, cy - 4.0f * scale, 4.6f * scale, 8.0f * scale)
        // Speaker flare cone
        drawQuad(
            shapes,
            cx - 4.8f * scale, cy - 4.0f * scale,
            cx + 1.2f * scale, cy - 8.8f * scale,
            cx + 1.2f * scale, cy + 8.8f * scale,
            cx - 4.8f * scale, cy + 4.0f * scale,
        )
        if (!muted) {
            drawArcStroke(shapes, cx + 1.8f * scale, cy, 3.4f * scale, 5.4f * scale, startDeg = 48f, endDeg = -48f, segments = 8)
            drawArcStroke(shapes, cx + 1.8f * scale, cy, 7.2f * scale, 9.2f * scale, startDeg = 52f, endDeg = -52f, segments = 10)
        } else {
            drawThickLine(shapes, cx + 3.8f * scale, cy - 4.4f * scale, cx + 10.2f * scale, cy + 4.4f * scale, 2.5f * scale)
            drawThickLine(shapes, cx + 3.8f * scale, cy + 4.4f * scale, cx + 10.2f * scale, cy - 4.4f * scale, 2.5f * scale)
            shapes.circle(cx + 3.8f * scale, cy - 4.4f * scale, 1.25f * scale, 8)
            shapes.circle(cx + 10.2f * scale, cy + 4.4f * scale, 1.25f * scale, 8)
            shapes.circle(cx + 3.8f * scale, cy + 4.4f * scale, 1.25f * scale, 8)
            shapes.circle(cx + 10.2f * scale, cy - 4.4f * scale, 1.25f * scale, 8)
        }
    }

    fun drawSettingsGearIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        val innerR = 7.2f * scale
        val outerR = 12.6f * scale
        val halfW = 2.5f * scale
        for (i in 0 until 8) {
            val ux = GEAR_COS[i]
            val uy = GEAR_SIN[i]
            val px = -uy * halfW
            val py = ux * halfW
            val x1 = cx + ux * innerR
            val y1 = cy + uy * innerR
            val x2 = cx + ux * outerR
            val y2 = cy + uy * outerR
            drawQuad(
                shapes,
                x1 - px, y1 - py,
                x1 + px, y1 + py,
                x2 + px * 0.82f, y2 + py * 0.82f,
                x2 - px * 0.82f, y2 - py * 0.82f,
            )
        }
        shapes.circle(cx, cy, 9.2f * scale, 22)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 4.3f * scale, 16)
    }

    fun drawInfoIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.circle(cx, cy, 12.2f * scale, 24)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 9.5f * scale, 22)

        shapes.color = color
        shapes.circle(cx, cy + 5.1f * scale, 1.95f * scale, 12)
        drawRoundedRectFilled(
            shapes,
            cx - 1.75f * scale,
            cy - 6.6f * scale,
            3.5f * scale,
            8.8f * scale,
            1.5f * scale,
            color,
        )
    }

    fun drawHomeIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.triangle(
            cx - 13.0f * scale, cy + 0.6f * scale,
            cx + 13.0f * scale, cy + 0.6f * scale,
            cx, cy + 12.0f * scale,
        )
        drawRoundedRectFilled(
            shapes,
            cx - 9.2f * scale,
            cy - 10.8f * scale,
            18.4f * scale,
            12.4f * scale,
            2.0f * scale,
            color,
        )
        drawRoundedRectFilled(
            shapes,
            cx - 3.0f * scale,
            cy - 11.0f * scale,
            6.0f * scale,
            7.4f * scale,
            1.4f * scale,
            bgCutout,
        )
    }

    fun drawCloseIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        shapes.color = color
        val d = 8.0f * scale
        val thick = 3.2f * scale
        drawThickLine(shapes, cx - d, cy - d, cx + d, cy + d, thick)
        drawThickLine(shapes, cx - d, cy + d, cx + d, cy - d, thick)
        shapes.circle(cx - d, cy - d, thick * 0.5f, 8)
        shapes.circle(cx + d, cy + d, thick * 0.5f, 8)
        shapes.circle(cx - d, cy + d, thick * 0.5f, 8)
        shapes.circle(cx + d, cy - d, thick * 0.5f, 8)
    }

    private fun drawRoundedRectFilled(
        shapes: ShapeRenderer,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        radius: Float,
        color: Color,
    ) {
        val r = minOf(radius, width * 0.5f, height * 0.5f)
        shapes.color = color
        shapes.rect(x + r, y, width - 2f * r, height)
        shapes.rect(x, y + r, r, height - 2f * r)
        shapes.rect(x + width - r, y + r, r, height - 2f * r)
        shapes.arc(x + r, y + r, r, 180f, 90f, 8)
        shapes.arc(x + width - r, y + r, r, 270f, 90f, 8)
        shapes.arc(x + width - r, y + height - r, r, 0f, 90f, 8)
        shapes.arc(x + r, y + height - r, r, 90f, 90f, 8)
    }

    private fun drawArcStroke(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        rIn: Float,
        rOut: Float,
        startDeg: Float,
        endDeg: Float,
        segments: Int,
    ) {
        val step = (endDeg - startDeg) / segments
        var prevCos = cos(startDeg * DEG_TO_RAD)
        var prevSin = sin(startDeg * DEG_TO_RAD)
        for (i in 1..segments) {
            val nextRad = (startDeg + step * i) * DEG_TO_RAD
            val nextCos = cos(nextRad)
            val nextSin = sin(nextRad)
            drawQuad(
                shapes,
                cx + prevCos * rIn, cy + prevSin * rIn,
                cx + prevCos * rOut, cy + prevSin * rOut,
                cx + nextCos * rOut, cy + nextSin * rOut,
                cx + nextCos * rIn, cy + nextSin * rIn,
            )
            prevCos = nextCos
            prevSin = nextSin
        }
    }

    private fun drawThickLine(
        shapes: ShapeRenderer,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        thickness: Float,
    ) {
        val dx = x2 - x1
        val dy = y2 - y1
        val len = sqrt(dx * dx + dy * dy)
        if (len < 1e-4f) return
        val nx = -dy / len * (thickness * 0.5f)
        val ny = dx / len * (thickness * 0.5f)
        drawQuad(
            shapes,
            x1 - nx, y1 - ny,
            x1 + nx, y1 + ny,
            x2 + nx, y2 + ny,
            x2 - nx, y2 - ny,
        )
    }

    private fun drawQuad(
        shapes: ShapeRenderer,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float,
        x4: Float, y4: Float,
    ) {
        shapes.triangle(x1, y1, x2, y2, x3, y3)
        shapes.triangle(x1, y1, x3, y3, x4, y4)
    }
}
