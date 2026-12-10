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
import kotlin.math.sqrt

/**
 * Balance — the dish keeps tipping on its own. Hold the rim, outside the dish,
 * to add tilt. The ball stays in the centre where the finger cannot cover it.
 * Touching the rim with the ball costs a life.
 */
class BalanceGame : ArcadeGame(meta()) {

    private var bx = 0f
    private var by = 0f
    private var vx = 0f
    private var vy = 0f
    private var leanX = 0f
    private var leanY = 0f
    private var wobble = 0f
    private var holding = false
    private var tx = 0f
    private var ty = 0f
    private var lives = 3
    private var cool = 0f
    private var bank = 0f

    override val controlHint = "HOLD THE RIM TO TILT"

    override fun onReset() {
        lives = 3; cool = 0f; bank = 0f; wobble = 0f
        bx = sc.cx; by = sc.cy; vx = 0f; vy = 0f
        leanX = 0f; leanY = 0f; holding = false
    }

    private fun dishR(s: ScreenInfo) = s.r * if (s.isRound) 0.40f else 0.32f
    private fun ballR() = sc.px(0.024f)

    override fun onPress(x: Float, y: Float) { holding = true; tx = x; ty = y }
    override fun onDrag(x: Float, y: Float) { holding = true; tx = x; ty = y }
    override fun onRelease(x: Float, y: Float) { holding = false }

    override fun onStep(dt: Float) {
        if (cool > 0f) cool -= dt
        wobble += dt
        val hard = (score / 50f).coerceIn(0f, 1f)
        val amp = Mathx.lerp(0.38f, 0.72f, hard)
        var targetX = Mathx.sinf(wobble * 0.85f) * amp * 0.72f + Mathx.sinf(wobble * 1.7f) * amp * 0.28f
        var targetY = Mathx.cosf(wobble * 0.62f) * amp * 0.68f + Mathx.sinf(wobble * 1.25f) * amp * 0.22f
        if (holding) {
            val dx = tx - sc.cx
            val dy = ty - sc.cy
            val dist = sqrt(dx * dx + dy * dy)
            val dish = dishR(sc)
            if (dist > dish * 0.78f && dist > 1f) {
                targetX += dx / dist * 0.95f
                targetY += dy / dist * 0.95f
            }
        }
        targetX = targetX.coerceIn(-1f, 1f)
        targetY = targetY.coerceIn(-1f, 1f)
        leanX = Mathx.lerp(leanX, targetX, 0.16f)
        leanY = Mathx.lerp(leanY, targetY, 0.16f)
        vx += leanX * sc.px(2.15f) * dt
        vy += leanY * sc.px(2.15f) * dt
        val drag = (1f - 1.15f * dt).coerceAtLeast(0f)
        vx *= drag; vy *= drag
        bx += vx * dt; by += vy * dt
        val lim = dishR(sc) - ballR()
        val d = Mathx.dist(bx, by, sc.cx, sc.cy)
        if (d > lim && d > 1f) {
            val nx = (bx - sc.cx) / d
            val ny = (by - sc.cy) / d
            bx = sc.cx + nx * lim
            by = sc.cy + ny * lim
            val vn = vx * nx + vy * ny
            if (vn > 0f) { vx -= 1.6f * vn * nx; vy -= 1.6f * vn * ny }
            if (cool <= 0f) {
                cool = 0.7f
                lives--
                engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.25f)
                if (lives <= 0) gameOver()
            }
        } else {
            bank += dt
            if (bank >= 0.4f) { bank -= 0.4f; addScore(1) }
        }
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val r = dishR(s)
        Draw.strokeCircle(c, s.cx, s.cy, r * 1.28f, Palette.alpha(Palette.text, 0.28f), s.px(0.012f))
        if (holding) {
            val dx = tx - s.cx
            val dy = ty - s.cy
            val dist = sqrt(dx * dx + dy * dy)
            if (dist > r * 0.78f) {
                val ang = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat()
                Draw.arc(c, s.cx, s.cy, r * 1.28f, ang - 18f, 36f, accent, s.px(0.02f))
            }
        }
        Draw.fillCircle(c, s.cx, s.cy, r, Palette.alpha(accent, 0.12f))
        Draw.strokeCircle(c, s.cx, s.cy, r, accent, s.px(0.01f))
        val mark = s.px(0.07f)
        Draw.line(c, s.cx - leanX * mark, s.cy - leanY * mark, s.cx + leanX * mark * 2f, s.cy + leanY * mark * 2f, Palette.alpha(Palette.text, 0.35f), s.px(0.006f))
        Draw.glow(c, bx, by, ballR() * 2.2f, Palette.text, 0.4f)
        Draw.fillCircle(c, bx, by, ballR(), Palette.text)
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
    }

    companion object {
        fun meta() = GameMeta(
            id = "balance",
            title = "Balance",
            tagline = "Tilt the dish, keep the ball",
            category = Category.FOCUS,
            tier = Tier.BIG,
            accent = 0xFF8EB6FF.toInt(),
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.strokeCircle(c, cx, cy, size * 0.32f, color, size * 0.06f)
                Draw.fillCircle(c, cx + size * 0.08f, cy - size * 0.06f, size * 0.08f, Palette.text)
            },
            create = { BalanceGame() },
            featured = true
        )
    }
}
