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
import kotlin.math.abs

/**
 * Echo Beat — a short rhythm is tapped out for you. Play it back with the same gaps.
 * This is a memory of timing, not a scrolling note track. The pattern grows and the
 * timing window tightens.
 */
class EchoBeatGame : ArcadeGame(meta()) {

    private enum class Phase { SHOW, INPUT }

    private val gaps = ArrayList<Float>()
    private var beats = 3
    private var phase = Phase.SHOW
    private var clock = 0f
    private var nextBeat = 0
    private var pulse = 0f
    private var taps = 0
    private var since = 0f
    private var tol = 0.42f
    private var lives = 3
    private var showGap = 0.45f

    override val controlHint = "REPEAT THE RHYTHM"

    override fun onReset() { lives = 3; beats = 3; tol = 0.42f; pattern() }

    private fun pattern() {
        val d = (score / 500f).coerceIn(0f, 1f)
        beats = 3 + (score / 120).coerceAtMost(3)
        tol = Mathx.lerp(0.46f, 0.22f, d)
        gaps.clear()
        repeat(beats - 1) { gaps.add(Mathx.rand(Mathx.lerp(0.42f, 0.30f, d), Mathx.lerp(0.72f, 0.48f, d))) }
        phase = Phase.SHOW
        clock = 0f; nextBeat = 0; taps = 0; since = 0f; pulse = 0f
        showGap = 0.35f
    }

    private fun beatTime(i: Int): Float {
        var t = 0.25f
        for (k in 0 until i) t += gaps[k]
        return t
    }

    override fun onStep(dt: Float) {
        if (pulse > 0f) pulse -= dt * 3.2f
        if (phase == Phase.SHOW) {
            clock += dt
            if (nextBeat < beats && clock >= beatTime(nextBeat)) {
                pulse = 1f; nextBeat++; engine.sfx.blip()
            }
            if (nextBeat >= beats && clock > beatTime(beats - 1) + 0.45f) {
                phase = Phase.INPUT; taps = 0; since = 0f; pulse = 0f
            }
        } else {
            since += dt
            if (taps in 1 until beats) {
                val expect = gaps[taps - 1]
                if (since > expect * (1f + tol) + 0.16f) miss()
            }
        }
    }

    private fun miss() {
        lives--
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.3f)
        if (lives <= 0) gameOver() else pattern()
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (phase != Phase.INPUT) return
        if (taps > 0) {
            val expect = gaps[taps - 1]
            val err = abs(since - expect) / expect
            if (err > tol) { miss(); return }
        }
        taps++; since = 0f; pulse = 1f
        engine.sfx.blip(); engine.haptics.light()
        if (taps >= beats) {
            addScore(20 + beats * 8)
            engine.sfx.coin()
            particles.burst(sc.cx, sc.cy, 18, accent, sc.px(0.55f), sc.px(0.02f), 0.45f)
            pattern()
        }
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val label = if (phase == Phase.SHOW) Loc.t("WATCH") else Loc.t("TAP!")
        Draw.textCentered(c, label, s.cx, s.h * 0.30f, s.px(0.06f), if (phase == Phase.SHOW) Palette.amber else Palette.mint, Fonts.display)
        val rad = s.px(0.16f) * (1f + 0.18f * pulse.coerceAtLeast(0f))
        val col = if (pulse > 0.05f) accent else Palette.line
        Draw.glow(c, s.cx, s.cy + s.px(0.04f), rad * 2f, accent, 0.25f * pulse.coerceAtLeast(0f))
        Draw.strokeCircle(c, s.cx, s.cy + s.px(0.04f), rad, col, s.px(0.016f))
        Draw.fillCircle(c, s.cx, s.cy + s.px(0.04f), rad * 0.28f, col)
        val gap = s.px(0.055f)
        val y = s.h * 0.78f
        val x0 = s.cx - gap * (beats - 1) / 2f
        val done = if (phase == Phase.SHOW) nextBeat else taps
        for (i in 0 until beats) {
            val on = i < done
            if (on) Draw.fillCircle(c, x0 + i * gap, y, s.px(0.016f), accent)
            else Draw.strokeCircle(c, x0 + i * gap, y, s.px(0.014f), Palette.textFaint, s.dp(1.4f))
        }
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
    }

    companion object {
        fun meta() = GameMeta(
            id = "echo_beat",
            title = "Echo Beat",
            tagline = "Play the rhythm back",
            category = Category.REFLEX,
            tier = Tier.BIG,
            accent = Palette.violet,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.strokeCircle(c, cx, cy, size * 0.16f, color, size * 0.06f)
                Draw.strokeCircle(c, cx, cy, size * 0.30f, Palette.alpha(color, 0.7f), size * 0.045f)
                Draw.strokeCircle(c, cx, cy, size * 0.42f, Palette.alpha(color, 0.4f), size * 0.04f)
            },
            create = { EchoBeatGame() },
            featured = true
        )
    }
}
