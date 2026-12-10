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
 * Chomp — a rectangle of chocolate with poison in the bottom-left square.
 * Tap a square to eat it and everything up and to the right. Whoever eats the
 * poison loses. The AI plays the solved game, and every board is winnable.
 */
class ChompGame(private var vsFriend: Boolean = false) : ArcadeGame(meta()) {

    private var w = 3
    private var h = 3
    private var bits = 0
    private var turn = 1
    private var aiT = 0f
    private var ended = false
    private var endT = 0f
    private var playerWon = false
    private var level = 0
    private val memo = HashMap<Int, Boolean>()

    override val controlHint = "BITE AWAY FROM THE POISON"
    private var overTitle = "GAME OVER"
    override val gameOverTitle get() = overTitle
    override val readyHintVisible = false

    override fun onReset() { level = 0; memo.clear(); deal() }

    private fun deal() {
        w = 3 + (level % 2)
        h = 3 + ((level / 2) % 2)
        if (w * h > 12) { w = 4; h = 3 }
        bits = (1 shl (w * h)) - 1
        turn = 1; ended = false; endT = 0f; aiT = 0f; playerWon = false
    }

    private fun bit(x: Int, y: Int) = 1 shl (x + y * w)
    private fun alive(x: Int, y: Int) = bits and bit(x, y) != 0

    private fun bite(src: Int, x: Int, y: Int): Int {
        var s = src
        for (yy in y until h) for (xx in x until w) s = s and bit(xx, yy).inv()
        return s
    }

    private fun key(s: Int) = s xor (w shl 20) xor (h shl 16)

    /** True when the player to move can force a win. Poison-only is a loss. */
    private fun winning(s: Int): Boolean {
        val k = key(s)
        memo[k]?.let { return it }
        if (s == 0 || s == bit(0, 0)) {
            memo[k] = false; return false
        }
        for (y in 0 until h) for (x in 0 until w) {
            if (s and bit(x, y) == 0) continue
            if (x == 0 && y == 0) continue
            if (!winning(bite(s, x, y))) { memo[k] = true; return true }
        }
        memo[k] = false
        return false
    }

    private fun finish(win: Boolean) {
        ended = true; playerWon = win; endT = 0.9f
        if (win) {
            addScore(100 + level * 20)
            engine.sfx.success(); engine.haptics.success(); flash(accent, 0.25f)
        } else {
            engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.25f)
        }
    }

    private fun play(x: Int, y: Int, who: Int) {
        if (!alive(x, y) || ended) return
        if (x == 0 && y == 0) {
            if (vsFriend) overTitle = if (who == 1) "P2 WINS" else "P1 WINS"
            finish(if (vsFriend) true else who == 2)
            return
        }
        bits = bite(bits, x, y)
        engine.sfx.click(); engine.haptics.light()
        if (bits == 0) {
            if (vsFriend) overTitle = if (who == 1) "P1 WINS" else "P2 WINS"
            finish(if (vsFriend) true else who == 1)
            return
        }
        turn = 3 - who
        aiT = 0f
    }

    private fun ai() {
        var fx = 0; var fy = 0; var found = false
        for (y in 0 until h) for (x in 0 until w) {
            if (!alive(x, y) || (x == 0 && y == 0)) continue
            if (!winning(bite(bits, x, y))) { fx = x; fy = y; found = true }
        }
        if (!found) {
            for (y in 0 until h) for (x in 0 until w) {
                if (alive(x, y) && !(x == 0 && y == 0)) { fx = x; fy = y; found = true }
            }
        }
        if (!found) play(0, 0, 2) else play(fx, fy, 2)
    }

    override fun onStep(dt: Float) {
        if (ended) {
            endT -= dt
            if (endT <= 0f) {
                if (vsFriend) gameOver()
                else if (playerWon) { level++; deal() } else gameOver()
            }
            return
        }
        if (!vsFriend && turn == 2) { aiT += dt; if (aiT > 0.45f) ai() }
    }

    private fun cellGeom(s: ScreenInfo): FloatArray {
        val cs = s.px(if (s.isRound) 0.13f else 0.15f)
        val bw = cs * w; val bh = cs * h
        return floatArrayOf(s.cx - bw / 2f, s.h * 0.56f - bh / 2f, cs)
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (ended || (!vsFriend && turn != 1)) return
        val g = cellGeom(sc)
        val cx = ((x - g[0]) / g[2]).toInt()
        val cy = ((y - g[1]) / g[2]).toInt()
        if (cx !in 0 until w || cy !in 0 until h) return
        val row = h - 1 - cy
        play(cx, row, if (vsFriend) turn else 1)
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val g = cellGeom(s)
        for (yy in 0 until h) for (xx in 0 until w) {
            val row = h - 1 - yy
            if (!alive(xx, row)) continue
            val poison = xx == 0 && row == 0
            Draw.roundRect(
                c, g[0] + xx * g[2] + 2f, g[1] + yy * g[2] + 2f, g[2] - 4f, g[2] - 4f, g[2] * 0.16f,
                if (poison) Palette.red else Palette.alpha(Palette.amber, 0.9f)
            )
        }
        val label = when {
            ended && vsFriend -> Loc.t(overTitle)
            ended && playerWon -> Loc.t("YOU WIN")
            ended -> Loc.t("AI WINS")
            vsFriend -> Loc.t(if (turn == 1) "P1" else "P2")
            turn == 2 -> Loc.t("AI…")
            else -> Loc.t("YOUR TURN")
        }
        Draw.textCenteredFit(c, label, s.cx, s.h * 0.82f, s.px(0.04f), s.px(0.7f), if (turn == 1) accent else Palette.textDim, Fonts.mono)
    }

    override fun drawScoreHud(c: Canvas, s: ScreenInfo) {
        Draw.textCentered(c, "$score", s.cx, s.h * 0.12f, s.px(0.06f), Palette.text, Fonts.display)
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
            id = "chomp",
            title = "Chomp",
            tagline = "Leave the poison",
            category = Category.STRATEGY,
            tier = Tier.BIG,
            accent = Palette.amber,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.roundRect(c, cx - size * 0.3f, cy - size * 0.22f, size * 0.22f, size * 0.22f, size * 0.04f, Palette.red)
                Draw.roundRect(c, cx - size * 0.04f, cy - size * 0.22f, size * 0.22f, size * 0.22f, size * 0.04f, color)
                Draw.roundRect(c, cx - size * 0.3f, cy + size * 0.04f, size * 0.22f, size * 0.22f, size * 0.04f, color)
                Draw.roundRect(c, cx - size * 0.04f, cy + size * 0.04f, size * 0.22f, size * 0.22f, size * 0.04f, color)
            },
            create = { ChompGame(false) },
            alsoIn = Category.PARTY,
            openFrom = { from -> ChompGame(from == Category.PARTY) },
            featured = true
        )
    }
}
