package com.cayadev.orbo.games.party

import android.graphics.Canvas
import com.cayadev.orbo.data.Category
import com.cayadev.orbo.data.GameMeta
import com.cayadev.orbo.data.IconDrawer
import com.cayadev.orbo.data.Tier
import com.cayadev.orbo.engine.Draw
import com.cayadev.orbo.engine.Mathx
import com.cayadev.orbo.engine.Palette
import com.cayadev.orbo.engine.ScreenInfo

/**
 * Tug — the puck sits in the open centre. Each player taps their own rim wedge
 * to yank it that way. First to pull it into their side three times wins.
 */
class TugGame : PartyGame(meta()) {

    private val points = IntArray(4)
    private val cool = FloatArray(4)
    private var px = 0f
    private var py = 0f
    private var vx = 0f
    private var vy = 0f
    private var lock = 0f

    override val controlHint = "TAP YOUR RIM TO PULL"

    override fun onReset() {
        points.fill(0); cool.fill(0f)
        px = sc.cx; py = sc.cy; vx = 0f; vy = 0f; lock = 0f
    }

    override fun onStep(dt: Float) {
        for (i in cool.indices) if (cool[i] > 0f) cool[i] -= dt
        if (lock > 0f) { lock -= dt; return }
        vx *= (1f - 0.9f * dt).coerceAtLeast(0f)
        vy *= (1f - 0.9f * dt).coerceAtLeast(0f)
        px += vx * dt; py += vy * dt
        val d = Mathx.dist(px, py, sc.cx, sc.cy)
        if (d < sc.px(0.22f)) return
        val who = PartyUi.wedge(sc, px, py, seats)
        if (who < 0) return
        points[who]++
        px = sc.cx; py = sc.cy; vx = 0f; vy = 0f; lock = 0.45f
        engine.sfx.coin(); engine.haptics.light()
        if (points[who] >= 3) crown(who, points[who])
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (lock > 0f) return
        val w = PartyUi.wedge(sc, x, y, seats)
        if (w < 0 || cool[w] > 0f) return
        cool[w] = 0.16f
        val slice = 360f / seats
        val mid = Math.toRadians((-90.0 + w * slice + slice / 2.0)).toFloat()
        val kick = sc.px(0.9f)
        vx += Mathx.cosf(mid) * kick
        vy += Mathx.sinf(mid) * kick
        engine.sfx.click(); engine.haptics.tick()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        PartyUi.drawRim(c, s, seats, -1) { false }
        Draw.strokeCircle(c, s.cx, s.cy, s.px(0.22f), Palette.alpha(Palette.text, 0.25f), s.px(0.006f))
        Draw.glow(c, px, py, s.px(0.06f), Palette.text, 0.4f)
        Draw.fillCircle(c, px, py, s.px(0.028f), Palette.text)
        PartyUi.drawPoints(c, s, seats, points, s.h * 0.16f)
    }

    companion object {
        fun meta() = GameMeta(
            id = "tug",
            title = "Tug",
            tagline = "Pull the puck to your side",
            category = Category.PARTY,
            tier = Tier.MINI,
            accent = 0xFFFF6BCB.toInt(),
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.fillCircle(c, cx, cy, size * 0.12f, Palette.text)
                Draw.line(c, cx, cy, cx, cy - size * 0.4f, color, size * 0.06f)
                Draw.line(c, cx, cy, cx + size * 0.36f, cy + size * 0.2f, color, size * 0.06f)
            },
            create = { TugGame() }
        )
    }
}
