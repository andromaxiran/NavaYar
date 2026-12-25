package com.example.domain.model

import kotlin.math.pow

enum class DastgahType(
    val persianName: String,
    val moodTag: String,
    val description: String,
    val tonicHz: Double,
    val intervalsCents: List<Int>,
    val noteNames: List<String>,
    val shahedDegree: Int,
    val istDegree: Int,
    val iconicGushehs: List<String>
) {
    SHUR(
        persianName = "شور",
        moodTag = "مادر دستگاه‌ها • عارفانه و حزین",
        description = "بنیادی‌ترین دستگاه موسیقی ایرانی با نت می کُرُن که حس سوز، نیایش و اصالت را القا می‌کند.",
        tonicHz = 293.66, // D4
        intervalsCents = listOf(0, 150, 300, 500, 650, 800, 1000, 1200),
        noteNames = listOf("ر", "می کُرُن 𝄳", "فا", "سل", "لا کُرُن 𝄳", "سی‌بمل", "دو", "ر اوج"),
        shahedDegree = 3,
        istDegree = 0,
        iconicGushehs = listOf("درآمد شور", "شهناز", "قرچه", "فرود")
    ),
    HOMAYOUN(
        persianName = "همایون",
        moodTag = "باشکوه، دراماتیک و شبانه",
        description = "ترکیبی کم‌نظیر از دوم کُرُن و سوم بزرگ که فضایی سنگین، شاهانه و اندیشمندانه می‌سازد.",
        tonicHz = 261.63, // C4 (shifted feel like G Homayoun)
        intervalsCents = listOf(0, 150, 400, 500, 700, 800, 1000, 1200),
        noteNames = listOf("سل", "لا کُرُن 𝄳", "سی‌بکار", "دو", "ر", "می‌بمل", "فا", "سل اوج"),
        shahedDegree = 2,
        istDegree = 0,
        iconicGushehs = listOf("درآمد همایون", "چکاوک", "بیداد", "شوشتری")
    ),
    MAHUR(
        persianName = "ماهور",
        moodTag = "روشن، سرزنده و اشرافی",
        description = "گام متوازن و باصلابت که با مدولاسیون به دلکش حال‌وهوای تغزلی و پرنشاط می‌آفریند.",
        tonicHz = 261.63, // C4
        intervalsCents = listOf(0, 200, 400, 500, 700, 900, 1100, 1200),
        noteNames = listOf("دو", "ر", "می", "فا", "سل", "لا", "سی", "دو اوج"),
        shahedDegree = 4,
        istDegree = 0,
        iconicGushehs = listOf("درآمد ماهور", "داد", "خسروانی", "دلکش")
    ),
    SEGAH(
        persianName = "سه‌گاه",
        moodTag = "شاعرانه، مهربان و پراحساس",
        description = "بر پایه فواصل سوم خنثی و ربع‌پرده؛ یکی از عاطفی‌ترین صداهای موسیقی کلاسیک ایران.",
        tonicHz = 319.86, // E-koron4
        intervalsCents = listOf(0, 150, 350, 500, 700, 850, 1050, 1200),
        noteNames = listOf("می کُرُن 𝄳", "فا", "سل", "لا کُرُن 𝄳", "سی‌بمل", "دو", "ر", "می کُرُن اوج"),
        shahedDegree = 2,
        istDegree = 0,
        iconicGushehs = listOf("درآمد سه‌گاه", "زابل", "مخالف", "مغلوب")
    ),
    CHAHARGAH(
        persianName = "چهارگاه",
        moodTag = "حماسی، پرطنین و پرهیجان",
        description = "دارای دو دانگ متقارن با ربع‌پرده‌های درخشان؛ مناسب برای چهارمضراب‌های پرقدرت و حماسی.",
        tonicHz = 261.63, // C4
        intervalsCents = listOf(0, 150, 400, 500, 700, 850, 1100, 1200),
        noteNames = listOf("دو", "ر کُرُن 𝄳", "می", "فا", "سل", "لا کُرُن 𝄳", "سی", "دو اوج"),
        shahedDegree = 4,
        istDegree = 0,
        iconicGushehs = listOf("درآمد چهارگاه", "زابل", "حصار", "مخالف")
    ),
    NAVA(
        persianName = "نوا",
        moodTag = "آرامش‌بخش، ژرف و متفکرانه",
        description = "دستگاهی با وقار و خلوت‌نشین که به دلیل صمیمیت لحن برای آوازهای شبانه محبوب است.",
        tonicHz = 293.66, // D4
        intervalsCents = listOf(0, 200, 300, 500, 700, 800, 1000, 1200),
        noteNames = listOf("سل", "لا", "سی‌بمل", "دو", "ر", "می‌بمل", "فا", "سل اوج"),
        shahedDegree = 3,
        istDegree = 0,
        iconicGushehs = listOf("درآمد نوا", "نهفت", "عشیران", "نیریز")
    ),
    RAST_PANJGAH(
        persianName = "راست‌پنج‌گاه",
        moodTag = "جامع، موقر و کلاسیک",
        description = "دستگاهی جامع و پخته که پیوند زیبایی میان فواصل ماهور و گوشه‌های نوا و شور برقرار می‌کند.",
        tonicHz = 261.63,
        intervalsCents = listOf(0, 200, 400, 500, 700, 850, 1000, 1200),
        noteNames = listOf("فا", "سل", "لا", "سی‌بمل", "دو", "ر کُرُن 𝄳", "می‌بمل", "فا اوج"),
        shahedDegree = 4,
        istDegree = 0,
        iconicGushehs = listOf("درآمد راست", "پروانه", "عراق", "راوندی")
    ),
    ESFAHAN(
        persianName = "بیات اصفهان",
        moodTag = "عاشقانه، لطیف و نقره‌فام",
        description = "آوازی درخشان از خانواده همایون با نت محسوس سُری که حسی صمیمی و تغزلی دارد.",
        tonicHz = 261.63,
        intervalsCents = listOf(0, 200, 300, 500, 700, 850, 1100, 1200),
        noteNames = listOf("سل", "لا", "سی‌بمل", "دو", "ر", "می کُرُن 𝄳", "فا دیز 𝄲", "سل اوج"),
        shahedDegree = 2,
        istDegree = 0,
        iconicGushehs = listOf("درآمد اصفهان", "جامه‌دران", "عشاق", "سوز و گداز")
    );

    fun frequencyHz(degreeIndex: Int, octaveShift: Int = 0): Double {
        val safeDeg = degreeIndex.coerceIn(0, intervalsCents.lastIndex)
        val totalCents = intervalsCents[safeDeg] + octaveShift * 1200
        return tonicHz * 2.0.pow(totalCents / 1200.0)
    }

    fun isMicrotonal(degreeIndex: Int): Boolean {
        val cents = intervalsCents.getOrElse(degreeIndex) { 0 }
        return cents % 100 != 0
    }
}

enum class InstrumentType(
    val persianName: String,
    val subtitle: String,
    val isPercussion: Boolean = false
) {
    TAR("تار", "مضراب چالاک و طنین پوست"),
    SETAR("سه‌تار", "صدای لطیف و عارفانه"),
    SANTUR("سنتور", "درخشش مضراب و سیم برنجی"),
    NEY("نی", "نفس گرم و تحریر سوزناک"),
    TOMBAK("تمبک", "ضرب تُم، بَک و ریز اصیل", isPercussion = true)
}

enum class MoodType(
    val persianName: String,
    val description: String,
    val defaultTempo: Int,
    val noteDensity: Float
) {
    MYSTICAL("عرفانی و آرام", "جمله‌بندی کشیده و خلوت", 74, 0.72f),
    MELANCHOLIC("حزین و شبانه", "تحریرهای عمیق و فرود سوزناک", 68, 0.78f),
    EPIC("حماسی و پرشور", "ضرباهنگ کوبنده و اوج‌گیر", 112, 1.15f),
    JOYFUL("شاد و مجلسی", "ملودی رقصان و چابک", 124, 1.25f)
}

enum class RhythmForm(
    val persianName: String,
    val meterLabel: String,
    val beatsPerBar: Int,
    val suggestedBpm: Int
) {
    AVAZ("آواز آزاد", "رباتو / بی‌وزن", 4, 72),
    KERESHMEH("کرشمه", "۳/۴ ظریف", 3, 92),
    PISHDARAMAD("پیش‌درآمد", "۴/۴ باوقار", 4, 86),
    CHAHARMEZRAB("چهارمضراب", "۶/۸ چالاک", 6, 126),
    RENG("رِنگ مجلسی", "۶/۸ شاد", 6, 134)
}

enum class OrnamentType(val persianLabel: String) {
    NONE(""),
    TAHRIR("تحریر"),
    RIZ("ریز"),
    MALESH("مالش")
}

enum class DrumStroke {
    TOM,
    BAK,
    PALANG,
    RIZ
}

data class NoteEvent(
    val startBeat: Float,
    val durationBeats: Float,
    val degreeIndex: Int,
    val octaveShift: Int,
    val centsFromTonic: Int,
    val noteLabel: String,
    val velocity: Float,
    val ornament: OrnamentType = OrnamentType.NONE,
    val gushehSection: String = "درآمد",
    val lyricFragment: String? = null
)

data class DrumHit(
    val beat: Float,
    val stroke: DrumStroke,
    val velocity: Float
)

data class GeneratedPiece(
    val id: Long = 0L,
    val title: String,
    val dastgah: DastgahType,
    val mood: MoodType,
    val rhythmForm: RhythmForm,
    val leadInstrument: InstrumentType,
    val droneInstrument: InstrumentType?,
    val tombakEnabled: Boolean,
    val bpm: Int,
    val poetryText: String,
    val aiAnalysisSummary: String,
    val notes: List<NoteEvent>,
    val drumHits: List<DrumHit>,
    val totalBeats: Float,
    val durationSeconds: Float,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false
)
