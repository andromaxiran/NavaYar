package com.example

import com.example.audio.PersianDspSynthesizer
import com.example.domain.ai.OfflineRadifComposer
import com.example.domain.ai.PersianTextAnalyzer
import com.example.domain.model.DastgahType
import com.example.domain.model.InstrumentType
import com.example.domain.model.MoodType
import com.example.domain.model.RhythmForm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class NavayarEngineTest {

    @Test
    fun shurQuarterToneFrequencyIsExact() {
        val tonic = DastgahType.SHUR.frequencyHz(0)
        val eKoron = DastgahType.SHUR.frequencyHz(1)
        val ratio = eKoron / tonic
        // 150 cents = 2^(150/1200) ≈ 1.0905077
        assertTrue(abs(ratio - 1.0905077) < 0.0002)
        assertTrue(DastgahType.SHUR.isMicrotonal(1))
    }

    @Test
    fun persianTextAnalyzerDetectsPoetryMoodAndSyllables() {
        val verse = "بشنو این نی چون شکایت می‌کند\nاز جدایی‌ها حکایت می‌کند"
        val result = PersianTextAnalyzer.analyze(verse, MoodType.MYSTICAL)
        assertEquals(2, result.lineFragments.size)
        assertTrue(result.estimatedSyllablesPerLine >= 6)
        assertTrue(result.summaryPersian.contains("الهام از متن شما"))
    }

    @Test
    fun offlineComposerProducesCadentialPieceWithTombakAndDspAudio() {
        val piece = OfflineRadifComposer.compose(
            dastgah = DastgahType.HOMAYOUN,
            mood = MoodType.MELANCHOLIC,
            rhythmForm = RhythmForm.CHAHARMEZRAB,
            leadInstrument = InstrumentType.TAR,
            droneInstrument = InstrumentType.SETAR,
            tombakEnabled = true,
            userBpm = 110,
            poetryText = "شب تاریک و بیم موج و گردابی چنین هایل",
            seedOverride = 42L
        )
        assertTrue(piece.notes.isNotEmpty())
        assertTrue(piece.drumHits.isNotEmpty())
        assertEquals(DastgahType.HOMAYOUN.istDegree, piece.notes.last().degreeIndex)

        val rendered = PersianDspSynthesizer.renderPiece(piece)
        assertTrue(rendered.pcmSamples.size > 44100)
        assertTrue(rendered.pcmSamples.any { abs(it.toInt()) > 500 })

        val tmpWav = File.createTempFile("navayar_test_", ".wav")
        try {
            PersianDspSynthesizer.writeWavFile(rendered, tmpWav)
            assertTrue(tmpWav.length() > 44L)
            val header = tmpWav.readBytes().copyOfRange(0, 4).toString(Charsets.US_ASCII)
            assertEquals("RIFF", header)
        } finally {
            tmpWav.delete()
        }
    }
}
