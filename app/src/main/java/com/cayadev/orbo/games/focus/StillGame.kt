package com.cayadev.orbo.games.focus

import android.graphics.Canvas
import com.cayadev.orbo.data.Category
import com.cayadev.orbo.data.GameMeta
import com.cayadev.orbo.data.IconDrawer
import com.cayadev.orbo.data.Tier
import com.cayadev.orbo.engine.Draw
import com.cayadev.orbo.engine.Ease
import com.cayadev.orbo.engine.Loc
import com.cayadev.orbo.engine.Mathx
import com.cayadev.orbo.engine.Palette
import com.cayadev.orbo.engine.ScreenInfo
import com.cayadev.orbo.game.ArcadeGame
import com.cayadev.orbo.games.drawLives
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Still — one gold grip walks around the rim. The dot is pushed toward that
 * same side. Hold the grip and the dot is pulled home. A touch anywhere else
 * does nothing, so the finger never flings the dot and stays off the centre.
 */
class StillGame : ArcadeGame(meta()) {

    private var x = 0f
    private var y = 0f
    private var vx = 0f
    private var vy = 0f
    private var grip = -Mathx.TAU / 4f
    private var dir = 1f
    private var flipIn = 6f
    private var window = 1.15f
    private var age = 0f
    private var outT = 0f
    private var bank = 0f
    private var lives = 3
    private var holding = false
    private var braced = false
    private var fx = 0f
    private var fy = 0f

    override val controlHint = "HOLD THE GOLD GRIP"

    override fun onReset() {
        lives = 3; bank = 0f; outT = 0f; age = 0f
        holding = false; braced = false
        x = sc.cx; y = sc.cy; vx = 0f; vy = 0f
        grip = -Mathx.TAU / 4f; dir = 1f; flipIn = 6f; window = 1.15f
    }

    /** 0 at the start, 1 after a long run. The grip keeps getting faster past the first minute. */
    private fun hard() = (score / 150f).coerceIn(0f, 1f)

    private fun ringR() = sc.px(0.12f)

    /** Outer bezel, clear of the dot. */
    private fun gripR(s: ScreenInfo) = s.r * 0.78f

    private fun onGrip(px: Float, py: Float): Boolean {
        val dx = px - sc.cx
        val dy = py - sc.cy
        val dist = sqrt(dx * dx + dy * dy)
        if (dist < sc.r * 0.46f) return false
        var diff = atan2(dy, dx) - grip
        while (diff > Math.PI) diff -= Mathx.TAU
        while (diff < -Math.PI) diff += Mathx.TAU
        return abs(diff) < window
    }

    override fun onPress(px: Float, py: Float) { holding = true; fx = px; fy = py }
    override fun onDrag(px: Float, py: Float) { holding = true; fx = px; fy = py }
    override fun onRelease(px: Float, py: Float) { holding = false }

    override fun onStep(dt: Float) {
        age += dt
        val hard = hard()
        window = Mathx.lerp(1.15f, 0.52f, hard)
        flipIn -= dt
        if (flipIn <= 0f) {
            flipIn = Mathx.lerp(6.2f, 1.25f, hard)
            if (score >= 16 && age > 1.5f) dir = -dir
        }
        val spd = Mathx.lerp(0.34f, 2.2f, hard)
        grip += spd * dir * dt
        while (grip > Mathx.TAU / 2f) grip -= Mathx.TAU
        while (grip < -Mathx.TAU / 2f) grip += Mathx.TAU

        val now = holding && onGrip(fx, fy)
        if (now && !braced) engine.haptics.tick()
        braced = now

        val teach = age < 1.5f
        val push = if (braced) 0f else sc.px(Mathx.lerp(0.18f, 1.05f, hard)) * if (teach) 0.45f else 1f
        vx += Mathx.cosf(grip) * push * dt
        vy += Mathx.sinf(grip) * push * dt
        if (braced) {
            vx += (sc.cx - x) * 8.5f * dt
            vy += (sc.cy - y) * 8.5f * dt
        }
        val damp = if (braced) 3.4f else 0.40f
        vx *= (1f - damp * dt).coerceAtLeast(0f)
        vy *= (1f - damp * dt).coerceAtLeast(0f)
        x += vx * dt
        y += vy * dt

        val face = sc.r * 0.90f
        val d = Mathx.dist(x, y, sc.cx, sc.cy)
        if (d > face && d > 1f) {
            x = sc.cx + (x - sc.cx) / d * face
            y = sc.cy + (y - sc.cy) / d * face
            vx *= 0.35f; vy *= 0.35f
        }
        if (d > ringR() && !braced && !teach) {
            outT += dt
            val grace = Mathx.lerp(1.05f, 0.38f, hard)
            if (outT > grace) {
                lives--; outT = 0f
                engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.25f)
                vx *= 0.15f; vy *= 0.15f
                if (lives <= 0) gameOver()
            }
        } else {
            outT = 0f
            if (d <= ringR()) {
                bank += dt
                if (bank >= 0.35f) { bank -= 0.35f; addScore(1) }
            }
        }
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val ang = grip
        val deg = Math.toDegrees(ang.toDouble()).toFloat()
        val gr = gripR(s)
        val hot = outT > 0f
        val col = if (braced) Palette.mint else Palette.gold
        val pulse = 0.65f + 0.35f * Ease.pulse(age * if (braced) 1.2f else 2.4f)
        val sweep = Math.toDegrees((window * 2f).toDouble()).toFloat().coerceAtLeast(36f)
        Draw.arc(c, s.cx, s.cy, gr, deg - sweep / 2f, sweep, Palette.alpha(col, if (braced) 0.28f else 0.16f * pulse), s.px(0.10f))
        Draw.arc(c, s.cx, s.cy, gr, deg - sweep / 2f, sweep, Palette.alpha(col, if (braced) 1f else pulse), s.px(if (braced) 0.026f else 0.02f))
        inwardMark(c, s, ang, gr, col)
        val labelR = s.r * 0.50f
        Draw.textCentered(
            c, Loc.t("GRIP"),
            s.cx + Mathx.cosf(ang) * labelR,
            s.cy + Mathx.sinf(ang) * labelR,
            s.px(0.034f), col, alpha = if (braced) 1f else pulse
        )
        if (holding) {
            Draw.fillCircle(c, fx, fy, s.px(0.02f), if (braced) Palette.mint else Palette.alpha(Palette.text, 0.35f))
        }
        Draw.strokeCircle(c, s.cx, s.cy, ringR(), if (hot) Palette.red else accent, s.px(0.012f))
        Draw.fillCircle(c, s.cx, s.cy, ringR(), Palette.alpha(if (hot) Palette.red else accent, 0.14f))
        Draw.glow(c, x, y, s.px(0.05f), Palette.text, 0.45f)
        Draw.fillCircle(c, x, y, s.px(0.022f), Palette.text)
    }

    /** Chevron on the grip, pointing at the ring, so "hold here, pull in" reads without a sentence. */
    private fun inwardMark(c: Canvas, s: ScreenInfo, ang: Float, gr: Float, color: Int) {
        val tx = -Mathx.sinf(ang)
        val ty = Mathx.cosf(ang)
        val tipR = gr - s.px(0.055f)
        val baseR = gr - s.px(0.012f)
        val half = s.px(0.028f)
        Draw.polygon(
            c,
            floatArrayOf(
                s.cx + Mathx.cosf(ang) * tipR,
                s.cx + Mathx.cosf(ang) * baseR + tx * half,
                s.cx + Mathx.cosf(ang) * baseR - tx * half
            ),
            floatArrayOf(
                s.cy + Mathx.sinf(ang) * tipR,
                s.cy + Mathx.sinf(ang) * baseR + ty * half,
                s.cy + Mathx.sinf(ang) * baseR - ty * half
            ),
            color
        )
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        drawLives(c, s, lives)
    }

    companion object {
        fun meta() = GameMeta(
            id = "still",
            title = "Still",
            tagline = "Follow the gold grip",
            category = Category.FOCUS,
            tier = Tier.MINI,
            accent = 0xFF8EB6FF.toInt(),
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.strokeCircle(c, cx, cy, size * 0.2f, color, size * 0.05f)
                Draw.arc(c, cx, cy, size * 0.4f, -80f, 70f, Palette.gold, size * 0.09f)
                Draw.fillCircle(c, cx, cy, size * 0.07f, Palette.text)
            },
            create = { StillGame() }
        )
    }
}
