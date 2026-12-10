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

/**
 * Between — two cards set a range. Call whether the next card falls strictly
 * inside it or outside it. A card that ties either edge is a push.
 * Wider gaps pay less; a narrow call that hits pays more.
 */
class BetweenGame : ArcadeGame(meta()) {

    private enum class Phase { CALL, REVEAL }

    private var lo = 2
    private var hi = 10
    private var next = 5
    private var phase = Phase.CALL
    private var reveal = 0f
    private var lives = 3
    private var streak = 0
    private var pushed = false
    private var hit = false

    override val controlHint = "INSIDE OR OUTSIDE?"

    override fun onReset() { lives = 3; streak = 0; deal() }

    private fun rankText(v: Int) = when (v) { 1 -> "A"; 11 -> "J"; 12 -> "Q"; 13 -> "K"; else -> "$v" }

    private fun deal() {
        var a = Mathx.randRange(1, 13)
        var b = Mathx.randRange(1, 13)
        var guard = 0
        while (kotlin.math.abs(a - b) < 2 && guard++ < 20) b = Mathx.randRange(1, 13)
        lo = minOf(a, b); hi = maxOf(a, b)
        phase = Phase.CALL
    }

    private fun call(inside: Boolean) {
        if (phase != Phase.CALL) return
        next = Mathx.randRange(1, 13)
        pushed = next == lo || next == hi
        val isIn = next in (lo + 1) until hi
        hit = if (pushed) true else inside == isIn
        phase = Phase.REVEAL; reveal = 1.15f
        if (pushed) engine.sfx.blip()
        else if (hit) {
            streak++
            val span = (hi - lo).coerceAtLeast(1)
            val narrow = (14 - span).coerceAtLeast(1)
            addScore(8 + narrow + streak * 2)
            engine.sfx.success(); engine.haptics.success()
        } else {
            lives--; streak = 0
            engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.22f)
        }
    }

    override fun onStep(dt: Float) {
        if (phase != Phase.REVEAL) return
        reveal -= dt
        if (reveal > 0f) return
        if (!pushed && !hit && lives <= 0) gameOver() else deal()
    }

    override fun onTapWorld(x: Float, y: Float) {
        val s = sc
        val yb = s.h * 0.76f
        if (Mathx.dist(x, y, s.cx - s.px(0.16f), yb) < s.px(0.1f)) call(true)
        else if (Mathx.dist(x, y, s.cx + s.px(0.16f), yb) < s.px(0.1f)) call(false)
    }

    private fun card(c: Canvas, s: ScreenInfo, cx: Float, cy: Float, label: String, col: Int) {
        Draw.roundRectCentered(c, cx, cy, s.px(0.16f), s.px(0.22f), s.px(0.03f), Palette.panelHi)
        Draw.textCentered(c, label, cx, cy, s.px(0.07f), col, Fonts.display)
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        card(c, s, s.cx - s.px(0.14f), s.h * 0.40f, rankText(lo), Palette.text)
        card(c, s, s.cx + s.px(0.14f), s.h * 0.40f, rankText(hi), Palette.text)
        if (phase == Phase.REVEAL) {
            val word = when {
                pushed -> Loc.t("PUSH")
                hit -> Loc.t("WIN!")
                else -> rankText(next)
            }
            val shown = if (pushed || hit) "$word  ${rankText(next)}" else rankText(next)
            Draw.textCenteredFit(c, shown, s.cx, s.h * 0.58f, s.px(0.05f), s.px(0.7f), if (hit) Palette.mint else Palette.red, Fonts.bodyBold)
        }
        val yb = s.h * 0.76f
        Draw.fillCircle(c, s.cx - s.px(0.16f), yb, s.px(0.065f), Palette.alpha(Palette.mint, 0.85f))
        Draw.fillCircle(c, s.cx + s.px(0.16f), yb, s.px(0.065f), Palette.alpha(Palette.pink, 0.85f))
        Draw.textCenteredFit(c, Loc.t("IN"), s.cx - s.px(0.16f), yb, s.px(0.032f), s.px(0.1f), Palette.bg, Fonts.bodyBold)
        Draw.textCenteredFit(c, Loc.t("OUT"), s.cx + s.px(0.16f), yb, s.px(0.032f), s.px(0.1f), Palette.bg, Fonts.bodyBold)
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
        if (streak > 1) Draw.textCentered(c, "x$streak", s.cx, s.h * 0.88f, s.px(0.04f), accent, Fonts.bodyBold)
    }

    companion object {
        fun meta() = GameMeta(
            id = "between",
            title = "Between",
            tagline = "Inside the two cards",
            category = Category.CLASSIC,
            tier = Tier.MINI,
            accent = Palette.blue,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.roundRectCentered(c, cx - size * 0.16f, cy, size * 0.2f, size * 0.28f, size * 0.04f, color)
                Draw.roundRectCentered(c, cx + size * 0.16f, cy, size * 0.2f, size * 0.28f, size * 0.04f, Palette.alpha(color, 0.65f))
            },
            create = { BetweenGame() }
        )
    }
}
