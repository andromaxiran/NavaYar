package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.NavayarAudioPlayer
import com.example.audio.PlaybackState
import com.example.audio.WavExportManager
import com.example.data.repository.CompositionRepository
import com.example.domain.ai.OfflineRadifComposer
import com.example.domain.ai.PersianTextAnalyzer
import com.example.domain.model.DastgahType
import com.example.domain.model.GeneratedPiece
import com.example.domain.model.InstrumentType
import com.example.domain.model.MoodType
import com.example.domain.model.RhythmForm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class StudioUiState(
    val selectedDastgah: DastgahType = DastgahType.SHUR,
    val selectedMood: MoodType = MoodType.MYSTICAL,
    val selectedRhythm: RhythmForm = RhythmForm.KERESHMEH,
    val leadInstrument: InstrumentType = InstrumentType.SETAR,
    val droneInstrument: InstrumentType? = InstrumentType.TAR,
    val tombakEnabled: Boolean = true,
    val bpm: Int = 92,
    val customTitle: String = "",
    val poetryText: String = "",
    val liveTextInsight: String = "",
    val activePiece: GeneratedPiece? = null,
    val isCurrentSaved: Boolean = false,
    val isExporting: Boolean = false,
    val searchQuery: String = "",
    val filterDastgah: DastgahType? = null,
    val radifPreviewInstrument: InstrumentType = InstrumentType.TAR,
    val snackbarMessage: String? = null,
    val pendingShareFile: Pair<File, String>? = null
)

class NavayarViewModel(
    private val repository: CompositionRepository,
    private val audioPlayer: NavayarAudioPlayer,
    private val wavExportManager: WavExportManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    val playbackState: StateFlow<PlaybackState> = audioPlayer.state

    val savedPieces: StateFlow<List<GeneratedPiece>> = repository.allPieces
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val filteredPieces: StateFlow<List<GeneratedPiece>> = combine(
        savedPieces,
        _uiState
    ) { pieces, state ->
        pieces.filter { piece ->
            val matchesDastgah = state.filterDastgah == null || piece.dastgah == state.filterDastgah
            val q = state.searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                piece.title.contains(q, ignoreCase = true) ||
                piece.poetryText.contains(q, ignoreCase = true) ||
                piece.dastgah.persianName.contains(q)
            matchesDastgah && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun selectDastgah(dastgah: DastgahType) {
        _uiState.update { it.copy(selectedDastgah = dastgah) }
    }

    fun selectMood(mood: MoodType) {
        _uiState.update { st ->
            val insight = if (st.poetryText.isNotBlank()) {
                PersianTextAnalyzer.analyze(st.poetryText, mood).summaryPersian
            } else {
                ""
            }
            st.copy(
                selectedMood = mood,
                bpm = if (st.selectedRhythm == RhythmForm.AVAZ) mood.defaultTempo else st.bpm,
                liveTextInsight = insight
            )
        }
    }

    fun selectRhythm(rhythm: RhythmForm) {
        _uiState.update { it.copy(selectedRhythm = rhythm, bpm = rhythm.suggestedBpm) }
    }

    fun selectLeadInstrument(instrument: InstrumentType) {
        if (instrument.isPercussion) return
        _uiState.update { st ->
            val updatedDrone = if (st.droneInstrument == instrument) null else st.droneInstrument
            st.copy(leadInstrument = instrument, droneInstrument = updatedDrone)
        }
    }

    fun selectDroneInstrument(instrument: InstrumentType?) {
        _uiState.update { it.copy(droneInstrument = instrument) }
    }

    fun setTombakEnabled(enabled: Boolean) {
        _uiState.update { it.copy(tombakEnabled = enabled) }
    }

    fun setBpm(bpm: Int) {
        _uiState.update { it.copy(bpm = bpm.coerceIn(52, 156)) }
    }

    fun setCustomTitle(title: String) {
        _uiState.update { it.copy(customTitle = title) }
    }

    fun setPoetryText(text: String) {
        _uiState.update { st ->
            val insight = if (text.isNotBlank()) {
                PersianTextAnalyzer.analyze(text, st.selectedMood).summaryPersian
            } else {
                ""
            }
            st.copy(poetryText = text, liveTextInsight = insight)
        }
    }

    fun composeWithOfflineAi() {
        val st = _uiState.value
        val piece = OfflineRadifComposer.compose(
            dastgah = st.selectedDastgah,
            mood = st.selectedMood,
            rhythmForm = st.selectedRhythm,
            leadInstrument = st.leadInstrument,
            droneInstrument = st.droneInstrument,
            tombakEnabled = st.tombakEnabled,
            userBpm = st.bpm,
            poetryText = st.poetryText,
            customTitle = st.customTitle
        )
        _uiState.update {
            it.copy(
                activePiece = piece,
                isCurrentSaved = false,
                snackbarMessage = "قطعه «${piece.title}» ساخته شد"
            )
        }
        audioPlayer.loadAndPlay(piece, autoPlay = true)
    }

    fun switchActiveInstrument(instrument: InstrumentType) {
        if (instrument.isPercussion) return
        val current = _uiState.value.activePiece ?: return
        val updated = current.copy(leadInstrument = instrument)
        _uiState.update { it.copy(activePiece = updated, leadInstrument = instrument) }
        audioPlayer.loadAndPlay(updated, autoPlay = true)
    }

    fun togglePlayPauseCurrent() {
        val piece = _uiState.value.activePiece ?: return
        audioPlayer.togglePlayPause(piece)
    }

    fun seekTo(fraction: Float) {
        audioPlayer.seekTo(fraction)
    }

    fun saveActivePiece() {
        val piece = _uiState.value.activePiece ?: return
        viewModelScope.launch {
            val savedId = repository.savePiece(piece)
            val savedPiece = piece.copy(id = savedId)
            _uiState.update {
                it.copy(
                    activePiece = savedPiece,
                    isCurrentSaved = true,
                    snackbarMessage = "در گنجینه آفلاین ذخیره شد"
                )
            }
        }
    }

    fun playSavedPiece(piece: GeneratedPiece) {
        _uiState.update {
            it.copy(
                activePiece = piece,
                isCurrentSaved = true
            )
        }
        audioPlayer.togglePlayPause(piece)
    }

    fun updateSavedPieceText(id: Long, newTitle: String, newPoetryText: String) {
        val cleanTitle = newTitle.trim()
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
            repository.updateTitleAndPoetry(id, cleanTitle, newPoetryText.trim())
            _uiState.update { st ->
                val updatedActive = if (st.activePiece?.id == id) {
                    st.activePiece.copy(title = cleanTitle, poetryText = newPoetryText.trim())
                } else {
                    st.activePiece
                }
                st.copy(
                    activePiece = updatedActive,
                    snackbarMessage = "عنوان و متن قطعه به‌روزرسانی شد"
                )
            }
        }
    }

    fun toggleFavorite(piece: GeneratedPiece) {
        viewModelScope.launch {
            repository.setFavorite(piece.id, !piece.isFavorite)
        }
    }

    fun deletePiece(id: Long) {
        viewModelScope.launch {
            repository.deletePiece(id)
            _uiState.update { st ->
                val clearSaved = st.activePiece?.id == id
                st.copy(
                    isCurrentSaved = if (clearSaved) false else st.isCurrentSaved,
                    snackbarMessage = "قطعه از گنجینه حذف شد"
                )
            }
        }
    }

    fun exportAndShareWav(piece: GeneratedPiece) {
        if (_uiState.value.isExporting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            try {
                val file = wavExportManager.exportPiece(piece)
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        pendingShareFile = file to piece.title,
                        snackbarMessage = "فایل صوتی WAV آماده اشتراک‌گذاری شد"
                    )
                }
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        snackbarMessage = "خطا در تولید فایل صوتی WAV"
                    )
                }
            }
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setFilterDastgah(dastgah: DastgahType?) {
        _uiState.update { it.copy(filterDastgah = dastgah) }
    }

    fun setRadifPreviewInstrument(instrument: InstrumentType) {
        if (!instrument.isPercussion) {
            _uiState.update { it.copy(radifPreviewInstrument = instrument) }
        }
    }

    fun previewDastgahScale(dastgah: DastgahType) {
        val instrument = _uiState.value.radifPreviewInstrument
        val scalePiece = OfflineRadifComposer.generateScalePreview(dastgah, instrument)
        _uiState.update {
            it.copy(
                activePiece = scalePiece,
                isCurrentSaved = false
            )
        }
        audioPlayer.loadAndPlay(scalePiece, autoPlay = true)
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun consumeShareEvent() {
        _uiState.update { it.copy(pendingShareFile = null) }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }

    companion object {
        fun factory(
            repository: CompositionRepository,
            audioPlayer: NavayarAudioPlayer,
            wavExportManager: WavExportManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return NavayarViewModel(repository, audioPlayer, wavExportManager) as T
            }
        }
    }
}
