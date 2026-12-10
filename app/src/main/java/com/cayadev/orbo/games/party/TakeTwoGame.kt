package com.cayadev.orbo.games.party

import android.graphics.Canvas
import com.cayadev.orbo.data.Category
import com.cayadev.orbo.data.GameMeta
import com.cayadev.orbo.data.IconDrawer
import com.cayadev.orbo.data.Tier
import com.cayadev.orbo.engine.Draw
import com.cayadev.orbo.engine.Fonts
import com.cayadev.orbo.engine.Loc
import com.cayadev.orbo.engine.Palette
import com.cayadev.orbo.engine.ScreenInfo

/**
 * Take Two — stones stay in the centre. The current player taps their rim once
 * to take one, or twice quickly to take two. Whoever takes the last stone loses a life.
 */
class TakeTwoGame : PartyGame(meta()) {

    private val lives = IntArray(4)
    private var pile = 11
    private var turn = 0
    private var armed = false
    private var arm = 0f

    override val controlHint = "TAP YOUR RIM ONCE OR TWICE"

    override fun onReset() {
        for (i in lives.indices) lives[i] = if (i < seats) 2 else 0
        pile = 11; turn = 0; armed = false; arm = 0f
    }

    private fun next() {
        repeat(seats) {
            turn = (turn + 1) % seats
            if (lives[turn] > 0) return
        }
    }

    private fun take(n: Int) {
        val got = n.coerceAtMost(pile)
        pile -= got
        engine.sfx.click(); engine.haptics.light()
        if (pile <= 0) {
            lives[turn]--
            engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.3f)
            val left = sole(lives)
            if (left >= 0) crown(left, 1)
            else { pile = 11; next() }
        } else next()
    }

    override fun onStep(dt: Float) {
        if (!armed) return
        arm -= dt
        if (arm <= 0f) { armed = false; take(1) }
    }

    override fun onTapWorld(x: Float, y: Float) {
        val w = PartyUi.wedge(sc, x, y, seats)
        if (w != turn || lives[turn] <= 0) return
        if (!armed) { armed = true; arm = 0.34f; engine.sfx.blip(); return }
        armed = false
        take(2)
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        PartyUi.drawRim(c, s, seats, turn) { lives[it] <= 0 }
        val shown = pile.coerceAtMost(12)
        for (i in 0 until shown) {
            val col = i % 4
            val row = i / 4
            val x = s.cx + (col - 1.5f) * s.px(0.05f)
            val y = s.cy - s.px(0.04f) + row * s.px(0.05f)
            Draw.fillCircle(c, x, y, s.px(0.016f), Palette.amber)
        }
        Draw.textCentered(c, Loc.t(PartyUi.name(turn)), s.cx, s.h * 0.2f, s.px(0.04f), PartyUi.color(turn), Fonts.bodyBold)
        if (armed) Draw.textCentered(c, "2?", s.cx, s.cy + s.px(0.16f), s.px(0.04f), Palette.textDim, Fonts.mono)
    }

    companion object {
        fun meta() = GameMeta(
            id = "taketwo",
            title = "Take Two",
            tagline = "Leave the last stone",
            category = Category.PARTY,
            tier = Tier.MINI,
            accent = Palette.amber,
            icon = IconDrawer { c, cx, cy, size, color ->
                for (i in 0 until 3) Draw.fillCircle(c, cx + (i - 1) * size * 0.28f, cy, size * 0.12f, color)
            },
            create = { TakeTwoGame() }
        )
    }
}
