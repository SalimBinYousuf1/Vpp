package com.example

import android.app.Application
import com.example.data.db.PheranDatabase
import com.example.data.lock.AppLockManager
import com.example.data.prefs.PreferencesRepository
import com.example.library.FileActions
import com.example.library.LibraryRepository
import com.example.library.MediaScanner
import com.example.library.ThumbnailManager
import com.example.playback.EqualizerManager
import com.example.playback.PlayerController
import com.example.playback.SubtitleRepository

class AppContainer(application: Application) {
    val database: PheranDatabase = PheranDatabase.create(application)
    val preferencesRepository = PreferencesRepository(application)
    val appLockManager = AppLockManager(application)
    val thumbnailManager = ThumbnailManager(application)
    val fileActions = FileActions(application, thumbnailManager)
    val mediaScanner = MediaScanner(
        context = application,
        videoDao = database.videoDao(),
        safFolderDao = database.safFolderDao()
    )
    val libraryRepository = LibraryRepository(
        context = application,
        videoDao = database.videoDao(),
        historyDao = database.historyDao(),
        bookmarkDao = database.bookmarkDao(),
        playlistDao = database.playlistDao(),
        safFolderDao = database.safFolderDao(),
        videoSubtitlePrefDao = database.videoSubtitlePrefDao(),
        mediaScanner = mediaScanner,
        thumbnailManager = thumbnailManager,
        fileActions = fileActions
    )
    val equalizerManager = EqualizerManager()
    val subtitleRepository = SubtitleRepository(application)
    val playerController = PlayerController(
        context = application,
        libraryRepository = libraryRepository,
        preferencesRepository = preferencesRepository,
        equalizerManager = equalizerManager,
        subtitleRepository = subtitleRepository
    )
}

class PheranApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
