package com.example.di

import android.content.Context
import com.example.audio.NavayarAudioPlayer
import com.example.audio.WavExportManager
import com.example.data.local.NavayarDatabase
import com.example.data.repository.CompositionRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database by lazy { NavayarDatabase.getInstance(appContext) }
    val repository by lazy { CompositionRepository(database.compositionDao()) }
    val audioPlayer by lazy { NavayarAudioPlayer() }
    val wavExportManager by lazy { WavExportManager(appContext, audioPlayer) }
}
