package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.PlaybackState
import com.example.domain.ai.PersianTextAnalyzer
import com.example.domain.model.DastgahType
import com.example.domain.model.InstrumentType
import com.example.domain.model.MoodType
import com.example.domain.model.RhythmForm
import com.example.ui.components.ActivePiecePlayerCard
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.IndigoSurface
import com.example.ui.theme.LapisBorder
import com.example.ui.theme.LapisNight
import com.example.ui.theme.NotoNaskhFontFamily
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TileSurface
import com.example.ui.theme.TurquoiseBright
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.viewmodel.StudioUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    uiState: StudioUiState,
    playback: PlaybackState,
    onSelectDastgah: (DastgahType) -> Unit,
    onSelectMood: (MoodType) -> Unit,
    onSelectRhythm: (RhythmForm) -> Unit,
    onSelectLeadInstrument: (InstrumentType) -> Unit,
    onSelectDroneInstrument: (InstrumentType?) -> Unit,
    onToggleTombak: (Boolean) -> Unit,
    onChangeBpm: (Int) -> Unit,
    onCustomTitleChange: (String) -> Unit,
    onPoetryTextChange: (String) -> Unit,
    onCompose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Float) -> Unit,
    onSwitchActiveInstrument: (InstrumentType) -> Unit,
    onSaveActive: () -> Unit,
    onExportWav: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_studio_hero)
    } else {
        null
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Hero Banner
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                    color = IndigoSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 8.5f)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_studio_hero,
                            contentDescription = "نگاره استودیو نوایار",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            LapisNight.copy(alpha = 0.15f),
                                            LapisNight.copy(alpha = 0.88f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineLarge,
                                color = GoldBright
                            )
                            Text(
                                text = stringResource(R.string.studio_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = ParchmentText.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }

            // 2. Active Player Card (shown immediately after composition or loaded track)
            if (uiState.activePiece != null) {
                item {
                    ActivePiecePlayerCard(
                        piece = uiState.activePiece,
                        playback = playback,
                        isSaved = uiState.isCurrentSaved,
                        isExporting = uiState.isExporting,
                        onTogglePlayPause = onTogglePlayPause,
                        onSeek = onSeek,
                        onSwitchInstrument = onSwitchActiveInstrument,
                        onRegenerate = onCompose,
                        onSave = onSaveActive,
                        onExportWav = onExportWav
                    )
                }
            }

            // 3. Dastgah Selector
            item {
                SectionHeader(
                    title = "انتخاب دستگاه یا آواز",
                    subtitle = uiState.selectedDastgah.moodTag
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(DastgahType.entries) { dastgah ->
                        val selected = uiState.selectedDastgah == dastgah
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) TurquoisePrimary else IndigoSurface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) TurquoiseBright else LapisBorder
                            ),
                            modifier = Modifier
                                .height(64.dp)
                                .clickable { onSelectDastgah(dastgah) }
                                .testTag("dastgah_chip_${dastgah.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = dastgah.persianName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) LapisNight else ParchmentText
                                )
                                Text(
                                    text = dastgah.iconicGushehs.first(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) LapisNight.copy(alpha = 0.8f) else SlateMuted
                                )
                            }
                        }
                    }
                }
            }

            // 4. Mood & Rhythm Form Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = IndigoSurface,
                    border = BorderStroke(1.dp, LapisBorder.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SectionHeader(title = "حال‌وهوا و فرم ریتمیک")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MoodType.entries.forEach { mood ->
                                val selected = uiState.selectedMood == mood
                                SelectablePill(
                                    label = mood.persianName,
                                    selected = selected,
                                    accentColor = GoldAccent,
                                    onClick = { onSelectMood(mood) },
                                    testTag = "mood_chip_${mood.name.lowercase()}"
                                )
                            }
                        }

                        Text(
                            text = "فرم اجرا و میزان‌نما",
                            style = MaterialTheme.typography.titleSmall,
                            color = SlateMuted
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RhythmForm.entries.forEach { form ->
                                val selected = uiState.selectedRhythm == form
                                SelectablePill(
                                    label = "${form.persianName} (${form.meterLabel})",
                                    selected = selected,
                                    accentColor = TurquoisePrimary,
                                    onClick = { onSelectRhythm(form) },
                                    testTag = "rhythm_chip_${form.name.lowercase()}"
                                )
                            }
                        }
                    }
                }
            }

            // 5. Persian Text / Poetry Input Card (امکان دادن متن)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = IndigoSurface,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.40f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "متن، شعر یا حال‌وهوای دلخواه",
                            subtitle = "هوش مصنوعی آفلاین وزن و حس متن شما را در ملودی و ریتم می‌تند"
                        )

                        OutlinedTextField(
                            value = uiState.customTitle,
                            onValueChange = onCustomTitleChange,
                            label = { Text("نام قطعه (اختیاری)") },
                            singleLine = true,
                            colors = navayarTextFieldColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_title_input")
                        )

                        OutlinedTextField(
                            value = uiState.poetryText,
                            onValueChange = onPoetryTextChange,
                            label = { Text(stringResource(R.string.poetry_input_label)) },
                            placeholder = { Text(stringResource(R.string.poetry_input_hint)) },
                            minLines = 2,
                            maxLines = 4,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = NotoNaskhFontFamily
                            ),
                            trailingIcon = {
                                if (uiState.poetryText.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onPoetryTextChange("") },
                                        modifier = Modifier.testTag("clear_poetry_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Clear,
                                            contentDescription = "پاک کردن متن",
                                            tint = SlateMuted
                                        )
                                    }
                                }
                            },
                            colors = navayarTextFieldColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_poetry_input")
                        )

                        // Quick sample couplets
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(PersianTextAnalyzer.sampleCouplets) { (poet, verse) ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = TileSurface,
                                    border = BorderStroke(1.dp, LapisBorder),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clickable { onPoetryTextChange(verse) }
                                        .testTag("sample_poet_$poet")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "بیت $poet",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GoldBright
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = uiState.liveTextInsight.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = TurquoisePrimary.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = uiState.liveTextInsight,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TurquoiseBright,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 6. Instruments & Tempo Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = IndigoSurface,
                    border = BorderStroke(1.dp, LapisBorder.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SectionHeader(
                            title = "سازبندی و کوک ربع‌پرده",
                            subtitle = "تنظیم ساز ملودی، واخوان، تمبک و تمپو"
                        )

                        Text(
                            text = "ساز ملودی اصلی",
                            style = MaterialTheme.typography.titleSmall,
                            color = SlateMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            InstrumentType.entries.filter { !it.isPercussion }.forEach { inst ->
                                val selected = uiState.leadInstrument == inst
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) TurquoisePrimary else TileSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) TurquoiseBright else LapisBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(62.dp)
                                        .clickable { onSelectLeadInstrument(inst) }
                                        .testTag("lead_inst_${inst.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MusicNote,
                                            contentDescription = inst.persianName,
                                            tint = if (selected) LapisNight else GoldBright,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = inst.persianName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) LapisNight else ParchmentText
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "ساز واخوان (همراه پایه)",
                            style = MaterialTheme.typography.titleSmall,
                            color = SlateMuted
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                SelectablePill(
                                    label = "بدون واخوان",
                                    selected = uiState.droneInstrument == null,
                                    accentColor = GoldAccent,
                                    onClick = { onSelectDroneInstrument(null) },
                                    testTag = "drone_none"
                                )
                            }
                            items(InstrumentType.entries.filter { !it.isPercussion && it != uiState.leadInstrument }) { inst ->
                                SelectablePill(
                                    label = inst.persianName,
                                    selected = uiState.droneInstrument == inst,
                                    accentColor = GoldAccent,
                                    onClick = { onSelectDroneInstrument(inst) },
                                    testTag = "drone_${inst.name.lowercase()}"
                                )
                            }
                        }

                        // Tombak Switch
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(TileSurface.copy(alpha = 0.65f))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "همنوازی تمبک",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ParchmentText
                                )
                                Text(
                                    text = "اجرای خودکار ضرب تُم، بَک و ریز متناسب با فرم قطعه",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = uiState.tombakEnabled,
                                onCheckedChange = onToggleTombak,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = LapisNight,
                                    checkedTrackColor = TurquoisePrimary,
                                    uncheckedThumbColor = SlateMuted,
                                    uncheckedTrackColor = LapisNight
                                ),
                                modifier = Modifier.testTag("tombak_switch")
                            )
                        }

                        // Tempo Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Speed,
                                        contentDescription = "تمپو",
                                        tint = GoldBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "سرعت اجرا (تمپو)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ParchmentText
                                    )
                                }
                                Text(
                                    text = "${PersianTextAnalyzer.toPersianDigits(uiState.bpm)} ضربه در دقیقه",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TurquoiseBright
                                )
                            }
                            Slider(
                                value = uiState.bpm.toFloat(),
                                onValueChange = { onChangeBpm(it.roundToInt()) },
                                valueRange = 55f..150f,
                                colors = SliderDefaults.colors(
                                    thumbColor = GoldBright,
                                    activeTrackColor = TurquoisePrimary,
                                    inactiveTrackColor = TileSurface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("studio_bpm_slider")
                            )
                        }
                    }
                }
            }

            // 7. Primary Compose CTA
            item {
                Button(
                    onClick = onCompose,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldAccent,
                        contentColor = LapisNight
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("compose_ai_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.action_compose),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String? = null
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = ParchmentText
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted
            )
        }
    }
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accentColor else TileSurface,
        border = BorderStroke(
            1.dp,
            if (selected) accentColor else LapisBorder
        ),
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) LapisNight else ParchmentText
            )
        }
    }
}

@Composable
private fun navayarTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = TurquoisePrimary,
    unfocusedBorderColor = LapisBorder,
    focusedLabelColor = TurquoiseBright,
    unfocusedLabelColor = SlateMuted,
    focusedTextColor = ParchmentText,
    unfocusedTextColor = ParchmentText,
    cursorColor = GoldBright,
    focusedContainerColor = LapisNight.copy(alpha = 0.55f),
    unfocusedContainerColor = LapisNight.copy(alpha = 0.45f)
)
