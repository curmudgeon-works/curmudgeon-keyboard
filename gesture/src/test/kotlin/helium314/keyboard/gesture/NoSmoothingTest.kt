// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.gesture

import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The path is not smoothed before it is resampled (2026-12-29): a corner stays where the finger turned. */
class NoSmoothingTest {
    private val geometry = QwertyFixture.geometry

    private fun line(x1: Float, y1: Float, x2: Float, y2: Float, points: Int, t0: Long): List<GesturePoint> =
        (0 until points).map { i ->
            val t = i / (points - 1f)
            GesturePoint(x1 + t * (x2 - x1), y1 + t * (y2 - y1), t0 + i * 10L)
        }

    // q row rightwards, then straight down: a right-angle corner at (750, 60)
    private val raw = line(50f, 60f, 750f, 60f, 30, 0) + line(750f, 60f, 750f, 300f, 12, 300).drop(1)

    private fun distanceToSegment(p: GesturePoint, a: GesturePoint, b: GesturePoint): Float {
        val dx = b.x - a.x; val dy = b.y - a.y
        val len2 = dx * dx + dy * dy
        val t = if (len2 == 0f) 0f else (((p.x - a.x) * dx + (p.y - a.y) * dy) / len2).coerceIn(0f, 1f)
        val x = a.x + t * dx - p.x; val y = a.y + t * dy - p.y
        return sqrt(x * x + y * y)
    }

    /** How far the preprocessed path strays from the path the finger drew, at its worst point, in key widths. */
    private fun worstStray(config: PreprocessorConfig): Float =
        GesturePreprocessor(config).preprocess(raw, geometry).points.maxOf { p ->
            (1 until raw.size).minOf { i -> distanceToSegment(p, raw[i - 1], raw[i]) }
        } / geometry.keyWidth

    @Test fun `every preprocessed point lies on the path the finger drew`() {
        assertTrue(worstStray(PreprocessorConfig()) < 0.005f, "strays ${worstStray(PreprocessorConfig())} key widths")
    }

    @Test fun `the smoothing that is off pulled the corner inwards`() {
        assertTrue(worstStray(PreprocessorConfig(smoothingHalfWindow = 1)) > 0.01f)
    }

    @Test fun `smoothing is off by default, on the device too`() {
        assertEquals(0, PreprocessorConfig().smoothingHalfWindow)
        assertEquals(0, PhoneDecoderFactory.configs().preprocessor.smoothingHalfWindow)
    }
}
