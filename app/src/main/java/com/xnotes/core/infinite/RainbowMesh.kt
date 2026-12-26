package com.xnotes.core.infinite

import com.xnotes.core.geometry.Pt

/**
 * Adds colour samples where a rainbow would otherwise be lost by linear interpolation between
 * existing vertices. Geometry is subdivided, not moved: positions and ribbon offsets are lerped,
 * so the silhouette stays the same while the shader receives the intermediate hues.
 */
internal object RainbowMesh {
    private const val MAX_DEPTH = 5
    private const val MIN_TRIANGLE_BUDGET = 128
    private const val TOLERANCE = 3

    fun refine(mesh: MeshData, colorForPoint: (Pt) -> Int): MeshData {
        if (mesh.isEmpty) return mesh
        val sink = Sink(mesh.indices.size)
        val triangleLimit = maxOf(mesh.triangleCount, MIN_TRIANGLE_BUDGET, mesh.triangleCount * 2)
        var changed = mesh.colors == null
        for (t in 0 until mesh.triangleCount) {
            val a = vertex(mesh, mesh.indices[3 * t], colorForPoint)
            val b = vertex(mesh, mesh.indices[3 * t + 1], colorForPoint)
            val c = vertex(mesh, mesh.indices[3 * t + 2], colorForPoint)
            // Reserve one output triangle for every input triangle still to be visited. Without
            // that reserve, reaching the limit early leaves later triangles unable to fit.
            val reserve = mesh.triangleCount - t - 1
            if (split(sink, a, b, c, colorForPoint, 0, triangleLimit, reserve)) changed = true
        }
        return if (changed) sink.build() else mesh
    }

    private data class Vertex(
        val x: Double,
        val y: Double,
        val ox: Double,
        val oy: Double,
        val color: Int,
    )

    private fun vertex(mesh: MeshData, index: Int, colorForPoint: (Pt) -> Int): Vertex {
        val x = mesh.positions[2 * index]
        val y = mesh.positions[2 * index + 1]
        return Vertex(
            x, y,
            mesh.offsets.getOrElse(2 * index) { 0.0 },
            mesh.offsets.getOrElse(2 * index + 1) { 0.0 },
            mesh.colors?.getOrElse(index) { colorForPoint(Pt(x, y)) } ?: colorForPoint(Pt(x, y)),
        )
    }

    /** Split one triangle when its midpoint colours differ from the endpoint interpolation. */
    private fun split(
        sink: Sink,
        a: Vertex,
        b: Vertex,
        c: Vertex,
        colorForPoint: (Pt) -> Int,
        depth: Int,
        triangleLimit: Int,
        reserve: Int,
    ): Boolean {
        // Splitting replaces one triangle by four, so reserve room for all four children,
        // not just the three extra triangles.
        if (depth >= MAX_DEPTH || sink.triangles + reserve + 4 > triangleLimit) {
            sink.add(a, b, c)
            return false
        }
        val ab = midpoint(a, b, colorForPoint)
        val bc = midpoint(b, c, colorForPoint)
        val ca = midpoint(c, a, colorForPoint)
        if (near(ab.color, a.color, b.color) && near(bc.color, b.color, c.color) && near(ca.color, c.color, a.color)) {
            sink.add(a, b, c)
            return false
        }
        split(sink, a, ab, ca, colorForPoint, depth + 1, triangleLimit, reserve + 3)
        split(sink, ab, b, bc, colorForPoint, depth + 1, triangleLimit, reserve + 2)
        split(sink, ca, bc, c, colorForPoint, depth + 1, triangleLimit, reserve + 1)
        split(sink, ab, bc, ca, colorForPoint, depth + 1, triangleLimit, reserve)
        return true
    }

    private fun midpoint(a: Vertex, b: Vertex, colorForPoint: (Pt) -> Int): Vertex {
        val x = (a.x + b.x) / 2.0
        val y = (a.y + b.y) / 2.0
        return Vertex(
            x, y,
            (a.ox + b.ox) / 2.0,
            (a.oy + b.oy) / 2.0,
            colorForPoint(Pt(x, y)),
        )
    }

    private fun near(actual: Int, a: Int, b: Int): Boolean {
        fun channel(shift: Int): Boolean {
            val x = (a ushr shift) and 0xff
            val y = (b ushr shift) and 0xff
            val expected = (x + y) / 2
            val value = (actual ushr shift) and 0xff
            return kotlin.math.abs(value - expected) <= TOLERANCE
        }
        return channel(24) && channel(16) && channel(8) && channel(0)
    }

    /** Non-indexed output keeps refined edges independent, just like the existing gradient fill. */
    private class Sink(hint: Int) {
        private var xs = DoubleArray(maxOf(48, hint * 2))
        private var offsets = DoubleArray(maxOf(48, hint * 2))
        private var colors = IntArray(maxOf(24, hint))
        private var count = 0

        val triangles: Int get() = count / 3

        fun add(a: Vertex, b: Vertex, c: Vertex) {
            grow(3)
            put(a)
            put(b)
            put(c)
        }

        private fun put(v: Vertex) {
            xs[2 * count] = v.x
            xs[2 * count + 1] = v.y
            offsets[2 * count] = v.ox
            offsets[2 * count + 1] = v.oy
            colors[count] = v.color
            count++
        }

        private fun grow(more: Int) {
            if (count + more <= colors.size) return
            var size = colors.size
            while (size < count + more) size *= 2
            xs = xs.copyOf(size * 2)
            offsets = offsets.copyOf(size * 2)
            colors = colors.copyOf(size)
        }

        fun build(): MeshData = MeshData(
            xs.copyOf(2 * count),
            offsets.copyOf(2 * count),
            IntArray(count) { it },
            colors.copyOf(count),
        )
    }
}
