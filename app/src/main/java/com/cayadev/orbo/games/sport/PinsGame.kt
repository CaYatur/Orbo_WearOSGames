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

/**
 * Pins — drag to pick a line, release to roll. A shown drift pushes the ball
 * sideways. Knock pins down. A gutter or a clean miss costs a life.
 */
class PinsGame : ArcadeGame(meta()) {

    private val down = BooleanArray(10)
    private var bias = 0f
    private var aim = 0f
    private var bx = 0f
    private var by = 0f
    private var rolling = false
    private var dragging = false
    private var lives = 3
    private var rolls = 0
    private var scored = 0

    override val controlHint = "AIM FROM THE BOTTOM"

    override fun onReset() {
        lives = 3
        freshRack()
    }

    private fun freshRack() {
        for (i in down.indices) down[i] = false
        rolls = 0
        scored = 0
        bias = sc.px(Mathx.rand(-0.16f, 0.16f))
        aim = sc.cx
        bx = sc.cx
        by = laneBot()
        rolling = false
        dragging = false
    }

    private fun laneHalf() = sc.px(if (sc.isRound) 0.20f else 0.26f)
    private fun laneTop() = sc.h * 0.24f
    private fun laneBot() = sc.h * 0.76f
    private fun ballR() = sc.px(0.022f)

    private fun pinPos(i: Int): FloatArray {
        val row = when (i) { in 0..3 -> 0; in 4..6 -> 1; in 7..8 -> 2; else -> 3 }
        val indexInRow = when (row) { 0 -> i; 1 -> i - 4; 2 -> i - 7; else -> 0 }
        val count = 4 - row
        val span = laneHalf() * 1.35f
        val x = sc.cx + (indexInRow - (count - 1) / 2f) * (span / 3f)
        val y = laneTop() + (row + 0.8f) * (laneBot() - laneTop()) * 0.16f
        return floatArrayOf(x, y)
    }

    override fun onPress(x: Float, y: Float) {
        if (rolling || y < sc.h * 0.62f) return
        dragging = true
        aim = x.coerceIn(sc.cx - laneHalf(), sc.cx + laneHalf())
        bx = aim
    }

    override fun onDrag(x: Float, y: Float) {
        if (!dragging || rolling || y < sc.h * 0.62f) return
        aim = x.coerceIn(sc.cx - laneHalf(), sc.cx + laneHalf())
        bx = aim
    }

    override fun onRelease(x: Float, y: Float) {
        if (!dragging || rolling) return
        dragging = false
        rolling = true
        by = laneBot()
        engine.sfx.swoosh(); engine.haptics.light()
    }

    override fun onStep(dt: Float) {
        if (!rolling) return
        val prev = by
        bx += bias * dt
        by -= sc.px(0.62f) * dt
        val pr = sc.px(0.02f)
        val hit = pr + ballR()
        for (i in down.indices) {
            if (down[i]) continue
            val p = pinPos(i)
            if (prev >= p[1] && by <= p[1] && abs(bx - p[0]) <= hit) down[i] = true
        }
        val gutter = bx < sc.cx - laneHalf() || bx > sc.cx + laneHalf()
        if (gutter || by <= laneTop()) resolve(gutter)
    }

    private fun resolve(gutter: Boolean) {
        rolling = false
        rolls++
        val standing = down.count { !it }
        val got = (10 - standing) - scored
        scored = 10 - standing
        if (got > 0) {
            addScore(got * 6)
            engine.sfx.coin(); engine.haptics.light()
        }
        if (gutter || got == 0) {
            lives--
            engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.25f)
            if (lives <= 0) { gameOver(); return }
        }
        if (standing == 0) {
            addScore(24)
            engine.sfx.success()
            freshRack()
        } else if (rolls >= 3) freshRack()
        else {
            by = laneBot()
            bx = aim.coerceIn(sc.cx - laneHalf(), sc.cx + laneHalf())
        }
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val top = laneTop(); val bot = laneBot(); val half = laneHalf()
        Draw.roundRect(c, s.cx - half, top, half * 2f, bot - top, s.px(0.03f), Palette.alpha(Palette.amber, 0.14f))
        Draw.roundRectStroke(c, s.cx - half, top, half * 2f, bot - top, s.px(0.03f), Palette.alpha(Palette.amber, 0.55f), s.px(0.006f))
        Draw.line(c, s.cx - half, s.h * 0.64f, s.cx + half, s.h * 0.64f, Palette.alpha(accent, 0.4f), s.px(0.005f))
        val arrow = bias * 1.4f
        Draw.line(c, s.cx, top + s.px(0.03f), s.cx + arrow, top + s.px(0.03f), Palette.gold, s.px(0.008f))
        for (i in down.indices) {
            if (down[i]) continue
            val p = pinPos(i)
            Draw.fillCircle(c, p[0], p[1], s.px(0.016f), Palette.text)
        }
        if (by >= top) Draw.fillCircle(c, bx, by, ballR(), accent)
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
    }

    companion object {
        fun meta() = GameMeta(
            id = "pins",
            title = "Pins",
            tagline = "Read the drift, hit the rack",
            category = Category.SPORT,
            tier = Tier.MINI,
            accent = Palette.amber,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.fillCircle(c, cx, cy - size * 0.12f, size * 0.07f, Palette.text)
                Draw.fillCircle(c, cx - size * 0.12f, cy + size * 0.02f, size * 0.07f, Palette.text)
                Draw.fillCircle(c, cx + size * 0.12f, cy + size * 0.02f, size * 0.07f, Palette.text)
                Draw.fillCircle(c, cx, cy + size * 0.2f, size * 0.08f, color)
            },
            create = { PinsGame() }
        )
    }
}
