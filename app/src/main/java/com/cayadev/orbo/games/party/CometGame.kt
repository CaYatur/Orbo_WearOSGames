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
 * Comet — a spark orbits inside the rim. Tap your wedge only while it is in
 * your slice. The spark stays visible; the finger stays on the rim.
 */
class CometGame : PartyGame(meta()) {

    private val lives = IntArray(4)
    private var turn = 0
    private var ang = 0f
    private var speed = 1.15f
    private var inside = false

    override val controlHint = "TAP YOUR ARC AS IT PASSES"

    override fun onReset() {
        for (i in lives.indices) lives[i] = if (i < seats) 2 else 0
        turn = 0; speed = 1.15f; inside = false
        ang = -Mathx.TAU / 4f - 0.5f
    }

    private fun inSlice(a: Float, seat: Int): Boolean {
        val slice = Mathx.TAU / seats
        val start = -Mathx.TAU / 4f + seat * slice
        var d = (a - start) % Mathx.TAU
        if (d < 0f) d += Mathx.TAU
        return d < slice
    }

    private fun next() {
        repeat(seats) {
            turn = (turn + 1) % seats
            if (lives[turn] > 0) return
        }
        inside = false
    }

    private fun miss() {
        if (lives[turn] <= 0) return
        lives[turn]--
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.25f)
        val left = sole(lives)
        if (left >= 0) crown(left, 1) else next()
    }

    override fun onStep(dt: Float) {
        val now = inSlice(ang, turn)
        if (inside && !now && lives[turn] > 0) miss()
        inside = inSlice(ang, turn)
        ang = (ang + speed * dt) % Mathx.TAU
    }

    override fun onTapWorld(x: Float, y: Float) {
        val w = PartyUi.wedge(sc, x, y, seats)
        if (w != turn || lives[turn] <= 0) return
        if (inSlice(ang, turn)) {
            inside = false
            speed = (speed + 0.12f).coerceAtMost(2.8f)
            engine.sfx.coin(); engine.haptics.light()
            next()
        } else miss()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        PartyUi.drawRim(c, s, seats, turn) { lives[it] <= 0 }
        val rad = s.px(0.24f)
        val x = s.cx + Mathx.cosf(ang) * rad
        val y = s.cy + Mathx.sinf(ang) * rad
        Draw.glow(c, x, y, s.px(0.05f), Palette.gold, 0.6f)
        Draw.fillCircle(c, x, y, s.px(0.02f), Palette.gold)
        Draw.textCentered(c, Loc.t(PartyUi.name(turn)), s.cx, s.cy, s.px(0.05f), PartyUi.color(turn), Fonts.display)
    }

    companion object {
        fun meta() = GameMeta(
            id = "comet",
            title = "Comet",
            tagline = "Tap as it crosses your arc",
            category = Category.PARTY,
            tier = Tier.MINI,
            accent = Palette.gold,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.strokeCircle(c, cx, cy, size * 0.32f, Palette.alpha(color, 0.6f), size * 0.05f)
                Draw.fillCircle(c, cx, cy - size * 0.32f, size * 0.1f, color)
            },
            create = { CometGame() }
        )
    }
}
