package com.example.audio

import com.example.domain.model.DrumHit
import com.example.domain.model.DrumStroke
import com.example.domain.model.GeneratedPiece
import com.example.domain.model.InstrumentType
import com.example.domain.model.NoteEvent
import com.example.domain.model.OrnamentType
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

data class RenderedAudio(
    val pcmSamples: ShortArray,
    val sampleRate: Int = PersianDspSynthesizer.SAMPLE_RATE,
    val waveformBins: List<Float>
)

object PersianDspSynthesizer {
    const val SAMPLE_RATE = 44100

    fun renderPiece(piece: GeneratedPiece): RenderedAudio {
        val secondsPerBeat = 60.0 / piece.bpm.coerceIn(45, 180)
        val totalSamples = ((piece.totalBeats * secondsPerBeat + 1.4) * SAMPLE_RATE).toInt()
            .coerceAtLeast(SAMPLE_RATE)
        val mix = DoubleArray(totalSamples)

        // 1. Sympathetic drone / Vakhan (if selected)
        if (piece.droneInstrument != null && !piece.droneInstrument.isPercussion) {
            renderDrone(mix, piece, secondsPerBeat)
        }

        // 2. Lead instrument melody notes
        for (note in piece.notes) {
            val startSample = (note.startBeat * secondsPerBeat * SAMPLE_RATE).toInt()
            val noteSamples = (note.durationBeats * secondsPerBeat * SAMPLE_RATE).toInt()
                .coerceAtLeast(1600)
            val freqHz = piece.dastgah.frequencyHz(note.degreeIndex, note.octaveShift)
            when (piece.leadInstrument) {
                InstrumentType.TAR -> mixTarNote(mix, startSample, noteSamples, freqHz, note)
                InstrumentType.SETAR -> mixSetarNote(mix, startSample, noteSamples, freqHz, note)
                InstrumentType.SANTUR -> mixSanturNote(mix, startSample, noteSamples, freqHz, note)
                InstrumentType.NEY -> mixNeyNote(mix, startSample, noteSamples, freqHz, note)
                InstrumentType.TOMBAK -> mixTarNote(mix, startSample, noteSamples, freqHz, note)
            }
        }

        // 3. Tombak percussion hits
        if (piece.tombakEnabled) {
            for (hit in piece.drumHits) {
                mixTombakHit(mix, hit, secondsPerBeat)
            }
        }

        // Normalize and soft-limit into 16-bit PCM
        var peak = 0.01
        for (s in mix) {
            val a = abs(s)
            if (a > peak) peak = a
        }
        val gain = 0.85 / max(peak, 0.9)
        val pcm = ShortArray(totalSamples)
        for (i in mix.indices) {
            val shaped = tanh(mix[i] * gain * 1.15)
            pcm[i] = (shaped * 32000.0).toInt().coerceIn(-32767, 32767).toShort()
        }

        val bins = computeWaveformBins(pcm, 72)
        return RenderedAudio(pcmSamples = pcm, sampleRate = SAMPLE_RATE, waveformBins = bins)
    }

    private fun renderDrone(mix: DoubleArray, piece: GeneratedPiece, secondsPerBeat: Double) {
        val droneFreq = piece.dastgah.tonicHz * 0.5 // Octave below tonic
        val fifthFreq = piece.dastgah.frequencyHz(4.coerceAtMost(piece.dastgah.intervalsCents.lastIndex), -1)
        val barBeats = piece.rhythmForm.beatsPerBar.toFloat()
        var beat = 0f
        var toggle = false
        while (beat < piece.totalBeats) {
            val startSample = (beat * secondsPerBeat * SAMPLE_RATE).toInt()
            val durSamples = (barBeats * secondsPerBeat * SAMPLE_RATE).toInt()
            val freq = if (toggle) fifthFreq else droneFreq
            val droneNote = NoteEvent(
                startBeat = beat,
                durationBeats = barBeats,
                degreeIndex = 0,
                octaveShift = -1,
                centsFromTonic = 0,
                noteLabel = "",
                velocity = 0.34f
            )
            when (piece.droneInstrument) {
                InstrumentType.SANTUR -> mixSanturNote(mix, startSample, durSamples, freq, droneNote, sustainScale = 1.2)
                InstrumentType.NEY -> mixNeyNote(mix, startSample, durSamples, freq, droneNote)
                else -> mixSetarNote(mix, startSample, durSamples, freq, droneNote, brightness = 0.35)
            }
            toggle = !toggle
            beat += barBeats
        }
    }

    private fun mixTarNote(
        mix: DoubleArray,
        startSample: Int,
        noteSamples: Int,
        freqHz: Double,
        note: NoteEvent,
        sustainTailSamples: Int = (SAMPLE_RATE * 0.55).toInt()
    ) {
        val totalLen = noteSamples + sustainTailSamples
        val period = (SAMPLE_RATE / freqHz).toInt().coerceIn(8, 2400)
        val ring = DoubleArray(period)
        val rng = Random((freqHz * 100).toInt() + startSample)

        // Plectrum excitation burst with warm Tar skin body
        for (i in 0 until period) {
            val harmonic = sin(2.0 * PI * i / period) * 0.45 +
                sin(4.0 * PI * i / period) * 0.22
            ring[i] = (rng.nextDouble() * 2.0 - 1.0) * 0.58 + harmonic
        }

        val amp = note.velocity * 0.72
        var idx = 0
        var prev = 0.0
        for (n in 0 until totalLen) {
            val target = startSample + n
            if (target >= mix.size) break

            // Re-pluck slightly if Riz ornament
            if (note.ornament == OrnamentType.RIZ && (n == noteSamples / 3 || n == (2 * noteSamples) / 3)) {
                for (k in 0 until period) {
                    ring[k] += (rng.nextDouble() * 2.0 - 1.0) * 0.25
                }
            }

            val curr = ring[idx]
            // Tar resonance: crisp low-pass Karplus-Strong + slight skin body formant
            val filtered = 0.994 * (0.56 * curr + 0.44 * prev)
            ring[idx] = filtered
            prev = curr
            idx = (idx + 1) % period

            val env = if (n < 90) {
                n / 90.0
            } else if (n < noteSamples) {
                exp(-(n.toDouble() / SAMPLE_RATE) * 1.6)
            } else {
                exp(-(noteSamples.toDouble() / SAMPLE_RATE) * 1.6) *
                    exp(-((n - noteSamples).toDouble() / sustainTailSamples) * 3.8)
            }

            // Subtle Tahrir / Malesh vibrato shimmer
            val tahrirMod = if (note.ornament == OrnamentType.TAHRIR && n in (noteSamples / 4)..(3 * noteSamples / 4)) {
                1.0 + 0.16 * sin(2.0 * PI * 11.0 * n / SAMPLE_RATE)
            } else {
                1.0
            }

            mix[target] += curr * env * amp * tahrirMod
        }
    }

    private fun mixSetarNote(
        mix: DoubleArray,
        startSample: Int,
        noteSamples: Int,
        freqHz: Double,
        note: NoteEvent,
        brightness: Double = 0.62
    ) {
        val totalLen = noteSamples + (SAMPLE_RATE * 0.65).toInt()
        val period = (SAMPLE_RATE / freqHz).toInt().coerceIn(8, 2400)
        val ring = DoubleArray(period)
        val rng = Random((freqHz * 131).toInt() + startSample)

        for (i in 0 until period) {
            val softHarmonic = sin(2.0 * PI * i / period) * 0.55 +
                sin(6.0 * PI * i / period) * 0.14
            ring[i] = (rng.nextDouble() * 2.0 - 1.0) * (0.42 * brightness) + softHarmonic
        }

        val amp = note.velocity * 0.64
        var idx = 0
        var prev = 0.0
        for (n in 0 until totalLen) {
            val target = startSample + n
            if (target >= mix.size) break

            val curr = ring[idx]
            val filtered = 0.992 * (0.50 * curr + 0.50 * prev)
            ring[idx] = filtered
            prev = curr
            idx = (idx + 1) % period

            val attack = min(1.0, n / 160.0)
            val decay = if (n < noteSamples) {
                exp(-(n.toDouble() / SAMPLE_RATE) * 1.9)
            } else {
                exp(-(noteSamples.toDouble() / SAMPLE_RATE) * 1.9) *
                    exp(-((n - noteSamples).toDouble() / (SAMPLE_RATE * 0.45)) * 3.5)
            }
            val malesh = if (note.ornament == OrnamentType.MALESH) {
                1.0 + 0.12 * sin(2.0 * PI * 6.5 * n / SAMPLE_RATE)
            } else {
                1.0
            }
            mix[target] += curr * attack * decay * amp * malesh
        }
    }

    private fun mixSanturNote(
        mix: DoubleArray,
        startSample: Int,
        noteSamples: Int,
        freqHz: Double,
        note: NoteEvent,
        sustainScale: Double = 1.0
    ) {
        val tail = (SAMPLE_RATE * 1.1 * sustainScale).toInt()
        val totalLen = noteSamples + tail
        val amp = note.velocity * 0.48
        val detune = 1.0022 // Double-string chorus shimmer typical of Santur

        for (n in 0 until totalLen) {
            val target = startSample + n
            if (target >= mix.size) break
            val t = n.toDouble() / SAMPLE_RATE

            val attack = min(1.0, n / 45.0)
            val env = exp(-t * (2.2 / sustainScale))
            val shimmerEnv = exp(-t * 5.2)

            val w1 = 2.0 * PI * freqHz * t
            val w2 = 2.0 * PI * freqHz * detune * t
            val fundamental = 0.55 * sin(w1) + 0.45 * sin(w2)
            val overtones = 0.28 * sin(2.0 * w1) * shimmerEnv +
                0.15 * sin(3.0 * w1) * shimmerEnv +
                0.08 * sin(4.02 * w1) * exp(-t * 9.0)

            val rizBounce = if (note.ornament == OrnamentType.RIZ && n in (noteSamples / 2)..(noteSamples / 2 + 400)) {
                1.25
            } else {
                1.0
            }

            mix[target] += (fundamental + overtones) * attack * env * amp * rizBounce
        }
    }

    private fun mixNeyNote(
        mix: DoubleArray,
        startSample: Int,
        noteSamples: Int,
        freqHz: Double,
        note: NoteEvent
    ) {
        val release = (SAMPLE_RATE * 0.18).toInt()
        val totalLen = noteSamples + release
        val amp = note.velocity * 0.55
        val rng = Random(startSample + freqHz.toInt())
        var phase = 0.0
        var prevNoise = 0.0

        for (n in 0 until totalLen) {
            val target = startSample + n
            if (target >= mix.size) break
            val t = n.toDouble() / SAMPLE_RATE

            val attack = min(1.0, n / (SAMPLE_RATE * 0.08))
            val relEnv = if (n > noteSamples) {
                exp(-((n - noteSamples).toDouble() / release) * 3.5)
            } else {
                1.0
            }
            val vib = sin(2.0 * PI * 5.2 * t) * (if (t > 0.12) 0.009 else 0.0)
            val tahrirFlip = if (note.ornament == OrnamentType.TAHRIR && t in 0.18..0.34) {
                0.055 * sin(2.0 * PI * 14.0 * t)
            } else {
                0.0
            }
            val instFreq = freqHz * (1.0 + vib + tahrirFlip)
            phase += 2.0 * PI * instFreq / SAMPLE_RATE

            // Warm odd harmonics + gentle breathy air noise
            val body = 0.72 * sin(phase) + 0.20 * sin(3.0 * phase) + 0.07 * sin(2.0 * phase)
            val rawNoise = rng.nextDouble() * 2.0 - 1.0
            val breath = 0.70 * prevNoise + 0.30 * rawNoise
            prevNoise = breath

            mix[target] += (body + breath * 0.14) * attack * relEnv * amp
        }
    }

    private fun mixTombakHit(mix: DoubleArray, hit: DrumHit, secondsPerBeat: Double) {
        val startSample = (hit.beat * secondsPerBeat * SAMPLE_RATE).toInt()
        val rng = Random(startSample + hit.stroke.ordinal * 97)
        when (hit.stroke) {
            DrumStroke.TOM -> {
                val len = (SAMPLE_RATE * 0.24).toInt()
                var phase = 0.0
                for (n in 0 until len) {
                    val target = startSample + n
                    if (target >= mix.size) break
                    val t = n.toDouble() / SAMPLE_RATE
                    val f = 62.0 + 95.0 * exp(-t * 28.0)
                    phase += 2.0 * PI * f / SAMPLE_RATE
                    val env = min(1.0, n / 40.0) * exp(-t * 14.5)
                    mix[target] += sin(phase) * env * hit.velocity * 0.58
                }
            }
            DrumStroke.BAK -> {
                val len = (SAMPLE_RATE * 0.085).toInt()
                var lp = 0.0
                for (n in 0 until len) {
                    val target = startSample + n
                    if (target >= mix.size) break
                    val t = n.toDouble() / SAMPLE_RATE
                    val click = sin(2.0 * PI * 760.0 * t) * exp(-t * 55.0)
                    val noise = rng.nextDouble() * 2.0 - 1.0
                    lp = 0.55 * lp + 0.45 * noise
                    val env = exp(-t * 44.0)
                    mix[target] += (click * 0.5 + (noise - lp) * 0.55) * env * hit.velocity * 0.46
                }
            }
            DrumStroke.PALANG -> {
                val len = (SAMPLE_RATE * 0.10).toInt()
                var phase = 0.0
                for (n in 0 until len) {
                    val target = startSample + n
                    if (target >= mix.size) break
                    val t = n.toDouble() / SAMPLE_RATE
                    val f = 145.0 + 115.0 * exp(-t * 36.0)
                    phase += 2.0 * PI * f / SAMPLE_RATE
                    val env = exp(-t * 26.0)
                    mix[target] += sin(phase) * env * hit.velocity * 0.38
                }
            }
            DrumStroke.RIZ -> {
                // 3 quick finger-roll taps
                for (tap in 0 until 3) {
                    val offset = tap * (SAMPLE_RATE * 0.042).toInt()
                    val len = (SAMPLE_RATE * 0.05).toInt()
                    for (n in 0 until len) {
                        val target = startSample + offset + n
                        if (target >= mix.size) break
                        val t = n.toDouble() / SAMPLE_RATE
                        val snap = sin(2.0 * PI * 540.0 * t) + (rng.nextDouble() * 2.0 - 1.0) * 0.45
                        val env = exp(-t * 48.0)
                        mix[target] += snap * env * hit.velocity * 0.28
                    }
                }
            }
        }
    }

    private fun computeWaveformBins(pcm: ShortArray, binCount: Int): List<Float> {
        if (pcm.isEmpty() || binCount <= 0) return List(binCount) { 0.1f }
        val step = (pcm.size / binCount).coerceAtLeast(1)
        val bins = MutableList(binCount) { 0f }
        var maxVal = 0.01f
        for (b in 0 until binCount) {
            val from = b * step
            val to = min(pcm.size, from + step)
            var sum = 0f
            for (i in from until to step 4) {
                sum += abs(pcm[i].toFloat()) / 32768f
            }
            val count = ((to - from) / 4).coerceAtLeast(1)
            val avg = sum / count
            bins[b] = avg
            if (avg > maxVal) maxVal = avg
        }
        return bins.map { (it / maxVal).coerceIn(0.12f, 1f) }
    }

    fun writeWavFile(rendered: RenderedAudio, outputFile: File) {
        outputFile.parentFile?.mkdirs()
        val dataSize = rendered.pcmSamples.size * 2
        val byteRate = rendered.sampleRate * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // Subchunk1Size (PCM)
            putShort(1.toShort()) // AudioFormat = 1 (PCM)
            putShort(1.toShort()) // NumChannels = 1 (Mono)
            putInt(rendered.sampleRate)
            putInt(byteRate)
            putShort(2.toShort()) // BlockAlign
            putShort(16.toShort()) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }

        val audioBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (sample in rendered.pcmSamples) {
            audioBytes.putShort(sample)
        }

        FileOutputStream(outputFile).use { fos ->
            fos.write(header.array())
            fos.write(audioBytes.array())
        }
    }
}
