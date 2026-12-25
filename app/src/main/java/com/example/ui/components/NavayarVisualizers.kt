package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.PlaybackState
import com.example.domain.ai.PersianTextAnalyzer
import com.example.domain.model.GeneratedPiece
import com.example.domain.model.InstrumentType
import com.example.domain.model.OrnamentType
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
import kotlin.math.roundToInt

@Composable
fun ActivePiecePlayerCard(
    piece: GeneratedPiece,
    playback: PlaybackState,
    isSaved: Boolean,
    isExporting: Boolean,
    onTogglePlayPause: () -> Unit,
    onSeek: (Float) -> Unit,
    onSwitchInstrument: (InstrumentType) -> Unit,
    onRegenerate: () -> Unit,
    onSave: () -> Unit,
    onExportWav: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeNote = playback.activeNote ?: piece.notes.firstOrNull()
    val activeDegree = activeNote?.degreeIndex ?: piece.dastgah.shahedDegree

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = IndigoSurface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(GoldAccent.copy(alpha = 0.65f), TurquoisePrimary.copy(alpha = 0.55f))
            )
        ),
        tonalElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Title + Gusheh badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = piece.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "دستگاه ${piece.dastgah.persianName} • ${piece.rhythmForm.persianName} • ${PersianTextAnalyzer.toPersianDigits(piece.bpm)} ضربه",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TurquoisePrimary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = activeNote?.gushehSection ?: "درآمد",
                        style = MaterialTheme.typography.labelMedium,
                        color = TurquoiseBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // AI summary pill
            if (piece.aiAnalysisSummary.isNotBlank()) {
                Text(
                    text = piece.aiAnalysisSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = ParchmentText.copy(alpha = 0.85f)
                )
            }

            // Microtonal 8-degree Radif Visualizer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LapisNight.copy(alpha = 0.72f))
                    .border(1.dp, LapisBorder.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = "نشانگر نت ربع‌پرده",
                            tint = TurquoisePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "نت فعال: ${activeNote?.noteLabel ?: piece.dastgah.noteNames.first()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ParchmentText
                        )
                    }
                    if (activeNote != null && activeNote.ornament != OrnamentType.NONE) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = GoldAccent.copy(alpha = 0.20f)
                        ) {
                            Text(
                                text = activeNote.ornament.persianLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // 8 scale degree blocks showing quarter-tone and Shahed markers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    piece.dastgah.noteNames.forEachIndexed { index, label ->
                        val isActive = index == activeDegree
                        val isShahed = index == piece.dastgah.shahedDegree
                        val isMicro = piece.dastgah.isMicrotonal(index)
                        val bgColor = when {
                            isActive -> TurquoisePrimary
                            isShahed -> GoldAccent.copy(alpha = 0.22f)
                            else -> TileSurface.copy(alpha = 0.7f)
                        }
                        val txtColor = when {
                            isActive -> LapisNight
                            isShahed -> GoldBright
                            isMicro -> TurquoiseBright
                            else -> ParchmentText.copy(alpha = 0.8f)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(bgColor)
                                .border(
                                    width = if (isMicro && !isActive) 1.dp else 0.dp,
                                    color = if (isMicro && !isActive) TurquoisePrimary.copy(alpha = 0.45f) else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label.replace(" اوج", "↑").replace(" کُرُن 𝄳", "𝄳").replace(" دیز 𝄲", "𝄲"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = txtColor,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Synchronized poetry / text spotlight if user provided text
            AnimatedVisibility(
                visible = piece.poetryText.isNotBlank(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GoldAccent.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = playback.activeLyric ?: piece.poetryText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = NotoNaskhFontFamily
                        ),
                        color = GoldBright,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // Waveform Canvas
            WaveformCanvas(
                bins = playback.waveformBins,
                progress = playback.progress,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            )

            // Seek Slider & Time
            Column {
                Slider(
                    value = playback.progress,
                    onValueChange = onSeek,
                    colors = SliderDefaults.colors(
                        thumbColor = GoldBright,
                        activeTrackColor = TurquoisePrimary,
                        inactiveTrackColor = TileSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_seek_slider")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDurationPersian(playback.currentSecond),
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted
                    )
                    Text(
                        text = formatDurationPersian(playback.totalSeconds.takeIf { it > 0f } ?: piece.durationSeconds),
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted
                    )
                }
            }

            // Live Instrument Quick-Switch (Audition piece on Tar / Setar / Santur / Ney)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                InstrumentType.entries.filter { !it.isPercussion }.forEach { inst ->
                    val selected = piece.leadInstrument == inst
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) GoldAccent else TileSurface,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable { onSwitchInstrument(inst) }
                            .testTag("player_inst_${inst.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = inst.persianName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) LapisNight else ParchmentText
                            )
                        }
                    }
                }
            }

            // Primary Transport & Save / Export Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onTogglePlayPause,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TurquoisePrimary,
                        contentColor = LapisNight
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("player_play_pause_button")
                ) {
                    if (playback.isRendering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = LapisNight,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("سنتز صدا…")
                    } else {
                        Icon(
                            imageVector = if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playback.isPlaying) "توقف" else "پخش"
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (playback.isPlaying) "توقف" else "پخش قطعه")
                    }
                }

                FilledTonalIconButton(
                    onClick = onRegenerate,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = TileSurface,
                        contentColor = ParchmentText
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("player_regenerate_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "تولید روایت جدید"
                    )
                }

                FilledTonalIconButton(
                    onClick = onSave,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (isSaved) GoldAccent.copy(alpha = 0.25f) else TileSurface,
                        contentColor = if (isSaved) GoldBright else ParchmentText
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("player_save_button")
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = "ذخیره در گنجینه"
                    )
                }
            }

            OutlinedButton(
                onClick = onExportWav,
                enabled = !isExporting,
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("player_export_wav_button")
            ) {
                if (isExporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = GoldBright,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("در حال رندر فایل WAV…", color = GoldBright)
                } else {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "خروجی صوتی WAV",
                        tint = GoldBright
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("خروجی و اشتراک‌گذاری فایل صوتی (WAV)", color = GoldBright)
                }
            }
        }
    }
}

@Composable
fun WaveformCanvas(
    bins: List<Float>,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val activeBins = if (bins.isEmpty()) List(48) { 0.22f } else bins
    Canvas(modifier = modifier) {
        val count = activeBins.size
        val barWidth = (size.width / (count * 1.65f)).coerceAtLeast(2f)
        val gap = (size.width - count * barWidth) / (count - 1).coerceAtLeast(1)
        val midY = size.height / 2f

        for (i in 0 until count) {
            val amp = activeBins[i].coerceIn(0.1f, 1f)
            val barH = size.height * amp * 0.88f
            val x = i * (barWidth + gap)
            val frac = i.toFloat() / count.toFloat()
            val color = if (frac <= progress) {
                GoldBright
            } else {
                TurquoisePrimary.copy(alpha = 0.38f)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, midY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

fun formatDurationPersian(seconds: Float): String {
    val total = seconds.roundToInt().coerceAtLeast(0)
    val mins = total / 60
    val secs = total % 60
    val mm = PersianTextAnalyzer.toPersianDigits(mins).padStart(2, '۰')
    val ss = PersianTextAnalyzer.toPersianDigits(secs).padStart(2, '۰')
    return "$mm:$ss"
}
