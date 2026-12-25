package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "compositions")
data class CompositionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val dastgahName: String,
    val moodName: String,
    val rhythmFormName: String,
    val leadInstrumentName: String,
    val droneInstrumentName: String?,
    val tombakEnabled: Boolean,
    val bpm: Int,
    val poetryText: String,
    val aiAnalysisSummary: String,
    val notesJson: String,
    val drumHitsJson: String,
    val totalBeats: Float,
    val durationSeconds: Float,
    val createdAtMillis: Long,
    val isFavorite: Boolean = false
)
