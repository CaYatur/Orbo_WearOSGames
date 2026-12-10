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
 * Kayles — a row of pins. Tap one pin to knock it down, or tap the gap between
 * two standing neighbours to knock both. Take the last pin. The AI answers
 * with a perfect kayles move, so gaps you leave behind matter.
 */
class KaylesGame(private var vsFriend: Boolean = false) : ArcadeGame(meta()) {

    private var n = 5
    private var mask = 0
    private var turn = 1
    private var aiT = 0f
    private var ended = false
    private var endT = 0f
    private var playerWon = false
    private var level = 0
    private val memo = HashMap<Int, Boolean>()

    override val controlHint = "TAP ONE PIN OR A GAP"
    private var overTitle = "GAME OVER"
    override val gameOverTitle get() = overTitle
    override val readyHintVisible = false

    override fun onReset() { level = 0; memo.clear(); deal() }

    private fun deal() {
        n = (5 + level).coerceAtMost(8)
        mask = (1 shl n) - 1
        turn = 1; ended = false; endT = 0f; aiT = 0f; playerWon = false
    }

    private fun up(i: Int) = i in 0 until n && mask and (1 shl i) != 0

    private fun winning(m: Int): Boolean {
        memo[m]?.let { return it }
        if (m == 0) { memo[m] = false; return false }
        for (i in 0 until n) {
            val bit = 1 shl i
            if (m and bit == 0) continue
            if (!winning(m xor bit)) { memo[m] = true; return true }
            if (i + 1 < n && m and (1 shl (i + 1)) != 0) {
                if (!winning(m xor bit xor (1 shl (i + 1)))) { memo[m] = true; return true }
            }
        }
        memo[m] = false
        return false
    }

    private fun finish(win: Boolean) {
        ended = true; playerWon = win; endT = 0.85f
        if (win) {
            addScore(70 + n * 8)
            engine.sfx.success(); engine.haptics.success()
        } else {
            engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.25f)
        }
    }

    private fun knock(i: Int, both: Boolean, who: Int) {
        if (!up(i) || ended) return
        if (both && !up(i + 1)) return
        mask = mask xor (1 shl i)
        if (both) mask = mask xor (1 shl (i + 1))
        engine.sfx.click(); engine.haptics.light()
        if (mask == 0) {
            if (vsFriend) { overTitle = if (who == 1) "P1 WINS" else "P2 WINS"; finish(true) }
            else finish(who == 1)
        } else { turn = 3 - who; aiT = 0f }
    }

    private fun ai() {
        for (i in 0 until n) {
            if (!up(i)) continue
            if (!winning(mask xor (1 shl i))) { knock(i, false, 2); return }
            if (up(i + 1) && !winning(mask xor (1 shl i) xor (1 shl (i + 1)))) { knock(i, true, 2); return }
        }
        for (i in 0 until n) if (up(i)) { knock(i, false, 2); return }
    }

    override fun onStep(dt: Float) {
        if (ended) {
            endT -= dt
            if (endT <= 0f) {
                if (vsFriend) gameOver()
                else if (playerWon) { level++; memo.clear(); deal() } else gameOver()
            }
            return
        }
        if (!vsFriend && turn == 2) { aiT += dt; if (aiT > 0.4f) ai() }
    }

    private fun pinX(s: ScreenInfo, i: Int): Float {
        val span = s.px(if (s.isRound) 0.62f else 0.78f)
        return s.cx - span / 2f + span * (i + 0.5f) / n
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (ended || (!vsFriend && turn != 1)) return
        val who = if (vsFriend) turn else 1
        val s = sc
        val yPin = s.h * 0.55f
        if (y < yPin - s.px(0.16f) || y > yPin + s.px(0.12f)) return
        var best = -1
        var bestD = s.px(0.08f)
        for (i in 0 until n) {
            val d = kotlin.math.abs(x - pinX(s, i))
            if (up(i) && d < bestD) { best = i; bestD = d }
        }
        if (best >= 0) { knock(best, false, who); return }
        for (i in 0 until n - 1) {
            if (!up(i) || !up(i + 1)) continue
            val mid = (pinX(s, i) + pinX(s, i + 1)) / 2f
            if (kotlin.math.abs(x - mid) < s.px(0.045f)) { knock(i, true, who); return }
        }
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val yPin = s.h * 0.55f
        Draw.line(c, pinX(s, 0) - s.px(0.04f), yPin + s.px(0.06f), pinX(s, n - 1) + s.px(0.04f), yPin + s.px(0.06f), Palette.line, s.dp(2f))
        for (i in 0 until n) {
            if (!up(i)) continue
            val x = pinX(s, i)
            Draw.roundRectCentered(c, x, yPin - s.px(0.04f), s.px(0.03f), s.px(0.12f), s.px(0.015f), accent)
            Draw.fillCircle(c, x, yPin - s.px(0.1f), s.px(0.02f), accent)
        }
        val label = when {
            ended && vsFriend -> Loc.t(overTitle)
            ended && playerWon -> Loc.t("YOU WIN")
            ended -> Loc.t("AI WINS")
            vsFriend -> Loc.t(if (turn == 1) "P1" else "P2")
            turn == 2 -> Loc.t("AI…")
            else -> Loc.t("YOUR TURN")
        }
        Draw.textCenteredFit(c, label, s.cx, s.h * 0.78f, s.px(0.04f), s.px(0.7f), if (turn == 1) Palette.text else Palette.textDim, Fonts.mono)
    }

    override fun drawScoreHud(c: Canvas, s: ScreenInfo) {
        Draw.textCentered(c, "$score", s.cx, s.h * 0.14f, s.px(0.07f), Palette.text, Fonts.display)
    }

    override fun onDrawReadyExtra(c: Canvas, s: ScreenInfo) = VersusUi.draw(c, s, vsFriend, accent)
    override fun onDrawOverExtra(c: Canvas, s: ScreenInfo) = VersusUi.draw(c, s, vsFriend, accent)
    override fun onReadyTap(x: Float, y: Float): Boolean {
        val hit = VersusUi.hit(sc, x, y) ?: return false
        if (vsFriend != hit) { vsFriend = hit; engine.sfx.click(); engine.haptics.light() }
        return true
    }

    companion object {
        fun meta() = GameMeta(
            id = "kayles",
            title = "Kayles",
            tagline = "Knock one or two",
            category = Category.STRATEGY,
            tier = Tier.MINI,
            accent = Palette.lime,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.roundRectCentered(c, cx - size * 0.18f, cy, size * 0.08f, size * 0.36f, size * 0.03f, color)
                Draw.roundRectCentered(c, cx, cy, size * 0.08f, size * 0.36f, size * 0.03f, color)
                Draw.roundRectCentered(c, cx + size * 0.18f, cy, size * 0.08f, size * 0.36f, size * 0.03f, color)
            },
            create = { KaylesGame(false) },
            alsoIn = Category.PARTY,
            openFrom = { from -> KaylesGame(from == Category.PARTY) }
        )
    }
}
