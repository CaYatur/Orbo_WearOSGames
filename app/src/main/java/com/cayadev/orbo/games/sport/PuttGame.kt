package com.cayadev.orbo.games.sport

import android.graphics.Canvas
import com.cayadev.orbo.data.Category
import com.cayadev.orbo.data.GameMeta
import com.cayadev.orbo.data.IconDrawer
import com.cayadev.orbo.data.Tier
import com.cayadev.orbo.engine.Draw
import com.cayadev.orbo.engine.Fonts
import com.cayadev.orbo.engine.Mathx
import com.cayadev.orbo.engine.Palette
import com.cayadev.orbo.engine.ScreenInfo
import com.cayadev.orbo.game.ArcadeGame
import com.cayadev.orbo.games.drawLives
import kotlin.math.sqrt

/**
 * Putt — a one-hole green on the watch face. Pull the ball back and release
 * to send it. The cup only keeps a ball that arrives slowly. Five strokes
 * without a sink costs a life.
 */
class PuttGame : ArcadeGame(meta()) {

    private var fieldR = 1f
    private var ballR = 1f
    private var holeR = 1f
    private var bx = 0f
    private var by = 0f
    private var vx = 0f
    private var vy = 0f
    private var hx = 0f
    private var hy = 0f
    private var aimX = 0f
    private var aimY = 0f
    private var startX = 0f
    private var startY = 0f
    private var dragging = false
    private var rolling = false
    private var sunk = false
    private var sinkT = 0f
    private var strokes = 0
    private var holes = 0
    private var lives = 3

    override val controlHint = "PULL FROM THE RIM"

    override fun onReset() {
        lives = 3; holes = 0
        place()
    }

    private fun place() {
        val s = sc
        fieldR = s.r * if (s.isRound) 0.56f else 0.42f
        ballR = s.px(0.026f)
        holeR = s.px(Mathx.lerp(0.055f, 0.038f, (holes / 8f).coerceIn(0f, 1f)))
        val ang = Mathx.rand(0f, Mathx.TAU)
        val rad = fieldR * Mathx.rand(0.12f, 0.55f)
        hx = s.cx + Mathx.cosf(ang) * rad
        hy = s.cy + Mathx.sinf(ang) * rad
        bx = s.cx + Mathx.cosf(ang + 2.4f) * fieldR * 0.62f
        by = s.cy + Mathx.sinf(ang + 2.4f) * fieldR * 0.62f
        vx = 0f; vy = 0f
        dragging = false; rolling = false; sunk = false; strokes = 0
    }

    private fun speed() = sqrt(vx * vx + vy * vy)

    /** Finger stays outside the green so the hole and the ball stay visible. */
    private fun onRim(x: Float, y: Float) = Mathx.dist(x, y, sc.cx, sc.cy) >= fieldR * 0.98f

    override fun onPress(x: Float, y: Float) {
        if (rolling || sunk || !onRim(x, y)) return
        dragging = true
        startX = x; startY = y; aimX = x; aimY = y
    }

    override fun onDrag(x: Float, y: Float) {
        if (!dragging || !onRim(x, y)) return
        aimX = x; aimY = y
    }

    override fun onRelease(x: Float, y: Float) {
        if (!dragging) return
        dragging = false
        if (onRim(x, y)) { aimX = x; aimY = y }
        val pull = Mathx.dist(aimX, aimY, startX, startY)
        val power = (pull / sc.px(0.20f)).coerceIn(0f, 1f)
        if (power < 0.12f) return
        val dx = bx - aimX
        val dy = by - aimY
        val d = sqrt(dx * dx + dy * dy)
        if (d < 1f) return
        val spd = sc.px(1.55f) * power
        vx = dx / d * spd
        vy = dy / d * spd
        strokes++
        rolling = true
        engine.sfx.swoosh(); engine.haptics.light()
    }

    private fun sink() {
        if (sunk) return
        sunk = true; rolling = false; sinkT = 0.5f
        vx = 0f; vy = 0f
        val bonus = (6 - strokes).coerceAtLeast(1) * 12
        addScore(28 + bonus)
        engine.sfx.success(); engine.haptics.success(); flash(accent, 0.2f)
        particles.burst(hx, hy, 16, Palette.gold, sc.px(0.4f), sc.px(0.016f), 0.4f)
    }

    private fun missHole() {
        rolling = false; vx = 0f; vy = 0f
        lives--
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.25f)
        if (lives <= 0) gameOver() else place()
    }

    override fun onStep(dt: Float) {
        if (sunk) {
            sinkT -= dt
            if (sinkT <= 0f) { holes++; place() }
            return
        }
        if (!rolling) return
        val steps = 3
        val sdt = dt / steps
        repeat(steps) {
            if (!rolling || sunk) return@repeat
            val drag = (1f - 2.1f * sdt).coerceAtLeast(0f)
            vx *= drag; vy *= drag
            bx += vx * sdt; by += vy * sdt
            val dx = bx - sc.cx
            val dy = by - sc.cy
            val d = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
            val lim = fieldR - ballR
            if (d > lim) {
                val nx = dx / d; val ny = dy / d
                bx = sc.cx + nx * lim; by = sc.cy + ny * lim
                val vn = vx * nx + vy * ny
                if (vn > 0f) { vx -= 1.65f * vn * nx; vy -= 1.65f * vn * ny }
            }
            val sp = speed()
            if (Mathx.dist(bx, by, hx, hy) < holeR && sp < sc.px(0.5f)) sink()
            else if (sp < sc.px(0.16f)) {
                rolling = false; vx = 0f; vy = 0f
                if (strokes >= 5) missHole()
            }
        }
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        Draw.fillCircle(c, s.cx, s.cy, fieldR, Palette.alpha(Palette.mint, 0.16f))
        Draw.strokeCircle(c, s.cx, s.cy, fieldR, Palette.alpha(Palette.mint, 0.7f), s.px(0.008f))
        Draw.fillCircle(c, hx, hy, holeR, Palette.bg)
        Draw.strokeCircle(c, hx, hy, holeR, Palette.gold, s.px(0.006f))
        Draw.line(c, hx, hy - holeR, hx, hy - holeR - s.px(0.06f), Palette.gold, s.px(0.006f))
        if (dragging) {
            val pull = Mathx.dist(aimX, aimY, startX, startY)
            val power = (pull / s.px(0.20f)).coerceIn(0f, 1f)
            val dx = bx - aimX
            val dy = by - aimY
            val d = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
            val len = s.px(0.04f) + power * s.px(0.16f)
            val lx = bx + dx / d * len
            val ly = by + dy / d * len
            Draw.line(c, bx, by, lx, ly, Palette.alpha(Palette.text, 0.7f), s.px(0.006f))
            Draw.fillCircle(c, lx, ly, s.px(0.012f), Palette.text)
        }
        if (!sunk) {
            Draw.glow(c, bx, by, ballR * 2.2f, Palette.text, 0.35f)
            Draw.fillCircle(c, bx, by, ballR, Palette.text)
        }
        Draw.textCentered(c, "$strokes", s.cx, s.cy + fieldR - s.px(0.04f), s.px(0.04f), Palette.textDim, Fonts.mono)
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
    }

    companion object {
        fun meta() = GameMeta(
            id = "putt",
            title = "Putt",
            tagline = "Sink it on the disc",
            category = Category.SPORT,
            tier = Tier.BIG,
            accent = Palette.mint,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.strokeCircle(c, cx, cy, size * 0.32f, color, size * 0.05f)
                Draw.fillCircle(c, cx + size * 0.08f, cy + size * 0.06f, size * 0.07f, Palette.text)
                Draw.fillCircle(c, cx - size * 0.1f, cy - size * 0.08f, size * 0.05f, Palette.gold)
            },
            create = { PuttGame() },
            featured = true
        )
    }
}
