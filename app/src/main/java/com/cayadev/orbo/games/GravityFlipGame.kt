package com.cayadev.orbo.games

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

/**
 * Gravity Flip — you stick to the ceiling or the floor. Tap to swap.
 * Blocks scroll in on one side only, so the other lane is the safe one.
 * You are safe while the swap is still in the air. One hit ends the run.
 */
class GravityFlipGame : ArcadeGame(meta()) {

    private class Block(var x: Float, val top: Boolean, val w: Float)

    private val blocks = ArrayList<Block>()
    private var onTop = false
    private var flip = 1f
    private var fromTop = false
    private var speed = 0f
    private var spawnIn = 0f
    private var acc = 0f
    private var gap = 0f

    override val controlHint = "TAP TO FLIP GRAVITY"

    override fun onReset() {
        blocks.clear(); onTop = false; flip = 1f; fromTop = false; acc = 0f
        speed = sc.px(0.55f); gap = sc.px(0.55f); spawnIn = 0.4f
    }

    private fun topY(s: ScreenInfo) = s.h * 0.32f
    private fun botY(s: ScreenInfo) = s.h * 0.70f

    private fun playerY(s: ScreenInfo): Float {
        val a = if (fromTop) topY(s) else botY(s)
        val b = if (onTop) topY(s) else botY(s)
        val t = EaseOut(flip)
        return a + (b - a) * t
    }

    private fun EaseOut(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return 1f - (1f - x) * (1f - x)
    }

    override fun onStep(dt: Float) {
        val d = (score / 800f).coerceIn(0f, 1f)
        speed = sc.px(Mathx.lerp(0.52f, 1.05f, d))
        gap = sc.px(Mathx.lerp(0.58f, 0.34f, d))
        if (flip < 1f) flip = (flip + dt / 0.12f).coerceAtMost(1f)
        for (b in blocks) b.x -= speed * dt
        blocks.removeAll { it.x + it.w < -sc.px(0.1f) }
        spawnIn -= dt
        if (spawnIn <= 0f) {
            val top = Mathx.chance(0.5f)
            val bw = sc.px(Mathx.rand(0.12f, 0.2f))
            blocks.add(Block(sc.w + bw, top, bw))
            spawnIn = (gap + bw) / speed
        }
        acc += speed * dt * 0.045f
        val n = acc.toInt()
        if (n > 0) { addScore(n); acc -= n }
        if (flip >= 1f) {
            val px = sc.w * 0.30f
            val py = playerY(sc)
            val pr = sc.px(0.04f)
            for (b in blocks) {
                if (b.top != onTop) continue
                if (px + pr > b.x && px - pr < b.x + b.w) {
                    val by = if (b.top) topY(sc) else botY(sc)
                    if (Mathx.dist(px, py, px, by) < pr + sc.px(0.05f)) {
                        engine.sfx.hit(); shake(sc.px(0.02f)); flash(Palette.red, 0.4f)
                        gameOver(); return
                    }
                }
            }
        }
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (flip < 1f) return
        fromTop = onTop
        onTop = !onTop
        flip = 0f
        engine.sfx.swoosh(); engine.haptics.light()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        Draw.roundRect(c, 0f, topY(s) - s.px(0.012f), s.w, s.px(0.01f), 0f, Palette.line)
        Draw.roundRect(c, 0f, botY(s) - s.px(0.004f), s.w, s.px(0.01f), 0f, Palette.line)
        for (b in blocks) {
            val y = if (b.top) topY(s) - s.px(0.07f) else botY(s) - s.px(0.02f)
            Draw.roundRect(c, b.x, y, b.w, s.px(0.09f), s.px(0.02f), Palette.alpha(Palette.orange, 0.9f))
        }
        val py = playerY(s)
        Draw.glow(c, s.w * 0.30f, py, s.px(0.08f), accent, 0.5f)
        Draw.fillCircle(c, s.w * 0.30f, py, s.px(0.04f), accent)
    }

    companion object {
        fun meta() = GameMeta(
            id = "gravity_flip",
            title = "Gravity Flip",
            tagline = "Swap ceiling and floor",
            category = Category.ARCADE,
            tier = Tier.BIG,
            accent = Palette.orange,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.fillCircle(c, cx, cy - size * 0.16f, size * 0.1f, color)
                Draw.roundRect(c, cx - size * 0.28f, cy - size * 0.34f, size * 0.16f, size * 0.2f, size * 0.04f, Palette.alpha(color, 0.8f))
                Draw.roundRect(c, cx + size * 0.08f, cy + size * 0.12f, size * 0.18f, size * 0.2f, size * 0.04f, color)
            },
            create = { GravityFlipGame() }
        )
    }
}
