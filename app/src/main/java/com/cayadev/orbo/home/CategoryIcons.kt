package com.cayadev.orbo.home

import android.graphics.Canvas
import com.cayadev.orbo.data.Category
import com.cayadev.orbo.engine.Draw
import com.cayadev.orbo.engine.Mathx

/** Category marks drawn on the canvas. Wear fonts often have no emoji. */
object CategoryIcons {
    fun draw(c: Canvas, cat: Category, cx: Float, cy: Float, size: Float, color: Int) {
        val s = size
        when (cat) {
            Category.FEATURED -> Draw.star(c, cx, cy, s * 0.82f, color)
            Category.ARCADE -> Draw.playTriangle(c, cx, cy, s * 0.72f, color)
            Category.ACTION -> {
                for (k in 0 until 8) {
                    val a = k * Mathx.TAU / 8f
                    Draw.line(
                        c,
                        cx + Mathx.cosf(a) * s * 0.22f, cy + Mathx.sinf(a) * s * 0.22f,
                        cx + Mathx.cosf(a) * s * 0.88f, cy + Mathx.sinf(a) * s * 0.88f,
                        color, s * 0.14f
                    )
                }
            }
            Category.REFLEX -> Draw.polygon(
                c,
                floatArrayOf(
                    cx + s * 0.12f, cx + s * 0.55f, cx + s * 0.08f,
                    cx - s * 0.08f, cx - s * 0.55f, cx - s * 0.02f
                ),
                floatArrayOf(
                    cy - s * 0.9f, cy - s * 0.05f, cy - s * 0.05f,
                    cy + s * 0.9f, cy + s * 0.05f, cy + s * 0.05f
                ),
                color
            )
            Category.PUZZLE -> Draw.polygon(
                c,
                floatArrayOf(cx, cx + s * 0.72f, cx, cx - s * 0.72f),
                floatArrayOf(cy - s * 0.9f, cy, cy + s * 0.9f, cy),
                color
            )
            Category.BRAIN -> {
                Draw.fillCircle(c, cx, cy, s * 0.16f, color)
                for (k in 0 until 4) {
                    val a = k * Mathx.TAU / 4f - Mathx.TAU / 8f
                    Draw.fillCircle(c, cx + Mathx.cosf(a) * s * 0.55f, cy + Mathx.sinf(a) * s * 0.55f, s * 0.18f, color)
                }
            }
            Category.STRATEGY -> {
                Draw.roundRectCentered(c, cx, cy + s * 0.12f, s * 0.78f, s * 0.62f, s * 0.08f, color)
                Draw.roundRectCentered(c, cx - s * 0.28f, cy - s * 0.38f, s * 0.2f, s * 0.32f, s * 0.04f, color)
                Draw.roundRectCentered(c, cx, cy - s * 0.46f, s * 0.2f, s * 0.4f, s * 0.04f, color)
                Draw.roundRectCentered(c, cx + s * 0.28f, cy - s * 0.38f, s * 0.2f, s * 0.32f, s * 0.04f, color)
            }
            Category.CLASSIC -> Draw.polygon(
                c,
                floatArrayOf(
                    cx - s * 0.8f, cx - s * 0.45f, cx - s * 0.15f, cx,
                    cx + s * 0.15f, cx + s * 0.45f, cx + s * 0.8f, cx + s * 0.55f, cx - s * 0.55f
                ),
                floatArrayOf(
                    cy + s * 0.15f, cy - s * 0.55f, cy + s * 0.05f, cy - s * 0.85f,
                    cy + s * 0.05f, cy - s * 0.55f, cy + s * 0.15f, cy + s * 0.45f, cy + s * 0.45f
                ),
                color
            )
            Category.PARTY -> {
                Draw.fillCircle(c, cx - s * 0.28f, cy - s * 0.22f, s * 0.22f, color)
                Draw.fillCircle(c, cx + s * 0.32f, cy - s * 0.08f, s * 0.22f, color)
                Draw.roundRectCentered(c, cx - s * 0.22f, cy + s * 0.38f, s * 0.42f, s * 0.28f, s * 0.12f, color)
                Draw.roundRectCentered(c, cx + s * 0.28f, cy + s * 0.46f, s * 0.42f, s * 0.28f, s * 0.12f, color)
            }
            Category.SPORT -> {
                Draw.strokeCircle(c, cx, cy, s * 0.62f, color, s * 0.1f)
                Draw.arc(c, cx, cy, s * 0.62f, 200f, 140f, color, s * 0.08f)
                Draw.line(c, cx - s * 0.62f, cy, cx + s * 0.62f, cy, color, s * 0.08f)
            }
            Category.FOCUS -> {
                Draw.strokeCircle(c, cx, cy, s * 0.34f, color, s * 0.1f)
                Draw.strokeCircle(c, cx, cy, s * 0.72f, color, s * 0.1f)
                Draw.fillCircle(c, cx, cy, s * 0.1f, color)
            }
            Category.ARC -> {
                Draw.arc(c, cx, cy, s * 0.62f, 30f, 300f, color, s * 0.12f)
                Draw.fillCircle(c, cx + s * 0.62f, cy, s * 0.16f, color)
            }
            Category.TOOLS -> {
                Draw.roundRectCentered(c, cx, cy - s * 0.05f, s * 0.28f, s * 1.15f, s * 0.08f, color)
                Draw.polygon(
                    c,
                    floatArrayOf(cx - s * 0.2f, cx + s * 0.2f, cx),
                    floatArrayOf(cy + s * 0.48f, cy + s * 0.48f, cy + s * 0.92f),
                    color
                )
            }
        }
    }
}
