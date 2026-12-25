package com.example.domain.ai

import com.example.domain.model.MoodType
import kotlin.math.abs

data class TextAnalysisResult(
    val cleanedText: String,
    val lineFragments: List<String>,
    val estimatedSyllablesPerLine: Int,
    val inferredMood: MoodType?,
    val tempoOffsetBpm: Int,
    val ornamentIntensity: Float,
    val rhythmicDrive: Float,
    val summaryPersian: String
)

object PersianTextAnalyzer {

    private val melancholicWords = setOf(
        "شب", "غم", "هجر", "هجران", "اشک", "درد", "تنها", "تنهایی", "جدایی",
        "سوخت", "ناله", "غریب", "آه", "خزان", "تاریک", "فراق", "اندوه"
    )
    private val mysticalWords = setOf(
        "عشق", "دل", "جان", "نی", "سماع", "می", "مست", "سحر", "راز", "خلوت",
        "نور", "یار", "عارف", "دریا", "خدا", "آسمان", "سکوت", "ماه", "مهتاب"
    )
    private val joyfulWords = setOf(
        "شاد", "شادی", "طرب", "بهار", "گل", "سبزه", "خنده", "رقص", "جشن",
        "باده", "ساقی", "نوروز", "لبخند", "پروانه", "چمن", "صبح", "آفتاب"
    )
    private val epicWords = setOf(
        "رزم", "کوه", "آتش", "طوفان", "شیر", "تیغ", "خروش", "فریاد", "دلیر",
        "سرفراز", "بیداد", "رعد", "موج", "امید", "ایران", "تخت", "جام"
    )

    private val longVowelChars = setOf('ا', 'آ', 'و', 'ی')

    fun analyze(rawText: String, selectedMood: MoodType): TextAnalysisResult {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            return TextAnalysisResult(
                cleanedText = "",
                lineFragments = emptyList(),
                estimatedSyllablesPerLine = 0,
                inferredMood = null,
                tempoOffsetBpm = 0,
                ornamentIntensity = 0.35f,
                rhythmicDrive = 1.0f,
                summaryPersian = "آهنگسازی مستقیم بر پایه ساختار کلاسیک دستگاه و حال‌وهوای انتخابی"
            )
        }

        val lines = trimmed
            .split('\n', '،', '.', '؛')
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val words = trimmed
            .replace(Regex("[،.؛:؟!«»\\-\\n]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        var melancholicScore = 0
        var mysticalScore = 0
        var joyfulScore = 0
        var epicScore = 0

        for (w in words) {
            if (melancholicWords.any { w.contains(it) }) melancholicScore += 2
            if (mysticalWords.any { w.contains(it) }) mysticalScore += 2
            if (joyfulWords.any { w.contains(it) }) joyfulScore += 2
            if (epicWords.any { w.contains(it) }) epicScore += 2
        }

        val inferred = listOf(
            MoodType.MELANCHOLIC to melancholicScore,
            MoodType.MYSTICAL to mysticalScore,
            MoodType.JOYFUL to joyfulScore,
            MoodType.EPIC to epicScore
        ).maxByOrNull { it.second }?.takeIf { it.second > 0 }?.first

        val avgSyllables = if (lines.isNotEmpty()) {
            lines.map { estimatePersianSyllables(it) }.average().toInt().coerceIn(4, 18)
        } else {
            8
        }

        // Shorter brisk lines push tempo slightly higher; long lyrical lines breathe slower
        val tempoOffset = when {
            avgSyllables <= 7 -> 6
            avgSyllables >= 13 -> -8
            else -> 0
        } + when (inferred) {
            MoodType.JOYFUL -> 6
            MoodType.EPIC -> 4
            MoodType.MELANCHOLIC -> -6
            MoodType.MYSTICAL -> -3
            null -> 0
        }

        val ornamentLevel = when (inferred ?: selectedMood) {
            MoodType.MYSTICAL, MoodType.MELANCHOLIC -> 0.58f
            MoodType.EPIC -> 0.42f
            MoodType.JOYFUL -> 0.30f
        }

        val rhythmicDrive = when {
            inferred == MoodType.EPIC || inferred == MoodType.JOYFUL -> 1.15f
            avgSyllables <= 8 -> 1.08f
            else -> 0.92f
        }

        val moodInsight = inferred?.persianName ?: selectedMood.persianName
        val summary = buildString {
            append("الهام از متن شما («")
            append(lines.firstOrNull()?.take(24) ?: trimmed.take(24))
            if ((lines.firstOrNull()?.length ?: trimmed.length) > 24) append("…")
            append("») • وزن حدود ")
            append(toPersianDigits(avgSyllables))
            append(" هجایی با حس ")
            append(moodInsight)
        }

        // Deterministic hash influence check so different texts alter phrasing naturally
        val signature = abs(trimmed.hashCode() % 7)
        val adjustedOrnament = (ornamentLevel + signature * 0.02f).coerceIn(0.2f, 0.75f)

        return TextAnalysisResult(
            cleanedText = trimmed,
            lineFragments = lines.ifEmpty { listOf(trimmed) },
            estimatedSyllablesPerLine = avgSyllables,
            inferredMood = inferred,
            tempoOffsetBpm = tempoOffset,
            ornamentIntensity = adjustedOrnament,
            rhythmicDrive = rhythmicDrive,
            summaryPersian = summary
        )
    }

    private fun estimatePersianSyllables(line: String): Int {
        val cleaned = line.replace(" ", "")
        if (cleaned.isEmpty()) return 0
        val longVowels = cleaned.count { it in longVowelChars }
        val wordCount = line.split(Regex("\\s+")).count { it.isNotBlank() }
        // Heuristic: Persian syllables ≈ long vowels + short-vowel word nuclei
        return (longVowels + (wordCount * 0.9).toInt()).coerceAtLeast(wordCount)
    }

    fun toPersianDigits(number: Int): String {
        val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        return number.toString().map { ch ->
            if (ch in '0'..'9') persianDigits[ch - '0'] else ch
        }.joinToString("")
    }

    val sampleCouplets: List<Pair<String, String>> = listOf(
        "حافظ" to "شب تاریک و بیم موج و گردابی چنین هایل\nکجا دانند حال ما سبکباران ساحل‌ها",
        "مولانا" to "بشنو این نی چون شکایت می‌کند\nاز جدایی‌ها حکایت می‌کند",
        "سعدی" to "به جهان خرم از آنم که جهان خرم از اوست\nعاشقم بر همه عالم که همه عالم از اوست",
        "خیام" to "برخیز و مخور غم جهان گذران\nبنشین و دمی به شادمانی گذران"
    )
}
