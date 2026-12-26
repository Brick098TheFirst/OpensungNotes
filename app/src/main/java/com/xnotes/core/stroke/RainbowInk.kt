package com.xnotes.core.stroke

import com.xnotes.core.geometry.Pt
import com.xnotes.core.model.Rgba

/** The rainbow pen's fixed stops, from red through violet and back to red. */
val RAINBOW_STOPS: List<Rgba> = listOf(
    Rgba(255, 0, 0, 255),
    Rgba(255, 255, 0, 255),
    Rgba(0, 255, 0, 255),
    Rgba(0, 255, 255, 255),
    Rgba(0, 0, 255, 255),
    Rgba(255, 0, 255, 255),
    Rgba(255, 0, 0, 255),
)

/** Colour at one fraction of the rainbow ramp. */
fun rainbowColor(fraction: Double, alpha: Int = 255): Rgba {
    val t = ((fraction % 1.0) + 1.0) % 1.0
    val scaled = t * (RAINBOW_STOPS.size - 1)
    val index = scaled.toInt().coerceIn(0, RAINBOW_STOPS.lastIndex - 1)
    val f = (scaled - index).coerceIn(0.0, 1.0)
    val a = RAINBOW_STOPS[index]
    val b = RAINBOW_STOPS[index + 1]
    fun mix(x: Int, y: Int) = (x + (y - x) * f).toInt().coerceIn(0, 255)
    return Rgba(mix(a.r, b.r), mix(a.g, b.g), mix(a.b, b.b), alpha.coerceIn(0, 255))
}

/**
 * A rainbow follows the stroke's own length, not the page or screen. Each vertex therefore gets a
 * fraction along the centreline; the mesh shader interpolates those colours along the ribbon.
 */
/** A reusable arc-length projection, so colouring a whole mesh does not rescan the centreline per vertex. */
internal class RainbowProjection(private val g: RibbonPoints) {
    private val starts: DoubleArray
    private val lengths: DoubleArray
    private val total: Double

    init {
        val n = g.pointCount
        starts = DoubleArray(maxOf(0, n - 1))
        lengths = DoubleArray(maxOf(0, n - 1))
        var traversed = 0.0
        for (i in 0 until n - 1) {
            starts[i] = traversed
            val length = kotlin.math.hypot(g.cx(i + 1) - g.cx(i), g.cy(i + 1) - g.cy(i))
            lengths[i] = length
            traversed += length
        }
        total = traversed
    }

    fun at(point: Pt): Double {
        if (g.pointCount <= 1 || total <= 0.000001) return 0.0
        var bestDistance = Double.POSITIVE_INFINITY
        var bestFraction = 0.0
        for (i in 0 until g.pointCount - 1) {
            val ax = g.cx(i)
            val ay = g.cy(i)
            val dx = g.cx(i + 1) - ax
            val dy = g.cy(i + 1) - ay
            val length2 = dx * dx + dy * dy
            val t = if (length2 <= 1e-12) 0.0 else {
                (((point.x - ax) * dx + (point.y - ay) * dy) / length2).coerceIn(0.0, 1.0)
            }
            val qx = ax + dx * t
            val qy = ay + dy * t
            val distance = (point.x - qx) * (point.x - qx) + (point.y - qy) * (point.y - qy)
            if (distance < bestDistance) {
                bestDistance = distance
                bestFraction = (starts[i] + lengths[i] * t) / total
            }
        }
        return bestFraction.coerceIn(0.0, 1.0)
    }
}

/** Project a point onto a ribbon centreline and return its arc-length fraction. */
fun rainbowFractionAt(g: RibbonPoints, point: Pt): Double = RainbowProjection(g).at(point)

fun rainbowFractions(points: List<Pt>): List<Double> {
    if (points.isEmpty()) return emptyList()
    val distances = DoubleArray(points.size)
    for (i in 1 until points.size) {
        val dx = points[i].x - points[i - 1].x
        val dy = points[i].y - points[i - 1].y
        distances[i] = distances[i - 1] + kotlin.math.hypot(dx, dy)
    }
    val length = distances.last()
    return if (length <= 0.000001) List(points.size) { 0.0 } else distances.map { it / length }
}
