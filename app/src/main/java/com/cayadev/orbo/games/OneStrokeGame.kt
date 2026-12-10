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
 * One Stroke — draw a path that visits every cell exactly once.
 * Tap a free neighbour of the head to extend. Tap the cell you just left to undo.
 * Grids grow from 3×3 up to 5×5. There is always a route; the puzzle is finding it.
 */
class OneStrokeGame : ArcadeGame(meta()) {

    private var cols = 3
    private var rows = 3
    private val path = ArrayList<Int>()
    private var level = 0
    private var lock = 0f

    override val controlHint = "VISIT EVERY CELL ONCE"

    override fun onReset() { level = 0; deal() }

    private fun deal() {
        when (level % 5) {
            0 -> { cols = 3; rows = 3 }
            1 -> { cols = 3; rows = 4 }
            2 -> { cols = 4; rows = 4 }
            3 -> { cols = 4; rows = 5 }
            else -> { cols = 5; rows = 5 }
        }
        path.clear(); path.add(0); lock = 0f
    }

    private fun cellCount() = cols * rows
    private fun xy(i: Int) = intArrayOf(i % cols, i / cols)

    private fun adjacent(a: Int, b: Int): Boolean {
        val pa = xy(a); val pb = xy(b)
        val dx = kotlin.math.abs(pa[0] - pb[0])
        val dy = kotlin.math.abs(pa[1] - pb[1])
        return dx + dy == 1
    }

    override fun onStep(dt: Float) {
        if (lock > 0f) { lock -= dt; if (lock <= 0f) deal() }
    }

    private fun board(s: ScreenInfo) = s.px(if (s.isRound) 0.62f else 0.74f)
    private fun cellSize(s: ScreenInfo) = board(s) / maxOf(cols, rows)
    private fun origin(s: ScreenInfo): FloatArray {
        val cs = cellSize(s)
        return floatArrayOf(s.cx - cols * cs / 2f, s.h * 0.52f - rows * cs / 2f)
    }

    private fun center(s: ScreenInfo, i: Int): FloatArray {
        val o = origin(s); val cs = cellSize(s)
        val p = xy(i)
        return floatArrayOf(o[0] + (p[0] + 0.5f) * cs, o[1] + (p[1] + 0.5f) * cs)
    }

    private fun hitCell(x: Float, y: Float): Int {
        val s = sc; val o = origin(s); val cs = cellSize(s)
        val gx = ((x - o[0]) / cs).toInt()
        val gy = ((y - o[1]) / cs).toInt()
        if (gx !in 0 until cols || gy !in 0 until rows) return -1
        return gx + gy * cols
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (lock > 0f) return
        val i = hitCell(x, y)
        if (i < 0) return
        val head = path.last()
        if (path.size > 1 && i == path[path.size - 2]) {
            path.removeAt(path.size - 1)
            engine.sfx.click(); return
        }
        if (i in path || !adjacent(head, i)) { engine.sfx.click(); return }
        path.add(i)
        engine.haptics.light(); engine.sfx.blip()
        if (path.size == cellCount()) {
            addScore(80 + level * 25)
            engine.sfx.success(); engine.haptics.success(); flash(accent, 0.3f)
            level++; lock = 0.65f
        }
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val cs = cellSize(s)
        val o = origin(s)
        for (i in 0 until cellCount()) {
            val p = xy(i)
            val inPath = i in path
            Draw.roundRect(
                c, o[0] + p[0] * cs + 2f, o[1] + p[1] * cs + 2f, cs - 4f, cs - 4f, cs * 0.16f,
                if (inPath) Palette.alpha(accent, 0.28f) else Palette.panel
            )
        }
        for (k in 0 until path.size - 1) {
            val a = center(s, path[k]); val b = center(s, path[k + 1])
            Draw.line(c, a[0], a[1], b[0], b[1], accent, s.px(0.012f))
        }
        val head = center(s, path.last())
        Draw.fillCircle(c, head[0], head[1], cs * 0.16f, accent)
        val start = center(s, path.first())
        Draw.strokeCircle(c, start[0], start[1], cs * 0.16f, Palette.gold, s.dp(2f))
        Draw.textCentered(c, "${path.size}/${cellCount()}", s.cx, s.h * 0.15f, s.px(0.04f), Palette.textDim, Fonts.mono)
        if (lock > 0f) Draw.textCentered(c, Loc.t("SOLVED"), s.cx, s.h * 0.84f, s.px(0.045f), Palette.gold, Fonts.bodyBold)
    }

    override fun drawScoreHud(c: Canvas, s: ScreenInfo) {
        Draw.textCentered(c, "$score", s.cx, s.h * 0.085f, s.px(0.055f), Palette.text, Fonts.display)
    }

    companion object {
        fun meta() = GameMeta(
            id = "one_stroke",
            title = "One Stroke",
            tagline = "Visit every cell",
            category = Category.PUZZLE,
            tier = Tier.BIG,
            accent = Palette.violet,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.line(c, cx - size * 0.22f, cy + size * 0.18f, cx - size * 0.22f, cy - size * 0.16f, color, size * 0.07f)
                Draw.line(c, cx - size * 0.22f, cy - size * 0.16f, cx + size * 0.2f, cy - size * 0.16f, color, size * 0.07f)
                Draw.line(c, cx + size * 0.2f, cy - size * 0.16f, cx + size * 0.2f, cy + size * 0.18f, color, size * 0.07f)
                Draw.fillCircle(c, cx + size * 0.2f, cy + size * 0.18f, size * 0.07f, color)
            },
            create = { OneStrokeGame() }
        )
    }
}
