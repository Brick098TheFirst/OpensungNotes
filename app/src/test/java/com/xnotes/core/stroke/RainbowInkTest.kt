package com.xnotes.core.stroke

import com.xnotes.core.geometry.Pt
import com.xnotes.core.infinite.InkPass
import com.xnotes.core.infinite.ItemMesher
import com.xnotes.core.infinite.MeshBuilder
import com.xnotes.core.infinite.StrokeTessellator
import com.xnotes.core.model.Rgba
import com.xnotes.core.model.Stroke
import com.xnotes.core.tools.Tool
import com.xnotes.core.tools.ToolDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RainbowInkTest {
    private fun geometry() = StrokeEngine.build(
        listOf(Sample(0.0, 0.0, 1.0), Sample(30.0, 0.0, 1.0), Sample(30.0, 40.0, 1.0)),
        8.0, false, 0.5, 0.0, 0.0, false, 0.5,
        holdEnds = true,
    )

    @Test fun rainbowFractionsFollowArcLength() {
        val fractions = rainbowFractions(listOf(Pt(0.0, 0.0), Pt(30.0, 0.0), Pt(30.0, 40.0)))
        assertEquals(3.0, fractions.size.toDouble(), 1e-9)
        assertEquals(0.0, fractions[0], 1e-9)
        assertEquals(3.0 / 7.0, fractions[1], 1e-9)
        assertEquals(1.0, fractions[2], 1e-9)
        assertEquals(Rgba(0, 255, 255, 128), rainbowColor(0.5, 128))
    }

    @Test fun ribbonVerticesCarryDifferentRainbowColours() {
        val mesh = StrokeTessellator.tessellate(
            geometry(),
            colorForFraction = { rainbowColor(it).toArgb() },
        )
        assertNotNull(mesh.colors)
        assertEquals(mesh.vertexCount, mesh.colors!!.size)
        assertTrue(mesh.colors!!.distinct().size > 1)
    }

    @Test fun twoPointRainbowRibbonGetsIntermediateColours() {
        val config = ToolDefaults.configFor(Tool.PEN).copy(
            rgba = Rgba(20, 40, 60),
            baseWidth = 8.0,
            rainbow = true,
        )
        val stroke = Stroke(
            Tool.PEN,
            config,
            mutableListOf(Sample(0.0, 0.0, 1.0), Sample(60.0, 0.0, 1.0)),
        )
        val part = ItemMesher.mesh(stroke)!!.parts.single()
        assertEquals(InkPass.TRANSLUCENT, part.pass)
        assertNotNull(part.mesh.colors)
        assertTrue(part.mesh.colors!!.distinct().size > 1)
    }

    @Test fun squareTipRainbowKeepsPerVertexColours() {
        val config = ToolDefaults.configFor(Tool.HIGHLIGHTER).copy(
            rgba = Rgba(20, 40, 60),
            baseWidth = 8.0,
            rainbow = true,
            highlighterSquareTip = true,
        )
        val stroke = Stroke(
            Tool.HIGHLIGHTER,
            config,
            mutableListOf(Sample(0.0, 0.0, 1.0), Sample(60.0, 0.0, 1.0)),
        )
        val mesh = ItemMesher.mesh(stroke)!!.parts.single().mesh
        assertNotNull(mesh.colors)
        assertEquals(mesh.vertexCount, mesh.colors!!.size)
        assertTrue(mesh.colors!!.distinct().size > 1)
    }

    @Test fun translucentRainbowLeavesAlphaToTheMaskedCover() {
        val config = ToolDefaults.configFor(Tool.PEN).copy(
            rgba = Rgba(20, 40, 60, 128),
            baseWidth = 8.0,
            rainbow = true,
        )
        val stroke = Stroke(
            Tool.PEN,
            config,
            mutableListOf(Sample(0.0, 0.0, 1.0), Sample(60.0, 0.0, 1.0)),
        )
        val part = ItemMesher.mesh(stroke)!!.parts.single()
        assertEquals(InkPass.TRANSLUCENT, part.pass)
        assertEquals(128, part.color.a)
        assertTrue(part.mesh.colors!!.all { (it ushr 24) == 255 })
    }

    @Test fun rainbowRunUsesTheWholeCentrelineFraction() {
        val renderer = com.xnotes.core.FakeRenderer()
        renderer.fillRainbowDiskRibbon(
            floatArrayOf(0f, 0f, 10f, 0f, 20f, 0f, 30f, 0f),
            floatArrayOf(1f, 1f, 1f, 1f),
            from = 2,
            count = 1,
            color = Rgba(20, 40, 60),
            totalCount = 4,
        )
        assertEquals(listOf(rainbowColor(2.0 / 3.0)), renderer.circleColors)
    }

    @Test fun packedRangeEntryPointsRejectInvalidRuns() {
        val renderer = com.xnotes.core.FakeRenderer()
        val centers = floatArrayOf(0f, 0f, 10f, 0f)
        val radii = floatArrayOf(1f, 1f)
        val color = Rgba(20, 40, 60)
        val pen = com.xnotes.core.pal.Pen(color, 2.0)
        renderer.fillDiskRibbon(centers, radii, -1, 1, color)
        renderer.fillDiskRibbon(centers, radii, 0, 3, color)
        renderer.fillRainbowDiskRibbon(centers, radii, 1, 2, color)
        renderer.strokePolyline(centers, -1, 2, pen)
        renderer.strokePolyline(centers, 0, 3, pen)
        renderer.strokePolyline(centers, 0, Int.MAX_VALUE, pen)
        assertTrue(renderer.ops.isEmpty())
        assertTrue(renderer.circles.isEmpty())
        assertTrue(renderer.segments.isEmpty())
    }

    @Test fun sparseRainbowRefinementStaysWithinItsTriangleBudget() {
        val config = ToolDefaults.configFor(Tool.PEN).copy(
            rgba = Rgba(20, 40, 60),
            baseWidth = 8.0,
            rainbow = true,
        )
        val stroke = Stroke(
            Tool.PEN,
            config,
            mutableListOf(Sample(0.0, 0.0, 1.0), Sample(60.0, 0.0, 1.0)),
        )
        val raw = StrokeTessellator.tessellate(stroke.geometry())
        val refined = ItemMesher.mesh(stroke)!!.parts.single().mesh
        assertTrue(refined.triangleCount <= maxOf(128, raw.triangleCount * 2))
        assertTrue(refined.colors!!.distinct().size > 1)
    }

    @Test fun dashRunsCarryWholeCentrelineFractions() {
        val points = listOf(Pt(0.0, 0.0), Pt(20.0, 0.0), Pt(40.0, 0.0))
        val runs = MeshBuilder.dashRunsWithFractions(
            points, rainbowFractions(points), dashLength = 10.0, gapLength = 5.0,
        )
        assertEquals(3, runs.size)
        assertEquals(0.0, runs[0].fractions.first(), 1e-9)
        assertEquals(0.25, runs[0].fractions.last(), 1e-9)
        assertEquals(0.375, runs[1].fractions.first(), 1e-9)
        assertEquals(0.625, runs[1].fractions.last(), 1e-9)
        assertEquals(1.0, runs[2].fractions.last(), 1e-9)
    }

    @Test fun dashedRainbowRefinementStaysWithinItsTriangleBudget() {
        val config = ToolDefaults.configFor(Tool.DASHED).copy(
            rgba = Rgba(20, 40, 60),
            baseWidth = 8.0,
            rainbow = true,
            dashLength = 10.0,
            dashGap = 5.0,
        )
        val stroke = Stroke(
            Tool.DASHED,
            config,
            mutableListOf(Sample(0.0, 0.0, 1.0), Sample(60.0, 0.0, 1.0)),
        )
        val raw = StrokeTessellator.tessellateDashed(stroke.geometry(), 10.0, 5.0, 4.0)
        val refined = ItemMesher.mesh(stroke)!!.parts.single().mesh
        assertTrue(refined.triangleCount <= maxOf(128, raw.triangleCount * 2))
        assertTrue(refined.colors!!.distinct().size > 1)
    }
}
