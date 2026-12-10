package com.cayadev.orbo.games.sport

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
import kotlin.math.sin

/**
 * Plunge — a diver swings on a rope. Tap to let go. The pool sits still,
 * so you have to leave the rope while you are over it.
 */
class PlungeGame : ArcadeGame(meta()) {

    private var phase = 0f
    private var speed = 1.35f
    private var dropping = false
    private var dx = 0f
    private var dy = 0f
    private var pool = 0f
    private var poolHalf = 1f
    private var lives = 3
    private var combo = 0
    private var lock = 0f

    override val controlHint = "TAP TO LEAVE THE ROPE"

    override fun onReset() {
        lives = 3; combo = 0; speed = 1.35f; dropping = false; lock = 0f; phase = 0f
        placePool()
    }

    private fun placePool() {
        val amp = sc.px(0.26f)
        pool = sc.cx + Mathx.rand(-amp * 0.8f, amp * 0.8f)
        poolHalf = sc.px(Mathx.lerp(0.07f, 0.042f, (score / 400f).coerceIn(0f, 1f)))
        dropping = false
        dy = swingY()
    }

    private fun swingX() = sc.cx + sin(phase) * sc.px(0.26f)
    private fun pivotY() = sc.h * 0.28f
    private fun swingY() = sc.h * 0.42f
    private fun waterY() = sc.h * 0.70f

    override fun onStep(dt: Float) {
        if (lock > 0f) { lock -= dt; return }
        val d = (score / 500f).coerceIn(0f, 1f)
        speed = Mathx.lerp(1.35f, 2.3f, d)
        if (!dropping) phase += speed * dt
        else {
            dy += sc.px(0.85f) * dt
            if (dy >= waterY()) {
                if (abs(dx - pool) <= poolHalf) {
                    combo++
                    addScore(14 + combo * 3)
                    engine.sfx.coin(); engine.haptics.light()
                    particles.burst(dx, waterY(), 12, Palette.cyan, sc.px(0.35f), sc.px(0.014f), 0.35f)
                    lock = 0.25f
                    placePool()
                } else miss()
            }
        }
    }

    private fun miss() {
        lives--; combo = 0
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.28f)
        lock = 0.3f
        if (lives <= 0) gameOver() else placePool()
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (dropping || lock > 0f) return
        dropping = true
        dx = swingX()
        dy = swingY()
        engine.sfx.swoosh(); engine.haptics.light()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val wy = waterY()
        val half = s.px(if (s.isRound) 0.58f else 0.76f)
        Draw.roundRect(c, s.cx - half / 2f, wy, half, s.px(0.045f), s.px(0.016f), Palette.alpha(Palette.cyan, 0.45f))
        Draw.roundRectCentered(c, pool, wy + s.px(0.01f), poolHalf * 2f, s.px(0.05f), s.px(0.012f), Palette.cyan)
        val px = if (dropping) dx else swingX()
        val py = if (dropping) dy else swingY()
        if (!dropping) Draw.line(c, s.cx, pivotY(), px, py, Palette.textDim, s.px(0.006f))
        Draw.fillCircle(c, px, py, s.px(0.022f), accent)
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
    }

    companion object {
        fun meta() = GameMeta(
            id = "plunge",
            title = "Plunge",
            tagline = "Drop into the pool",
            category = Category.SPORT,
            tier = Tier.MINI,
            accent = Palette.cyan,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.line(c, cx, cy - size * 0.28f, cx + size * 0.16f, cy, Palette.textDim, size * 0.04f)
                Draw.fillCircle(c, cx + size * 0.16f, cy, size * 0.08f, color)
                Draw.roundRect(c, cx - size * 0.22f, cy + size * 0.16f, size * 0.44f, size * 0.08f, size * 0.03f, Palette.cyan)
            },
            create = { PlungeGame() }
        )
    }
}
