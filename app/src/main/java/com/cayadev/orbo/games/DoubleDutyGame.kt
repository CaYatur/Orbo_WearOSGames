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
 * Double Duty — the mark shows one pip or two. Land exactly that many taps before
 * the ring closes. An extra tap fails immediately. The window gets meaner.
 */
class DoubleDutyGame : ArcadeGame(meta()) {

    private var need = 1
    private var taps = 0
    private var timeLimit = 1.15f
    private var timeLeft = 1.15f
    private var lives = 3
    private var combo = 0
    private var lock = 0f

    override val controlHint = "TAP ONCE OR TWICE"

    override fun onReset() { lives = 3; combo = 0; deal() }

    private fun deal() {
        val d = (score / 400f).coerceIn(0f, 1f)
        need = if (Mathx.chance(0.5f)) 1 else 2
        taps = 0
        timeLimit = Mathx.lerp(1.2f, 0.62f, d)
        timeLeft = timeLimit
    }

    override fun onStep(dt: Float) {
        if (lock > 0f) { lock -= dt; return }
        timeLeft -= dt
        if (timeLeft <= 0f) {
            if (taps == need) succeed() else miss()
        }
    }

    private fun succeed() {
        combo++
        addScore(8 + need * 6 + combo)
        engine.sfx.coin(); engine.haptics.light()
        particles.burst(sc.cx, sc.cy, 14, accent, sc.px(0.5f), sc.px(0.018f), 0.4f)
        lock = 0.18f
        deal()
    }

    private fun miss() {
        lives--; combo = 0
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.28f)
        lock = 0.18f
        if (lives <= 0) gameOver() else deal()
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (lock > 0f) return
        taps++
        engine.sfx.click(); engine.haptics.tick()
        if (taps == need) succeed()
        else if (taps > need) miss()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val y = s.cy
        val r = s.px(0.045f)
        if (need == 1) {
            Draw.fillCircle(c, s.cx, y, r, accent)
        } else {
            Draw.fillCircle(c, s.cx - r * 1.5f, y, r, accent)
            Draw.fillCircle(c, s.cx + r * 1.5f, y, r, accent)
        }
        val frac = (timeLeft / timeLimit).coerceIn(0f, 1f)
        Draw.arc(c, s.cx, y, s.px(0.22f), -90f, 360f * frac, Palette.lerp(Palette.red, accent, frac), s.px(0.014f))
        val gap = s.px(0.06f)
        val ty = s.h * 0.76f
        for (i in 0 until need) {
            val px = s.cx + (i - (need - 1) / 2f) * gap
            if (i < taps) Draw.fillCircle(c, px, ty, s.px(0.016f), Palette.mint)
            else Draw.strokeCircle(c, px, ty, s.px(0.014f), Palette.textFaint, s.dp(1.5f))
        }
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
        if (combo > 1) Draw.textCentered(c, "x$combo", s.cx, s.h * 0.84f, s.px(0.045f), accent, Fonts.bodyBold)
    }

    companion object {
        fun meta() = GameMeta(
            id = "double_duty",
            title = "Double Duty",
            tagline = "Match the tap count",
            category = Category.REFLEX,
            tier = Tier.MINI,
            accent = Palette.pink,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.fillCircle(c, cx - size * 0.14f, cy, size * 0.12f, color)
                Draw.fillCircle(c, cx + size * 0.14f, cy, size * 0.12f, color)
            },
            create = { DoubleDutyGame() }
        )
    }
}
