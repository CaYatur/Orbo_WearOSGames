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
import kotlin.math.sin

/**
 * Skim — a stone hops across the water. Tap as it meets the surface to skip.
 * An early tap, or letting it land, sinks the stone.
 */
class SkimGame : ArcadeGame(meta()) {

    private var x = 0f
    private var hop = 0f
    private var speed = 0.7f
    private var amp = 1f
    private var lives = 3
    private var combo = 0
    private var dir = 1f
    private var lock = 0f

    override val controlHint = "TAP AS IT MEETS THE WATER"

    override fun onReset() {
        lives = 3; combo = 0; speed = 0.72f; hop = 0f; dir = 1f; lock = 0f
        x = sc.cx - sc.px(0.22f)
        amp = sc.px(0.16f)
    }

    private fun waterY(s: ScreenInfo) = s.cy + s.px(0.08f)

    private fun stoneY(s: ScreenInfo) = waterY(s) - sin(hop * Math.PI).toFloat() * amp

    private fun inWindow() = hop > 0.80f

    override fun onStep(dt: Float) {
        if (lock > 0f) { lock -= dt; return }
        hop += speed * dt
        x += dir * sc.px(0.18f) * speed * dt
        val lim = sc.px(0.30f)
        if (x > sc.cx + lim) dir = -1f
        if (x < sc.cx - lim) dir = 1f
        if (hop >= 1f) miss()
    }

    private fun miss() {
        lives--; combo = 0; hop = 0.15f; lock = 0.2f; speed = (speed * 0.85f).coerceAtLeast(0.7f)
        amp = sc.px(0.16f)
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.25f)
        if (lives <= 0) gameOver()
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (lock > 0f) return
        if (!inWindow()) { miss(); return }
        combo++
        val close = ((1f - hop) / 0.20f).coerceIn(0f, 1f)
        addScore(12 + (close * 20f).toInt() + combo)
        hop = 0f
        speed = (speed + 0.06f).coerceAtMost(1.7f)
        amp = (amp * 0.96f).coerceAtLeast(sc.px(0.09f))
        engine.sfx.coin(); engine.haptics.light()
        particles.burst(this.x, waterY(sc), 12, Palette.cyan, sc.px(0.35f), sc.px(0.014f), 0.35f)
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val y = waterY(s)
        val half = s.px(if (s.isRound) 0.62f else 0.8f)
        Draw.roundRect(c, s.cx - half / 2f, y - s.px(0.012f), half, s.px(0.05f), s.px(0.02f), Palette.alpha(Palette.cyan, 0.35f))
        if (inWindow()) {
            Draw.textCentered(c, Loc.t("TAP!"), s.cx, s.cy - s.px(0.08f), s.px(0.05f), Palette.gold, Fonts.display)
        }
        val sy = stoneY(s)
        Draw.glow(c, x, sy, s.px(0.05f), Palette.text, 0.4f)
        Draw.fillCircle(c, x, sy, s.px(0.02f), Palette.text)
        if (combo > 1) Draw.textCentered(c, "x$combo", s.cx, y + s.px(0.08f), s.px(0.04f), accent, Fonts.bodyBold)
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
    }

    companion object {
        fun meta() = GameMeta(
            id = "skim",
            title = "Skim",
            tagline = "Skip on the surface",
            category = Category.SPORT,
            tier = Tier.MINI,
            accent = Palette.cyan,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.line(c, cx - size * 0.3f, cy + size * 0.08f, cx + size * 0.3f, cy + size * 0.08f, Palette.cyan, size * 0.05f)
                Draw.fillCircle(c, cx, cy - size * 0.08f, size * 0.08f, color)
            },
            create = { SkimGame() }
        )
    }
}
