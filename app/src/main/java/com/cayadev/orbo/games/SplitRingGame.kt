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
import kotlin.math.abs

/**
 * Split Ring — two runners chase the same circle at different speeds.
 * Tap in the short moment their arcs overlap. A tap in open air costs a life,
 * and letting the overlap close does too.
 */
class SplitRingGame : ArcadeGame(meta()) {

    private var a1 = 0f
    private var a2 = 2f
    private var s1 = 1.3f
    private var s2 = 2.05f
    private var armed = false
    private var separated = true
    private var window = 0f
    private var windowMax = 0.4f
    private var thresh = 0.42f
    private var lives = 3
    private var combo = 0
    private var guard = 0f

    override val controlHint = "TAP WHEN THE ARCS MEET"

    override fun onReset() {
        lives = 3; combo = 0; a1 = 0.4f; a2 = 2.6f
        s1 = 1.25f; s2 = 1.95f; armed = false; separated = true
        tune()
    }

    private fun tune() {
        val d = (score / 500f).coerceIn(0f, 1f)
        s1 = Mathx.lerp(1.2f, 2.1f, d)
        s2 = s1 + Mathx.lerp(0.7f, 1.35f, d)
        thresh = Mathx.lerp(0.48f, 0.26f, d)
        windowMax = Mathx.lerp(0.42f, 0.22f, d)
    }

    private fun delta(): Float {
        var d = (a1 - a2) % Mathx.TAU
        val pi = Math.PI.toFloat()
        if (d > pi) d -= Mathx.TAU
        if (d < -pi) d += Mathx.TAU
        return d
    }

    override fun onStep(dt: Float) {
        if (guard > 0f) guard -= dt
        a1 = (a1 + s1 * dt) % Mathx.TAU
        a2 = (a2 + s2 * dt) % Mathx.TAU
        val near = abs(delta()) < thresh
        if (near && separated) {
            armed = true; separated = false; window = windowMax
        }
        if (!near && abs(delta()) > thresh * 2.1f) separated = true
        if (armed && !near) { armed = false; miss(); return }
        if (armed) {
            window -= dt
            if (window <= 0f) { armed = false; miss() }
        }
    }

    private fun miss() {
        if (guard > 0f) return
        guard = 0.18f
        lives--; combo = 0
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.25f); shake(sc.px(0.012f))
        if (lives <= 0) gameOver() else tune()
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (!armed || abs(delta()) >= thresh) { miss(); return }
        combo++
        val close = (window / windowMax).coerceIn(0f, 1f)
        addScore(14 + (close * 30f).toInt() + combo)
        armed = false
        engine.sfx.coin(); engine.haptics.light()
        val rad = sc.px(0.30f)
        val mid = a1
        particles.burst(sc.cx + Mathx.cosf(mid) * rad, sc.cy + Mathx.sinf(mid) * rad, 14, Palette.gold, sc.px(0.45f), sc.px(0.016f), 0.4f)
        tune()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val rad = s.px(0.30f)
        Draw.strokeCircle(c, s.cx, s.cy, rad, Palette.track, s.px(0.012f))
        fun dot(ang: Float, col: Int) {
            val x = s.cx + Mathx.cosf(ang) * rad
            val y = s.cy + Mathx.sinf(ang) * rad
            Draw.glow(c, x, y, s.px(0.06f), col, 0.6f)
            Draw.fillCircle(c, x, y, s.px(0.028f), col)
        }
        dot(a1, Palette.cyan)
        dot(a2, Palette.pink)
        if (armed) {
            val frac = (window / windowMax).coerceIn(0f, 1f)
            Draw.arc(c, s.cx, s.cy, rad * 1.18f, -90f, 360f * frac, Palette.gold, s.px(0.014f))
            Draw.textCentered(c, Loc.t("TAP!"), s.cx, s.cy, s.px(0.05f), Palette.gold, Fonts.display)
        }
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
        if (combo > 1) Draw.textCentered(c, "x$combo", s.cx, s.h * 0.84f, s.px(0.045f), accent, Fonts.bodyBold)
    }

    companion object {
        fun meta() = GameMeta(
            id = "split_ring",
            title = "Split Ring",
            tagline = "Tap the overlap",
            category = Category.REFLEX,
            tier = Tier.MINI,
            accent = Palette.pink,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.strokeCircle(c, cx, cy, size * 0.38f, Palette.alpha(color, 0.7f), size * 0.05f)
                Draw.fillCircle(c, cx + size * 0.26f, cy - size * 0.12f, size * 0.08f, Palette.cyan)
                Draw.fillCircle(c, cx + size * 0.18f, cy - size * 0.28f, size * 0.08f, color)
            },
            create = { SplitRingGame() }
        )
    }
}
