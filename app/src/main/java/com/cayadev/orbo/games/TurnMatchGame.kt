package com.cayadev.orbo.games

import android.graphics.Canvas
import com.cayadev.orbo.data.Category
import com.cayadev.orbo.data.GameMeta
import com.cayadev.orbo.data.IconDrawer
import com.cayadev.orbo.data.Tier
import com.cayadev.orbo.engine.Draw
import com.cayadev.orbo.engine.Fonts
import com.cayadev.orbo.engine.Mathx
import com.cayadev.orbo.engine.Palette
import com.cayadev.orbo.engine.ScreenInfo
import com.cayadev.orbo.game.ArcadeGame

/**
 * Turn Match — an L is shown, then three copies: one is the same turn,
 * one is rotated, one is mirrored. Tap the true match before the timer ends.
 * A small mental-rotation drill that stays readable on a round face.
 */
class TurnMatchGame : ArcadeGame(meta()) {

    private var rot = 0f
    private val optRot = FloatArray(3)
    private val optMir = BooleanArray(3)
    private var answer = 0
    private var timeLimit = 3.2f
    private var timeLeft = 3.2f
    private var lives = 3
    private var combo = 0

    override val controlHint = "TAP THE MATCHING TURN"

    override fun onReset() { lives = 3; combo = 0; deal() }

    private fun deal() {
        val d = (score / 400f).coerceIn(0f, 1f)
        rot = (Mathx.rand(4) * 90).toFloat()
        answer = Mathx.rand(3)
        for (i in 0 until 3) {
            optMir[i] = false
            optRot[i] = rot
        }
        optRot[answer] = rot
        val others = (0 until 3).filter { it != answer }
        optRot[others[0]] = (rot + 90f) % 360f
        optMir[others[1]] = true
        optRot[others[1]] = rot
        timeLimit = Mathx.lerp(3.4f, 1.7f, d)
        timeLeft = timeLimit
    }

    override fun onStep(dt: Float) {
        timeLeft -= dt
        if (timeLeft <= 0f) miss()
    }

    private fun miss() {
        lives--; combo = 0
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.25f)
        if (lives <= 0) gameOver() else deal()
    }

    private fun optCenter(s: ScreenInfo, i: Int): FloatArray {
        val gap = s.px(0.22f)
        return floatArrayOf(s.cx + (i - 1) * gap, s.h * 0.68f)
    }

    override fun onTapWorld(x: Float, y: Float) {
        val s = sc
        for (i in 0 until 3) {
            val p = optCenter(s, i)
            if (Mathx.dist(x, y, p[0], p[1]) <= s.px(0.1f)) {
                if (i == answer) {
                    combo++
                    addScore(15 + (timeLeft / timeLimit * 20f).toInt() + combo)
                    engine.sfx.coin(); engine.haptics.light()
                    deal()
                } else miss()
                return
            }
        }
    }

    private fun drawL(c: Canvas, cx: Float, cy: Float, size: Float, deg: Float, mirror: Boolean) {
        val save = c.save()
        c.translate(cx, cy)
        c.rotate(deg)
        if (mirror) c.scale(-1f, 1f)
        val u = size * 0.34f
        Draw.roundRectCentered(c, -u * 0.5f, -u * 0.15f, u, u, u * 0.18f, accent)
        Draw.roundRectCentered(c, -u * 0.5f, u * 0.95f, u, u, u * 0.18f, accent)
        Draw.roundRectCentered(c, u * 0.6f, u * 0.95f, u, u, u * 0.18f, accent)
        c.restoreToCount(save)
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        drawL(c, s.cx, s.h * 0.36f, s.px(0.16f), rot, false)
        for (i in 0 until 3) {
            val p = optCenter(s, i)
            Draw.fillCircle(c, p[0], p[1], s.px(0.09f), Palette.panel)
            drawL(c, p[0], p[1], s.px(0.08f), optRot[i], optMir[i])
        }
        val frac = (timeLeft / timeLimit).coerceIn(0f, 1f)
        Draw.arc(c, s.cx, s.h * 0.36f, s.px(0.16f), -90f, 360f * frac, Palette.lerp(Palette.red, Palette.amber, frac), s.px(0.008f))
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
        if (combo > 1) Draw.textCentered(c, "x$combo", s.cx, s.h * 0.86f, s.px(0.04f), accent, Fonts.bodyBold)
    }

    companion object {
        fun meta() = GameMeta(
            id = "turn_match",
            title = "Turn Match",
            tagline = "Find the same turn",
            category = Category.BRAIN,
            tier = Tier.MINI,
            accent = Palette.violet,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.roundRect(c, cx - size * 0.28f, cy - size * 0.2f, size * 0.2f, size * 0.2f, size * 0.04f, color)
                Draw.roundRect(c, cx - size * 0.28f, cy + size * 0.04f, size * 0.2f, size * 0.2f, size * 0.04f, color)
                Draw.roundRect(c, cx - size * 0.04f, cy + size * 0.04f, size * 0.2f, size * 0.2f, size * 0.04f, color)
            },
            create = { TurnMatchGame() }
        )
    }
}
