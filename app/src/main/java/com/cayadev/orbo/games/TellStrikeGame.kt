package com.cayadev.orbo.games

import android.graphics.Canvas
import com.cayadev.orbo.data.Category
import com.cayadev.orbo.data.GameMeta
import com.cayadev.orbo.data.IconDrawer
import com.cayadev.orbo.data.Tier
import com.cayadev.orbo.engine.Draw
import com.cayadev.orbo.engine.Fonts
import com.cayadev.orbo.engine.Loc
import com.cayadev.orbo.engine.Mathx
import com.cayadev.orbo.engine.Palette
import com.cayadev.orbo.engine.ScreenInfo
import com.cayadev.orbo.game.ArcadeGame

/**
 * Tell Strike — each foe winds up in amber, then opens in green.
 * Tap during the green opening. A tap during the windup is too soon,
 * and letting the opening close is a hit on you.
 */
class TellStrikeGame : ArcadeGame(meta()) {

    private class Foe(var x: Float, var y: Float, var phase: Int, var left: Float, var wind: Float, var open: Float)

    private val foes = ArrayList<Foe>()
    private var spawn = 0.4f
    private var lives = 3
    private var combo = 0

    override val controlHint = "TAP THE GREEN OPENING"

    override fun onReset() { foes.clear(); lives = 3; combo = 0; spawn = 0.35f }

    private fun place(): Foe {
        val wind = Mathx.lerp(0.7f, 0.32f, (score / 500f).coerceIn(0f, 1f))
        val open = Mathx.lerp(0.55f, 0.22f, (score / 500f).coerceIn(0f, 1f))
        val f = Foe(sc.cx, sc.cy, 0, wind, wind, open)
        repeat(16) {
            val a = Mathx.rand(0.2f, 6f)
            val rad = sc.px(Mathx.rand(0.18f, 0.30f))
            val x = sc.cx + Mathx.cosf(a) * rad
            val y = sc.cy + Mathx.sinf(a) * rad
            if (sc.insideFace(x, y, sc.px(0.08f)) && y > sc.h * 0.26f &&
                foes.none { Mathx.dist(it.x, it.y, x, y) < sc.px(0.16f) }
            ) { f.x = x; f.y = y; return f }
        }
        f.x = sc.cx; f.y = sc.cy + sc.px(0.16f)
        return f
    }

    override fun onStep(dt: Float) {
        val cap = 1 + (score / 220).coerceAtMost(2)
        spawn -= dt
        if (spawn <= 0f && foes.size < cap) {
            foes.add(place())
            spawn = Mathx.lerp(0.9f, 0.38f, (score / 500f).coerceIn(0f, 1f))
        }
        val it = foes.iterator()
        while (it.hasNext()) {
            val f = it.next()
            f.left -= dt
            if (f.left > 0f) continue
            if (f.phase == 0) { f.phase = 1; f.left = f.open; engine.sfx.blip() }
            else {
                it.remove()
                lives--; combo = 0
                engine.sfx.hit(); engine.haptics.error(); flash(Palette.red, 0.28f)
                if (lives <= 0) { gameOver(); return }
            }
        }
    }

    override fun onTapWorld(x: Float, y: Float) {
        val f = foes.minByOrNull { Mathx.dist(x, y, it.x, it.y) } ?: return
        if (Mathx.dist(x, y, f.x, f.y) > sc.px(0.1f)) return
        if (f.phase == 1) {
            foes.remove(f)
            combo++
            addScore(14 + combo * 2)
            engine.sfx.coin(); engine.haptics.light()
            particles.burst(f.x, f.y, 12, Palette.mint, sc.px(0.4f), sc.px(0.016f), 0.35f)
        } else {
            lives--; combo = 0
            engine.sfx.fail(); engine.haptics.error(); flash(Palette.amber, 0.25f)
            if (lives <= 0) gameOver()
        }
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        for (f in foes) {
            val col = if (f.phase == 0) Palette.amber else Palette.mint
            val max = if (f.phase == 0) f.wind else f.open
            val frac = (f.left / max).coerceIn(0f, 1f)
            Draw.glow(c, f.x, f.y, s.px(0.09f), col, 0.45f)
            Draw.fillCircle(c, f.x, f.y, s.px(0.055f), Palette.alpha(col, 0.25f))
            Draw.strokeCircle(c, f.x, f.y, s.px(0.055f), col, s.dp(2.5f))
            Draw.arc(c, f.x, f.y, s.px(0.08f), -90f, 360f * frac, col, s.px(0.008f))
        }
        val hint = if (foes.any { it.phase == 1 }) Loc.t("TAP!") else Loc.t("WAIT")
        Draw.textCentered(c, hint, s.cx, s.h * 0.84f, s.px(0.04f), Palette.textDim, Fonts.mono)
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
        if (combo > 1) Draw.textCentered(c, "x$combo", s.cx, s.cy, s.px(0.05f), Palette.text, Fonts.bodyBold)
    }

    companion object {
        fun meta() = GameMeta(
            id = "tell_strike",
            title = "Tell Strike",
            tagline = "Hit the opening",
            category = Category.ACTION,
            tier = Tier.MINI,
            accent = Palette.amber,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.strokeCircle(c, cx, cy, size * 0.34f, Palette.amber, size * 0.06f)
                Draw.fillCircle(c, cx, cy, size * 0.14f, Palette.mint)
            },
            create = { TellStrikeGame() }
        )
    }
}
