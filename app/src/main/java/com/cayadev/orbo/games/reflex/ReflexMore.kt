package com.cayadev.orbo.games.reflex

import android.graphics.Canvas
import com.cayadev.orbo.data.Category
import com.cayadev.orbo.data.GameMeta
import com.cayadev.orbo.data.IconDrawer
import com.cayadev.orbo.data.Tier
import com.cayadev.orbo.engine.Draw
import com.cayadev.orbo.engine.Fonts
import com.cayadev.orbo.engine.Mathx
import com.cayadev.orbo.engine.Palette
import com.cayadev.orbo.engine.ScreenInfo
import com.cayadev.orbo.game.ArcadeGame
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

/** Shared lives, miss, and next-round flow for the reflex set. */
abstract class ReflexRound(meta: GameMeta) : ArcadeGame(meta) {
    protected var lives = 3

    protected fun ramp() = (score / 14f).coerceIn(0f, 1f)

    final override fun onReset() {
        lives = 3
        onDeal()
    }

    protected abstract fun onDeal()

    protected fun fail() {
        if (state != GState.PLAYING) return
        lives--
        engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.22f)
        if (lives <= 0) gameOver() else onDeal()
    }

    protected fun pass(n: Int = 1) {
        if (state != GState.PLAYING) return
        addScore(n)
        engine.sfx.click(); engine.haptics.tick()
        onDeal()
    }

    protected fun clock(c: Canvas, s: ScreenInfo, frac: Float, color: Int = accent) {
        Draw.arc(c, s.cx, s.cy, s.r * 0.86f, -90f, 360f * frac.coerceIn(0f, 1f), Palette.alpha(color, 0.9f), s.px(0.012f))
    }

    override fun onDrawHud(c: Canvas, s: ScreenInfo) {
        if (state != GState.PLAYING) return
        val gap = s.px(0.05f)
        val y = s.h * 0.2f
        val x0 = s.cx - gap
        for (i in 0 until 3) {
            val x = x0 + i * gap
            if (i < lives) Draw.fillCircle(c, x, y, s.px(0.016f), Palette.red)
            else Draw.strokeCircle(c, x, y, s.px(0.014f), Palette.alpha(Palette.red, 0.35f), s.dp(1.4f))
        }
    }
}

private fun reflexMeta(
    id: String, title: String, tagline: String, accent: Int, icon: IconDrawer, create: () -> ArcadeGame
) = GameMeta(id, title, tagline, Category.REFLEX, Tier.MINI, accent, icon, create)

/** Ring shrinks onto a dot. Tap only in the last part of the close. */
class LateGame : ReflexRound(meta()) {
    private var mode = 0
    private var t = 0f
    private var wait = 0.4f
    private var window = 0.8f

    override val controlHint = "TAP AS THE RING CLOSES"

    override fun onDeal() {
        mode = 0
        wait = Mathx.lerp(0.55f, 0.22f, ramp())
        window = Mathx.lerp(0.95f, 0.46f, ramp())
        t = 0f
    }

    override fun onStep(dt: Float) {
        t += dt
        if (mode == 0 && t >= wait) { mode = 1; t = 0f }
        else if (mode == 1 && t >= window) fail()
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (mode != 1) { fail(); return }
        val u = t / window
        if (u in 0.62f..0.92f) pass() else fail()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        Draw.fillCircle(c, s.cx, s.cy, s.px(0.03f), if (mode == 1) Palette.gold else Palette.textDim)
        if (mode == 1) {
            val u = (t / window).coerceIn(0f, 1f)
            val rad = Mathx.lerp(s.px(0.30f), s.px(0.07f), u)
            val sweet = u in 0.62f..0.92f
            Draw.strokeCircle(c, s.cx, s.cy, rad, if (sweet) Palette.mint else Palette.gold, s.px(0.012f))
        }
    }

    companion object {
        fun meta() = reflexMeta("late", "Late", "Tap late, as it closes", Palette.gold, IconDrawer { c, cx, cy, size, _ ->
            Draw.strokeCircle(c, cx, cy, size * 0.34f, Palette.gold, size * 0.06f)
            Draw.fillCircle(c, cx, cy, size * 0.08f, Palette.text)
        }, { LateGame() })
    }
}

/** Two dots. Tap the one lower on the face before time runs out. */
class LowerGame : ReflexRound(meta()) {
    private var ax = 0f; private var ay = 0f; private var bx = 0f; private var by = 0f
    private var t = 0f; private var limit = 1f

    override val controlHint = "TAP THE LOWER DOT"

    override fun onDeal() {
        limit = Mathx.lerp(1.3f, 0.55f, ramp()); t = 0f
        val rad = sc.r * 0.32f
        val minSep = sc.px(0.2f)
        ax = sc.cx; ay = sc.cy; bx = sc.cx; by = sc.cy
        repeat(10) {
            ax = sc.cx + Mathx.rand(-rad, rad); ay = sc.cy + Mathx.rand(-rad, rad)
            bx = sc.cx + Mathx.rand(-rad, rad); by = sc.cy + Mathx.rand(-rad, rad)
            if (abs(ay - by) >= sc.px(0.14f) && Mathx.dist(ax, ay, bx, by) >= minSep) return
        }
        ax = sc.cx - sc.px(0.12f); ay = sc.cy - sc.px(0.1f)
        bx = sc.cx + sc.px(0.12f); by = sc.cy + sc.px(0.12f)
    }

    override fun onStep(dt: Float) { t += dt; if (t >= limit) fail() }

    override fun onTapWorld(x: Float, y: Float) {
        val da = Mathx.dist(x, y, ax, ay); val db = Mathx.dist(x, y, bx, by)
        val near = minOf(da, db)
        if (near > sc.px(0.09f)) return
        val lowerIsA = ay >= by
        if ((da <= db) == lowerIsA) pass() else fail()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        clock(c, s, 1f - t / limit)
        Draw.fillCircle(c, ax, ay, s.px(0.04f), Palette.cyan)
        Draw.fillCircle(c, bx, by, s.px(0.04f), Palette.cyan)
    }

    companion object {
        fun meta() = reflexMeta("lower", "Lower", "Choose the lower dot", Palette.cyan, IconDrawer { c, cx, cy, size, color ->
            Draw.fillCircle(c, cx - size * 0.2f, cy - size * 0.16f, size * 0.1f, color)
            Draw.fillCircle(c, cx + size * 0.18f, cy + size * 0.2f, size * 0.1f, Palette.gold)
        }, { LowerGame() })
    }
}

/** Two rings. Tap the thicker stroke. */
class ThickGame : ReflexRound(meta()) {
    private var thickRight = false
    private var t = 0f; private var limit = 1f

    override val controlHint = "TAP THE THICK RING"

    override fun onDeal() {
        thickRight = Mathx.rand(2) == 0
        limit = Mathx.lerp(1.25f, 0.5f, ramp()); t = 0f
    }

    override fun onStep(dt: Float) { t += dt; if (t >= limit) fail() }

    override fun onTapWorld(x: Float, y: Float) {
        val lx = sc.cx - sc.px(0.18f); val rx = sc.cx + sc.px(0.18f)
        val left = Mathx.dist(x, y, lx, sc.cy) < sc.px(0.12f)
        val right = Mathx.dist(x, y, rx, sc.cy) < sc.px(0.12f)
        if (!left && !right) return
        if (right == thickRight && !left) pass() else fail()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        clock(c, s, 1f - t / limit)
        val y = s.cy
        Draw.strokeCircle(c, s.cx - s.px(0.18f), y, s.px(0.07f), Palette.mint, s.px(if (thickRight) 0.012f else 0.04f))
        Draw.strokeCircle(c, s.cx + s.px(0.18f), y, s.px(0.07f), Palette.mint, s.px(if (thickRight) 0.04f else 0.012f))
    }

    companion object {
        fun meta() = reflexMeta("thick", "Thick", "Pick the thicker ring", Palette.mint, IconDrawer { c, cx, cy, size, _ ->
            Draw.strokeCircle(c, cx - size * 0.2f, cy, size * 0.16f, Palette.mint, size * 0.04f)
            Draw.strokeCircle(c, cx + size * 0.22f, cy, size * 0.16f, Palette.mint, size * 0.1f)
        }, { ThickGame() })
    }
}

/** A dot crosses a ring. Tap during the pass. Missing the pass costs a life. */
class FreezeGame : ReflexRound(meta()) {
    private var pos = 0.05f
    private var dir = 1f
    private var half = 0.14f
    private var inside = false
    private var caught = false

    override val controlHint = "TAP WHILE THE DOT IS IN THE RING"

    override fun onDeal() { pos = 0.05f; dir = 1f; inside = false; caught = false }

    override fun onStep(dt: Float) {
        val h = ramp()
        val speed = Mathx.lerp(0.4f, 1.4f, h)
        half = Mathx.lerp(0.15f, 0.07f, h)
        pos += dir * speed * dt
        if (pos >= 1f) { pos = 1f; dir = -1f }
        if (pos <= 0f) { pos = 0f; dir = 1f }
        val now = abs(pos - 0.5f) <= half
        if (now && !inside) { inside = true; caught = false }
        if (!now && inside) {
            inside = false
            if (!caught) fail()
        }
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (inside && !caught) {
            caught = true
            addScore(1); engine.sfx.click(); engine.haptics.tick()
        } else if (!inside) fail()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val span = s.px(0.64f)
        val y = s.cy
        Draw.line(c, s.cx - span / 2f, y, s.cx + span / 2f, y, Palette.line, s.px(0.008f))
        Draw.strokeCircle(c, s.cx, y, span * half, if (inside && !caught) Palette.mint else accent, s.px(0.01f))
        val x = s.cx - span / 2f + pos * span
        Draw.fillCircle(c, x, y, s.px(0.022f), Palette.text)
    }

    companion object {
        fun meta() = reflexMeta("freeze", "Freeze", "Catch the dot in the ring", Palette.violet, IconDrawer { c, cx, cy, size, color ->
            Draw.strokeCircle(c, cx, cy, size * 0.28f, color, size * 0.05f)
            Draw.fillCircle(c, cx + size * 0.18f, cy, size * 0.08f, Palette.text)
        }, { FreezeGame() })
    }
}

/** A horizontal and a vertical line. Tap while both cross the centre. */
class MeetGame : ReflexRound(meta()) {
    private var hx = 0.1f; private var vx = 0.85f
    private var hDir = 1f; private var vDir = -1f
    private var band = 0.12f
    private var hot = false; private var caught = false

    override val controlHint = "TAP WHEN THE LINES MEET"

    override fun onDeal() {
        hx = Mathx.rand(0.05f, 0.25f); vx = Mathx.rand(0.75f, 0.95f)
        hDir = 1f; vDir = -1f; hot = false; caught = false
    }

    override fun onStep(dt: Float) {
        val h = ramp()
        val hs = Mathx.lerp(0.32f, 0.95f, h)
        val vs = Mathx.lerp(0.46f, 1.15f, h)
        band = Mathx.lerp(0.13f, 0.07f, h)
        hx += hDir * hs * dt; vx += vDir * vs * dt
        if (hx > 1f) { hx = 1f; hDir = -1f }; if (hx < 0f) { hx = 0f; hDir = 1f }
        if (vx > 1f) { vx = 1f; vDir = -1f }; if (vx < 0f) { vx = 0f; vDir = 1f }
        val now = abs(hx - 0.5f) <= band && abs(vx - 0.5f) <= band
        if (now && !hot) { hot = true; caught = false }
        if (!hot && now) return
        if (!now && hot) { hot = false; if (!caught) fail() }
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (hot && !caught) { caught = true; addScore(1); engine.sfx.click(); engine.haptics.tick() }
        else if (!hot) fail()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val span = s.px(0.56f)
        val y = s.cy + (hx - 0.5f) * span
        val x = s.cx + (vx - 0.5f) * span
        val col = if (hot) Palette.mint else Palette.pink
        Draw.line(c, s.cx - span, y, s.cx + span, y, col, s.px(0.012f))
        Draw.line(c, x, s.cy - span, x, s.cy + span, col, s.px(0.012f))
        Draw.strokeCircle(c, s.cx, s.cy, span * band, Palette.alpha(Palette.text, 0.4f), s.px(0.008f))
    }

    companion object {
        fun meta() = reflexMeta("meet", "Meet", "Tap the crossing", Palette.pink, IconDrawer { c, cx, cy, size, color ->
            Draw.line(c, cx - size * 0.32f, cy, cx + size * 0.32f, cy, color, size * 0.06f)
            Draw.line(c, cx, cy - size * 0.32f, cx, cy + size * 0.32f, color, size * 0.06f)
        }, { MeetGame() })
    }
}

/** A ball runs into a pocket. Tap while it is inside. */
class BrakeGame : ReflexRound(meta()) {
    private var pos = 0f
    private var speed = 0.4f
    private val pocket0 = 0.7f
    private val pocket1 = 0.86f

    override val controlHint = "TAP WHILE IT IS IN THE POCKET"

    override fun onDeal() {
        pos = 0f
        speed = Mathx.lerp(0.38f, 1.25f, ramp())
    }

    override fun onStep(dt: Float) {
        pos += speed * dt
        if (pos > pocket1 + 0.06f) fail()
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (pos in pocket0..pocket1) pass() else fail()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val span = s.px(0.66f)
        val y = s.cy
        val left = s.cx - span / 2f
        Draw.line(c, left, y, left + span, y, Palette.line, s.px(0.01f))
        val p0 = left + pocket0 * span; val p1 = left + pocket1 * span
        Draw.roundRect(c, p0, y - s.px(0.05f), p1 - p0, s.px(0.1f), s.px(0.02f), Palette.alpha(Palette.orange, 0.35f))
        Draw.fillCircle(c, left + pos * span, y, s.px(0.024f), Palette.text)
    }

    companion object {
        fun meta() = reflexMeta("brake", "Brake", "Stop it in the pocket", Palette.orange, IconDrawer { c, cx, cy, size, _ ->
            Draw.roundRect(c, cx + size * 0.05f, cy - size * 0.12f, size * 0.22f, size * 0.24f, size * 0.06f, Palette.alpha(Palette.orange, 0.8f))
            Draw.fillCircle(c, cx - size * 0.16f, cy, size * 0.1f, Palette.text)
        }, { BrakeGame() })
    }
}

/** A disc grows. Tap when its edge meets the fixed ring. */
class RipeGame : ReflexRound(meta()) {
    private var rad = 0f
    private var target = 0f
    private var tol = 0f
    private var speed = 0f

    override val controlHint = "TAP WHEN IT MEETS THE RING"

    override fun onDeal() {
        rad = sc.px(0.03f)
        target = sc.px(0.2f)
        tol = Mathx.lerp(sc.px(0.045f), sc.px(0.02f), ramp())
        speed = Mathx.lerp(sc.px(0.16f), sc.px(0.5f), ramp())
    }

    override fun onStep(dt: Float) {
        rad += speed * dt
        if (rad > target + tol) fail()
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (abs(rad - target) <= tol) pass() else fail()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        Draw.strokeCircle(c, s.cx, s.cy, target, Palette.alpha(Palette.text, 0.45f), s.px(0.008f))
        val sweet = abs(rad - target) <= tol
        Draw.strokeCircle(c, s.cx, s.cy, rad, if (sweet) Palette.mint else Palette.amber, s.px(0.014f))
    }

    companion object {
        fun meta() = reflexMeta("ripe", "Ripe", "Meet the ring", Palette.amber, IconDrawer { c, cx, cy, size, _ ->
            Draw.strokeCircle(c, cx, cy, size * 0.34f, Palette.alpha(Palette.text, 0.7f), size * 0.04f)
            Draw.strokeCircle(c, cx, cy, size * 0.2f, Palette.amber, size * 0.06f)
        }, { RipeGame() })
    }
}

/** An orbiting spark. Tap the spark once each lap. */
class MoteGame : ReflexRound(meta()) {
    private var ang = 0f
    private var got = false

    override val controlHint = "TAP INSIDE, TOWARD THE SPARK"

    override fun onDeal() { ang = 0f; got = false }

    override fun onStep(dt: Float) {
        val speed = Mathx.lerp(1.1f, 3.1f, ramp())
        ang += speed * dt
        if (ang >= Mathx.TAU) {
            ang -= Mathx.TAU
            if (!got) fail() else got = false
        }
    }

    override fun onTapWorld(x: Float, y: Float) {
        val dx = x - sc.cx
        val dy = y - sc.cy
        val dist = sqrt(dx * dx + dy * dy)
        if (dist < sc.px(0.06f)) return
        var d = atan2(dy, dx) - ang
        while (d > Math.PI) d -= Mathx.TAU
        while (d < -Math.PI) d += Mathx.TAU
        val tol = Mathx.lerp(0.55f, 0.28f, ramp())
        if (abs(d) <= tol && dist <= sc.px(0.42f)) {
            if (!got) { got = true; addScore(1); engine.sfx.click(); engine.haptics.tick() }
        } else if (!got) fail()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val rad = s.px(0.24f)
        Draw.strokeCircle(c, s.cx, s.cy, rad, Palette.alpha(Palette.text, 0.2f), s.px(0.008f))
        Draw.fillCircle(c, s.cx + Mathx.cosf(ang) * rad, s.cy + Mathx.sinf(ang) * rad, s.px(0.03f), if (got) Palette.mint else Palette.cyan)
    }

    companion object {
        fun meta() = reflexMeta("mote", "Mote", "Catch the orbiting spark", Palette.cyan, IconDrawer { c, cx, cy, size, color ->
            Draw.strokeCircle(c, cx, cy, size * 0.3f, Palette.alpha(color, 0.7f), size * 0.04f)
            Draw.fillCircle(c, cx + size * 0.3f, cy, size * 0.1f, color)
        }, { MoteGame() })
    }
}

/** Safe and trap swap places. Tap the safe dot. Three swaps without a tap is a miss. */
class SwapGame : ReflexRound(meta()) {
    private var safeRight = false
    private var t = 0f
    private var gap = 0.7f
    private var idle = 0
    private var scored = false

    override val controlHint = "TAP THE SAFE DOT"

    override fun onDeal() {
        safeRight = Mathx.rand(2) == 0
        gap = Mathx.lerp(0.85f, 0.32f, ramp())
        t = gap; idle = 0; scored = false
    }

    override fun onStep(dt: Float) {
        t -= dt
        if (t > 0f) return
        safeRight = !safeRight
        scored = false
        t = gap
        idle++
        if (idle >= 3) fail()
    }

    override fun onTapWorld(x: Float, y: Float) {
        val right = x > sc.cx
        val onPad = abs(y - sc.cy) < sc.px(0.12f) && abs(abs(x - sc.cx) - sc.px(0.2f)) < sc.px(0.1f)
        if (!onPad) return
        if (right != safeRight) { fail(); return }
        if (scored) return
        scored = true
        idle = 0
        addScore(1); engine.sfx.click(); engine.haptics.tick()
        gap = Mathx.lerp(0.85f, 0.32f, ramp())
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        fun pip(right: Boolean) {
            val x = s.cx + (if (right) 1f else -1f) * s.px(0.2f)
            val safe = right == safeRight
            Draw.fillCircle(c, x, s.cy, s.px(0.055f), if (safe) Palette.mint else Palette.red)
            if (!safe) {
                val d = s.px(0.02f)
                Draw.line(c, x - d, s.cy - d, x + d, s.cy + d, Palette.bg, s.px(0.008f))
                Draw.line(c, x - d, s.cy + d, x + d, s.cy - d, Palette.bg, s.px(0.008f))
            }
        }
        pip(false); pip(true)
    }

    companion object {
        fun meta() = reflexMeta("swap", "Swap", "Hit the safe one", Palette.mint, IconDrawer { c, cx, cy, size, _ ->
            Draw.fillCircle(c, cx - size * 0.2f, cy, size * 0.14f, Palette.mint)
            Draw.fillCircle(c, cx + size * 0.2f, cy, size * 0.14f, Palette.red)
        }, { SwapGame() })
    }
}

/** Four fixed pips. Tap the one that is lit. */
class GateGame : ReflexRound(meta()) {
    private var lit = 0
    private var t = 0f
    private var limit = 1f

    override val controlHint = "TAP THE LIT PIP"

    override fun onDeal() {
        lit = Mathx.rand(4)
        limit = Mathx.lerp(1.15f, 0.42f, ramp()); t = 0f
    }

    override fun onStep(dt: Float) { t += dt; if (t >= limit) fail() }

    private fun at(i: Int, s: ScreenInfo): Pair<Float, Float> {
        val a = -Mathx.TAU / 4f + i * Mathx.TAU / 4f
        val r = s.px(0.2f)
        return s.cx + Mathx.cosf(a) * r to s.cy + Mathx.sinf(a) * r
    }

    override fun onTapWorld(x: Float, y: Float) {
        for (i in 0 until 4) {
            val p = at(i, sc)
            if (Mathx.dist(x, y, p.first, p.second) <= sc.px(0.07f)) {
                if (i == lit) pass() else fail()
                return
            }
        }
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        clock(c, s, 1f - t / limit)
        for (i in 0 until 4) {
            val p = at(i, s)
            Draw.fillCircle(c, p.first, p.second, s.px(if (i == lit) 0.04f else 0.028f), if (i == lit) Palette.gold else Palette.panelHi)
        }
    }

    companion object {
        fun meta() = reflexMeta("gate", "Gate", "Hit the lit pip", Palette.gold, IconDrawer { c, cx, cy, size, _ ->
            Draw.fillCircle(c, cx, cy - size * 0.22f, size * 0.1f, Palette.gold)
            Draw.fillCircle(c, cx + size * 0.22f, cy, size * 0.08f, Palette.panelHi)
            Draw.fillCircle(c, cx, cy + size * 0.22f, size * 0.08f, Palette.panelHi)
            Draw.fillCircle(c, cx - size * 0.22f, cy, size * 0.08f, Palette.panelHi)
        }, { GateGame() })
    }
}

/** The lit rim pad hops. Tap it before it moves on. */
class RelayGame : ReflexRound(meta()) {
    private var lit = 0
    private var t = 0f
    private var limit = 0.9f

    override val controlHint = "TAP THE LIT RIM"

    override fun onDeal() { lit = 0; t = 0f; limit = Mathx.lerp(0.95f, 0.4f, ramp()) }

    private fun ang(i: Int) = -Mathx.TAU / 4f + i * Mathx.TAU / 4f

    override fun onStep(dt: Float) {
        t += dt
        if (t >= limit) fail()
    }

    private fun onWedge(x: Float, y: Float, i: Int): Boolean {
        val dx = x - sc.cx; val dy = y - sc.cy
        if (sqrt(dx * dx + dy * dy) < sc.r * 0.42f) return false
        var d = atan2(dy, dx) - ang(i)
        while (d > Math.PI) d -= Mathx.TAU
        while (d < -Math.PI) d += Mathx.TAU
        return abs(d) < 0.62f
    }

    override fun onTapWorld(x: Float, y: Float) {
        var hit = -1
        for (i in 0 until 4) if (onWedge(x, y, i)) hit = i
        if (hit < 0) return
        if (hit != lit) { fail(); return }
        addScore(1); engine.sfx.click(); engine.haptics.tick()
        lit = (lit + 1 + Mathx.rand(3)) % 4
        t = 0f
        limit = Mathx.lerp(0.95f, 0.38f, ramp())
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val rad = s.r * 0.74f
        for (i in 0 until 4) {
            val deg = Math.toDegrees(ang(i).toDouble()).toFloat()
            val on = i == lit
            Draw.arc(c, s.cx, s.cy, rad, deg - 28f, 56f, if (on) Palette.pink else Palette.alpha(Palette.text, 0.25f), s.px(if (on) 0.03f else 0.014f))
        }
        clock(c, s, 1f - t / limit, Palette.pink)
    }

    companion object {
        fun meta() = reflexMeta("relay", "Relay", "Chase the light", Palette.pink, IconDrawer { c, cx, cy, size, color ->
            Draw.arc(c, cx, cy, size * 0.34f, -120f, 60f, color, size * 0.1f)
            Draw.arc(c, cx, cy, size * 0.34f, -30f, 50f, Palette.alpha(color, 0.4f), size * 0.06f)
        }, { RelayGame() })
    }
}

/** An arrow points at a rim. Tap that wedge. */
class PointGame : ReflexRound(meta()) {
    private var dir = 0
    private var t = 0f
    private var limit = 1f

    override val controlHint = "TAP THE RIM IT POINTS TO"

    override fun onDeal() {
        dir = Mathx.rand(4)
        limit = Mathx.lerp(1.2f, 0.48f, ramp()); t = 0f
    }

    private fun ang() = -Mathx.TAU / 4f + dir * Mathx.TAU / 4f

    override fun onStep(dt: Float) { t += dt; if (t >= limit) fail() }

    override fun onTapWorld(x: Float, y: Float) {
        val dx = x - sc.cx; val dy = y - sc.cy
        val dist = sqrt(dx * dx + dy * dy)
        if (dist < sc.r * 0.42f) return
        var d = atan2(dy, dx) - ang()
        while (d > Math.PI) d -= Mathx.TAU
        while (d < -Math.PI) d += Mathx.TAU
        if (abs(d) < 0.62f) pass() else fail()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        clock(c, s, 1f - t / limit, Palette.orange)
        val a = ang()
        val len = s.px(0.1f)
        val tip = s.px(0.05f)
        val x1 = s.cx + Mathx.cosf(a) * s.px(0.02f)
        val y1 = s.cy + Mathx.sinf(a) * s.px(0.02f)
        val x2 = s.cx + Mathx.cosf(a) * len
        val y2 = s.cy + Mathx.sinf(a) * len
        Draw.line(c, x1, y1, x2, y2, Palette.orange, s.px(0.012f))
        val tx = -Mathx.sinf(a); val ty = Mathx.cosf(a)
        Draw.polygon(c, floatArrayOf(x2 + Mathx.cosf(a) * tip, x2 - Mathx.cosf(a) * s.px(0.01f) + tx * tip * 0.7f, x2 - Mathx.cosf(a) * s.px(0.01f) - tx * tip * 0.7f), floatArrayOf(y2 + Mathx.sinf(a) * tip, y2 - Mathx.sinf(a) * s.px(0.01f) + ty * tip * 0.7f, y2 - Mathx.sinf(a) * s.px(0.01f) - ty * tip * 0.7f), Palette.orange)
        val deg = Math.toDegrees(a.toDouble()).toFloat()
        Draw.arc(c, s.cx, s.cy, s.r * 0.74f, deg - 28f, 56f, Palette.alpha(Palette.orange, 0.9f), s.px(0.02f))
    }

    companion object {
        fun meta() = reflexMeta("point", "Point", "Follow the arrow", Palette.orange, IconDrawer { c, cx, cy, size, color ->
            Draw.line(c, cx - size * 0.05f, cy, cx + size * 0.28f, cy, color, size * 0.08f)
            Draw.polygon(c, floatArrayOf(cx + size * 0.34f, cx + size * 0.12f, cx + size * 0.12f), floatArrayOf(cy, cy - size * 0.14f, cy + size * 0.14f), color)
        }, { PointGame() })
    }
}

/** A mark points left or right. Tap that pad. */
class SideGame : ReflexRound(meta()) {
    private var right = false
    private var t = 0f
    private var limit = 1f

    override val controlHint = "TAP THE SIDE IT POINTS TO"

    override fun onDeal() {
        right = Mathx.rand(2) == 0
        limit = Mathx.lerp(1.05f, 0.4f, ramp()); t = 0f
    }

    override fun onStep(dt: Float) { t += dt; if (t >= limit) fail() }

    override fun onTapWorld(x: Float, y: Float) {
        val hitRight = Mathx.dist(x, y, sc.cx + sc.px(0.22f), sc.cy) < sc.px(0.1f)
        val hitLeft = Mathx.dist(x, y, sc.cx - sc.px(0.22f), sc.cy) < sc.px(0.1f)
        if (!hitRight && !hitLeft) return
        if (hitRight == right && !hitLeft) pass() else fail()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        clock(c, s, 1f - t / limit)
        Draw.fillCircle(c, s.cx - s.px(0.22f), s.cy, s.px(0.06f), if (!right) Palette.cyan else Palette.panelHi)
        Draw.fillCircle(c, s.cx + s.px(0.22f), s.cy, s.px(0.06f), if (right) Palette.cyan else Palette.panelHi)
        val tip = s.cx + (if (right) 1f else -1f) * s.px(0.06f)
        Draw.polygon(c, floatArrayOf(tip, s.cx, s.cx), floatArrayOf(s.cy, s.cy - s.px(0.045f), s.cy + s.px(0.045f)), Palette.text)
    }

    companion object {
        fun meta() = reflexMeta("side", "Side", "Match the side", Palette.cyan, IconDrawer { c, cx, cy, size, color ->
            Draw.fillCircle(c, cx - size * 0.22f, cy, size * 0.12f, Palette.alpha(color, 0.4f))
            Draw.fillCircle(c, cx + size * 0.22f, cy, size * 0.12f, color)
        }, { SideGame() })
    }
}

/** Three bars race upward. Tap the one that is ahead, before any tops out. */
class PeakGame : ReflexRound(meta()) {
    private val hgt = FloatArray(3)
    private val rate = FloatArray(3)

    override val controlHint = "TAP THE TALLEST BAR"

    override fun onDeal() {
        val base = Mathx.lerp(0.28f, 0.72f, ramp())
        for (i in 0 until 3) {
            hgt[i] = 0f
            rate[i] = base * Mathx.rand(0.55f, 1.15f)
        }
        var leader = 0
        for (i in 1 until 3) if (rate[i] > rate[leader]) leader = i
        var second = 0f
        for (i in 0 until 3) if (i != leader && rate[i] > second) second = rate[i]
        if (rate[leader] < second * 1.15f) rate[leader] = second * 1.15f
    }

    override fun onStep(dt: Float) {
        for (i in 0 until 3) {
            hgt[i] += rate[i] * dt
            if (hgt[i] >= 1f) { fail(); return }
        }
    }

    override fun onTapWorld(x: Float, y: Float) {
        val xs = floatArrayOf(sc.cx - sc.px(0.16f), sc.cx, sc.cx + sc.px(0.16f))
        var pick = -1
        var best = sc.px(0.08f)
        for (i in 0 until 3) {
            val d = abs(x - xs[i])
            if (d <= best) { best = d; pick = i }
        }
        if (pick < 0) return
        val top = hgt.maxOrNull() ?: 0f
        val leaders = hgt.count { it >= top - 0.02f }
        if (leaders != 1) return
        if (hgt[pick] >= top - 0.02f) pass() else fail()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val xs = floatArrayOf(s.cx - s.px(0.16f), s.cx, s.cx + s.px(0.16f))
        val base = s.cy + s.px(0.16f)
        val tall = s.px(0.32f)
        val top = hgt.maxOrNull() ?: 0f
        val leaders = hgt.count { it >= top - 0.02f }
        for (i in 0 until 3) {
            val hh = tall * hgt[i].coerceIn(0f, 1f)
            val lead = leaders == 1 && hgt[i] >= top - 0.02f
            Draw.roundRect(c, xs[i] - s.px(0.035f), base - hh, s.px(0.07f), hh.coerceAtLeast(s.px(0.02f)), s.px(0.02f), if (lead) Palette.lime else Palette.panelHi)
        }
    }

    companion object {
        fun meta() = reflexMeta("peak", "Peak", "Pick the tallest", Palette.lime, IconDrawer { c, cx, cy, size, color ->
            Draw.roundRect(c, cx - size * 0.28f, cy, size * 0.12f, size * 0.2f, size * 0.04f, Palette.alpha(color, 0.5f))
            Draw.roundRect(c, cx - size * 0.06f, cy - size * 0.16f, size * 0.12f, size * 0.36f, size * 0.04f, color)
            Draw.roundRect(c, cx + size * 0.16f, cy - size * 0.04f, size * 0.12f, size * 0.24f, size * 0.04f, Palette.alpha(color, 0.5f))
        }, { PeakGame() })
    }
}

/** Go / no-go. Tap circles. Let squares expire. */
class RoundsGame : ReflexRound(meta()) {
    private var circle = true
    private var t = 0f
    private var limit = 0.8f
    private var done = false

    override val controlHint = "TAP ONLY CIRCLES"

    override fun onDeal() {
        circle = score < 2 || Mathx.rand(2) == 0
        limit = Mathx.lerp(0.85f, 0.36f, ramp())
        t = 0f; done = false
    }

    override fun onStep(dt: Float) {
        if (done) return
        t += dt
        if (t < limit) return
        done = true
        if (circle) fail() else pass()
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (done) return
        done = true
        if (circle) pass() else fail()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        clock(c, s, 1f - t / limit, Palette.violet)
        if (circle) Draw.fillCircle(c, s.cx, s.cy, s.px(0.1f), Palette.violet)
        else Draw.roundRectCentered(c, s.cx, s.cy, s.px(0.18f), s.px(0.18f), s.px(0.02f), Palette.pink)
    }

    companion object {
        fun meta() = reflexMeta("rounds", "Rounds", "Circles only", Palette.violet, IconDrawer { c, cx, cy, size, color ->
            Draw.fillCircle(c, cx - size * 0.18f, cy, size * 0.14f, color)
            Draw.roundRectCentered(c, cx + size * 0.2f, cy, size * 0.26f, size * 0.26f, size * 0.04f, Palette.pink)
        }, { RoundsGame() })
    }
}

/** Red flashes are traps. Tap the gold one. */
class FakeoutGame : ReflexRound(meta()) {
    private var mode = 0
    private var reds = 2
    private var t = 0f

    override val controlHint = "TAP ONLY THE GOLD FLASH"

    override fun onDeal() {
        reds = 1 + (score / 3).coerceAtMost(4)
        mode = 0
        t = Mathx.lerp(0.35f, 0.12f, ramp())
    }

    override fun onStep(dt: Float) {
        t -= dt
        if (t > 0f) return
        val h = ramp()
        when (mode) {
            0 -> if (reds > 0) {
                mode = 1; reds--; t = Mathx.lerp(0.28f, 0.11f, h)
            } else {
                mode = 2; t = Mathx.lerp(0.6f, 0.28f, h)
            }
            1 -> { mode = 0; t = Mathx.lerp(0.24f, 0.08f, h) }
            else -> fail()
        }
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (mode == 2) pass() else fail()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val col = when (mode) {
            1 -> Palette.red
            2 -> Palette.gold
            else -> Palette.panelHi
        }
        Draw.fillCircle(c, s.cx, s.cy, s.px(0.12f), col)
    }

    companion object {
        fun meta() = reflexMeta("fakeout", "Fakeout", "Ignore the red flashes", Palette.gold, IconDrawer { c, cx, cy, size, _ ->
            Draw.fillCircle(c, cx - size * 0.2f, cy, size * 0.12f, Palette.red)
            Draw.fillCircle(c, cx + size * 0.16f, cy, size * 0.16f, Palette.gold)
        }, { FakeoutGame() })
    }
}

/** A digit is the number of taps required before the fuse ends. */
class FuseGame : ReflexRound(meta()) {
    private var need = 1
    private var taps = 0
    private var t = 0f
    private var limit = 1.2f

    override val controlHint = "TAP THE NUMBER OF TIMES SHOWN"

    override fun onDeal() {
        need = when {
            score < 3 -> 1
            score < 8 -> Mathx.randRange(1, 2)
            else -> Mathx.randRange(1, 3)
        }
        taps = 0
        limit = Mathx.lerp(1.45f, 0.7f, ramp())
        t = 0f
    }

    override fun onStep(dt: Float) {
        t += dt
        if (t >= limit) fail()
    }

    override fun onTapWorld(x: Float, y: Float) {
        taps++
        if (taps > need) fail()
        else if (taps == need) pass()
        else engine.haptics.tick()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        clock(c, s, 1f - t / limit, Palette.amber)
        Draw.textCentered(c, "$need", s.cx, s.cy - s.px(0.02f), s.px(0.18f), Palette.amber, Fonts.display)
        val gap = s.px(0.06f)
        val x0 = s.cx - gap * (need - 1) / 2f
        for (i in 0 until need) {
            Draw.fillCircle(c, x0 + i * gap, s.cy + s.px(0.12f), s.px(0.016f), if (i < taps) Palette.amber else Palette.panelHi)
        }
    }

    companion object {
        fun meta() = reflexMeta("fuse", "Fuse", "Tap the count", Palette.amber, IconDrawer { c, cx, cy, size, color ->
            Draw.textCentered(c, "3", cx, cy, size * 0.55f, color, Fonts.display)
        }, { FuseGame() })
    }
}

/** A pip sits off centre. Tap the point mirrored across the middle. */
class MirrorGame : ReflexRound(meta()) {
    private var gx = 0f; private var gy = 0f
    private var tx = 0f; private var ty = 0f
    private var t = 0f; private var limit = 1.2f

    override val controlHint = "TAP THE MIRROR POINT"

    override fun onDeal() {
        val dx = Mathx.rand(sc.px(0.14f), sc.px(0.26f))
        val left = Mathx.rand(2) == 0
        gy = sc.cy + Mathx.rand(-sc.px(0.12f), sc.px(0.16f))
        gx = sc.cx + if (left) -dx else dx
        tx = sc.cx - (gx - sc.cx)
        ty = gy
        limit = Mathx.lerp(1.4f, 0.6f, ramp()); t = 0f
    }

    override fun onStep(dt: Float) { t += dt; if (t >= limit) fail() }

    override fun onTapWorld(x: Float, y: Float) {
        val tol = Mathx.lerp(sc.px(0.09f), sc.px(0.055f), ramp())
        if (Mathx.dist(x, y, tx, ty) <= tol) pass()
        else if (Mathx.dist(x, y, gx, gy) <= sc.px(0.07f)) fail()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        clock(c, s, 1f - t / limit, Palette.blue)
        Draw.line(c, s.cx, s.cy - s.px(0.22f), s.cx, s.cy + s.px(0.22f), Palette.alpha(Palette.text, 0.25f), s.px(0.006f))
        Draw.fillCircle(c, gx, gy, s.px(0.03f), Palette.blue)
        Draw.strokeCircle(c, tx, ty, s.px(0.03f), Palette.alpha(Palette.blue, 0.35f), s.px(0.006f))
    }

    companion object {
        fun meta() = reflexMeta("mirror", "Mirror", "Tap the reflection", Palette.blue, IconDrawer { c, cx, cy, size, color ->
            Draw.line(c, cx, cy - size * 0.3f, cx, cy + size * 0.3f, Palette.alpha(color, 0.5f), size * 0.04f)
            Draw.fillCircle(c, cx - size * 0.2f, cy - size * 0.08f, size * 0.08f, color)
            Draw.strokeCircle(c, cx + size * 0.2f, cy - size * 0.08f, size * 0.08f, color, size * 0.04f)
        }, { MirrorGame() })
    }
}

/** A ring flashes, then you tap where it was. */
class GhostGame : ReflexRound(meta()) {
    private var sx = 0f; private var sy = 0f
    private var phase = 0
    private var t = 0f
    private var show = 0.4f
    private var recall = 0.8f

    override val controlHint = "TAP WHERE THE RING WAS"

    override fun onDeal() {
        val rad = sc.r * 0.32f
        sx = sc.cx + Mathx.rand(-rad, rad)
        sy = sc.cy + Mathx.rand(-rad * 0.6f, rad)
        phase = 0; t = 0f
        show = Mathx.lerp(0.5f, 0.18f, ramp())
        recall = Mathx.lerp(1.05f, 0.48f, ramp())
    }

    override fun onStep(dt: Float) {
        t += dt
        if (phase == 0 && t >= show) { phase = 1; t = 0f }
        else if (phase == 1 && t >= recall) fail()
    }

    override fun onTapWorld(x: Float, y: Float) {
        val tol = Mathx.lerp(sc.px(0.09f), sc.px(0.055f), ramp())
        if (Mathx.dist(x, y, sx, sy) <= tol) pass() else if (phase == 1) fail()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        if (phase == 0) Draw.strokeCircle(c, sx, sy, s.px(0.06f), Palette.violet, s.px(0.014f))
        else clock(c, s, 1f - t / recall, Palette.violet)
    }

    companion object {
        fun meta() = reflexMeta("ghost", "Ghost", "Tap the vanished ring", Palette.violet, IconDrawer { c, cx, cy, size, color ->
            Draw.strokeCircle(c, cx, cy, size * 0.22f, Palette.alpha(color, 0.45f), size * 0.05f)
            Draw.strokeCircle(c, cx + size * 0.08f, cy - size * 0.06f, size * 0.22f, color, size * 0.05f)
        }, { GhostGame() })
    }
}

/** Two pips blink one after the other. Tap the one that blinked first. */
class SoonerGame : ReflexRound(meta()) {
    private var firstLeft = true
    private var phase = 0
    private var t = 0f

    override val controlHint = "TAP THE ONE THAT BLINKED FIRST"

    override fun onDeal() {
        firstLeft = Mathx.rand(2) == 0
        phase = 0
        t = Mathx.lerp(0.36f, 0.16f, ramp())
    }

    override fun onStep(dt: Float) {
        t -= dt
        if (t > 0f) return
        val h = ramp()
        when (phase) {
            0 -> { phase = 1; t = Mathx.lerp(0.28f, 0.1f, h) }
            1 -> { phase = 2; t = Mathx.lerp(0.36f, 0.16f, h) }
            2 -> { phase = 3; t = Mathx.lerp(1.15f, 0.5f, h) }
            else -> fail()
        }
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (phase < 3) return
        val left = Mathx.dist(x, y, sc.cx - sc.px(0.18f), sc.cy) < sc.px(0.09f)
        val right = Mathx.dist(x, y, sc.cx + sc.px(0.18f), sc.cy) < sc.px(0.09f)
        if (!left && !right) return
        if (left == firstLeft && !right) pass() else fail()
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg); Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        fun on(left: Boolean): Boolean {
            val isFirst = left == firstLeft
            return (phase == 0 && isFirst) || (phase == 2 && !isFirst)
        }
        Draw.fillCircle(c, s.cx - s.px(0.18f), s.cy, s.px(0.045f), if (on(true)) Palette.gold else Palette.panelHi)
        Draw.fillCircle(c, s.cx + s.px(0.18f), s.cy, s.px(0.045f), if (on(false)) Palette.gold else Palette.panelHi)
        if (phase == 3) clock(c, s, (t / Mathx.lerp(1.15f, 0.5f, ramp())).coerceIn(0f, 1f))
    }

    companion object {
        fun meta() = reflexMeta("sooner", "Sooner", "Remember the first blink", Palette.gold, IconDrawer { c, cx, cy, size, _ ->
            Draw.fillCircle(c, cx - size * 0.18f, cy, size * 0.12f, Palette.gold)
            Draw.fillCircle(c, cx + size * 0.18f, cy, size * 0.12f, Palette.alpha(Palette.gold, 0.35f))
        }, { SoonerGame() })
    }
}
