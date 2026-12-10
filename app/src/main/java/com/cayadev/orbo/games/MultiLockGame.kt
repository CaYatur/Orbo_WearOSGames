package com.cayadev.orbo.games

import android.graphics.Canvas
import com.cayadev.orbo.data.Category
import com.cayadev.orbo.data.GameMeta
import com.cayadev.orbo.data.IconDrawer
import com.cayadev.orbo.data.Tier
import com.cayadev.orbo.engine.Draw
import com.cayadev.orbo.engine.Ease
import com.cayadev.orbo.engine.Fonts
import com.cayadev.orbo.engine.Mathx
import com.cayadev.orbo.engine.Palette
import com.cayadev.orbo.engine.ScreenInfo
import com.cayadev.orbo.game.ArcadeGame

/**
 * Multi Lock — several shrinking locks are live at once. Tap every safe lock before its
 * ring empties. Red traps punish a tap and simply expire if you leave them alone.
 */
class MultiLockGame : ArcadeGame(meta()) {

    private class Lock(
        var x: Float, var y: Float, var r: Float,
        var life: Float, var max: Float,
        var bomb: Boolean, var alive: Boolean, var pop: Float
    )

    private val locks = ArrayList<Lock>()
    private var goods = 0
    private var lives = 3
    private var combo = 0

    override val controlHint = "TAP EVERY LOCK · SKIP TRAPS"

    override fun onReset() { lives = 3; combo = 0; wave() }

    private fun wave() {
        locks.clear()
        val d = (score / 400f).coerceIn(0f, 1f)
        val n = 2 + (score / 180).coerceAtMost(2)
        goods = 0
        val life = Mathx.lerp(2.3f, 1.05f, d)
        repeat(12) {
            if (locks.size >= n) return@repeat
            val rad = sc.px(Mathx.lerp(0.09f, 0.07f, d))
            val a = Mathx.rand(0.3f, 5.9f)
            val dist = Mathx.rand(sc.px(0.02f), sc.r - rad - sc.px(0.06f))
            val x = sc.cx + Mathx.cosf(a) * dist
            val y = sc.cy + Mathx.sinf(a) * dist
            if (!sc.insideFace(x, y, rad) || y < sc.h * 0.24f) return@repeat
            if (locks.any { Mathx.dist(it.x, it.y, x, y) < rad * 2.6f }) return@repeat
            val bomb = goods > 0 && locks.none { it.bomb } && Mathx.chance(0.22f + d * 0.2f)
            if (!bomb) goods++
            locks.add(Lock(x, y, rad, life, life, bomb, true, 0f))
        }
        if (goods == 0) {
            locks.clear()
            locks.add(Lock(sc.cx, sc.cy + sc.px(0.06f), sc.px(0.09f), life, life, false, true, 0f))
            goods = 1
        }
    }

    override fun onStep(dt: Float) {
        var expired = false
        for (l in locks) {
            if (!l.alive) continue
            l.pop = (l.pop + dt * 6f).coerceAtMost(1f)
            l.life -= dt
            if (l.life <= 0f) {
                l.alive = false
                if (!l.bomb) expired = true
            }
        }
        if (expired) {
            lose()
            return
        }
        if (locks.none { it.alive && !it.bomb }) {
            combo++
            addScore(8)
            engine.sfx.success(); engine.haptics.light()
            wave()
        }
    }

    private fun lose() {
        lives--; combo = 0
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.28f); shake(sc.px(0.016f))
        if (lives <= 0) gameOver() else wave()
    }

    override fun onTapWorld(x: Float, y: Float) {
        val hit = locks.lastOrNull { it.alive && Mathx.dist(x, y, it.x, it.y) <= it.r * 1.25f } ?: return
        hit.alive = false
        if (hit.bomb) {
            particles.burst(hit.x, hit.y, 12, Palette.red, sc.px(0.45f), sc.px(0.02f), 0.4f)
            lose()
            return
        }
        goods--
        val bonus = (hit.life / hit.max * 20f).toInt()
        addScore(10 + bonus + combo)
        engine.sfx.blip(); engine.haptics.light()
        particles.burst(hit.x, hit.y, 12, accent, sc.px(0.5f), sc.px(0.018f), 0.4f)
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        for (l in locks) {
            if (!l.alive && l.pop <= 0f) continue
            if (!l.alive) continue
            val col = if (l.bomb) Palette.red else accent
            val pr = l.r * Ease.outBack(l.pop)
            Draw.glow(c, l.x, l.y, pr * 1.8f, col, 0.35f)
            Draw.fillCircle(c, l.x, l.y, pr, Palette.alpha(col, 0.2f))
            Draw.strokeCircle(c, l.x, l.y, pr, col, pr * 0.12f)
            val frac = (l.life / l.max).coerceIn(0f, 1f)
            Draw.arc(c, l.x, l.y, pr * 1.35f, -90f, 360f * frac, if (l.bomb) Palette.red else Palette.mint, pr * 0.1f)
            if (l.bomb) {
                val rr = pr * 0.32f
                Draw.line(c, l.x - rr, l.y - rr, l.x + rr, l.y + rr, Palette.bg, pr * 0.12f)
                Draw.line(c, l.x + rr, l.y - rr, l.x - rr, l.y + rr, Palette.bg, pr * 0.12f)
            }
        }
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
        if (combo > 1) Draw.textCentered(c, "x$combo", s.cx, s.h * 0.82f, s.px(0.045f), accent, Fonts.bodyBold)
    }

    companion object {
        fun meta() = GameMeta(
            id = "multi_lock",
            title = "Multi Lock",
            tagline = "Clear every lock",
            category = Category.REFLEX,
            tier = Tier.MINI,
            accent = Palette.cyan,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.strokeCircle(c, cx - size * 0.16f, cy - size * 0.08f, size * 0.2f, color, size * 0.06f)
                Draw.strokeCircle(c, cx + size * 0.18f, cy + size * 0.12f, size * 0.16f, Palette.mint, size * 0.06f)
                Draw.fillCircle(c, cx, cy + size * 0.22f, size * 0.07f, color)
            },
            create = { MultiLockGame() }
        )
    }
}
