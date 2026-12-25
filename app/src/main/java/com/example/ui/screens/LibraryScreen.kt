package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.PlaybackState
import com.example.domain.ai.PersianTextAnalyzer
import com.example.domain.model.DastgahType
import com.example.domain.model.GeneratedPiece
import com.example.ui.components.formatDurationPersian
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.IndigoSurface
import com.example.ui.theme.LapisBorder
import com.example.ui.theme.LapisNight
import com.example.ui.theme.NotoNaskhFontFamily
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.RubyError
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TileSurface
import com.example.ui.theme.TurquoiseBright
import com.example.ui.theme.TurquoisePrimary

@Composable
fun LibraryScreen(
    pieces: List<GeneratedPiece>,
    searchQuery: String,
    filterDastgah: DastgahType?,
    playback: PlaybackState,
    onSearchChange: (String) -> Unit,
    onFilterDastgahChange: (DastgahType?) -> Unit,
    onPlayPiece: (GeneratedPiece) -> Unit,
    onToggleFavorite: (GeneratedPiece) -> Unit,
    onUpdateTitleAndText: (Long, String, String) -> Unit,
    onExportWav: (GeneratedPiece) -> Unit,
    onDeletePiece: (Long) -> Unit,
    onGoToStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingPiece by remember { mutableStateOf<GeneratedPiece?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "گنجینه آثار آفلاین",
                    style = MaterialTheme.typography.headlineMedium,
                    color = GoldBright
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("جستجو در عنوان، شعر یا دستگاه…") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "جستجو",
                            tint = TurquoisePrimary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TurquoisePrimary,
                        unfocusedBorderColor = LapisBorder,
                        focusedTextColor = ParchmentText,
                        unfocusedTextColor = ParchmentText,
                        focusedContainerColor = IndigoSurface,
                        unfocusedContainerColor = IndigoSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input")
                )
                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChipPill(
                            label = "همه",
                            selected = filterDastgah == null,
                            onClick = { onFilterDastgahChange(null) },
                            testTag = "filter_all"
                        )
                    }
                    items(DastgahType.entries) { d ->
                        FilterChipPill(
                            label = d.persianName,
                            selected = filterDastgah == d,
                            onClick = { onFilterDastgahChange(d) },
                            testTag = "filter_${d.name.lowercase()}"
                        )
                    }
                }
            }

            if (pieces.isEmpty()) {
                item {
                    EmptyLibraryCard(onGoToStudio = onGoToStudio)
                }
            } else {
                items(pieces, key = { it.id }) { piece ->
                    val isThisPlaying = playback.currentPieceId == piece.id && playback.isPlaying
                    ArchivePieceCard(
                        piece = piece,
                        isPlaying = isThisPlaying,
                        onPlayPause = { onPlayPiece(piece) },
                        onToggleFavorite = { onToggleFavorite(piece) },
                        onEdit = { editingPiece = piece },
                        onExportWav = { onExportWav(piece) },
                        onDelete = { onDeletePiece(piece.id) }
                    )
                }
            }
        }
    }

    editingPiece?.let { target ->
        EditPieceTextDialog(
            piece = target,
            onDismiss = { editingPiece = null },
            onConfirm = { title, poetry ->
                onUpdateTitleAndText(target.id, title, poetry)
                editingPiece = null
            }
        )
    }
}

@Composable
private fun ArchivePieceCard(
    piece: GeneratedPiece,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onExportWav: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = IndigoSurface,
        border = BorderStroke(
            1.dp,
            if (isPlaying) TurquoisePrimary else LapisBorder.copy(alpha = 0.7f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("library_card_${piece.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = piece.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "دستگاه ${piece.dastgah.persianName} • ${piece.leadInstrument.persianName} • ${formatDurationPersian(piece.durationSeconds)} • ${PersianTextAnalyzer.toPersianDigits(piece.bpm)} ضربه",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("fav_btn_${piece.id}")
                ) {
                    Icon(
                        imageVector = if (piece.isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = "نشانه‌گذاری برگزیده",
                        tint = if (piece.isFavorite) GoldBright else SlateMuted
                    )
                }
            }

            if (piece.poetryText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LapisNight.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = piece.poetryText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = NotoNaskhFontFamily
                        ),
                        color = ParchmentText.copy(alpha = 0.92f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPlayPause,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPlaying) GoldAccent else TurquoisePrimary,
                        contentColor = LapisNight
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("library_play_${piece.id}")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "توقف" else "پخش"
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isPlaying) "توقف" else "پخش")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_piece_${piece.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "ویرایش عنوان و متن",
                            tint = TurquoiseBright
                        )
                    }
                    IconButton(
                        onClick = onExportWav,
                        modifier = Modifier.testTag("share_piece_${piece.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "اشتراک‌گذاری WAV",
                            tint = GoldBright
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_piece_${piece.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "حذف قطعه",
                            tint = RubyError
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(onGoToStudio: () -> Unit) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_archive)
    } else {
        null
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = IndigoSurface,
        border = BorderStroke(1.dp, LapisBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_empty_archive,
                contentDescription = "گنجینه خالی",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(16.dp))
            )
            Text(
                text = stringResource(R.string.empty_archive_title),
                style = MaterialTheme.typography.titleMedium,
                color = GoldBright,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.empty_archive_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onGoToStudio,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TurquoisePrimary,
                    contentColor = LapisNight
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_go_studio_button")
            ) {
                Text("رفتن به استودیو ساخت", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) TurquoisePrimary else TileSurface,
        border = BorderStroke(1.dp, if (selected) TurquoiseBright else LapisBorder),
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
private fun EditPieceTextDialog(
    piece: GeneratedPiece,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var title by remember { mutableStateOf(piece.title) }
    var poetry by remember { mutableStateOf(piece.poetryText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = IndigoSurface,
        titleContentColor = GoldBright,
        textContentColor = ParchmentText,
        title = { Text("ویرایش عنوان و متن شعر") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان قطعه") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = poetry,
                    onValueChange = { poetry = it },
                    label = { Text("متن یا شعر فارسی") },
                    minLines = 3,
                    maxLines = 6,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = NotoNaskhFontFamily
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, poetry) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = TurquoisePrimary,
                    contentColor = LapisNight
                )
            ) {
                Text("ذخیره تغییرات")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = SlateMuted)
            }
        }
    )
}
