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
 * Volley — drag a paddle along the bottom and keep the ball up.
 * A pocket slides across the top. Drop the ball into it for a bonus.
 */
class VolleyGame : ArcadeGame(meta()) {

    private var bx = 0f
    private var by = 0f
    private var vx = 0f
    private var vy = 0f
    private var pad = 0f
    private var pocket = 0f
    private var pocketDir = 1f
    private var cool = 0f
    private var lives = 3
    private var combo = 0

    override val controlHint = "DRAG LOW TO MOVE THE PADDLE"

    override fun onReset() {
        lives = 3; combo = 0
        serve()
        pocket = sc.cx
        pocketDir = 1f
    }

    private fun serve() {
        bx = sc.cx
        by = sc.cy
        vx = sc.px(Mathx.rand(-0.25f, 0.25f))
        vy = sc.px(0.15f)
        pad = sc.cx
        cool = 0f
    }

    private fun padY() = sc.h * 0.74f
    private fun padW() = sc.px(0.22f)
    private fun ballR() = sc.px(0.022f)
    private fun leftLim(s: ScreenInfo) = s.cx - s.px(if (s.isRound) 0.30f else 0.38f)
    private fun rightLim(s: ScreenInfo) = s.cx + s.px(if (s.isRound) 0.30f else 0.38f)

    private fun aimPad(x: Float, y: Float) {
        if (y < sc.h * 0.62f) return
        pad = x.coerceIn(leftLim(sc), rightLim(sc))
    }

    override fun onPress(x: Float, y: Float) = aimPad(x, y)
    override fun onDrag(x: Float, y: Float) = aimPad(x, y)

    private fun miss() {
        lives--; combo = 0
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.25f)
        if (lives <= 0) gameOver() else serve()
    }

    override fun onStep(dt: Float) {
        if (cool > 0f) cool -= dt
        pocket += pocketDir * sc.px(0.18f) * dt
        if (pocket > rightLim(sc) - sc.px(0.04f)) pocketDir = -1f
        if (pocket < leftLim(sc) + sc.px(0.04f)) pocketDir = 1f
        vy += sc.px(1.35f) * dt
        bx += vx * dt
        by += vy * dt
        val r = ballR()
        if (bx < leftLim(sc) + r) { bx = leftLim(sc) + r; vx = abs(vx) }
        if (bx > rightLim(sc) - r) { bx = rightLim(sc) - r; vx = -abs(vx) }
        val top = sc.h * 0.24f
        if (by < top) {
            val pocketW = sc.px(0.12f)
            if (abs(bx - pocket) < pocketW && vy < 0f) {
                combo++
                addScore(18 + combo * 2)
                engine.sfx.success(); engine.haptics.success()
                particles.burst(bx, by, 14, Palette.gold, sc.px(0.4f), sc.px(0.016f), 0.35f)
                vy = sc.px(0.35f)
                vx += sc.px(Mathx.rand(-0.15f, 0.15f))
            } else {
                by = top; vy = abs(vy) * 0.85f
            }
        }
        val py = padY()
        if (cool <= 0f && vy > 0f && by + r >= py - sc.px(0.02f) && by < py + sc.px(0.04f) && abs(bx - pad) < padW() / 2f + r) {
            by = py - r
            vy = -sc.px(1.5f)
            vx += ((bx - pad) / (padW() / 2f)) * sc.px(0.45f)
            vx = vx.coerceIn(-sc.px(0.7f), sc.px(0.7f))
            cool = 0.12f
            combo++
            addScore(2 + combo)
            engine.sfx.blip(); engine.haptics.light()
        }
        if (by > py + sc.px(0.08f)) miss()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val pw = s.px(0.16f)
        Draw.roundRectCentered(c, pocket, s.h * 0.24f, pw, s.px(0.035f), s.px(0.012f), Palette.alpha(Palette.gold, 0.85f))
        Draw.line(c, leftLim(s), s.h * 0.64f, rightLim(s), s.h * 0.64f, Palette.alpha(accent, 0.35f), s.px(0.006f))
        Draw.roundRectCentered(c, pad, padY(), padW(), s.px(0.028f), s.px(0.012f), accent)
        Draw.glow(c, bx, by, ballR() * 2.4f, Palette.text, 0.35f)
        Draw.fillCircle(c, bx, by, ballR(), Palette.text)
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
    }

    companion object {
        fun meta() = GameMeta(
            id = "volley",
            title = "Volley",
            tagline = "Keep it up, aim the pocket",
            category = Category.SPORT,
            tier = Tier.MINI,
            accent = Palette.orange,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.roundRect(c, cx - size * 0.22f, cy + size * 0.12f, size * 0.44f, size * 0.08f, size * 0.03f, color)
                Draw.fillCircle(c, cx, cy - size * 0.08f, size * 0.1f, Palette.text)
            },
            create = { VolleyGame() }
        )
    }
}
