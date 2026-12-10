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
import com.cayadev.orbo.engine.Swipe
import com.cayadev.orbo.game.ArcadeGame

/**
 * Slash Guard — threats close in from the four edges. Swipe toward one to cut it
 * down. The closest threat on that spoke is the one that falls. Anything that
 * reaches the core costs a life.
 */
class SlashGuardGame : ArcadeGame(meta()) {

    private class Threat(val dir: Int, var dist: Float, var speed: Float)

    private val threats = ArrayList<Threat>()
    private var spawn = 0.7f
    private var lives = 3
    private var combo = 0
    private var slash = -1
    private var slashT = 0f

    override val controlHint = "SWIPE TOWARD A THREAT"

    override fun onReset() {
        threats.clear(); lives = 3; combo = 0; spawn = 0.5f; slash = -1
    }

    override fun onStep(dt: Float) {
        if (slashT > 0f) slashT -= dt
        val diff = (score / 600f).coerceIn(0f, 1f)
        spawn -= dt
        if (spawn <= 0f && threats.size < 4) {
            var dir = Mathx.rand(4)
            if (threats.any { it.dir == dir }) dir = (dir + 1 + Mathx.rand(3)) % 4
            threats.add(Threat(dir, 0f, Mathx.lerp(0.28f, 0.55f, diff)))
            spawn = Mathx.lerp(1.15f, 0.48f, diff)
        }
        val it = threats.iterator()
        while (it.hasNext()) {
            val t = it.next()
            t.dist += t.speed * dt
            if (t.dist >= 1f) {
                it.remove()
                lives--; combo = 0
                engine.sfx.hit(); engine.haptics.error(); flash(Palette.red, 0.3f); shake(sc.px(0.016f))
                if (lives <= 0) { gameOver(); return }
            }
        }
    }

    override fun onFlick(dir: Swipe, vx: Float, vy: Float) {
        val d = when (dir) {
            Swipe.UP -> 0
            Swipe.RIGHT -> 1
            Swipe.DOWN -> 2
            Swipe.LEFT -> 3
        }
        val hit = threats.filter { it.dir == d }.maxByOrNull { it.dist } ?: return
        threats.remove(hit)
        combo++
        val bonus = (hit.dist * 20f).toInt()
        addScore(12 + bonus + combo)
        slash = d; slashT = 0.12f
        engine.sfx.swoosh(); engine.haptics.light()
        val p = pos(sc, d, hit.dist)
        particles.burst(p[0], p[1], 10, accent, sc.px(0.4f), sc.px(0.016f), 0.35f)
    }

    private fun pos(s: ScreenInfo, dir: Int, dist: Float): FloatArray {
        val outer = s.px(0.40f)
        val inner = s.px(0.08f)
        val r = outer - (outer - inner) * dist.coerceIn(0f, 1f)
        val ang = when (dir) { 0 -> -Mathx.TAU / 4f; 1 -> 0f; 2 -> Mathx.TAU / 4f; else -> Mathx.TAU / 2f }
        return floatArrayOf(s.cx + Mathx.cosf(ang) * r, s.cy + Mathx.sinf(ang) * r)
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        Draw.fillCircle(c, s.cx, s.cy, s.px(0.045f), Palette.alpha(accent, 0.35f))
        Draw.strokeCircle(c, s.cx, s.cy, s.px(0.045f), accent, s.dp(2f))
        for (t in threats) {
            val p = pos(s, t.dir, t.dist)
            val col = Palette.lerp(Palette.amber, Palette.red, t.dist)
            Draw.glow(c, p[0], p[1], s.px(0.06f), col, 0.4f)
            Draw.fillCircle(c, p[0], p[1], s.px(0.03f), col)
        }
        if (slashT > 0f && slash >= 0) {
            val p = pos(s, slash, 0.15f)
            Draw.line(c, s.cx, s.cy, p[0], p[1], Palette.alpha(Palette.text, slashT / 0.12f), s.px(0.012f))
        }
        if (combo > 1) Draw.textCentered(c, "x$combo", s.cx, s.h * 0.84f, s.px(0.045f), accent, Fonts.bodyBold)
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
    }

    companion object {
        fun meta() = GameMeta(
            id = "slash_guard",
            title = "Slash Guard",
            tagline = "Cut what closes in",
            category = Category.ACTION,
            tier = Tier.BIG,
            accent = Palette.red,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.fillCircle(c, cx, cy, size * 0.08f, color)
                Draw.line(c, cx, cy, cx, cy - size * 0.36f, color, size * 0.06f)
                Draw.line(c, cx, cy, cx + size * 0.32f, cy, color, size * 0.06f)
                Draw.fillCircle(c, cx, cy - size * 0.36f, size * 0.07f, Palette.amber)
            },
            create = { SlashGuardGame() }
        )
    }
}
