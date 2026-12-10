package com.cayadev.orbo.games

import android.graphics.Canvas
import com.cayadev.orbo.engine.Draw
import com.cayadev.orbo.engine.Fonts
import com.cayadev.orbo.engine.Loc
import com.cayadev.orbo.engine.Mathx
import com.cayadev.orbo.engine.Palette
import com.cayadev.orbo.engine.ScreenInfo

/** CPU / 2P chips on the ready and result cards of games that can be shared. */
object VersusUi {
    fun draw(c: Canvas, s: ScreenInfo, vsFriend: Boolean, accent: Int) {
        for (friend in arrayOf(false, true)) {
            val p = at(s, friend)
            val on = friend == vsFriend
            val col = if (friend) Palette.cyan else accent
            if (on) Draw.fillCircle(c, p[0], p[1], p[2], col)
            else Draw.strokeCircle(c, p[0], p[1], p[2], Palette.textDim, s.dp(1.6f))
            Draw.textCentered(
                c, Loc.t(if (friend) "2P" else "CPU"), p[0], p[1], p[2] * 0.62f,
                if (on) Palette.bg else Palette.text, Fonts.bodyBold
            )
        }
    }

    /** True = 2P, false = CPU, null = the tap missed both chips. */
    fun hit(s: ScreenInfo, x: Float, y: Float): Boolean? {
        for (friend in arrayOf(false, true)) {
            val p = at(s, friend)
            if (Mathx.dist(x, y, p[0], p[1]) <= p[2] * 1.5f) return friend
        }
        return null
    }

    private fun at(s: ScreenInfo, friend: Boolean): FloatArray {
        val gap = s.px(0.13f)
        return floatArrayOf(s.cx + if (friend) gap else -gap, s.h * 0.86f, s.px(0.032f))
    }
}
