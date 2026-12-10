package com.cayadev.orbo.games.party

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

/**
 * Echo Duel — a shared colour sequence. Pass the watch: on your turn, repeat
 * it. A clean repeat adds one note for the next player. A miss costs a life
 * and the sequence starts over. Last player with a life wins.
 */
class EchoDuelGame : PartyGame(meta()) {

    private enum class Phase { SHOW, INPUT }

    private val lives = IntArray(4)
    private val seq = ArrayList<Int>()
    private val pads = intArrayOf(Palette.cyan, Palette.pink, Palette.amber, Palette.violet)
    private var turn = 0
    private var phase = Phase.SHOW
    private var cursor = 0
    private var stepT = 0f
    private var lit = -1
    private var gap = false
    private var inputLeft = 0f
    private var rounds = 0

    override val controlHint = "REPEAT THE COLOURS"

    override fun onReset() {
        for (i in lives.indices) lives[i] = if (i < seats) 2 else 0
        turn = 0; rounds = 0
        fresh()
    }

    private fun fresh() {
        seq.clear()
        seq.add(Mathx.rand(4))
        beginShow()
    }

    private fun beginShow() {
        phase = Phase.SHOW
        cursor = 0
        gap = false
        lit = seq[0]
        stepT = 0.36f
        engine.sfx.blip()
    }

    private fun beginInput() {
        phase = Phase.INPUT
        cursor = 0
        lit = -1
        gap = false
        inputLeft = 2.2f
    }

    private fun nextPlayer() {
        repeat(seats) {
            turn = (turn + 1) % seats
            if (lives[turn] > 0) return
        }
    }

    private fun miss() {
        if (phase != Phase.INPUT) return
        phase = Phase.SHOW
        lives[turn]--
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.3f)
        val left = sole(lives)
        if (left >= 0) crown(left, rounds.coerceAtLeast(1))
        else { nextPlayer(); fresh() }
    }

    override fun onStep(dt: Float) {
        if (phase == Phase.SHOW) {
            stepT -= dt
            if (stepT > 0f) return
            if (!gap) {
                gap = true; lit = -1; stepT = 0.16f
                return
            }
            gap = false
            cursor++
            if (cursor >= seq.size) beginInput()
            else { lit = seq[cursor]; stepT = 0.36f; engine.sfx.blip() }
        } else {
            inputLeft -= dt
            if (inputLeft <= 0f) miss()
        }
    }

    private fun padCenter(s: ScreenInfo, i: Int): FloatArray {
        val u = s.px(0.125f)
        val col = i % 2
        val row = i / 2
        return floatArrayOf(s.cx + (col - 0.5f) * u * 2.15f, s.cy + s.px(0.04f) + (row - 0.5f) * u * 2.15f)
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (phase != Phase.INPUT) return
        val s = sc
        for (i in 0 until 4) {
            val p = padCenter(s, i)
            if (Mathx.dist(x, y, p[0], p[1]) <= s.px(0.09f)) {
                if (i == seq[cursor]) {
                    cursor++
                    lit = i
                    engine.sfx.blip(); engine.haptics.light()
                    if (cursor >= seq.size) {
                        rounds++
                        seq.add(Mathx.rand(4))
                        nextPlayer()
                        beginShow()
                    } else inputLeft = 2.2f
                } else miss()
                return
            }
        }
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val col = PartyUi.color(turn)
        Draw.textCentered(c, PartyUi.name(turn), s.cx, s.h * 0.175f, s.px(0.048f), col, Fonts.display)
        val word = if (phase == Phase.SHOW) Loc.t("WATCH") else Loc.t("TAP!")
        Draw.textCentered(c, word, s.cx, s.h * 0.30f, s.px(0.028f), Palette.textDim, Fonts.mono)
        for (i in 0 until 4) {
            val p = padCenter(s, i)
            val on = lit == i
            if (on) Draw.glow(c, p[0], p[1], s.px(0.09f), pads[i], 0.6f)
            Draw.fillCircle(c, p[0], p[1], s.px(0.052f), if (on) pads[i] else Palette.alpha(pads[i], 0.35f))
        }
        val gapX = s.px(0.12f)
        val x0 = s.cx - gapX * (seats - 1) / 2f
        val y = s.h * 0.215f
        for (i in 0 until seats) {
            val x = x0 + i * gapX
            for (h in 0 until 2) {
                val hx = x + (h - 0.5f) * s.px(0.022f)
                if (h < lives[i]) Draw.fillCircle(c, hx, y + s.px(0.04f), s.px(0.008f), PartyUi.color(i))
                else Draw.strokeCircle(c, hx, y + s.px(0.04f), s.px(0.008f), Palette.textFaint, s.dp(1.2f))
            }
        }
    }

    companion object {
        fun meta() = GameMeta(
            id = "echo_duel",
            title = "Echo Duel",
            tagline = "Repeat, then pass",
            category = Category.PARTY,
            tier = Tier.MINI,
            accent = Palette.violet,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.fillCircle(c, cx - size * 0.14f, cy - size * 0.12f, size * 0.1f, Palette.cyan)
                Draw.fillCircle(c, cx + size * 0.14f, cy - size * 0.12f, size * 0.1f, Palette.pink)
                Draw.fillCircle(c, cx - size * 0.14f, cy + size * 0.14f, size * 0.1f, Palette.amber)
                Draw.fillCircle(c, cx + size * 0.14f, cy + size * 0.14f, size * 0.1f, color)
            },
            create = { EchoDuelGame() }
        )
    }
}
