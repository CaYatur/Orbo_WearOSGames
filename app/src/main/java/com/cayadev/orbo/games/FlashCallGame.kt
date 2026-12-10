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
 * Flash Call — four pads blink in a short run. The banner says FIRST or LAST.
 * When the run ends, tap that pad before the timer goes. The call changes every round.
 */
class FlashCallGame : ArcadeGame(meta()) {

    private enum class Phase { SHOW, ANSWER }

    private val seq = IntArray(6)
    private var len = 3
    private var phase = Phase.SHOW
    private var shown = 0
    private var blink = -1
    private var stepT = 0f
    private var answerT = 0f
    private var answerMax = 1.3f
    private var wantFirst = true
    private var lives = 3
    private var combo = 0

    override val controlHint = "TAP FIRST OR LAST FLASH"

    override fun onReset() { lives = 3; combo = 0; round() }

    private fun round() {
        val d = (score / 450f).coerceIn(0f, 1f)
        len = 3 + (score / 90).coerceAtMost(3)
        wantFirst = Mathx.chance(0.5f)
        for (i in 0 until len) seq[i] = Mathx.rand(4)
        phase = Phase.SHOW
        shown = 0; blink = seq[0]; stepT = Mathx.lerp(0.42f, 0.24f, d)
        answerMax = Mathx.lerp(1.45f, 0.75f, d)
    }

    private fun pad(s: ScreenInfo, i: Int): FloatArray {
        val u = s.px(0.16f)
        val col = i % 2
        val row = i / 2
        return floatArrayOf(s.cx + (col - 0.5f) * u * 2.15f, s.h * 0.60f + (row - 0.5f) * u * 2.15f)
    }

    override fun onStep(dt: Float) {
        if (phase == Phase.SHOW) {
            stepT -= dt
            if (stepT <= 0f) {
                shown++
                if (shown >= len) {
                    phase = Phase.ANSWER; blink = -1; answerT = answerMax
                } else {
                    blink = seq[shown]
                    stepT = Mathx.lerp(0.42f, 0.24f, (score / 450f).coerceIn(0f, 1f))
                    engine.sfx.blip()
                }
            }
        } else {
            answerT -= dt
            if (answerT <= 0f) miss()
        }
    }

    private fun miss() {
        lives--; combo = 0
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.28f)
        if (lives <= 0) gameOver() else round()
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (phase != Phase.ANSWER) return
        val s = sc
        val hitR = s.px(0.09f)
        for (i in 0 until 4) {
            val p = pad(s, i)
            if (Mathx.dist(x, y, p[0], p[1]) <= hitR * 1.35f) {
                val want = if (wantFirst) seq[0] else seq[len - 1]
                if (i == want) {
                    combo++
                    addScore(12 + len * 4 + combo)
                    engine.sfx.coin(); engine.haptics.light()
                    particles.burst(p[0], p[1], 12, accent, s.px(0.4f), s.px(0.016f), 0.4f)
                    round()
                } else miss()
                return
            }
        }
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val word = Loc.t(if (wantFirst) "FIRST" else "LAST")
        Draw.textCentered(c, word, s.cx, s.h * 0.30f, s.px(0.07f), if (wantFirst) Palette.amber else Palette.cyan, Fonts.display)
        for (i in 0 until 4) {
            val p = pad(s, i)
            val on = blink == i
            val col = if (on) accent else Palette.panelHi
            if (on) Draw.glow(c, p[0], p[1], s.px(0.12f), accent, 0.55f)
            Draw.fillCircle(c, p[0], p[1], s.px(0.07f), col)
            Draw.strokeCircle(c, p[0], p[1], s.px(0.07f), Palette.alpha(accent, if (on) 1f else 0.35f), s.dp(2f))
        }
        if (phase == Phase.ANSWER) {
            val frac = (answerT / answerMax).coerceIn(0f, 1f)
            Draw.arc(c, s.cx, s.h * 0.60f, s.px(0.30f), -90f, 360f * frac, Palette.lerp(Palette.red, Palette.mint, frac), s.px(0.01f))
        }
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
    }

    companion object {
        fun meta() = GameMeta(
            id = "flash_call",
            title = "Flash Call",
            tagline = "First or last blink",
            category = Category.REFLEX,
            tier = Tier.MINI,
            accent = Palette.amber,
            icon = IconDrawer { c, cx, cy, size, color ->
                val u = size * 0.16f
                Draw.fillCircle(c, cx - u, cy - u, u * 0.7f, color)
                Draw.strokeCircle(c, cx + u, cy - u, u * 0.7f, color, size * 0.05f)
                Draw.strokeCircle(c, cx - u, cy + u, u * 0.7f, Palette.alpha(color, 0.6f), size * 0.04f)
                Draw.fillCircle(c, cx + u, cy + u, u * 0.45f, Palette.alpha(color, 0.8f))
            },
            create = { FlashCallGame() }
        )
    }
}
