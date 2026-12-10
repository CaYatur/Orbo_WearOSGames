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
 * Snap — two cards flip on a beat. Tap the moment their ranks match.
 * A tap on a mismatch costs a life, and so does sleeping through a real snap.
 * The beat tightens as the pile runs.
 */
class SnapGame : ArcadeGame(meta()) {

    private var left = 1
    private var right = 2
    private var interval = 1.15f
    private var leftT = 1.15f
    private var matched = false
    private var resolved = false
    private var lives = 3
    private var combo = 0
    private var pop = 0f

    override val controlHint = "TAP WHEN RANKS MATCH"

    override fun onReset() { lives = 3; combo = 0; interval = 1.2f; flip(first = true) }

    private fun rankText(v: Int) = when (v) { 1 -> "A"; 11 -> "J"; 12 -> "Q"; 13 -> "K"; else -> "$v" }

    private fun flip(first: Boolean = false) {
        val d = (score / 500f).coerceIn(0f, 1f)
        interval = Mathx.lerp(1.25f, 0.62f, d)
        leftT = interval
        if (first) {
            left = Mathx.randRange(1, 13); right = Mathx.randRange(1, 13)
            if (left == right) right = if (right == 13) 1 else right + 1
        } else {
            left = right
            right = Mathx.randRange(1, 13)
        }
        matched = left == right
        resolved = false
        pop = 0.15f
    }

    override fun onStep(dt: Float) {
        if (pop > 0f) pop -= dt
        leftT -= dt
        if (leftT > 0f) return
        if (matched && !resolved) {
            lives--; combo = 0
            engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.25f)
            if (lives <= 0) { gameOver(); return }
        }
        flip()
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (resolved) return
        resolved = true
        if (matched) {
            combo++
            val bonus = (leftT / interval * 24f).toInt()
            addScore(12 + bonus + combo * 2)
            engine.sfx.coin(); engine.haptics.success()
            particles.burst(sc.cx, sc.cy, 16, Palette.gold, sc.px(0.5f), sc.px(0.02f), 0.4f)
        } else {
            lives--; combo = 0
            engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.28f)
            if (lives <= 0) gameOver()
        }
    }

    private fun card(c: Canvas, s: ScreenInfo, cx: Float, label: String, hot: Boolean) {
        val col = if (hot) Palette.gold else Palette.text
        Draw.roundRectCentered(c, cx, s.h * 0.48f, s.px(0.22f), s.px(0.30f), s.px(0.04f), if (hot) Palette.alpha(Palette.gold, 0.18f) else Palette.panelHi)
        Draw.textCentered(c, label, cx, s.h * 0.48f, s.px(0.09f), col, Fonts.display)
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        card(c, s, s.cx - s.px(0.16f), rankText(left), false)
        card(c, s, s.cx + s.px(0.16f), rankText(right), false)
        val frac = (leftT / interval).coerceIn(0f, 1f)
        Draw.arc(c, s.cx, s.h * 0.48f, s.px(0.34f), -90f, 360f * frac, Palette.alpha(accent, 0.8f), s.px(0.01f))
        if (combo > 1) Draw.textCentered(c, "x$combo", s.cx, s.h * 0.84f, s.px(0.04f), accent, Fonts.bodyBold)
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
    }

    companion object {
        fun meta() = GameMeta(
            id = "snap",
            title = "Snap",
            tagline = "Tap the matching ranks",
            category = Category.CLASSIC,
            tier = Tier.MINI,
            accent = Palette.gold,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.roundRectCentered(c, cx - size * 0.12f, cy, size * 0.26f, size * 0.34f, size * 0.04f, color)
                Draw.roundRectCentered(c, cx + size * 0.12f, cy, size * 0.26f, size * 0.34f, size * 0.04f, Palette.gold)
            },
            create = { SnapGame() }
        )
    }
}
