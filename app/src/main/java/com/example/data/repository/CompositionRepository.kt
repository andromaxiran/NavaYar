package com.example.data.repository

import com.example.data.local.CompositionDao
import com.example.data.local.CompositionEntity
import com.example.domain.model.DastgahType
import com.example.domain.model.DrumHit
import com.example.domain.model.DrumStroke
import com.example.domain.model.GeneratedPiece
import com.example.domain.model.InstrumentType
import com.example.domain.model.MoodType
import com.example.domain.model.NoteEvent
import com.example.domain.model.OrnamentType
import com.example.domain.model.RhythmForm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class CompositionRepository(private val dao: CompositionDao) {

    val allPieces: Flow<List<GeneratedPiece>> = dao.getAllCompositions().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun savePiece(piece: GeneratedPiece): Long {
        return dao.insert(piece.toEntity())
    }

    suspend fun updateTitleAndPoetry(id: Long, title: String, poetryText: String) {
        dao.updateTitleAndText(id, title, poetryText)
    }

    suspend fun setFavorite(id: Long, isFavorite: Boolean) {
        dao.setFavorite(id, isFavorite)
    }

    suspend fun deletePiece(id: Long) {
        dao.deleteById(id)
    }

    private fun GeneratedPiece.toEntity(): CompositionEntity {
        val notesArr = JSONArray()
        for (n in notes) {
            notesArr.put(
                JSONObject().apply {
                    put("sb", n.startBeat.toDouble())
                    put("db", n.durationBeats.toDouble())
                    put("deg", n.degreeIndex)
                    put("oct", n.octaveShift)
                    put("cents", n.centsFromTonic)
                    put("lbl", n.noteLabel)
                    put("vel", n.velocity.toDouble())
                    put("orn", n.ornament.name)
                    put("gush", n.gushehSection)
                    if (n.lyricFragment != null) put("lyr", n.lyricFragment)
                }
            )
        }

        val drumsArr = JSONArray()
        for (d in drumHits) {
            drumsArr.put(
                JSONObject().apply {
                    put("b", d.beat.toDouble())
                    put("s", d.stroke.name)
                    put("v", d.velocity.toDouble())
                }
            )
        }

        return CompositionEntity(
            id = id,
            title = title,
            dastgahName = dastgah.name,
            moodName = mood.name,
            rhythmFormName = rhythmForm.name,
            leadInstrumentName = leadInstrument.name,
            droneInstrumentName = droneInstrument?.name,
            tombakEnabled = tombakEnabled,
            bpm = bpm,
            poetryText = poetryText,
            aiAnalysisSummary = aiAnalysisSummary,
            notesJson = notesArr.toString(),
            drumHitsJson = drumsArr.toString(),
            totalBeats = totalBeats,
            durationSeconds = durationSeconds,
            createdAtMillis = createdAtMillis,
            isFavorite = isFavorite
        )
    }

    private fun CompositionEntity.toDomain(): GeneratedPiece {
        val notes = mutableListOf<NoteEvent>()
        val notesArr = JSONArray(notesJson)
        for (i in 0 until notesArr.length()) {
            val obj = notesArr.getJSONObject(i)
            notes.add(
                NoteEvent(
                    startBeat = obj.getDouble("sb").toFloat(),
                    durationBeats = obj.getDouble("db").toFloat(),
                    degreeIndex = obj.getInt("deg"),
                    octaveShift = obj.getInt("oct"),
                    centsFromTonic = obj.getInt("cents"),
                    noteLabel = obj.optString("lbl", ""),
                    velocity = obj.getDouble("vel").toFloat(),
                    ornament = runCatching { OrnamentType.valueOf(obj.getString("orn")) }
                        .getOrDefault(OrnamentType.NONE),
                    gushehSection = obj.optString("gush", "درآمد"),
                    lyricFragment = if (obj.has("lyr")) obj.getString("lyr") else null
                )
            )
        }

        val drumHits = mutableListOf<DrumHit>()
        val drumsArr = JSONArray(drumHitsJson)
        for (i in 0 until drumsArr.length()) {
            val obj = drumsArr.getJSONObject(i)
            drumHits.add(
                DrumHit(
                    beat = obj.getDouble("b").toFloat(),
                    stroke = runCatching { DrumStroke.valueOf(obj.getString("s")) }
                        .getOrDefault(DrumStroke.TOM),
                    velocity = obj.getDouble("v").toFloat()
                )
            )
        }

        return GeneratedPiece(
            id = id,
            title = title,
            dastgah = runCatching { DastgahType.valueOf(dastgahName) }.getOrDefault(DastgahType.SHUR),
            mood = runCatching { MoodType.valueOf(moodName) }.getOrDefault(MoodType.MYSTICAL),
            rhythmForm = runCatching { RhythmForm.valueOf(rhythmFormName) }
                .getOrDefault(RhythmForm.KERESHMEH),
            leadInstrument = runCatching { InstrumentType.valueOf(leadInstrumentName) }
                .getOrDefault(InstrumentType.SETAR),
            droneInstrument = droneInstrumentName?.let {
                runCatching { InstrumentType.valueOf(it) }.getOrNull()
            },
            tombakEnabled = tombakEnabled,
            bpm = bpm,
            poetryText = poetryText,
            aiAnalysisSummary = aiAnalysisSummary,
            notes = notes,
            drumHits = drumHits,
            totalBeats = totalBeats,
            durationSeconds = durationSeconds,
            createdAtMillis = createdAtMillis,
            isFavorite = isFavorite
        )
    }
}
