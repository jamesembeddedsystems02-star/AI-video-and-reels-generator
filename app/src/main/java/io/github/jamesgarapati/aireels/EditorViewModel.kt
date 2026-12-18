package io.github.jamesgarapati.aireels

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.jamesgarapati.aireels.export.MediaUtils
import io.github.jamesgarapati.aireels.export.ReelBuilder
import io.github.jamesgarapati.aireels.export.ReelExporter
import io.github.jamesgarapati.aireels.export.StyleAnalyzer
import io.github.jamesgarapati.aireels.model.ReelSettings
import io.github.jamesgarapati.aireels.model.Scene
import io.github.jamesgarapati.aireels.model.StylePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class MusicTrack(val uri: Uri, val name: String, val durationMs: Long)

sealed interface ExportState {
    data object Idle : ExportState
    data class Running(val percent: Int) : ExportState
    data class Done(val file: File) : ExportState
    data class Failed(val message: String) : ExportState
}

class EditorViewModel(app: Application) : AndroidViewModel(app) {

    var scenes by mutableStateOf(listOf<Scene>())
        private set
    var text by mutableStateOf("")
    var music by mutableStateOf<MusicTrack?>(null)
        private set
    var settings by mutableStateOf(ReelSettings())
    var exportState by mutableStateOf<ExportState>(ExportState.Idle)
        private set
    var styleNote by mutableStateOf<String?>(null)
        private set
    var busy by mutableStateOf(false)
        private set

    private var nextId = 1L
    private var shuffleSeed = System.currentTimeMillis()
    private val exporter = ReelExporter(app)

    val estimatedSeconds: Float
        get() = ReelBuilder.plan(scenes, text, music?.durationMs, settings, shuffleSeed)
            .sumOf { it.outputMs } / 1000f

    fun addMedia(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val ctx = getApplication<Application>()
        busy = true
        viewModelScope.launch {
            val added = withContext(Dispatchers.IO) {
                uris.map { uri ->
                    val mime = MediaUtils.mimeType(ctx, uri)
                    val isVideo = mime.startsWith("video")
                    val dur = if (isVideo) MediaUtils.durationMs(ctx, uri) else 0L
                    Scene(nextId++, uri, mime, isVideo, dur)
                }
            }
            scenes = scenes + added
            busy = false
        }
    }

    fun updateScene(scene: Scene) {
        scenes = scenes.map { if (it.id == scene.id) scene else it }
    }

    fun removeScene(id: Long) {
        scenes = scenes.filterNot { it.id == id }
    }

    fun moveScene(id: Long, delta: Int) {
        val i = scenes.indexOfFirst { it.id == id }
        val j = i + delta
        if (i < 0 || j !in scenes.indices) return
        scenes = scenes.toMutableList().apply { add(j, removeAt(i)) }
    }

    fun clearScenes() {
        scenes = emptyList()
    }

    fun setMusic(uri: Uri?) {
        if (uri == null) {
            music = null
            return
        }
        val ctx = getApplication<Application>()
        try {
            ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
        }
        viewModelScope.launch {
            music = withContext(Dispatchers.IO) {
                MusicTrack(uri, MediaUtils.displayName(ctx, uri), MediaUtils.durationMs(ctx, uri))
            }
        }
    }

    fun applyStyle(p: StylePreset) {
        settings = settings.withStyle(p)
        styleNote = null
    }

    fun reshuffle() {
        shuffleSeed = System.currentTimeMillis()
    }

    /** Analyse an example reel offline and copy its pacing and colour look into the dropdowns. */
    fun matchExample(uri: Uri) {
        val ctx = getApplication<Application>()
        busy = true
        styleNote = "Analysing example video…"
        viewModelScope.launch {
            try {
                val r = withContext(Dispatchers.Default) { StyleAnalyzer.analyze(ctx, uri) }
                settings = settings.copy(pace = r.pace, filter = r.filter)
                styleNote = "Matched example: ${r.summary}"
            } catch (e: Exception) {
                styleNote = "Couldn't analyse that video: ${e.message}"
            } finally {
                busy = false
            }
        }
    }

    fun generate() {
        if (scenes.isEmpty()) {
            exportState = ExportState.Failed("Add at least one photo or video first.")
            return
        }
        val ctx = getApplication<Application>()
        try {
            val plan = ReelBuilder.plan(scenes, text, music?.durationMs, settings, shuffleSeed)
            val composition = ReelBuilder.build(plan, music?.uri, settings)
            val out = File(ctx.cacheDir, "exports/reel_${System.currentTimeMillis()}.mp4")
            exportState = ExportState.Running(0)
            exporter.start(
                composition,
                out,
                onProgress = { exportState = ExportState.Running(it) },
                onDone = { exportState = ExportState.Done(it) },
                onError = { exportState = ExportState.Failed(it) },
            )
        } catch (e: Exception) {
            exportState = ExportState.Failed(e.message ?: e.toString())
        }
    }

    fun cancelExport() {
        exporter.cancel()
        exportState = ExportState.Idle
    }

    fun backToEditor() {
        exportState = ExportState.Idle
    }

    override fun onCleared() {
        exporter.cancel()
    }
}
