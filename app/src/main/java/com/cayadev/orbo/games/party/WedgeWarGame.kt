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
 * Wedge War — everyone keeps a finger on their rim slice. The centre calls a
 * player; only that slice may tap. A wrong slice, or letting the call expire,
 * costs a life. Last player standing wins. Works for two, three or four.
 */
class WedgeWarGame : PartyGame(meta()) {

    private val lives = IntArray(4)
    private var target = 0
    private var timeLimit = 1.3f
    private var timeLeft = 1.3f
    private var calls = 0

    override val controlHint = "TAP ONLY YOUR LIT SLICE"

    override fun onReset() {
        for (i in lives.indices) lives[i] = if (i < seats) 3 else 0
        calls = 0
        call()
    }

    private fun call() {
        val pool = (0 until seats).filter { lives[it] > 0 }
        if (pool.isEmpty()) return
        target = pool[Mathx.rand(pool.size)]
        val d = (calls / 18f).coerceIn(0f, 1f)
        timeLimit = Mathx.lerp(1.35f, 0.62f, d)
        timeLeft = timeLimit
    }

    private fun hurt(i: Int) {
        if (i !in 0 until seats || lives[i] <= 0) return
        lives[i]--
        engine.sfx.fail(); engine.haptics.error(); flash(PartyUi.color(i), 0.3f)
        val left = sole(lives)
        if (left >= 0) crown(left, calls.coerceAtLeast(1)) else call()
    }

    override fun onStep(dt: Float) {
        timeLeft -= dt
        if (timeLeft <= 0f) hurt(target)
    }

    override fun onTapWorld(x: Float, y: Float) {
        val w = PartyUi.wedge(sc, x, y, seats)
        if (w < 0 || lives[w] <= 0) return
        if (w == target) {
            calls++
            engine.sfx.coin(); engine.haptics.light()
            particles.burst(x, y, 10, PartyUi.color(w), sc.px(0.35f), sc.px(0.014f), 0.35f)
            call()
        } else hurt(w)
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        PartyUi.drawRim(c, s, seats, target) { lives[it] <= 0 }
        val col = PartyUi.color(target)
        Draw.textCentered(c, PartyUi.name(target), s.cx, s.cy - s.px(0.02f), s.px(0.08f), col, Fonts.display)
        Draw.textCentered(c, Loc.t("TAP!"), s.cx, s.cy + s.px(0.05f), s.px(0.035f), Palette.textDim, Fonts.mono)
        val frac = (timeLeft / timeLimit).coerceIn(0f, 1f)
        Draw.arc(c, s.cx, s.cy, s.px(0.13f), -90f, 360f * frac, col, s.px(0.01f))
        drawLifeRow(c, s)
    }

    private fun drawLifeRow(c: Canvas, s: ScreenInfo) {
        val gap = s.px(0.09f)
        val x0 = s.cx - gap * (seats - 1) / 2f
        val y = s.cy + s.px(0.20f)
        for (i in 0 until seats) {
            val x = x0 + i * gap
            for (h in 0 until 3) {
                val hx = x + (h - 1) * s.px(0.018f)
                if (h < lives[i]) Draw.fillCircle(c, hx, y, s.px(0.007f), PartyUi.color(i))
                else Draw.strokeCircle(c, hx, y, s.px(0.007f), Palette.textFaint, s.dp(1f))
            }
        }
    }

    companion object {
        fun meta() = GameMeta(
            id = "wedge_war",
            title = "Wedge War",
            tagline = "Tap your own slice",
            category = Category.PARTY,
            tier = Tier.BIG,
            accent = Palette.cyan,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.arc(c, cx, cy, size * 0.34f, -90f, 170f, color, size * 0.1f)
                Draw.arc(c, cx, cy, size * 0.34f, 90f, 170f, Palette.pink, size * 0.1f)
            },
            create = { WedgeWarGame() }
        )
    }
}
