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
 * Parity — call even or odd before the ring empties. Early rounds are a single
 * number. Later rounds are a sum, so you judge the total, not a memorised digit.
 */
class ParityGame : ArcadeGame(meta()) {

    private var text = "4"
    private var even = true
    private var timeLimit = 2.2f
    private var timeLeft = 2.2f
    private var lives = 3
    private var combo = 0

    override val controlHint = "EVEN OR ODD?"

    override fun onReset() { lives = 3; combo = 0; deal() }

    private fun deal() {
        val hard = score >= 80
        if (!hard) {
            val n = Mathx.rand(10)
            text = "$n"; even = n % 2 == 0
        } else {
            val a = Mathx.randRange(1, 9)
            val b = Mathx.randRange(1, 9)
            text = "$a+$b"; even = (a + b) % 2 == 0
        }
        val d = (score / 400f).coerceIn(0f, 1f)
        timeLimit = Mathx.lerp(2.4f, 1.05f, d)
        timeLeft = timeLimit
    }

    override fun onStep(dt: Float) {
        timeLeft -= dt
        if (timeLeft <= 0f) miss()
    }

    private fun miss() {
        lives--; combo = 0
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.25f)
        if (lives <= 0) gameOver() else deal()
    }

    private fun pick(wantEven: Boolean) {
        if (wantEven == even) {
            combo++
            addScore(10 + (timeLeft / timeLimit * 18f).toInt() + combo)
            engine.sfx.coin(); engine.haptics.light()
            deal()
        } else miss()
    }

    override fun onTapWorld(x: Float, y: Float) {
        val s = sc
        val yb = s.h * 0.74f
        if (Mathx.dist(x, y, s.cx - s.px(0.16f), yb) <= s.px(0.1f)) pick(true)
        else if (Mathx.dist(x, y, s.cx + s.px(0.16f), yb) <= s.px(0.1f)) pick(false)
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        Draw.textCenteredFit(c, text, s.cx, s.h * 0.42f, s.px(0.12f), s.px(0.6f), Palette.text, Fonts.display)
        val frac = (timeLeft / timeLimit).coerceIn(0f, 1f)
        Draw.arc(c, s.cx, s.h * 0.42f, s.px(0.2f), -90f, 360f * frac, Palette.lerp(Palette.red, accent, frac), s.px(0.01f))
        val yb = s.h * 0.74f
        Draw.fillCircle(c, s.cx - s.px(0.16f), yb, s.px(0.07f), Palette.alpha(Palette.mint, 0.9f))
        Draw.fillCircle(c, s.cx + s.px(0.16f), yb, s.px(0.07f), Palette.alpha(Palette.pink, 0.9f))
        Draw.textCenteredFit(c, Loc.t("EVEN"), s.cx - s.px(0.16f), yb, s.px(0.028f), s.px(0.12f), Palette.bg, Fonts.bodyBold)
        Draw.textCenteredFit(c, Loc.t("ODD"), s.cx + s.px(0.16f), yb, s.px(0.028f), s.px(0.12f), Palette.bg, Fonts.bodyBold)
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
        if (combo > 1) Draw.textCentered(c, "x$combo", s.cx, s.h * 0.86f, s.px(0.04f), accent, Fonts.bodyBold)
    }

    companion object {
        fun meta() = GameMeta(
            id = "parity",
            title = "Parity",
            tagline = "Even or odd, fast",
            category = Category.BRAIN,
            tier = Tier.MINI,
            accent = Palette.lime,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.textCentered(c, "2", cx - size * 0.16f, cy, size * 0.36f, color, Fonts.display)
                Draw.textCentered(c, "3", cx + size * 0.16f, cy, size * 0.36f, Palette.alpha(color, 0.65f), Fonts.display)
            },
            create = { ParityGame() }
        )
    }
}
