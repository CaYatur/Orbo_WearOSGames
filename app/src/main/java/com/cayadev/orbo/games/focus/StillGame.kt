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
 * Still — a gust shoves a dot around. Drag to pull it back into the ring.
 * Staying inside scores. Lingering outside costs a life.
 */
class StillGame : ArcadeGame(meta()) {

    private var x = 0f
    private var y = 0f
    private var vx = 0f
    private var vy = 0f
    private var windX = 0f
    private var windY = 0f
    private var windT = 2f
    private var outT = 0f
    private var bank = 0f
    private var lives = 3

    override val controlHint = "DRAG THE DOT INTO THE RING"

    override fun onReset() {
        lives = 3; bank = 0f; outT = 0f
        x = sc.cx; y = sc.cy; vx = 0f; vy = 0f
        nextWind()
    }

    private fun ringR() = sc.px(0.11f)

    private fun nextWind() {
        val d = (score / 80f).coerceIn(0f, 1f)
        val mag = sc.px(Mathx.lerp(0.18f, 0.42f, d))
        val a = Mathx.rand(0f, Mathx.TAU)
        windX = Mathx.cosf(a) * mag
        windY = Mathx.sinf(a) * mag
        windT = Mathx.lerp(2.6f, 1.5f, d)
    }

    override fun onDrag(x: Float, y: Float) {
        vx = Mathx.lerp(vx, (x - this.x) * 3.2f, 0.4f)
        vy = Mathx.lerp(vy, (y - this.y) * 3.2f, 0.4f)
    }

    override fun onStep(dt: Float) {
        windT -= dt
        if (windT <= 0f) nextWind()
        vx += windX * dt
        vy += windY * dt
        val drag = (1f - 0.7f * dt).coerceAtLeast(0f)
        vx *= drag; vy *= drag
        x += vx * dt; y += vy * dt
        val face = sc.r * 0.86f
        val d = Mathx.dist(x, y, sc.cx, sc.cy)
        if (d > face) {
            x = sc.cx + (x - sc.cx) / d * face
            y = sc.cy + (y - sc.cy) / d * face
        }
        if (d > ringR()) {
            outT += dt
            if (outT > 0.55f) {
                lives--; outT = 0f
                engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.25f)
                vx *= 0.2f; vy *= 0.2f
                if (lives <= 0) gameOver()
            }
        } else {
            outT = 0f
            bank += dt
            if (bank >= 0.35f) { bank -= 0.35f; addScore(1) }
        }
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val hot = outT > 0f
        Draw.strokeCircle(c, s.cx, s.cy, ringR(), if (hot) Palette.red else accent, s.px(0.01f))
        Draw.fillCircle(c, s.cx, s.cy, ringR(), Palette.alpha(if (hot) Palette.red else accent, 0.12f))
        val mag = kotlin.math.sqrt(windX * windX + windY * windY).coerceAtLeast(1f)
        val wx = s.cx + windX / mag * s.px(0.22f)
        val wy = s.cy - s.px(0.22f) + windY / mag * s.px(0.08f)
        Draw.line(c, s.cx, s.cy - s.px(0.22f), wx, wy, Palette.gold, s.px(0.006f))
        Draw.glow(c, x, y, s.px(0.05f), Palette.text, 0.45f)
        Draw.fillCircle(c, x, y, s.px(0.02f), Palette.text)
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
    }

    companion object {
        fun meta() = GameMeta(
            id = "still",
            title = "Still",
            tagline = "Hold the dot in the ring",
            category = Category.FOCUS,
            tier = Tier.MINI,
            accent = 0xFF8EB6FF.toInt(),
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.strokeCircle(c, cx, cy, size * 0.22f, color, size * 0.05f)
                Draw.fillCircle(c, cx + size * 0.16f, cy - size * 0.1f, size * 0.07f, Palette.text)
            },
            create = { StillGame() }
        )
    }
}
