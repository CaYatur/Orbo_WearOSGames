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
 * Stop Duel — pass the watch. A marker sweeps a bar; tap to stop it.
 * After everyone has had a turn, the closest to the mark takes the round.
 * A near-tie scores nobody. First to three rounds wins.
 */
class StopDuelGame : PartyGame(meta()) {

    private val points = IntArray(4)
    private val err = FloatArray(4)
    private var step = 0
    private var pos = 0f
    private var dir = 1f
    private var speed = 0.85f
    private var mark = 0.5f
    private var wait = 0f
    private var stopped = false

    override val controlHint = "PASS · TAP TO STOP"

    override fun onReset() {
        for (i in points.indices) points[i] = 0
        step = 0; pos = 0f; dir = 1f; speed = 0.8f; stopped = false; wait = 0f
        mark = Mathx.rand(0.2f, 0.8f)
    }

    override fun onStep(dt: Float) {
        if (wait > 0f) {
            wait -= dt
            if (wait <= 0f) advance()
            return
        }
        pos += dir * speed * dt
        if (pos > 1f) { pos = 1f; dir = -1f }
        if (pos < 0f) { pos = 0f; dir = 1f }
    }

    private fun advance() {
        stopped = false
        step++
        if (step < seats) return
        step = 0
        var best = 0
        for (i in 1 until seats) if (err[i] < err[best]) best = i
        val tie = (0 until seats).any { it != best && abs(err[it] - err[best]) < 0.035f }
        if (!tie) {
            points[best]++
            engine.sfx.success(); engine.haptics.success()
            if (points[best] >= 3) { crown(best, points[best]); return }
        } else engine.sfx.blip()
        speed = (speed + 0.06f).coerceAtMost(1.8f)
        mark = Mathx.rand(0.18f, 0.82f)
        pos = 0f; dir = 1f
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (wait > 0f || stopped) return
        err[step] = abs(pos - mark)
        stopped = true
        wait = 0.4f
        engine.sfx.click(); engine.haptics.light()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val col = PartyUi.color(step)
        Draw.textCentered(c, PartyUi.name(step), s.cx, s.h * 0.34f, s.px(0.08f), col, Fonts.display)
        Draw.textCentered(c, if (stopped) Loc.t("STOP") else Loc.t("TAP!"), s.cx, s.h * 0.42f, s.px(0.035f), Palette.textDim, Fonts.mono)
        val w = s.px(if (s.isRound) 0.62f else 0.8f)
        val left = s.cx - w / 2f
        val y = s.h * 0.55f
        Draw.roundRect(c, left, y - s.px(0.02f), w, s.px(0.04f), s.px(0.02f), Palette.track)
        val zone = s.px(0.045f)
        Draw.roundRect(c, left + mark * w - zone / 2f, y - s.px(0.028f), zone, s.px(0.056f), s.px(0.01f), Palette.alpha(Palette.mint, 0.85f))
        val mx = left + pos * w
        Draw.fillCircle(c, mx, y, s.px(0.028f), col)
        PartyUi.drawPoints(c, s, seats, points, s.cy + s.px(0.18f))
    }

    companion object {
        fun meta() = GameMeta(
            id = "stop_duel",
            title = "Stop Duel",
            tagline = "Closest to the mark",
            category = Category.PARTY,
            tier = Tier.MINI,
            accent = Palette.mint,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.roundRect(c, cx - size * 0.32f, cy - size * 0.06f, size * 0.64f, size * 0.12f, size * 0.04f, Palette.alpha(color, 0.4f))
                Draw.fillCircle(c, cx + size * 0.12f, cy, size * 0.09f, color)
            },
            create = { StopDuelGame() }
        )
    }
}
