// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.gesture

import kotlin.math.abs
import kotlin.math.ln
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Word frequency is added to the shape score (2026-12-29); the multiplied form stays selectable for replays. */
class AddedFrequencyTest {
    private val geometry = QwertyFixture.geometry
    private val vocab = TestVocabulary.vocabulary

    private fun decode(config: DecoderConfig, word: String, seed: Long): Pair<GestureDecoder, List<ScoredWord>> {
        val decoder = GestureDecoder(HybridScorer(), config)
        return decoder to decoder.decode(SyntheticPathGenerator.noisyPath(word, geometry, seed), geometry, vocab, maxResults = 20)
    }

    private fun frequencyWeight(decoder: GestureDecoder, config: DecoderConfig) = 1f + config.frequencyEmphasisPerKeyPerSecond *
        (decoder.lastSpeedKeysPerSecond - config.frequencyEmphasisFromKeysPerSecond).coerceAtLeast(0f)

    @Test fun `the rank is the shape score plus the frequency cost`() {
        val config = DecoderConfig()
        for (word in listOf("hello", "the", "there", "people")) for (seed in listOf(1L, 7L)) {
            val (decoder, results) = decode(config, word, seed)
            assertTrue(results.size > 1, "$word/$seed: ${results.size} results")
            val lambda = 0.5f * frequencyWeight(decoder, config)
            for (r in results) {
                val expected = r.rawScore + lambda * (255f - r.frequency) / 255f
                assertTrue(abs(r.score - expected) < 1e-4f, "$word/$seed ${r.word}: ${r.score}, expected $expected")
            }
            assertEquals(results.sortedBy { it.score }, results)
        }
    }

    @Test fun `a more common word costs less, by the same amount whatever the shape score`() {
        val (decoder, results) = decode(DecoderConfig(), "hello", 1L)
        val lambda = 0.5f * frequencyWeight(decoder, DecoderConfig())
        val a = results.first(); val b = results.first { it.frequency != a.frequency }
        val costGap = (b.score - b.rawScore) - (a.score - a.rawScore)
        assertTrue(abs(costGap - lambda * (a.frequency - b.frequency) / 255f) < 1e-4f)
    }

    @Test fun `mode 0 is the multiplied form the decoder had until then`() {
        val config = DecoderConfig(priorMode = 0)
        val (decoder, results) = decode(config, "hello", 1L)
        val max = vocab.maxWeight(config.learnedBoost, config.learnedWords).toFloat()
        for (r in results) {
            val expected = r.rawScore * (frequencyWeight(decoder, config) * ln(max / r.frequency) + 1f)
            assertTrue(abs(r.score - expected) < 1e-4f, "${r.word}: ${r.score}, expected $expected")
        }
    }

    @Test fun `added is the default, on the device too`() {
        assertEquals(1, DecoderConfig().priorMode)
        assertEquals(0.5f, DecoderConfig().priorWeight)
        assertEquals(1, PhoneDecoderFactory.configs().decoder.priorMode)
        assertEquals(0.5f, PhoneDecoderFactory.configs().decoder.priorWeight)
    }
}
