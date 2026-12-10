package com.cayadev.orbo.games.party

import android.graphics.Canvas
import com.cayadev.orbo.engine.Draw
import com.cayadev.orbo.engine.Fonts
import com.cayadev.orbo.engine.Loc
import com.cayadev.orbo.engine.Mathx
import com.cayadev.orbo.engine.Palette
import com.cayadev.orbo.engine.ScreenInfo
import com.cayadev.orbo.game.ArcadeGame
import kotlin.math.atan2
import kotlin.math.sqrt

/** Shared colours, seat picker and rim wedges for local 2–4 player games. */
object PartyUi {
    val colors = intArrayOf(Palette.cyan, Palette.pink, Palette.amber, Palette.mint)

    fun name(i: Int) = "P${i + 1}"
    fun winLine(i: Int) = "${name(i)} WINS"
    fun color(i: Int) = colors[i.coerceIn(0, colors.lastIndex)]

    /** Low enough to clear the play / retry pill, high enough to stay on a round face. */
    const val PICKER_Y = 0.825f

    fun drawPicker(c: Canvas, s: ScreenInfo, seats: Int, accent: Int) {
        for (n in 2..4) {
            val p = pickerCenter(s, n)
            val on = n == seats
            if (on) Draw.fillCircle(c, p[0], p[1], p[2], accent)
            else Draw.strokeCircle(c, p[0], p[1], p[2], Palette.textDim, s.dp(1.6f))
            Draw.textCentered(c, "$n", p[0], p[1], p[2] * 0.95f, if (on) Palette.bg else Palette.text, Fonts.bodyBold)
        }
    }

    /** 2, 3 or 4 when the tap hits a seat chip. */
    fun hitPicker(s: ScreenInfo, x: Float, y: Float): Int? {
        for (n in 2..4) {
            val p = pickerCenter(s, n)
            if (Mathx.dist(x, y, p[0], p[1]) <= p[2] * 1.45f) return n
        }
        return null
    }

    private fun pickerCenter(s: ScreenInfo, n: Int): FloatArray {
        val gap = s.px(0.115f)
        val r = s.px(0.030f)
        return floatArrayOf(s.cx + (n - 3) * gap, s.h * PICKER_Y, r)
    }

    /**
     * Rim wedge under the finger. -1 when the tap is in the quiet centre
     * or outside the band. Wedge 0 is the top, then clockwise.
     */
    fun wedge(s: ScreenInfo, x: Float, y: Float, seats: Int): Int {
        val dx = x - s.cx
        val dy = y - s.cy
        val dist = sqrt(dx * dx + dy * dy)
        if (dist < s.px(0.16f) || dist > s.r * 0.98f) return -1
        var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        deg = (deg + 90f + 360f) % 360f
        val slice = 360f / seats
        return (deg / slice).toInt().coerceIn(0, seats - 1)
    }

    fun drawRim(c: Canvas, s: ScreenInfo, seats: Int, highlight: Int, dim: (Int) -> Boolean) {
        val slice = 360f / seats
        val rad = s.px(0.34f)
        val width = s.px(0.11f)
        for (i in 0 until seats) {
            val col = color(i)
            val a = if (dim(i)) 0.22f else if (i == highlight) 0.95f else 0.55f
            Draw.arc(c, s.cx, s.cy, rad, -90f + i * slice + 3f, slice - 6f, Palette.alpha(col, a), width)
            val mid = Math.toRadians((-90.0 + i * slice + slice / 2.0)).toFloat()
            val lx = s.cx + Mathx.cosf(mid) * rad
            val ly = s.cy + Mathx.sinf(mid) * rad
            Draw.textCentered(c, name(i), lx, ly, s.px(0.036f), if (dim(i)) Palette.textFaint else Palette.text, Fonts.bodyBold)
        }
    }

    fun drawPoints(c: Canvas, s: ScreenInfo, seats: Int, points: IntArray, y: Float) {
        val gap = s.px(0.16f)
        val x0 = s.cx - gap * (seats - 1) / 2f
        for (i in 0 until seats) {
            val x = x0 + i * gap
            Draw.textCentered(c, name(i), x, y, s.px(0.032f), color(i), Fonts.bodyBold)
            Draw.textCentered(c, "${points[i]}", x, y + s.px(0.05f), s.px(0.04f), Palette.text, Fonts.display)
        }
    }
}

/** Local party game. Seat count is chosen on the ready and result cards. */
abstract class PartyGame(meta: com.cayadev.orbo.data.GameMeta) : ArcadeGame(meta) {
    protected var seats = 2
    private var winText = "GAME OVER"

    override val readyHintVisible = false
    override val showBestOnReady = false
    override val showScoreHud = false
    override val gameOverTitle get() = winText

    override fun onDrawReadyExtra(c: Canvas, s: ScreenInfo) {
        Draw.textCenteredFit(c, Loc.t(controlHint), s.cx, s.h * 0.60f, s.px(0.032f), s.px(0.78f), Palette.textDim, Fonts.mono)
        PartyUi.drawPicker(c, s, seats, accent)
    }

    override fun onDrawOverExtra(c: Canvas, s: ScreenInfo) = PartyUi.drawPicker(c, s, seats, accent)

    override fun onReadyTap(x: Float, y: Float): Boolean {
        val n = PartyUi.hitPicker(sc, x, y) ?: return false
        if (n != seats) {
            seats = n
            engine.sfx.click()
            engine.haptics.light()
        }
        return true
    }

    protected fun crown(player: Int, points: Int) {
        winText = PartyUi.winLine(player)
        score = points.coerceAtLeast(1)
        gameOver()
    }

    protected fun survivors(lives: IntArray): Int {
        var n = 0
        for (i in 0 until seats) if (lives[i] > 0) n++
        return n
    }

    protected fun sole(lives: IntArray): Int {
        var who = -1
        for (i in 0 until seats) if (lives[i] > 0) {
            if (who >= 0) return -1
            who = i
        }
        return who
    }
}
