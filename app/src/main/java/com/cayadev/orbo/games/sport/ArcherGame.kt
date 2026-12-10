package com.cayadev.orbo.games.sport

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
import com.cayadev.orbo.games.drawLives

/**
 * Archer — hold to draw, release to loose. Wind pushes the arrow while it
 * flies. A full draw that you refuse to release overdraws and misses.
 */
class ArcherGame : ArcadeGame(meta()) {

    private var holding = false
    private var power = 0f
    private var flying = false
    private var ax = 0f
    private var ay = 0f
    private var vx = 0f
    private var vy = 0f
    private var wind = 0f
    private var lives = 3
    private var rest = 0f

    override val controlHint = "HOLD THE BOTTOM TO DRAW"

    override fun onReset() {
        lives = 3; holding = false; flying = false; power = 0f; rest = 0f
        wind = Mathx.rand(-1f, 1f)
        ax = sc.cx; ay = sc.h * 0.72f
    }

    private fun loose() {
        holding = false
        if (power < 0.18f) { power = 0f; return }
        flying = true
        ax = sc.cx
        ay = sc.h * 0.72f
        val pace = 0.45f + power * 0.75f
        vy = -sc.px(0.95f) * pace
        vx = wind * sc.px(0.40f) * (1.2f - power * 0.45f)
        engine.sfx.swoosh(); engine.haptics.light()
    }

    private fun miss() {
        flying = false; power = 0f; rest = 0.45f
        lives--
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.25f)
        if (lives <= 0) gameOver() else wind = Mathx.rand(-1f, 1f)
    }

    private fun land() {
        flying = false; power = 0f; rest = 0.5f
        val d = Mathx.dist(ax, ay, sc.cx, sc.cy)
        val gold = sc.px(0.05f)
        val red = sc.px(0.10f)
        val blue = sc.px(0.17f)
        val pts = when {
            d <= gold -> 50
            d <= red -> 30
            d <= blue -> 12
            else -> 0
        }
        if (pts == 0) miss()
        else {
            addScore(pts)
            engine.sfx.coin(); engine.haptics.success()
            particles.burst(ax, ay, 12, Palette.gold, sc.px(0.35f), sc.px(0.014f), 0.35f)
            wind = Mathx.rand(-1f, 1f)
        }
    }

    override fun onPress(x: Float, y: Float) {
        if (flying || rest > 0f || y < sc.h * 0.68f) return
        holding = true
        power = 0f
    }

    override fun onRelease(x: Float, y: Float) {
        if (holding) loose()
    }

    override fun onStep(dt: Float) {
        if (rest > 0f) { rest -= dt; return }
        if (holding) {
            power = (power + dt * 0.7f).coerceAtMost(1.05f)
            if (power >= 1.02f) { holding = false; power = 0f; miss(); return }
        }
        if (!flying) return
        vx += wind * sc.px(0.38f) * dt
        ax += vx * dt
        ay += vy * dt
        if (ay <= sc.cy) land()
        else if (ay > sc.h * 0.9f || ax < sc.cx - sc.r || ax > sc.cx + sc.r) miss()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        Draw.fillCircle(c, s.cx, s.cy, s.px(0.17f), Palette.alpha(Palette.blue, 0.35f))
        Draw.fillCircle(c, s.cx, s.cy, s.px(0.10f), Palette.alpha(Palette.red, 0.8f))
        Draw.fillCircle(c, s.cx, s.cy, s.px(0.05f), Palette.gold)
        Draw.arc(c, s.cx, s.cy, s.px(0.40f), 55f, 70f, Palette.alpha(accent, if (holding) 0.9f else 0.4f), s.px(0.016f))
        val chev = if (wind >= 0f) ">" else "<"
        val n = (kotlin.math.abs(wind) * 3f).toInt().coerceIn(1, 3)
        Draw.textCentered(c, chev.repeat(n), s.cx, s.h * 0.30f, s.px(0.04f), Palette.gold, Fonts.mono)
        val x = if (flying) ax else s.cx
        val y = if (flying) ay else s.h * 0.72f
        Draw.fillCircle(c, x, y, s.px(0.016f), Palette.text)
        if (holding) {
            val w = s.px(0.36f)
            Draw.roundRect(c, s.cx - w / 2f, s.h * 0.80f, w * power.coerceAtMost(1f), s.px(0.02f), s.px(0.008f), if (power > 0.92f) Palette.red else accent)
            Draw.textCentered(c, Loc.t("PULL"), s.cx, s.h * 0.64f, s.px(0.035f), Palette.textDim, Fonts.mono)
        }
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
    }

    companion object {
        fun meta() = GameMeta(
            id = "archer",
            title = "Archer",
            tagline = "Draw, then beat the wind",
            category = Category.SPORT,
            tier = Tier.BIG,
            accent = Palette.gold,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.strokeCircle(c, cx, cy, size * 0.16f, Palette.gold, size * 0.05f)
                Draw.strokeCircle(c, cx, cy, size * 0.28f, color, size * 0.04f)
                Draw.line(c, cx, cy + size * 0.32f, cx, cy, Palette.text, size * 0.04f)
            },
            create = { ArcherGame() }
        )
    }
}
