package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.ai.PersianTextAnalyzer
import com.example.domain.model.DastgahType
import com.example.domain.model.InstrumentType
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.IndigoSurface
import com.example.ui.theme.LapisBorder
import com.example.ui.theme.LapisNight
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TileSurface
import com.example.ui.theme.TurquoiseBright
import com.example.ui.theme.TurquoisePrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RadifGuideScreen(
    selectedInstrument: InstrumentType,
    onSelectInstrument: (InstrumentType) -> Unit,
    onPreviewScale: (DastgahType) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "فرهنگ ردیف و کوک ربع‌پرده",
                    style = MaterialTheme.typography.headlineMedium,
                    color = GoldBright
                )
                Text(
                    text = "فواصل سُری و کُرُن هر دستگاه را با ساز دلخواه بشنوید",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InstrumentType.entries.filter { !it.isPercussion }.forEach { inst ->
                        val selected = selectedInstrument == inst
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) GoldAccent else TileSurface,
                            border = BorderStroke(1.dp, if (selected) GoldBright else LapisBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable { onSelectInstrument(inst) }
                                .testTag("radif_inst_${inst.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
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
            }

            items(DastgahType.entries) { dastgah ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = IndigoSurface,
                    border = BorderStroke(1.dp, LapisBorder.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "دستگاه ${dastgah.persianName}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = GoldBright
                                )
                                Text(
                                    text = dastgah.moodTag,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TurquoiseBright
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GoldAccent.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "شاهد: ${dastgah.noteNames[dastgah.shahedDegree]}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Text(
                            text = dastgah.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ParchmentText.copy(alpha = 0.9f)
                        )

                        // Degrees and cents chips
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            dastgah.noteNames.forEachIndexed { idx, name ->
                                val isMicro = dastgah.isMicrotonal(idx)
                                val cents = dastgah.intervalsCents[idx]
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isMicro) TurquoisePrimary.copy(alpha = 0.18f)
                                            else TileSurface
                                        )
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "$name (${PersianTextAnalyzer.toPersianDigits(cents)} سنت)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isMicro) TurquoiseBright else ParchmentText
                                    )
                                }
                            }
                        }

                        Text(
                            text = "گوشه‌های شاخص: ${dastgah.iconicGushehs.joinToString(" • ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )

                        Button(
                            onClick = { onPreviewScale(dastgah) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TurquoisePrimary,
                                contentColor = LapisNight
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("preview_scale_${dastgah.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "شنیدن گام"
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "شنیدن گام ربع‌پرده با ${selectedInstrument.persianName}",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
