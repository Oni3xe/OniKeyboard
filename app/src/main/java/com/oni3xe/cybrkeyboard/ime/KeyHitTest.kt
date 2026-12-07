package com.oni3xe.cybrkeyboard.ime

/** Axis-aligned key frame in the same space as a touch point (deck coordinates). */
data class KeyBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
}

/**
 * Hit-testing for the key grid. Touches in the gutter between keys still count:
 * each frame is grown by [pad] (half the inter-key gap). When two grown frames
 * overlap, the nearer visual centre wins, so a sloppy tap is not dropped.
 *
 * [liveIds] is the current layout. Anchors from a previous layer (for example
 * `layer-symbols` after the board has switched to `ABC`) must not be hit, or
 * the tap is resolved to a key that no longer exists and is dropped.
 */
object KeyHitTest {
    fun keyAt(
        x: Float,
        y: Float,
        anchors: Map<String, KeyBounds>,
        pad: Float,
        liveIds: Set<String>? = null,
    ): String? {
        if (anchors.isEmpty()) return null
        var best: String? = null
        var bestDist = Float.POSITIVE_INFINITY
        for ((id, rect) in anchors) {
            if (liveIds != null && id !in liveIds) continue
            if (x < rect.left - pad || x > rect.right + pad ||
                y < rect.top - pad || y > rect.bottom + pad
            ) {
                continue
            }
            val dx = x - rect.centerX
            val dy = y - rect.centerY
            val dist = dx * dx + dy * dy
            if (dist < bestDist) {
                bestDist = dist
                best = id
            }
        }
        return best
    }

    fun live(anchors: Map<String, KeyBounds>, liveIds: Set<String>): Map<String, KeyBounds> =
        anchors.filterKeys { it in liveIds }
}
