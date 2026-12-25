package com.example.domain.ai

import com.example.domain.model.DastgahType
import com.example.domain.model.DrumHit
import com.example.domain.model.DrumStroke
import com.example.domain.model.GeneratedPiece
import com.example.domain.model.InstrumentType
import com.example.domain.model.MoodType
import com.example.domain.model.NoteEvent
import com.example.domain.model.OrnamentType
import com.example.domain.model.RhythmForm
import kotlin.math.abs
import kotlin.random.Random

object OfflineRadifComposer {

    fun compose(
        dastgah: DastgahType,
        mood: MoodType,
        rhythmForm: RhythmForm,
        leadInstrument: InstrumentType,
        droneInstrument: InstrumentType?,
        tombakEnabled: Boolean,
        userBpm: Int,
        poetryText: String,
        customTitle: String = "",
        seedOverride: Long? = null
    ): GeneratedPiece {
        val textAnalysis = PersianTextAnalyzer.analyze(poetryText, mood)
        val effectiveBpm = (userBpm + textAnalysis.tempoOffsetBpm).coerceIn(52, 160)

        val seed = seedOverride ?: (
            System.currentTimeMillis() xor
                dastgah.name.hashCode().toLong() xor
                mood.name.hashCode().toLong() xor
                poetryText.hashCode().toLong()
            )
        val rng = Random(seed)

        val barBeats = rhythmForm.beatsPerBar.toFloat()
        val totalBars = when (rhythmForm) {
            RhythmForm.AVAZ -> 8
            RhythmForm.KERESHMEH -> 10
            RhythmForm.PISHDARAMAD -> 8
            RhythmForm.CHAHARMEZRAB -> 10
            RhythmForm.RENG -> 10
        }
        val totalBeats = totalBars * barBeats

        val notes = mutableListOf<NoteEvent>()
        var currentBeat = 0f
        var prevDegree = dastgah.istDegree
        var currDegree = dastgah.shahedDegree
        var prevOctave = 0

        val lines = textAnalysis.lineFragments
        var lineIdx = 0

        while (currentBeat < totalBeats - 0.25f) {
            val progress = currentBeat / totalBeats
            val gushehSection = when {
                progress < 0.34f -> dastgah.iconicGushehs.getOrElse(0) { "درآمد" }
                progress < 0.72f -> dastgah.iconicGushehs.getOrElse(1) { "اوج" }
                else -> dastgah.iconicGushehs.getOrElse(3) { "فرود" }
            }

            // Determine phrase register and target note by Radif section
            val targetDegree = when {
                progress < 0.30f -> dastgah.shahedDegree
                progress < 0.72f -> (dastgah.shahedDegree + 2).coerceAtMost(6)
                else -> dastgah.istDegree
            }

            val nextDegree = if (progress > 0.88f) {
                // Authentic Persian Forud cadence: step down toward Ist (Finalis)
                when {
                    currDegree > dastgah.istDegree + 1 -> currDegree - 1
                    currDegree == dastgah.istDegree + 1 -> dastgah.istDegree
                    else -> dastgah.istDegree
                }
            } else {
                pickNextRadifDegree(
                    current = currDegree,
                    previous = prevDegree,
                    target = targetDegree,
                    shahed = dastgah.shahedDegree,
                    rng = rng
                )
            }

            val octaveShift = when {
                progress in 0.42f..0.70f && nextDegree >= 5 -> if (rng.nextFloat() < 0.45f) 1 else 0
                progress > 0.82f -> 0
                else -> if (prevOctave == 1 && nextDegree >= 4 && rng.nextFloat() < 0.4f) 1 else 0
            }

            val dur = pickNoteDuration(
                rhythmForm = rhythmForm,
                mood = textAnalysis.inferredMood ?: mood,
                remainingBeats = totalBeats - currentBeat,
                isPhraseEnd = progress > 0.90f && nextDegree == dastgah.istDegree,
                rng = rng
            )

            val ornament = when {
                dur >= 1.5f && rng.nextFloat() < textAnalysis.ornamentIntensity -> OrnamentType.TAHRIR
                rhythmForm == RhythmForm.CHAHARMEZRAB && dur >= 0.75f && rng.nextFloat() < 0.35f -> OrnamentType.RIZ
                leadInstrument in listOf(InstrumentType.SETAR, InstrumentType.TAR) && rng.nextFloat() < 0.25f -> OrnamentType.MALESH
                else -> OrnamentType.NONE
            }

            val lyricFragment = if (lines.isNotEmpty() && (notes.isEmpty() || notes.size % 6 == 0)) {
                val frag = lines[lineIdx % lines.size]
                lineIdx++
                frag
            } else {
                null
            }

            val baseVelocity = when (mood) {
                MoodType.EPIC -> 0.92f
                MoodType.JOYFUL -> 0.88f
                MoodType.MYSTICAL -> 0.78f
                MoodType.MELANCHOLIC -> 0.74f
            }
            val accentBoost = if (abs(currentBeat % barBeats) < 0.05f) 0.10f else 0f
            val velocity = (baseVelocity + accentBoost + (rng.nextFloat() - 0.5f) * 0.10f).coerceIn(0.45f, 1.0f)

            notes.add(
                NoteEvent(
                    startBeat = currentBeat,
                    durationBeats = dur,
                    degreeIndex = nextDegree,
                    octaveShift = octaveShift,
                    centsFromTonic = dastgah.intervalsCents[nextDegree] + octaveShift * 1200,
                    noteLabel = dastgah.noteNames[nextDegree],
                    velocity = velocity,
                    ornament = ornament,
                    gushehSection = gushehSection,
                    lyricFragment = lyricFragment
                )
            )

            prevDegree = currDegree
            currDegree = nextDegree
            prevOctave = octaveShift
            currentBeat += dur
        }

        // Ensure final cadence ends gracefully on Ist (Finalis)
        if (notes.isNotEmpty() && notes.last().degreeIndex != dastgah.istDegree) {
            val last = notes.last()
            notes[notes.lastIndex] = last.copy(
                degreeIndex = dastgah.istDegree,
                octaveShift = 0,
                centsFromTonic = dastgah.intervalsCents[dastgah.istDegree],
                noteLabel = dastgah.noteNames[dastgah.istDegree],
                gushehSection = "فرود"
            )
        }

        val drumHits = if (tombakEnabled) {
            generateTombakPattern(rhythmForm, totalBeats)
        } else {
            emptyList()
        }

        val title = customTitle.trim().ifEmpty {
            buildAutoTitle(dastgah, mood, textAnalysis.lineFragments.firstOrNull())
        }

        val durationSeconds = (totalBeats * 60f / effectiveBpm) + 1.2f

        return GeneratedPiece(
            title = title,
            dastgah = dastgah,
            mood = mood,
            rhythmForm = rhythmForm,
            leadInstrument = leadInstrument,
            droneInstrument = droneInstrument,
            tombakEnabled = tombakEnabled,
            bpm = effectiveBpm,
            poetryText = textAnalysis.cleanedText,
            aiAnalysisSummary = textAnalysis.summaryPersian,
            notes = notes,
            drumHits = drumHits,
            totalBeats = totalBeats,
            durationSeconds = durationSeconds
        )
    }

    fun generateScalePreview(
        dastgah: DastgahType,
        instrument: InstrumentType
    ): GeneratedPiece {
        val notes = mutableListOf<NoteEvent>()
        var beat = 0f
        // Ascend and descend the full microtonal scale
        val indices = (0..7) + (6 downTo 0)
        for (deg in indices) {
            val safeDeg = deg.coerceIn(0, 7)
            val isCadence = beat > 10f && safeDeg == 0
            val dur = if (isCadence) 2.0f else 1.0f
            notes.add(
                NoteEvent(
                    startBeat = beat,
                    durationBeats = dur,
                    degreeIndex = safeDeg,
                    octaveShift = 0,
                    centsFromTonic = dastgah.intervalsCents[safeDeg],
                    noteLabel = dastgah.noteNames[safeDeg],
                    velocity = if (safeDeg == dastgah.shahedDegree || safeDeg == 0) 0.92f else 0.78f,
                    ornament = if (dastgah.isMicrotonal(safeDeg)) OrnamentType.MALESH else OrnamentType.NONE,
                    gushehSection = "گام ${dastgah.persianName}"
                )
            )
            beat += dur
        }
        val bpm = 96
        return GeneratedPiece(
            title = "گام ربع‌پرده ${dastgah.persianName}",
            dastgah = dastgah,
            mood = MoodType.MYSTICAL,
            rhythmForm = RhythmForm.PISHDARAMAD,
            leadInstrument = instrument,
            droneInstrument = null,
            tombakEnabled = false,
            bpm = bpm,
            poetryText = "",
            aiAnalysisSummary = "پخش زنده فواصل ربع‌پرده دستگاه ${dastgah.persianName}",
            notes = notes,
            drumHits = emptyList(),
            totalBeats = beat,
            durationSeconds = (beat * 60f / bpm) + 0.8f
        )
    }

    private fun pickNextRadifDegree(
        current: Int,
        previous: Int,
        target: Int,
        shahed: Int,
        rng: Random
    ): Int {
        // Stepwise Persian Radif motion (گام‌به‌گام با پرش‌های گاه‌به‌گاه چهارم/پنجم)
        val candidates = mutableListOf<Pair<Int, Float>>()
        for (deg in 0..7) {
            val dist = abs(deg - current)
            var weight = when (dist) {
                0 -> 0.14f
                1 -> 0.42f // Conjunct stepwise motion dominates Persian Radif
                2 -> 0.22f
                3 -> 0.12f
                4 -> 0.06f
                else -> 0.02f
            }
            // Encourage movement toward current Gusheh target or Shahed
            if (deg == target) weight *= 1.45f
            if (deg == shahed) weight *= 1.25f
            // Avoid immediate oscillation back to previous note unless cadence
            if (deg == previous && dist > 0) weight *= 0.65f
            candidates.add(deg to weight)
        }
        val total = candidates.sumOf { it.second.toDouble() }.toFloat()
        var r = rng.nextFloat() * total
        for ((deg, w) in candidates) {
            r -= w
            if (r <= 0f) return deg
        }
        return shahed
    }

    private fun pickNoteDuration(
        rhythmForm: RhythmForm,
        mood: MoodType,
        remainingBeats: Float,
        isPhraseEnd: Boolean,
        rng: Random
    ): Float {
        if (isPhraseEnd || remainingBeats <= 1.25f) {
            return remainingBeats.coerceAtLeast(0.5f)
        }
        val raw = when (rhythmForm) {
            RhythmForm.AVAZ -> listOf(0.75f, 1.0f, 1.5f, 2.0f, 2.5f).random(rng)
            RhythmForm.KERESHMEH -> listOf(0.5f, 0.75f, 1.0f, 1.5f).random(rng)
            RhythmForm.PISHDARAMAD -> listOf(0.5f, 1.0f, 1.0f, 1.5f, 2.0f).random(rng)
            RhythmForm.CHAHARMEZRAB -> listOf(0.333f, 0.5f, 0.5f, 0.75f, 1.0f).random(rng)
            RhythmForm.RENG -> listOf(0.5f, 0.5f, 1.0f, 1.5f).random(rng)
        }
        val scaled = if (mood == MoodType.MELANCHOLIC && rhythmForm == RhythmForm.AVAZ) {
            (raw * 1.15f)
        } else {
            raw
        }
        return scaled.coerceAtMost(remainingBeats)
    }

    private fun generateTombakPattern(form: RhythmForm, totalBeats: Float): List<DrumHit> {
        val hits = mutableListOf<DrumHit>()
        val barBeats = form.beatsPerBar.toFloat()
        var barStart = 0f
        while (barStart < totalBeats - 0.1f) {
            when (form) {
                RhythmForm.CHAHARMEZRAB, RhythmForm.RENG -> {
                    // Classic 6/8 Iranian Tombak groove: Tom - Palang - Bak - Tom - Bak - Riz
                    val pattern = listOf(
                        0.0f to Pair(DrumStroke.TOM, 0.95f),
                        1.0f to Pair(DrumStroke.PALANG, 0.65f),
                        2.0f to Pair(DrumStroke.BAK, 0.85f),
                        3.0f to Pair(DrumStroke.TOM, 0.80f),
                        4.0f to Pair(DrumStroke.BAK, 0.85f),
                        5.0f to Pair(DrumStroke.RIZ, 0.68f)
                    )
                    for ((offset, strokeVel) in pattern) {
                        if (barStart + offset < totalBeats) {
                            hits.add(DrumHit(barStart + offset, strokeVel.first, strokeVel.second))
                        }
                    }
                }
                RhythmForm.KERESHMEH -> {
                    // 3/4 pattern: Tom - Bak - Palang
                    val pattern = listOf(
                        0.0f to Pair(DrumStroke.TOM, 0.92f),
                        1.0f to Pair(DrumStroke.BAK, 0.78f),
                        2.0f to Pair(DrumStroke.PALANG, 0.64f),
                        2.5f to Pair(DrumStroke.RIZ, 0.55f)
                    )
                    for ((offset, strokeVel) in pattern) {
                        if (barStart + offset < totalBeats) {
                            hits.add(DrumHit(barStart + offset, strokeVel.first, strokeVel.second))
                        }
                    }
                }
                RhythmForm.PISHDARAMAD -> {
                    // 4/4 stately Pishdaramad: Tom - Bak - Tom - Bak/Riz
                    val pattern = listOf(
                        0.0f to Pair(DrumStroke.TOM, 0.95f),
                        1.0f to Pair(DrumStroke.BAK, 0.75f),
                        2.0f to Pair(DrumStroke.TOM, 0.82f),
                        3.0f to Pair(DrumStroke.BAK, 0.85f),
                        3.5f to Pair(DrumStroke.RIZ, 0.60f)
                    )
                    for ((offset, strokeVel) in pattern) {
                        if (barStart + offset < totalBeats) {
                            hits.add(DrumHit(barStart + offset, strokeVel.first, strokeVel.second))
                        }
                    }
                }
                RhythmForm.AVAZ -> {
                    // Gentle sparse Tombak punctuation at phrase openings
                    hits.add(DrumHit(barStart, DrumStroke.TOM, 0.62f))
                    if (barStart + 2.5f < totalBeats) {
                        hits.add(DrumHit(barStart + 2.5f, DrumStroke.PALANG, 0.42f))
                    }
                }
            }
            barStart += barBeats
        }
        return hits
    }

    private fun buildAutoTitle(
        dastgah: DastgahType,
        mood: MoodType,
        firstPoemLine: String?
    ): String {
        if (!firstPoemLine.isNullOrBlank()) {
            val snippet = firstPoemLine.split(Regex("\\s+")).take(3).joinToString(" ")
            return "${dastgah.persianName} • $snippet"
        }
        val noun = when (mood) {
            MoodType.MYSTICAL -> "خلوت"
            MoodType.MELANCHOLIC -> "شبانه"
            MoodType.EPIC -> "خروش"
            MoodType.JOYFUL -> "طرب"
        }
        return "$noun ${dastgah.persianName}"
    }
}
