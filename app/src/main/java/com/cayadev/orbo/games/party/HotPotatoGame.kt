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
import kotlin.math.abs

/**
 * Hot Potato — pass the watch. Tap to hand the bomb to the next player.
 * The fuse is hidden; the holder when it pops loses a life. Last one in wins.
 * A short lock stops an instant pass on the same tap.
 */
class HotPotatoGame : PartyGame(meta()) {

    private val lives = IntArray(4)
    private var turn = 0
    private var fuse = 2f
    private var hold = 0f
    private var pulse = 0f
    private var passes = 0

    override val controlHint = "TAP TO PASS THE BOMB"

    override fun onReset() {
        for (i in lives.indices) lives[i] = if (i < seats) 2 else 0
        turn = 0; passes = 0; pulse = 0f
        arm()
    }

    private fun arm() {
        fuse = Mathx.rand(1.15f, 3.6f)
        hold = 0f
    }

    private fun advance() {
        repeat(seats) {
            turn = (turn + 1) % seats
            if (lives[turn] > 0) return
        }
    }

    override fun onStep(dt: Float) {
        pulse += dt
        hold += dt
        fuse -= dt
        if (fuse > 0f) return
        lives[turn]--
        engine.sfx.hit(); engine.haptics.error(); flash(Palette.red, 0.45f); shake(sc.px(0.02f))
        val left = sole(lives)
        if (left >= 0) crown(left, passes.coerceAtLeast(1))
        else { advance(); arm() }
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (hold < 0.32f || lives[turn] <= 0) return
        passes++
        advance()
        arm()
        engine.sfx.swoosh(); engine.haptics.light()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val hot = fuse < 0.7f
        val wobble = if (hot) 1f + 0.08f * abs(Mathx.sinf(pulse * 28f)) else 1f + 0.03f * Mathx.sinf(pulse * 4f)
        val col = PartyUi.color(turn)
        val r = s.px(0.16f) * wobble
        Draw.glow(c, s.cx, s.cy, r * 2.2f, if (hot) Palette.red else col, if (hot) 0.7f else 0.35f)
        Draw.fillCircle(c, s.cx, s.cy, r, Palette.alpha(if (hot) Palette.red else col, 0.25f))
        Draw.strokeCircle(c, s.cx, s.cy, r, if (hot) Palette.red else col, s.px(0.014f))
        Draw.textCentered(c, PartyUi.name(turn), s.cx, s.cy - s.px(0.02f), s.px(0.07f), Palette.text, Fonts.display)
        Draw.textCentered(c, Loc.t("PASS"), s.cx, s.cy + s.px(0.06f), s.px(0.035f), Palette.textDim, Fonts.mono)
        val gap = s.px(0.14f)
        val x0 = s.cx - gap * (seats - 1) / 2f
        for (i in 0 until seats) {
            val x = x0 + i * gap
            val y = s.cy + s.px(0.28f)
            Draw.textCentered(c, PartyUi.name(i), x, y, s.px(0.03f), PartyUi.color(i), Fonts.bodyBold)
            for (h in 0 until 2) {
                val hx = x + (h - 0.5f) * s.px(0.035f)
                if (h < lives[i]) Draw.fillCircle(c, hx, y + s.px(0.045f), s.px(0.01f), Palette.red)
                else Draw.strokeCircle(c, hx, y + s.px(0.045f), s.px(0.01f), Palette.textFaint, s.dp(1.2f))
            }
        }
    }

    companion object {
        fun meta() = GameMeta(
            id = "hot_potato",
            title = "Hot Potato",
            tagline = "Pass it before it pops",
            category = Category.PARTY,
            tier = Tier.BIG,
            accent = 0xFFFF6BCB.toInt(),
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.fillCircle(c, cx, cy, size * 0.22f, color)
                Draw.line(c, cx, cy - size * 0.22f, cx + size * 0.12f, cy - size * 0.38f, Palette.amber, size * 0.06f)
            },
            create = { HotPotatoGame() },
            featured = true
        )
    }
}
