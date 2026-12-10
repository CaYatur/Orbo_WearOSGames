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
import kotlin.math.max
import kotlin.math.min

/**
 * Tower — the swinging block stays up high. Tap the bottom crescent to drop it.
 * Overlap the block below to score. First to four drops wins. A miss costs a life.
 */
class TowerGame : PartyGame(meta()) {

    private val points = IntArray(4)
    private val lives = IntArray(4)
    private var turn = 0
    private var phase = 0f
    private var speed = 1.5f
    private var bw = 1f
    private var bx = 0f
    private val stackX = FloatArray(6)
    private val stackW = FloatArray(6)
    private var nstack = 0

    override val controlHint = "TAP BELOW TO DROP THE BLOCK"

    override fun onReset() {
        points.fill(0)
        for (i in lives.indices) lives[i] = if (i < seats) 2 else 0
        turn = 0
        fresh()
    }

    private fun fresh() {
        nstack = 1
        stackX[0] = sc.cx
        stackW[0] = sc.px(0.22f)
        bw = sc.px(0.18f)
        speed = 1.5f
        phase = 0f
    }

    private fun next() {
        repeat(seats) {
            turn = (turn + 1) % seats
            if (lives[turn] > 0) return
        }
    }

    override fun onStep(dt: Float) {
        phase += speed * dt
        bx = sc.cx + Mathx.sinf(phase) * sc.px(0.16f)
    }

    override fun onTapWorld(x: Float, y: Float) {
        if (y < sc.h * 0.62f || lives[turn] <= 0) return
        val top = nstack - 1
        val left = max(bx - bw / 2f, stackX[top] - stackW[top] / 2f)
        val right = min(bx + bw / 2f, stackX[top] + stackW[top] / 2f)
        val overlap = right - left
        if (overlap >= bw * 0.28f && overlap > sc.px(0.03f)) {
            bw = overlap
            if (nstack < stackX.size) {
                stackX[nstack] = (left + right) / 2f
                stackW[nstack] = bw
                nstack++
            }
            points[turn]++
            engine.sfx.coin(); engine.haptics.light()
            if (points[turn] >= 4) crown(turn, points[turn])
            else { speed = (speed + 0.12f).coerceAtMost(3.2f); next() }
        } else {
            lives[turn]--
            engine.sfx.fail(); engine.haptics.error(); flash(Palette.red, 0.3f)
            val leftWho = sole(lives)
            if (leftWho >= 0) crown(leftWho, points[leftWho].coerceAtLeast(1))
            else { fresh(); next() }
        }
    }

    override fun onDraw(c: Canvas, s: ScreenInfo) {
        Draw.background(c, Palette.bg)
        Draw.vignette(c, s, Palette.bgSoft, Palette.bg)
        if (state == GState.READY) return
        val base = s.h * 0.58f
        val bh = s.px(0.045f)
        for (i in 0 until nstack) {
            val y = base - (i + 1) * bh
            Draw.roundRectCentered(c, stackX[i], y, stackW[i], bh * 0.8f, s.px(0.008f), Palette.alpha(accent, 0.85f))
        }
        val swingY = base - (nstack + 1) * bh
        Draw.roundRectCentered(c, bx, swingY, bw, bh * 0.8f, s.px(0.008f), PartyUi.color(turn))
        Draw.arc(c, s.cx, s.cy, s.px(0.40f), 52f, 76f, Palette.alpha(Palette.text, 0.35f), s.px(0.014f))
        Draw.textCentered(c, Loc.t(PartyUi.name(turn)), s.cx, s.h * 0.22f, s.px(0.04f), PartyUi.color(turn), Fonts.bodyBold)
        PartyUi.drawPoints(c, s, seats, points, s.h * 0.16f)
    }

    companion object {
        fun meta() = GameMeta(
            id = "tower",
            title = "Tower",
            tagline = "Drop the block, pass it on",
            category = Category.PARTY,
            tier = Tier.MINI,
            accent = Palette.mint,
            icon = IconDrawer { c, cx, cy, size, color ->
                Draw.roundRectCentered(c, cx, cy + size * 0.2f, size * 0.7f, size * 0.16f, size * 0.04f, color)
                Draw.roundRectCentered(c, cx - size * 0.06f, cy - size * 0.05f, size * 0.46f, size * 0.16f, size * 0.04f, Palette.text)
                Draw.roundRectCentered(c, cx + size * 0.08f, cy - size * 0.28f, size * 0.3f, size * 0.16f, size * 0.04f, color)
            },
            create = { TowerGame() }
        )
    }
}
