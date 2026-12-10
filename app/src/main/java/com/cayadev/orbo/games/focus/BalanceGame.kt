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

/**
 * Balance — drag to tilt a dish. The ball rolls with the lean.
 * Touching the rim costs a life. Score builds while it stays inside.
 */
class BalanceGame : ArcadeGame(meta()) {

    private var bx = 0f
    private var by = 0f
    private var vx = 0f
    private var vy = 0f
    private var leanX = 0f
    private var leanY = 0f
    private var holding = false
    private var tx = 0f
    private var ty = 0f
    private var lives = 3
    private var cool = 0f
    private var bank = 0f

    override val controlHint = "DRAG TO TILT THE DISH"

    override fun onReset() {
        lives = 3; cool = 0f; bank = 0f
        bx = sc.cx; by = sc.cy; vx = 0f; vy = 0f
        leanX = 0f; leanY = 0f; holding = false
    }

    private fun dishR(s: ScreenInfo) = s.r * if (s.isRound) 0.46f else 0.36f
    private fun ballR() = sc.px(0.024f)

    override fun onPress(x: Float, y: Float) { holding = true; tx = x; ty = y }
    override fun onDrag(x: Float, y: Float) { holding = true; tx = x; ty = y }
    override fun onRelease(x: Float, y: Float) { holding = false }

    override fun onStep(dt: Float) {
        if (cool > 0f) cool -= dt
        val targetX = if (holding) ((tx - sc.cx) / sc.px(0.28f)).coerceIn(-1f, 1f) else 0f
        val targetY = if (holding) ((ty - sc.cy) / sc.px(0.28f)).coerceIn(-1f, 1f) else 0f
        leanX = Mathx.lerp(leanX, targetX, 0.18f)
        leanY = Mathx.lerp(leanY, targetY, 0.18f)
        vx += leanX * sc.px(2.6f) * dt
        vy += leanY * sc.px(2.6f) * dt
        val drag = (1f - 1.3f * dt).coerceAtLeast(0f)
        vx *= drag; vy *= drag
        bx += vx * dt; by += vy * dt
        val lim = dishR(sc) - ballR()
        val d = Mathx.dist(bx, by, sc.cx, sc.cy)
        if (d > lim) {
            val nx = (bx - sc.cx) / d
            val ny = (by - sc.cy) / d
            bx = sc.cx + nx * lim
            by = sc.cy + ny * lim
            val vn = vx * nx + vy * ny
            if (vn > 0f) { vx -= 1.8f * vn * nx; vy -= 1.8f * vn * ny }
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
        Draw.fillCircle(c, s.cx, s.cy, r, Palette.alpha(accent, 0.12f))
        Draw.strokeCircle(c, s.cx, s.cy, r, accent, s.px(0.01f))
        val mark = s.px(0.08f)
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
