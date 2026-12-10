package com.cayadev.orbo.games.focus

import android.graphics.Canvas
import com.cayadev.orbo.data.Category
import com.cayadev.orbo.data.GameMeta
import com.cayadev.orbo.data.IconDrawer
import com.cayadev.orbo.data.Tier
import com.cayadev.orbo.engine.Draw
import com.cayadev.orbo.engine.Mathx
import com.cayadev.orbo.engine.Palette
import com.cayadev.orbo.engine.ScreenInfo
import com.cayadev.orbo.game.ArcadeGame
import com.cayadev.orbo.games.drawLives
import kotlin.math.abs

/**
 * Steady — a moon drifts between two rings. Kicks shove it. Tap to nudge it
 * back toward the band. A nudge while it is already centred overshoots.
 */
class SteadyGame : ArcadeGame(meta()) {

    private var ang = 0f
    private var rad = 0f
    private var vr = 0f
    private var kick = 1.2f
    private var outT = 0f
    private var bank = 0f
    private var lives = 3
    private var inner = 1f
    private var outer = 1f

    override val controlHint = "TAP TO NUDGE INTO THE BAND"

    override fun onReset() {
        lives = 3; bank = 0f; outT = 0f; ang = 0f; vr = 0f; kick = 0.8f
        inner = sc.px(0.16f)
        outer = sc.px(0.28f)
        rad = (inner + outer) / 2f
    }

    private fun mid() = (inner + outer) / 2f

    override fun onStep(dt: Float) {
        val d = (score / 80f).coerceIn(0f, 1f)
        ang = (ang + Mathx.lerp(0.8f, 1.6f, d) * dt) % Mathx.TAU
        kick -= dt
        if (kick <= 0f) {
            vr += sc.px(Mathx.rand(-0.22f, 0.22f))
            kick = Mathx.lerp(1.7f, 0.85f, d)
        }
        vr += (mid() - rad) * 0.8f * dt
        rad += vr * dt
        vr *= (1f - 1.8f * dt).coerceAtLeast(0f)
        if (rad < sc.px(0.04f)) { rad = sc.px(0.04f); vr = abs(vr) * 0.4f }
        val far = outer + sc.px(0.08f)
        if (rad > far) { rad = far; vr = -abs(vr) * 0.4f }
        val inside = rad in inner..outer
        if (!inside) {
            outT += dt
            if (outT > 0.6f) {
                lives--; outT = 0f
                engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.25f)
                rad = mid(); vr = 0f
                if (lives <= 0) gameOver()
            }
        } else {
            outT = 0f
            bank += dt
            if (bank >= 0.35f) { bank -= 0.35f; addScore(1) }
        }
    }

    override fun onTapWorld(x: Float, y: Float) {
        val push = sc.px(0.24f)
        vr += if (rad < mid()) push else -push
        engine.sfx.click(); engine.haptics.tick()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val hot = outT > 0f
        val col = if (hot) Palette.red else accent
        Draw.strokeCircle(c, s.cx, s.cy, inner, Palette.alpha(col, 0.7f), s.px(0.008f))
        Draw.strokeCircle(c, s.cx, s.cy, outer, Palette.alpha(col, 0.7f), s.px(0.008f))
        val mx = s.cx + Mathx.cosf(ang) * rad
        val my = s.cy + Mathx.sinf(ang) * rad
        Draw.glow(c, mx, my, s.px(0.06f), Palette.text, 0.45f)
        Draw.fillCircle(c, mx, my, s.px(0.022f), Palette.text)
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
    }

    companion object {
        fun meta() = GameMeta(
            id = "steady",
            title = "Steady",
            tagline = "Nudge the moon into the band",
            category = Category.FOCUS,
            tier = Tier.MINI,
            accent = 0xFF8EB6FF.toInt(),
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.strokeCircle(c, cx, cy, size * 0.18f, Palette.alpha(color, 0.7f), size * 0.04f)
                Draw.strokeCircle(c, cx, cy, size * 0.32f, color, size * 0.04f)
                Draw.fillCircle(c, cx + size * 0.24f, cy, size * 0.07f, Palette.text)
            },
            create = { SteadyGame() }
        )
    }
}
