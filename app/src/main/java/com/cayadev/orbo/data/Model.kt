package com.cayadev.orbo.data

import android.graphics.Canvas
import com.cayadev.orbo.engine.Palette
import com.cayadev.orbo.engine.Scene

/** Top-level groupings shown on the home screen. */
enum class Category(val title: String, val accent: Int) {
    FEATURED("Featured", Palette.gold),
    ARCADE("Arcade", Palette.mint),
    ACTION("Action", Palette.orange),
    REFLEX("Reflex", Palette.cyan),
    PUZZLE("Puzzle", Palette.violet),
    BRAIN("Brain", Palette.amber),
    STRATEGY("Strategy", Palette.lime),
    CLASSIC("Classic", Palette.pink),
    PARTY("Party", 0xFFFF6BCB.toInt()),
    SPORT("Sport", 0xFF3DDC97.toInt()),
    FOCUS("Focus", 0xFF8EB6FF.toInt()),
    ARC("Arc", 0xFFFF7A59.toInt()),
    TOOLS("Tools", Palette.blue);
}

enum class Tier { MINI, BIG, FLAGSHIP, TOOL }

/** Drawn vector icon for a game tile (asset-free, crisp at any size). */
fun interface IconDrawer {
    fun draw(c: Canvas, cx: Float, cy: Float, size: Float, color: Int)
}

class GameMeta(
    val id: String,
    val title: String,
    val tagline: String,
    val category: Category,
    val tier: Tier,
    val accent: Int,
    val icon: IconDrawer,
    val create: () -> Scene,
    /** Also surfaced in the FEATURED showcase row (in addition to its primary category). */
    val featured: Boolean = false,
    /** Second category list this title appears in. It is still one game. */
    val alsoIn: Category? = null,
    /** Launch hook when the row was opened from a specific category. */
    val openFrom: ((Category) -> Scene)? = null
) {
    fun open(from: Category): Scene = openFrom?.invoke(from) ?: create()
}
