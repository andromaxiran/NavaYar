package com.example.audio

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.R
import com.example.domain.model.GeneratedPiece
import java.io.File

class WavExportManager(
    private val context: Context,
    private val audioPlayer: NavayarAudioPlayer
) {
    suspend fun exportPiece(piece: GeneratedPiece): File {
        val safeName = piece.title
            .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
            .trim('_')
            .ifEmpty { "navayar_piece" }
        val fileName = "${safeName}_${System.currentTimeMillis() % 100000}.wav"
        val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, fileName)
        return audioPlayer.exportToWav(piece, outFile)
    }

    fun buildShareIntent(wavFile: File, title: String): Intent {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, wavFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/wav"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(shareIntent, context.getString(R.string.share_chooser_title))
    }
}
