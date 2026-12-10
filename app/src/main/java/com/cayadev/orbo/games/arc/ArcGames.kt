package com.cayadev.orbo.games.arc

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
import kotlin.math.abs

/**
 * Round-face games. The thing you watch stays in the middle or on the ring.
 * Taps land on the bottom rim or anywhere that does not cover that mark.
 */
abstract class ArcGame(meta: GameMeta) : ArcadeGame(meta) {
    protected var lives = 3

    protected fun ramp() = (score / 12f).coerceIn(0f, 1f)

    final override fun onReset() {
        lives = 3
        onDeal()
    }

    protected abstract fun onDeal()

    protected fun hurt() {
        if (state != GState.PLAYING) return
        lives--
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.22f)
        if (lives <= 0) gameOver() else onDeal()
    }

    protected fun award(n: Int = 1) {
        if (state != GState.PLAYING) return
        addScore(n)
        engine.sfx.click(); engine.haptics.tick()
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        val gap = s.px(0.05f)
        val y = s.h * 0.22f
        val x0 = s.cx + s.px(0.16f)
        for (i in 0 until 3) {
            val x = x0 + i * gap
            if (i < lives) Draw.fillCircle(c, x, y, s.px(0.016f), Palette.red)
            else Draw.strokeCircle(c, x, y, s.px(0.014f), Palette.alpha(Palette.red, 0.35f), s.dp(1.4f))
        }
    }
}

private fun arcMeta(
    id: String, title: String, tagline: String, accent: Int, icon: IconDrawer, create: () -> ArcadeGame
) = GameMeta(id, title, tagline, Category.ARC, Tier.MINI, accent, icon, create)

/** A bob swings past the bottom of its arc. Tap the lower rim as it passes centre. */
class SwingGame : ArcGame(meta()) {
    private var phase = 0f
    private var inGate = false
    private var caught = false

    override val controlHint = "TAP THE BOTTOM AS IT PASSES"

    override fun onDeal() {
        phase = 0f
        inGate = false
        caught = false
    }

    private fun gateNow(): Float = Mathx.lerp(0.42f, 0.28f, ramp())

    private fun bobAngle(): Float = Mathx.sinf(phase) * Mathx.lerp(0.85f, 1.15f, ramp())

    override fun onStep(dt: Float) {
        phase += Mathx.lerp(1.5f, 2.6f, ramp()) * dt
        val inside = abs(bobAngle()) <= gateNow()
        if (inside && !inGate) { inGate = true; caught = false }
        if (!inside && inGate) {
            inGate = false
            if (!caught) hurt()
        }
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (y < sc.h * 0.62f) return
        if (inGate && !caught) {
            caught = true
            award()
        } else if (!inGate) hurt()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val pivotY = s.cy - s.px(0.16f)
        val len = s.px(0.2f)
        val a = bobAngle()
        val bx = s.cx + Mathx.sinf(a) * len
        val by = pivotY + Mathx.cosf(a) * len
        Draw.line(c, s.cx, pivotY, bx, by, Palette.alpha(Palette.text, 0.45f), s.px(0.008f))
        val glow = inGate && !caught
        Draw.strokeCircle(c, s.cx, pivotY + len, s.px(0.05f), if (glow) Palette.mint else Palette.alpha(accent, 0.7f), s.px(0.01f))
        Draw.fillCircle(c, bx, by, s.px(0.028f), Palette.text)
        Draw.roundRectCentered(c, s.cx, s.h * 0.78f, s.px(0.34f), s.px(0.045f), s.px(0.02f), Palette.alpha(accent, 0.35f))
    }

    companion object {
        fun meta() = arcMeta("swing", "Swing", "Catch the low point", 0xFFFF7A59.toInt(), IconDrawer { c, cx, cy, size, color ->
            Draw.line(c, cx, cy - size * 0.35f, cx, cy + size * 0.2f, color, size * 0.07f)
            Draw.fillCircle(c, cx, cy + size * 0.28f, size * 0.14f, color)
        }, { SwingGame() })
    }
}

/** A ball rides a ring. Tap when it sits in the gap. */
class LoopGame : ArcGame(meta()) {
    private var ball = 0f
    private var gap = 1.2f
    private var travel = 0f
    private var lock = 0f

    override val controlHint = "TAP THE CENTRE AS THE BALL MEETS THE GAP"

    override fun onDeal() {
        ball = 0f
        gap = Mathx.rand(0f, Mathx.TAU)
        travel = 0f
        lock = 0f
    }

    private fun gapWidth(): Float = Mathx.lerp(0.95f, 0.55f, ramp())

    private fun aligned(): Boolean {
        var d = ball - gap
        while (d > Math.PI) d -= Mathx.TAU
        while (d < -Math.PI) d += Mathx.TAU
        return abs(d) <= gapWidth() * 0.5f
    }

    override fun onStep(dt: Float) {
        if (lock > 0f) { lock -= dt; return }
        val speed = Mathx.lerp(1.1f, 2.2f, ramp())
        ball += speed * dt
        gap -= speed * 0.45f * dt
        travel += speed * dt
        if (ball > Mathx.TAU) ball -= Mathx.TAU
        if (ball < 0f) ball += Mathx.TAU
        if (gap > Mathx.TAU) gap -= Mathx.TAU
        if (gap < 0f) gap += Mathx.TAU
        if (travel >= Mathx.TAU) hurt()
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (lock > 0f) return
        val rad = sc.r * 0.58f
        if (Mathx.dist(x, y, sc.cx, sc.cy) > rad * 0.72f) return
        if (!aligned()) { hurt(); return }
        travel = 0f
        lock = 0.35f
        gap = ball + Mathx.rand(1.4f, 2.8f)
        award()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val rad = s.r * 0.58f
        val width = gapWidth()
        val start = Math.toDegrees((gap + width * 0.5f).toDouble()).toFloat()
        val sweep = Math.toDegrees((Mathx.TAU - width).toDouble()).toFloat()
        Draw.arc(c, s.cx, s.cy, rad, start, sweep, Palette.alpha(Palette.text, 0.35f), s.px(0.016f))
        val g0 = Math.toDegrees((gap - width * 0.5f).toDouble()).toFloat()
        Draw.arc(c, s.cx, s.cy, rad, g0, Math.toDegrees(width.toDouble()).toFloat(), if (aligned()) Palette.mint else accent, s.px(0.02f))
        val bx = s.cx + Mathx.cosf(ball) * rad
        val by = s.cy + Mathx.sinf(ball) * rad
        Draw.fillCircle(c, bx, by, s.px(0.03f), Palette.text)
    }

    companion object {
        fun meta() = arcMeta("loop", "Loop", "Drop through the gap", 0xFFFF7A59.toInt(), IconDrawer { c, cx, cy, size, color ->
            Draw.arc(c, cx, cy, size * 0.34f, 40f, 280f, color, size * 0.08f)
            Draw.fillCircle(c, cx + size * 0.34f, cy, size * 0.1f, Palette.text)
        }, { LoopGame() })
    }
}

/** A needle sweeps a target. Tap to throw. Closer to centre scores more. A miss off the board costs a life. */
class ThrowGame : ArcGame(meta()) {
    private var pos = 0.15f
    private var dir = 1f
    private var cool = 0f

    override val controlHint = "TAP THE BOTTOM TO THROW"

    override fun onDeal() {
        pos = Mathx.rand(0.05f, 0.3f)
        dir = 1f
        cool = 0f
    }

    override fun onStep(dt: Float) {
        if (cool > 0f) cool -= dt
        val speed = Mathx.lerp(0.45f, 1.35f, ramp())
        pos += dir * speed * dt
        if (pos > 1f) { pos = 1f; dir = -1f }
        if (pos < 0f) { pos = 0f; dir = 1f }
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (y < sc.h * 0.62f || cool > 0f) return
        val off = abs(pos - 0.5f)
        when {
            off <= 0.06f -> { award(5); cool = 0.28f }
            off <= 0.14f -> { award(2); cool = 0.28f }
            off <= 0.24f -> { award(1); cool = 0.28f }
            else -> hurt()
        }
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val rad = s.r * 0.42f
        Draw.strokeCircle(c, s.cx, s.cy, rad, Palette.alpha(accent, 0.35f), s.px(0.02f))
        Draw.strokeCircle(c, s.cx, s.cy, rad * 0.58f, Palette.alpha(accent, 0.55f), s.px(0.012f))
        Draw.fillCircle(c, s.cx, s.cy, rad * 0.22f, Palette.alpha(Palette.mint, 0.85f))
        val span = 2.3f
        val bull = Math.toDegrees((0.06f * span).toDouble()).toFloat()
        val board = Math.toDegrees((0.24f * span).toDouble()).toFloat()
        Draw.arc(c, s.cx, s.cy, rad, -90f - board, board * 2f, Palette.alpha(accent, 0.9f), s.px(0.018f))
        Draw.arc(c, s.cx, s.cy, rad, -90f - bull, bull * 2f, Palette.gold, s.px(0.028f))
        Draw.roundRectCentered(c, s.cx, s.h * 0.78f, s.px(0.34f), s.px(0.045f), s.px(0.02f), Palette.alpha(accent, if (cool > 0f) 0.15f else 0.4f))
        val ang = Mathx.lerp(-1.15f, 1.15f, pos) - Mathx.TAU / 4f
        val nx = s.cx + Mathx.cosf(ang) * rad
        val ny = s.cy + Mathx.sinf(ang) * rad
        Draw.line(c, s.cx, s.cy, nx, ny, Palette.text, s.px(0.01f))
        Draw.fillCircle(c, nx, ny, s.px(0.02f), Palette.gold)
    }

    companion object {
        fun meta() = arcMeta("throw", "Throw", "Throw for the centre", 0xFFFF7A59.toInt(), IconDrawer { c, cx, cy, size, color ->
            Draw.strokeCircle(c, cx, cy, size * 0.32f, color, size * 0.06f)
            Draw.fillCircle(c, cx, cy, size * 0.1f, Palette.mint)
            Draw.line(c, cx, cy, cx + size * 0.32f, cy - size * 0.08f, Palette.text, size * 0.05f)
        }, { ThrowGame() })
    }
}
