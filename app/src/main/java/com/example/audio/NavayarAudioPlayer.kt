package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.domain.model.GeneratedPiece
import com.example.domain.model.NoteEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.min

data class PlaybackState(
    val isPlaying: Boolean = false,
    val isRendering: Boolean = false,
    val currentPieceId: Long? = null,
    val currentTitle: String = "",
    val progress: Float = 0f,
    val currentSecond: Float = 0f,
    val totalSeconds: Float = 0f,
    val activeNote: NoteEvent? = null,
    val activeLyric: String? = null,
    val waveformBins: List<Float> = emptyList()
)

class NavayarAudioPlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var playJob: Job? = null
    private var currentPiece: GeneratedPiece? = null
    private var cachedAudio: RenderedAudio? = null
    private var cachedPieceKey: String? = null
    private var currentSampleOffset: Int = 0
    private var activeAudioTrack: AudioTrack? = null

    fun loadAndPlay(piece: GeneratedPiece, autoPlay: Boolean = true) {
        val key = buildPieceKey(piece)
        val sameLoaded = cachedPieceKey == key && cachedAudio != null

        stopPlaybackOnly()
        currentPiece = piece

        if (sameLoaded) {
            val audio = cachedAudio!!
            _state.update {
                it.copy(
                    currentPieceId = piece.id,
                    currentTitle = piece.title,
                    totalSeconds = audio.pcmSamples.size.toFloat() / audio.sampleRate,
                    waveformBins = audio.waveformBins,
                    isRendering = false
                )
            }
            if (autoPlay) {
                currentSampleOffset = 0
                startStream(piece, audio)
            }
            return
        }

        _state.update {
            it.copy(
                isRendering = true,
                isPlaying = false,
                currentPieceId = piece.id,
                currentTitle = piece.title,
                progress = 0f,
                currentSecond = 0f,
                totalSeconds = piece.durationSeconds,
                activeNote = piece.notes.firstOrNull(),
                activeLyric = piece.notes.firstOrNull { !it.lyricFragment.isNullOrBlank() }?.lyricFragment
            )
        }

        playJob = scope.launch {
            val rendered = withContext(Dispatchers.Default) {
                PersianDspSynthesizer.renderPiece(piece)
            }
            cachedAudio = rendered
            cachedPieceKey = key
            currentSampleOffset = 0
            val totalSec = rendered.pcmSamples.size.toFloat() / rendered.sampleRate
            _state.update {
                it.copy(
                    isRendering = false,
                    totalSeconds = totalSec,
                    waveformBins = rendered.waveformBins
                )
            }
            if (autoPlay) {
                startStream(piece, rendered)
            }
        }
    }

    fun togglePlayPause(piece: GeneratedPiece) {
        val st = _state.value
        if (st.isRendering) return
        val key = buildPieceKey(piece)
        if (cachedPieceKey != key || cachedAudio == null) {
            loadAndPlay(piece, autoPlay = true)
            return
        }
        if (st.isPlaying) {
            pause()
        } else {
            val audio = cachedAudio ?: return
            if (currentSampleOffset >= audio.pcmSamples.size - 1024) {
                currentSampleOffset = 0
            }
            startStream(piece, audio)
        }
    }

    fun pause() {
        stopPlaybackOnly()
        _state.update { it.copy(isPlaying = false) }
    }

    fun seekTo(fraction: Float) {
        val audio = cachedAudio ?: return
        val piece = currentPiece ?: return
        val clamped = fraction.coerceIn(0f, 1f)
        val newSample = (clamped * audio.pcmSamples.size).toInt()
            .coerceIn(0, (audio.pcmSamples.size - 1).coerceAtLeast(0))
        val wasPlaying = _state.value.isPlaying
        stopPlaybackOnly()
        currentSampleOffset = newSample
        updateProgressFromSample(piece, audio, newSample)
        if (wasPlaying) {
            startStream(piece, audio)
        }
    }

    suspend fun exportToWav(piece: GeneratedPiece, destinationFile: File): File {
        val key = buildPieceKey(piece)
        val audio = if (cachedPieceKey == key && cachedAudio != null) {
            cachedAudio!!
        } else {
            withContext(Dispatchers.Default) {
                PersianDspSynthesizer.renderPiece(piece)
            }.also {
                cachedAudio = it
                cachedPieceKey = key
            }
        }
        withContext(Dispatchers.IO) {
            PersianDspSynthesizer.writeWavFile(audio, destinationFile)
        }
        return destinationFile
    }

    private fun startStream(piece: GeneratedPiece, audio: RenderedAudio) {
        stopPlaybackOnly()
        _state.update { it.copy(isPlaying = true) }

        playJob = scope.launch(Dispatchers.IO) {
            val minBuf = AudioTrack.getMinBufferSize(
                audio.sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(audio.sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            activeAudioTrack = track
            try {
                track.play()
                val chunkSize = 2048
                var offset = currentSampleOffset
                val total = audio.pcmSamples.size

                while (isActive && offset < total) {
                    val count = min(chunkSize, total - offset)
                    val written = track.write(audio.pcmSamples, offset, count)
                    if (written < 0) break
                    offset += written
                    currentSampleOffset = offset
                    updateProgressFromSample(piece, audio, offset)
                }

                if (isActive && offset >= total) {
                    currentSampleOffset = 0
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            progress = 0f,
                            currentSecond = 0f,
                            activeNote = piece.notes.firstOrNull()
                        )
                    }
                }
            } catch (_: Throwable) {
                _state.update { it.copy(isPlaying = false) }
            } finally {
                try {
                    track.stop()
                } catch (_: Throwable) {
                }
                try {
                    track.release()
                } catch (_: Throwable) {
                }
                if (activeAudioTrack === track) {
                    activeAudioTrack = null
                }
            }
        }
    }

    private fun updateProgressFromSample(piece: GeneratedPiece, audio: RenderedAudio, sampleIdx: Int) {
        val totalSamples = audio.pcmSamples.size.coerceAtLeast(1)
        val currentSec = sampleIdx.toFloat() / audio.sampleRate
        val totalSec = totalSamples.toFloat() / audio.sampleRate
        val currentBeat = currentSec * (piece.bpm / 60f)

        val activeNote = piece.notes.lastOrNull { it.startBeat <= currentBeat }
        val activeLyric = piece.notes
            .lastOrNull { it.startBeat <= currentBeat && !it.lyricFragment.isNullOrBlank() }
            ?.lyricFragment

        _state.update {
            it.copy(
                progress = (sampleIdx.toFloat() / totalSamples).coerceIn(0f, 1f),
                currentSecond = currentSec,
                totalSeconds = totalSec,
                activeNote = activeNote,
                activeLyric = activeLyric ?: it.activeLyric
            )
        }
    }

    private fun stopPlaybackOnly() {
        playJob?.cancel()
        playJob = null
        activeAudioTrack?.let { track ->
            try {
                track.pause()
                track.flush()
            } catch (_: Throwable) {
            }
        }
    }

    fun release() {
        stopPlaybackOnly()
        activeAudioTrack?.release()
        activeAudioTrack = null
    }

    private fun buildPieceKey(piece: GeneratedPiece): String {
        return "${piece.id}_${piece.dastgah.name}_${piece.leadInstrument.name}_${piece.droneInstrument?.name}_${piece.tombakEnabled}_${piece.bpm}_${piece.notes.size}_${piece.notes.firstOrNull()?.centsFromTonic}_${piece.notes.lastOrNull()?.startBeat}"
    }
}
