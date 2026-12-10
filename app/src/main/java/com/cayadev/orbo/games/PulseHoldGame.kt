package com.cayadev.orbo.games

import android.graphics.Canvas
import com.cayadev.orbo.data.Category
import com.cayadev.orbo.data.GameMeta
import com.cayadev.orbo.data.IconDrawer
import com.cayadev.orbo.data.Tier
import com.cayadev.orbo.engine.Draw
import com.cayadev.orbo.engine.Fonts
import com.cayadev.orbo.engine.Loc
import com.cayadev.orbo.engine.Mathx
import com.cayadev.orbo.engine.Palette
import com.cayadev.orbo.engine.ScreenInfo
import com.cayadev.orbo.game.ArcadeGame
import kotlin.math.abs

/**
 * Pulse Hold — press and hold to charge a ring, then release inside the green band.
 * Holding past the end overcharges. The band shrinks and the charge speeds up.
 */
class PulseHoldGame : ArcadeGame(meta()) {

    private var holding = false
    private var fill = 0f
    private var speed = 0.42f
    private var bandC = 0.62f
    private var bandH = 0.12f
    private var idle = 2.4f
    private var lives = 3
    private var combo = 0
    private var flashOk = 0f

    override val controlHint = "HOLD THE BOTTOM, RELEASE IN THE BAND"

    override fun onReset() {
        lives = 3; combo = 0; speed = 0.42f; holding = false; flashOk = 0f
        arm()
    }

    private fun arm() {
        val d = (score / 500f).coerceIn(0f, 1f)
        speed = Mathx.lerp(0.42f, 0.95f, d)
        bandH = Mathx.lerp(0.13f, 0.045f, d)
        bandC = Mathx.rand(0.42f + bandH, 0.86f - bandH)
        fill = 0f; idle = Mathx.lerp(2.4f, 1.35f, d); holding = false
    }

    override fun onStep(dt: Float) {
        if (flashOk > 0f) flashOk -= dt
        if (!holding) {
            idle -= dt
            if (idle <= 0f) miss()
            return
        }
        fill += speed * dt
        if (fill >= 1f) { holding = false; miss() }
    }

    private fun miss() {
        lives--; combo = 0
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.3f); shake(sc.px(0.014f))
        if (lives <= 0) gameOver() else arm()
    }

    override fun onPress(x: Float, y: Float) {
        if (y < sc.h * 0.62f) return
        if (!holding && fill <= 0f) holding = true
    }

    override fun onRelease(x: Float, y: Float) {
        if (!holding) return
        holding = false
        val err = abs(fill - bandC)
        if (err <= bandH) {
            combo++
            val close = 1f - (err / bandH)
            addScore(12 + (close * 36f).toInt() + combo * 2)
            engine.sfx.coin(); engine.haptics.light()
            flashOk = 0.18f
            particles.burst(sc.cx, sc.cy, 16, Palette.mint, sc.px(0.6f), sc.px(0.02f), 0.45f)
            arm()
        } else miss()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val rad = s.px(0.30f)
        val w = s.px(0.045f)
        Draw.strokeCircle(c, s.cx, s.cy, rad, Palette.track, w)
        val start = bandC - bandH
        val sweep = bandH * 2f
        Draw.arc(c, s.cx, s.cy, rad, -90f + start * 360f, sweep * 360f, Palette.mint, w * 1.15f)
        if (fill > 0.01f) {
            val col = if (abs(fill - bandC) <= bandH) Palette.mint else accent
            Draw.arc(c, s.cx, s.cy, rad, -90f, fill * 360f, col, w * 0.72f)
        }
        Draw.arc(c, s.cx, s.cy, s.px(0.40f), 52f, 76f, Palette.alpha(accent, if (holding) 0.9f else 0.4f), s.px(0.016f))
        val label = if (holding) Loc.t("RELEASE") else Loc.t("HOLD")
        Draw.textCentered(c, label, s.cx, s.cy, s.px(0.055f), if (holding) Palette.mint else Palette.textDim, Fonts.display)
        if (!holding) {
            val frac = (idle / 2.4f).coerceIn(0f, 1f)
            Draw.arc(c, s.cx, s.cy, rad * 1.22f, -90f, 360f * frac, Palette.alpha(Palette.amber, 0.7f), s.px(0.012f))
        }
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
        if (combo > 1) Draw.textCentered(c, "x$combo", s.cx, s.h * 0.80f, s.px(0.05f), accent, Fonts.bodyBold)
    }

    companion object {
        fun meta() = GameMeta(
            id = "pulse_hold",
            title = "Pulse Hold",
            tagline = "Release in the band",
            category = Category.REFLEX,
            tier = Tier.MINI,
            accent = Palette.mint,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.strokeCircle(c, cx, cy, size * 0.40f, color, size * 0.07f)
                Draw.arc(c, cx, cy, size * 0.40f, -60f, 80f, Palette.mint, size * 0.09f)
                Draw.fillCircle(c, cx, cy, size * 0.08f, color)
            },
            create = { PulseHoldGame() }
        )
    }
}

internal fun ArcadeGame.drawLives(c: Canvas, s: ScreenInfo, lives: Int, n: Int = 3) {
    val gap = s.px(0.05f)
    val y = s.h * 0.20f
    val startX = s.cx - gap * (n - 1) / 2f
    for (i in 0 until n) {
        val px = startX + i * gap
        if (i < lives) Draw.fillCircle(c, px, y, s.px(0.016f), Palette.red)
        else Draw.strokeCircle(c, px, y, s.px(0.014f), Palette.alpha(Palette.red, 0.35f), s.dp(1.4f))
    }
}
