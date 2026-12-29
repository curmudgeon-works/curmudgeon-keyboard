// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.gesture

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The learned-word boost is 24 (2026-12-29; 64 until then): a word used once no longer outranks a clearly more common word. */
class LearnedBoostDefaultTest {
    private fun node(v: Vocabulary, word: String) =
        v.wordsByEnds(word.first().lowercaseChar(), word.last().lowercaseChar()).single { it.word.equals(word, ignoreCase = true) }

    @Test fun `the default is 24, in the decoder and on the device`() {
        assertEquals(24, PhoneDecoderFactory.DEFAULT_HISTORY_BOOST)
        assertEquals(24, DecoderConfig().learnedBoost)
        assertEquals(24, PhoneDecoderFactory.Settings().historyBoost)
        assertEquals(24, PhoneDecoderFactory.configs().decoder.learnedBoost)
        assertEquals(0, PhoneDecoderFactory.DEFAULT_HISTORY_BOOST % 8) // a stop of the setting's slider (steps of 8)
    }

    @Test fun `a word learned once stays below a clearly more common dictionary word`() {
        // the dictionary's line 159 and lounge 104; the device's learned weight after one use is 111
        val v = Vocabulary(listOf("line" to 159, "lounge" to 104))
        v.addLearned("lounge", 111)
        val boost = DecoderConfig().learnedBoost
        assertEquals(135, node(v, "lounge").weight(boost, true))
        assertTrue(node(v, "lounge").weight(boost, true) < node(v, "line").weight(boost, true))
        assertTrue(node(v, "lounge").weight(64, true) > node(v, "line").weight(64, true)) // as it was: 175 over 159
        // a word used ten times (learned weight 140) still passes it
        v.addLearned("lounge", 140)
        assertTrue(node(v, "lounge").weight(boost, true) > node(v, "line").weight(boost, true))
    }
}
