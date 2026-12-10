package com.cayadev.orbo.games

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
import kotlin.math.abs

/**
 * Halo Catch — you ride a ring. Hold the left or right half to spin.
 * Gems fly out from the core; catch them as they cross the ring.
 * Red shards on the same path cost a life.
 */
class HaloCatchGame : ArcadeGame(meta()) {

    private class Orb(var ang: Float, var rad: Float, val bomb: Boolean, var vr: Float)

    private val orbs = ArrayList<Orb>()
    private var ang = -1.2f
    private var dir = 0f
    private var spin = 2.2f
    private var spawn = 0.6f
    private var lives = 3
    private var combo = 0

    override val controlHint = "HOLD THE RIM TO SPIN"

    override fun onReset() {
        orbs.clear(); ang = -1.2f; dir = 0f; lives = 3; combo = 0; spawn = 0.4f; spin = 2.3f
    }

    private fun orbitR() = sc.px(0.32f)

    private fun delta(a: Float, b: Float): Float {
        var d = (a - b) % Mathx.TAU
        val pi = Math.PI.toFloat()
        if (d > pi) d -= Mathx.TAU
        if (d < -pi) d += Mathx.TAU
        return d
    }

    override fun onStep(dt: Float) {
        val diff = (score / 500f).coerceIn(0f, 1f)
        spin = Mathx.lerp(2.2f, 3.4f, diff)
        ang = (ang + dir * spin * dt) % Mathx.TAU
        spawn -= dt
        if (spawn <= 0f && orbs.size < 5) {
            val bomb = Mathx.chance(0.18f + diff * 0.12f)
            val vr = sc.px(Mathx.lerp(0.20f, 0.38f, diff))
            orbs.add(Orb(Mathx.rand(0f, Mathx.TAU), sc.px(0.02f), bomb, vr))
            spawn = Mathx.lerp(0.85f, 0.38f, diff)
        }
        val ring = orbitR()
        val slop = sc.px(0.03f)
        val it = orbs.iterator()
        while (it.hasNext()) {
            val o = it.next()
            o.rad += o.vr * dt
            if (o.rad >= ring - slop && o.rad <= ring + slop && abs(delta(o.ang, ang)) < 0.36f) {
                it.remove()
                if (o.bomb) {
                    lives--; combo = 0
                    engine.sfx.hit(); engine.haptics.error(); flash(Palette.red, 0.3f)
                    if (lives <= 0) { gameOver(); return }
                } else {
                    combo++
                    addScore(10 + combo * 2)
                    engine.sfx.coin(); engine.haptics.light()
                }
            } else if (o.rad > ring + slop) {
                it.remove()
                if (!o.bomb) {
                    lives--; combo = 0
                    engine.sfx.fail(); engine.haptics.medium()
                    if (lives <= 0) { gameOver(); return }
                }
            }
        }
    }

    /** Centre touches do not spin, so the orbs stay visible under the finger. */
    private fun side(x: Float, y: Float): Float {
        if (Mathx.dist(x, y, sc.cx, sc.cy) < sc.px(0.22f)) return 0f
        return if (x < sc.cx) -1f else 1f
    }

    override fun onPress(x: Float, y: Float) { dir = side(x, y) }
    override fun onDrag(x: Float, y: Float) { dir = side(x, y) }
    override fun onRelease(x: Float, y: Float) { dir = 0f }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val ring = orbitR()
        Draw.strokeCircle(c, s.cx, s.cy, ring, Palette.line, s.px(0.008f))
        Draw.arc(c, s.cx, s.cy, ring + s.px(0.04f), 110f, 70f, Palette.alpha(accent, if (dir < 0f) 0.85f else 0.28f), s.px(0.012f))
        Draw.arc(c, s.cx, s.cy, ring + s.px(0.04f), -20f, 70f, Palette.alpha(accent, if (dir > 0f) 0.85f else 0.28f), s.px(0.012f))
        for (o in orbs) {
            val x = s.cx + Mathx.cosf(o.ang) * o.rad
            val y = s.cy + Mathx.sinf(o.ang) * o.rad
            val col = if (o.bomb) Palette.red else Palette.gold
            Draw.fillCircle(c, x, y, s.px(if (o.bomb) 0.028f else 0.022f), col)
        }
        val px = s.cx + Mathx.cosf(ang) * ring
        val py = s.cy + Mathx.sinf(ang) * ring
        Draw.glow(c, px, py, s.px(0.07f), accent, 0.55f)
        Draw.fillCircle(c, px, py, s.px(0.032f), accent)
        if (combo > 1) Draw.textCentered(c, "x$combo", s.cx, s.cy, s.px(0.05f), Palette.textDim, Fonts.bodyBold)
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
    }

    companion object {
        fun meta() = GameMeta(
            id = "halo_catch",
            title = "Halo Catch",
            tagline = "Spin into the gems",
            category = Category.ARCADE,
            tier = Tier.MINI,
            accent = Palette.gold,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.strokeCircle(c, cx, cy, size * 0.36f, color, size * 0.05f)
                Draw.fillCircle(c, cx, cy, size * 0.06f, Palette.gold)
                Draw.fillCircle(c, cx + size * 0.36f, cy, size * 0.08f, color)
            },
            create = { HaloCatchGame() }
        )
    }
}
