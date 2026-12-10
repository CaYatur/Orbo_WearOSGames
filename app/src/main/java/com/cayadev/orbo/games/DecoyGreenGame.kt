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
 * Decoy Green — the face cycles through waits and fakes. Tap only when the disc
 * is truly green. A red GO, an amber TAP, or a jump during WAIT costs a life.
 * Real greens get shorter the longer you last.
 */
class DecoyGreenGame : ArcadeGame(meta()) {

    private enum class Sig { WAIT, FAKE, REAL }

    private var sig = Sig.WAIT
    private var left = 0.8f
    private var dur = 0.8f
    private var lives = 3
    private var combo = 0
    private var fakeWord = "GO"

    override val controlHint = "TAP ONLY REAL GREEN"

    override fun onReset() { lives = 3; combo = 0; roll(first = true) }

    private fun roll(first: Boolean = false) {
        val d = (score / 400f).coerceIn(0f, 1f)
        val roll = Mathx.rand(0f, 1f)
        sig = when {
            first -> Sig.WAIT
            roll < 0.34f -> Sig.REAL
            roll < 0.62f -> Sig.WAIT
            else -> Sig.FAKE
        }
        fakeWord = if (Mathx.chance(0.5f)) "GO" else "TAP!"
        dur = when (sig) {
            Sig.REAL -> Mathx.lerp(0.78f, 0.34f, d)
            Sig.FAKE -> Mathx.lerp(0.7f, 0.42f, d)
            Sig.WAIT -> Mathx.rand(0.35f, Mathx.lerp(0.9f, 0.5f, d))
        }
        left = dur
    }

    override fun onStep(dt: Float) {
        left -= dt
        if (left > 0f) return
        if (sig == Sig.REAL) miss() else roll()
    }

    private fun miss() {
        lives--; combo = 0
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.3f); shake(sc.px(0.012f))
        if (lives <= 0) gameOver() else roll()
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (sig == Sig.REAL) {
            combo++
            val bonus = (left / dur * 28f).toInt()
            addScore(10 + bonus + combo * 2)
            engine.sfx.coin(); engine.haptics.light()
            particles.burst(sc.cx, sc.cy, 16, Palette.mint, sc.px(0.55f), sc.px(0.02f), 0.4f)
            roll()
        } else miss()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val col = when (sig) {
            Sig.REAL -> Palette.mint
            Sig.FAKE -> Palette.red
            Sig.WAIT -> Palette.amber
        }
        val r = s.px(0.22f)
        Draw.glow(c, s.cx, s.cy, r * 1.8f, col, 0.4f)
        Draw.fillCircle(c, s.cx, s.cy, r, Palette.alpha(col, 0.25f))
        Draw.strokeCircle(c, s.cx, s.cy, r, col, s.px(0.016f))
        val word = when (sig) {
            Sig.REAL -> Loc.t("GO")
            Sig.FAKE -> Loc.t(fakeWord)
            Sig.WAIT -> Loc.t("WAIT")
        }
        Draw.textCentered(c, word, s.cx, s.cy, s.px(0.07f), if (sig == Sig.REAL) Palette.bg else Palette.text, Fonts.display)
        val frac = (left / dur).coerceIn(0f, 1f)
        Draw.arc(c, s.cx, s.cy, r * 1.28f, -90f, 360f * frac, col, s.px(0.01f))
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
        if (combo > 1) Draw.textCentered(c, "x$combo", s.cx, s.h * 0.84f, s.px(0.045f), Palette.mint, Fonts.bodyBold)
    }

    companion object {
        fun meta() = GameMeta(
            id = "decoy_green",
            title = "Decoy Green",
            tagline = "Trust only real green",
            category = Category.REFLEX,
            tier = Tier.MINI,
            accent = Palette.mint,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.fillCircle(c, cx, cy, size * 0.28f, Palette.mint)
                Draw.strokeCircle(c, cx + size * 0.22f, cy - size * 0.18f, size * 0.14f, Palette.red, size * 0.05f)
            },
            create = { DecoyGreenGame() }
        )
    }
}
