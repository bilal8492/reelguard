package com.reelguard.widget

import kotlin.math.max

/** What fits in the widget, in dp. Kept free of Android classes so it can be unit tested. */
object WidgetLayout {
    const val MEDIUM_WIDTH = 250f
    const val TALL_HEIGHT = 200f

    /** Narrower than this there is no room for a bar between an app's name and its count. */
    const val BARS_WIDTH = 150f

    /** Narrower than this, two columns show only the colour dot and the count. */
    const val NAMED_COLUMNS_WIDTH = 320f

    private const val ROW = 21f
    private const val MIN_RING = 56
    private const val MAX_RING = 104

    // Card padding and spacers do not grow with the font size; the pill and the "Resets" line do.
    private const val FIXED = 40f
    private const val TEXT_LINES = 38f

    /** Height needed to list [apps] rows under the status pill and above the reset time. */
    fun listHeight(
        apps: Int,
        fontScale: Float,
    ): Float = FIXED + (TEXT_LINES + apps * ROW) * max(fontScale, 1f)

    /** Ring size for the tall layout: it shrinks so that every app row still fits below it. */
    fun tallRing(
        height: Float,
        apps: Int,
        fontScale: Float,
    ): Int = (height - listHeight(apps, fontScale)).toInt().coerceIn(MIN_RING, MAX_RING)
}
