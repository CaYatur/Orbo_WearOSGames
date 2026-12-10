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
 * Mash Off — everyone taps their rim slice at once for a few seconds.
 * The highest count takes the round. A tie scores nobody. First to three wins.
 * Fingers stay on the edge, so the centre only has to show the clock.
 */
class MashOffGame : PartyGame(meta()) {

    private enum class Phase { COUNT, MASH, RESULT }

    private val taps = IntArray(4)
    private val points = IntArray(4)
    private var phase = Phase.COUNT
    private var left = 0.8f
    private var countNum = 3
    private var leader = -1
    private var tickT = 0f

    override val controlHint = "MASH YOUR SLICE"

    override fun onReset() {
        for (i in points.indices) points[i] = 0
        beginCount()
    }

    private fun beginCount() {
        for (i in taps.indices) taps[i] = 0
        phase = Phase.COUNT
        countNum = 3
        left = 0.7f
        leader = -1
    }

    override fun onStep(dt: Float) {
        if (tickT > 0f) tickT -= dt
        left -= dt
        if (left > 0f) return
        when (phase) {
            Phase.COUNT -> {
                countNum--
                if (countNum <= 0) {
                    phase = Phase.MASH
                    left = 3.4f
                    engine.sfx.blip()
                } else left = 0.7f
            }
            Phase.MASH -> judge()
            Phase.RESULT -> beginCount()
        }
    }

    private fun judge() {
        var best = 0
        for (i in 1 until seats) if (taps[i] > taps[best]) best = i
        val tie = (0 until seats).any { it != best && taps[it] == taps[best] }
        leader = if (tie) -1 else best
        if (!tie) {
            points[best]++
            engine.sfx.success(); engine.haptics.success()
            if (points[best] >= 3) { crown(best, points[best]); return }
        } else engine.sfx.blip()
        phase = Phase.RESULT
        left = 1.1f
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (phase != Phase.MASH) return
        val w = PartyUi.wedge(sc, x, y, seats)
        if (w < 0) return
        taps[w]++
        if (tickT <= 0f) {
            tickT = 0.09f
            engine.haptics.tick()
        }
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        PartyUi.drawRim(c, s, seats, leader) { false }
        val label = when (phase) {
            Phase.COUNT -> if (countNum > 0) "$countNum" else Loc.t("GO")
            Phase.MASH -> "${left.coerceAtLeast(0f).toInt() + 1}"
            Phase.RESULT -> if (leader < 0) Loc.t("DRAW") else PartyUi.name(leader)
        }
        val col = if (leader >= 0 && phase == Phase.RESULT) PartyUi.color(leader) else Palette.text
        Draw.textCentered(c, label, s.cx, s.cy - s.px(0.02f), s.px(0.09f), col, Fonts.display)
        if (phase != Phase.COUNT) {
            val gap = s.px(0.1f)
            val x0 = s.cx - gap * (seats - 1) / 2f
            for (i in 0 until seats) {
                Draw.textCentered(c, "${taps[i]}", x0 + i * gap, s.cy + s.px(0.08f), s.px(0.038f), PartyUi.color(i), Fonts.bodyBold)
            }
        }
        PartyUi.drawPoints(c, s, seats, points, s.cy + s.px(0.16f))
    }

    companion object {
        fun meta() = GameMeta(
            id = "mash_off",
            title = "Mash Off",
            tagline = "Tap fastest together",
            category = Category.PARTY,
            tier = Tier.MINI,
            accent = Palette.orange,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.fillCircle(c, cx - size * 0.16f, cy, size * 0.12f, color)
                Draw.fillCircle(c, cx + size * 0.16f, cy, size * 0.12f, Palette.pink)
                Draw.fillCircle(c, cx, cy - size * 0.18f, size * 0.12f, Palette.amber)
            },
            create = { MashOffGame() }
        )
    }
}
