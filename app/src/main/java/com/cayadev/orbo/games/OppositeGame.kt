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
import com.cayadev.orbo.engine.Swipe
import com.cayadev.orbo.game.ArcadeGame

/**
 * Opposite — an arrow is not always the answer. SAME means flick with the arrow.
 * REVERSE means flick the other way. The call flips often enough to break a habit.
 */
class OppositeGame : ArcadeGame(meta()) {

    private var arrow = Swipe.UP
    private var reversed = false
    private var timeLimit = 1.5f
    private var timeLeft = 1.5f
    private var lives = 3
    private var combo = 0
    private var enter = 0f

    override val controlHint = "FLICK SAME OR REVERSE"

    override fun onReset() { lives = 3; combo = 0; timeLimit = 1.55f; deal() }

    private fun deal() {
        arrow = Swipe.values()[Mathx.rand(4)]
        reversed = Mathx.chance(0.5f)
        val d = (score / 600f).coerceIn(0f, 1f)
        timeLimit = Mathx.lerp(1.55f, 0.62f, d)
        timeLeft = timeLimit
        enter = 0f
    }

    private fun oppose(d: Swipe) = when (d) {
        Swipe.LEFT -> Swipe.RIGHT
        Swipe.RIGHT -> Swipe.LEFT
        Swipe.UP -> Swipe.DOWN
        Swipe.DOWN -> Swipe.UP
    }

    override fun onStep(dt: Float) {
        enter = (enter + dt * 8f).coerceAtMost(1f)
        timeLeft -= dt
        if (timeLeft <= 0f) miss()
    }

    private fun miss() {
        lives--; combo = 0
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.28f); shake(sc.px(0.012f))
        if (lives <= 0) gameOver() else deal()
    }

    override fun onFlick(dir: Swipe, vx: Float, vy: Float) {
        val want = if (reversed) oppose(arrow) else arrow
        if (dir == want) {
            combo++
            val bonus = (timeLeft / timeLimit * 24f).toInt()
            addScore(10 + bonus + combo)
            engine.sfx.blip(); engine.haptics.light()
            deal()
        } else miss()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val word = Loc.t(if (reversed) "REVERSE" else "SAME")
        val col = if (reversed) Palette.orange else Palette.mint
        Draw.textCentered(c, word, s.cx, s.h * 0.30f, s.px(0.07f), col, Fonts.display)
        val len = s.px(0.16f) * (0.7f + 0.3f * enter)
        val x2 = when (arrow) { Swipe.LEFT -> -len; Swipe.RIGHT -> len; else -> 0f }
        val y2 = when (arrow) { Swipe.UP -> -len; Swipe.DOWN -> len; else -> 0f }
        Draw.line(c, s.cx, s.cy + s.px(0.04f), s.cx + x2, s.cy + s.px(0.04f) + y2, Palette.text, s.px(0.02f))
        Draw.fillCircle(c, s.cx + x2, s.cy + s.px(0.04f) + y2, s.px(0.028f), accent)
        val frac = (timeLeft / timeLimit).coerceIn(0f, 1f)
        Draw.arc(c, s.cx, s.cy + s.px(0.02f), s.px(0.34f), -90f, 360f * frac, Palette.lerp(Palette.red, col, frac), s.px(0.012f))
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
        if (combo > 1) Draw.textCentered(c, "x$combo", s.cx, s.h * 0.84f, s.px(0.045f), accent, Fonts.bodyBold)
    }

    companion object {
        fun meta() = GameMeta(
            id = "opposite",
            title = "Opposite",
            tagline = "Same or reverse",
            category = Category.REFLEX,
            tier = Tier.MINI,
            accent = Palette.orange,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.line(c, cx - size * 0.28f, cy, cx + size * 0.22f, cy, color, size * 0.08f)
                Draw.line(c, cx + size * 0.05f, cy - size * 0.16f, cx + size * 0.28f, cy, color, size * 0.08f)
                Draw.line(c, cx + size * 0.05f, cy + size * 0.16f, cx + size * 0.28f, cy, color, size * 0.08f)
            },
            create = { OppositeGame() }
        )
    }
}
