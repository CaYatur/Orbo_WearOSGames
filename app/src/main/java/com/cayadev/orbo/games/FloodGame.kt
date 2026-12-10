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
import java.util.ArrayDeque

/**
 * Flood — the top-left cell is your ink. Tap a colour and every cell connected
 * to that ink switches, swallowing neighbours of the new colour. Clear the board
 * before the move budget runs out. Boards grow from four colours of pressure.
 */
class FloodGame : ArcadeGame(meta()) {

    private val cols = intArrayOf(Palette.cyan, Palette.pink, Palette.amber, Palette.violet)
    private var n = 4
    private var colors = 3
    private var grid = IntArray(16)
    private var moves = 8
    private var left = 8
    private var level = 0
    private var lock = 0f

    override val controlHint = "TAP A COLOUR TO FLOOD"
    override val gameOverTitle = "NO MOVES"

    override fun onReset() { level = 0; deal() }

    private fun deal() {
        n = if (level == 0) 4 else 5
        colors = if (level < 2) 3 else 4
        grid = IntArray(n * n) { Mathx.rand(colors) }
        if (grid.all { it == grid[0] }) grid[n * n - 1] = (grid[0] + 1) % colors
        moves = when {
            level == 0 -> 8
            colors == 3 -> 11
            else -> 14
        }
        left = moves
        lock = 0f
    }

    private fun idx(x: Int, y: Int) = x + y * n

    private fun flood(color: Int) {
        if (lock > 0f) return
        if (color == grid[0]) return
        val src = grid[0]
        val q = ArrayDeque<Int>()
        val seen = BooleanArray(n * n)
        q.add(0); seen[0] = true
        while (q.isNotEmpty()) {
            val i = q.poll() ?: break
            grid[i] = color
            val x = i % n; val y = i / n
            fun push(nx: Int, ny: Int) {
                if (nx !in 0 until n || ny !in 0 until n) return
                val j = idx(nx, ny)
                if (!seen[j] && grid[j] == src) { seen[j] = true; q.add(j) }
            }
            push(x + 1, y); push(x - 1, y); push(x, y + 1); push(x, y - 1)
        }
        left--
        engine.sfx.click(); engine.haptics.light()
        if (grid.all { it == grid[0] }) {
            val bonus = 40 + left * 12
            addScore(bonus)
            engine.sfx.success(); engine.haptics.success(); flash(accent, 0.25f)
            level++; lock = 0.7f
        } else if (left <= 0) {
            engine.sfx.fail(); engine.haptics.error()
            gameOver()
        }
    }

    override fun onStep(dt: Float) {
        if (lock > 0f) { lock -= dt; if (lock <= 0f) deal() }
    }

    private fun board(s: ScreenInfo) = s.px(if (s.isRound) 0.58f else 0.7f)
    private fun origin(s: ScreenInfo): FloatArray {
        val b = board(s)
        return floatArrayOf(s.cx - b / 2f, s.h * 0.46f - b / 2f)
    }

    override fun onTapWorld(x: Float, y: Float) {
        val s = sc
        val gap = s.px(0.09f)
        val yb = s.h * 0.84f
        val x0 = s.cx - gap * (colors - 1) / 2f
        for (i in 0 until colors) {
            if (Mathx.dist(x, y, x0 + i * gap, yb) <= s.px(0.045f)) { flood(i); return }
        }
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val b = board(s)
        val o = origin(s)
        val cell = b / n
        for (y in 0 until n) for (x in 0 until n) {
            Draw.roundRect(c, o[0] + x * cell + 1f, o[1] + y * cell + 1f, cell - 2f, cell - 2f, cell * 0.18f, cols[grid[idx(x, y)]])
        }
        Draw.textCentered(c, "${Loc.t("MOVES")} $left", s.cx, s.h * 0.16f, s.px(0.04f), Palette.textDim, Fonts.mono)
        val gap = s.px(0.09f)
        val yb = s.h * 0.84f
        val x0 = s.cx - gap * (colors - 1) / 2f
        for (i in 0 until colors) {
            Draw.fillCircle(c, x0 + i * gap, yb, s.px(0.032f), cols[i])
            Draw.strokeCircle(c, x0 + i * gap, yb, s.px(0.032f), Palette.text, s.dp(1.2f))
        }
    }

    override fun drawScoreHud(c: Canvas, s: ScreenInfo) {
        Draw.textCentered(c, "$score", s.cx, s.h * 0.09f, s.px(0.06f), Palette.text, Fonts.display)
    }

    companion object {
        fun meta() = GameMeta(
            id = "flood",
            title = "Flood",
            tagline = "Swallow the board",
            category = Category.PUZZLE,
            tier = Tier.BIG,
            accent = Palette.cyan,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.roundRect(c, cx - size * 0.28f, cy - size * 0.28f, size * 0.26f, size * 0.26f, size * 0.04f, color)
                Draw.roundRect(c, cx + size * 0.02f, cy - size * 0.28f, size * 0.26f, size * 0.26f, size * 0.04f, Palette.pink)
                Draw.roundRect(c, cx - size * 0.28f, cy + size * 0.02f, size * 0.26f, size * 0.26f, size * 0.04f, Palette.amber)
                Draw.roundRect(c, cx + size * 0.02f, cy + size * 0.02f, size * 0.26f, size * 0.26f, size * 0.04f, Palette.violet)
            },
            create = { FloodGame() }
        )
    }
}
