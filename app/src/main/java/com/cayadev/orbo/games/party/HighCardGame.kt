package com.cayadev.orbo.games.party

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

/**
 * High Card — pass the watch and tap to flip. Aces are high.
 * After every seat has flipped, the best rank takes the round.
 * Ties score nobody. First to three rounds wins.
 */
class HighCardGame : PartyGame(meta()) {

    private val card = IntArray(4)
    private val points = IntArray(4)
    private var step = 0
    private var peek = false
    private var peekT = 0f
    private var revealed = false
    private var wait = 0f
    private var roundWinner = -1

    override val controlHint = "PASS · TAP TO FLIP"

    override fun onReset() {
        for (i in points.indices) points[i] = 0
        deal()
    }

    private fun deal() {
        for (i in 0 until seats) card[i] = Mathx.randRange(1, 13)
        step = 0; peek = false; peekT = 0f; revealed = false; wait = 0f; roundWinner = -1
    }

    private fun value(v: Int) = if (v == 1) 14 else v
    private fun label(v: Int) = when (v) { 1 -> "A"; 11 -> "J"; 12 -> "Q"; 13 -> "K"; else -> "$v" }

    override fun onStep(dt: Float) {
        if (peek) {
            peekT -= dt
            if (peekT > 0f) return
            peek = false
            step++
            if (step < seats) return
            revealed = true
            wait = 1.15f
            var best = 0
            for (i in 1 until seats) if (value(card[i]) > value(card[best])) best = i
            val tie = (0 until seats).any { it != best && value(card[it]) == value(card[best]) }
            roundWinner = if (tie) -1 else best
            if (tie) engine.sfx.blip() else { engine.sfx.success(); engine.haptics.success() }
            return
        }
        if (!revealed) return
        wait -= dt
        if (wait > 0f) return
        if (roundWinner >= 0) {
            points[roundWinner]++
            if (points[roundWinner] >= 3) { crown(roundWinner, points[roundWinner]); return }
        }
        deal()
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (revealed || peek) return
        peek = true
        peekT = 0.7f
        engine.sfx.click(); engine.haptics.light()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        if (!revealed) {
            val who = step.coerceAtMost(seats - 1)
            val col = PartyUi.color(who)
            Draw.roundRectCentered(c, s.cx, s.cy, s.px(0.26f), s.px(0.34f), s.px(0.04f), Palette.panelHi)
            if (peek) {
                Draw.textCentered(c, label(card[who]), s.cx, s.cy - s.px(0.02f), s.px(0.09f), col, Fonts.display)
                Draw.textCentered(c, PartyUi.name(who), s.cx, s.cy + s.px(0.08f), s.px(0.032f), Palette.textDim, Fonts.mono)
            } else {
                Draw.textCentered(c, PartyUi.name(who), s.cx, s.cy - s.px(0.02f), s.px(0.07f), col, Fonts.display)
                Draw.textCentered(c, Loc.t("FLIP"), s.cx, s.cy + s.px(0.07f), s.px(0.032f), Palette.textDim, Fonts.mono)
            }
        } else {
            val gap = s.px(if (seats > 3) 0.16f else 0.18f)
            val x0 = s.cx - gap * (seats - 1) / 2f
            for (i in 0 until seats) {
                val x = x0 + i * gap
                val hot = i == roundWinner
                Draw.roundRectCentered(c, x, s.cy, s.px(0.13f), s.px(0.18f), s.px(0.025f), if (hot) Palette.alpha(PartyUi.color(i), 0.35f) else Palette.panel)
                Draw.textCentered(c, label(card[i]), x, s.cy, s.px(0.05f), PartyUi.color(i), Fonts.display)
            }
            val msg = if (roundWinner < 0) Loc.t("DRAW") else PartyUi.name(roundWinner)
            Draw.textCentered(c, msg, s.cx, s.h * 0.28f, s.px(0.045f), if (roundWinner < 0) Palette.textDim else PartyUi.color(roundWinner), Fonts.bodyBold)
        }
        PartyUi.drawPoints(c, s, seats, points, s.cy + s.px(0.22f))
    }

    companion object {
        fun meta() = GameMeta(
            id = "high_card",
            title = "High Card",
            tagline = "Flip for the high card",
            category = Category.PARTY,
            tier = Tier.MINI,
            accent = Palette.gold,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.roundRectCentered(c, cx - size * 0.12f, cy, size * 0.22f, size * 0.3f, size * 0.04f, color)
                Draw.roundRectCentered(c, cx + size * 0.12f, cy, size * 0.22f, size * 0.3f, size * 0.04f, Palette.gold)
            },
            create = { HighCardGame() }
        )
    }
}
