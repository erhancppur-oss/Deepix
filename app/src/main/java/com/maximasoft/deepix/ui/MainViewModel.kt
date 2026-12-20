package com.maximasoft.deepix.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.maximasoft.deepix.DeepixApp
import com.maximasoft.deepix.data.DepthMap
import com.maximasoft.deepix.data.Look
import com.maximasoft.deepix.data.WallpaperProject
import com.maximasoft.deepix.depth.DepthEstimator
import com.maximasoft.deepix.depth.PhotoLoader
import com.maximasoft.deepix.depth.Segmenter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface Screen {
    data object Home : Screen
    data object Settings : Screen
    data class Processing(val uri: Uri) : Screen
    data class Editor(val id: String) : Screen
}

class ProcessingState(val stage: Int = 0, val preview: Bitmap? = null, val failed: Boolean = false)

/** Data being edited: kept here so it survives recomposition and configuration changes. */
class EditSession(val project: WallpaperProject, val photo: Bitmap, val depth: DepthMap) {
    val original: DepthMap = depth.copy()
    val undo = ArrayDeque<FloatArray>()
    var depthDirty = false
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as DeepixApp
    val prefs = app.prefs
    val store = app.store

    private val _screen = MutableStateFlow<Screen>(Screen.Home)
    val screen: StateFlow<Screen> = _screen.asStateFlow()
    private val backStack = ArrayDeque<Screen>()

    private val _projects = MutableStateFlow<List<WallpaperProject>>(emptyList())
    val projects: StateFlow<List<WallpaperProject>> = _projects.asStateFlow()
    private val _activeId = MutableStateFlow(prefs.activeId)
    val activeId: StateFlow<String?> = _activeId.asStateFlow()
    private val _scenesReady = MutableStateFlow(false)
    val scenesReady: StateFlow<Boolean> = _scenesReady.asStateFlow()

    private val _processing = MutableStateFlow(ProcessingState())
    val processing: StateFlow<ProcessingState> = _processing.asStateFlow()
    private var processJob: Job? = null

    /** Bumped when an effect/filter gets unlocked so lock badges refresh. */
    val unlockTick = MutableStateFlow(0)

    private val _session = MutableStateFlow<EditSession?>(null)
    val session: StateFlow<EditSession?> = _session.asStateFlow()

    init {
        viewModelScope.launch {
            refresh()
            withContext(Dispatchers.Default) { app.ensureScenes() }
            _scenesReady.value = true
            refresh()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _projects.value = withContext(Dispatchers.IO) { store.list() }
            _activeId.value = prefs.activeId
        }
    }

    fun navigate(s: Screen) { backStack.addLast(_screen.value); _screen.value = s }

    /** Returns false when there is nothing to go back to. */
    fun back(): Boolean {
        val prev = backStack.removeLastOrNull() ?: return false
        if (_screen.value is Screen.Processing) processJob?.cancel()
        if (_screen.value is Screen.Editor) _session.value = null
        _screen.value = if (prev is Screen.Processing) (backStack.removeLastOrNull() ?: Screen.Home) else prev
        return true
    }

    private fun replace(s: Screen) { _screen.value = s }

    fun startCreate(uri: Uri) {
        navigate(Screen.Processing(uri))
        _processing.value = ProcessingState()
        processJob?.cancel()
        processJob = viewModelScope.launch {
            val ctx = getApplication<Application>()
            val photo = withContext(Dispatchers.IO) { PhotoLoader.load(ctx, uri, 2048) }
            if (photo == null) { _processing.value = ProcessingState(failed = true); return@launch }
            _processing.value = ProcessingState(1, photo)
            val big = PhotoLoader.scaleTo(photo, 1024)
            _processing.value = ProcessingState(2, photo)
            val subjects = withContext(Dispatchers.Default) { com.maximasoft.deepix.depth.SegmentService.segment(ctx, big) }
            val depth = withContext(Dispatchers.Default) {
                DepthEstimator.estimate(big, subjects) { st -> _processing.value = ProcessingState(2 + st, photo) }
            }
            if (big != photo) big.recycle()
            val id = store.newId()
            val project = WallpaperProject(id, "", System.currentTimeMillis(), "photo", Look())
            withContext(Dispatchers.IO) {
                store.savePhoto(id, photo)
                store.saveDepth(id, depth)
                store.saveMeta(project)
            }
            _session.value = EditSession(project, photo, depth)
            refresh()
            replace(Screen.Editor(id))
        }
    }

    fun openEditor(id: String) {
        viewModelScope.launch {
            val s = withContext(Dispatchers.IO) {
                val p = store.load(id) ?: return@withContext null
                val photo = store.loadPhoto(id, 2048) ?: return@withContext null
                val depth = store.loadDepth(id) ?: return@withContext null
                EditSession(p, photo, depth)
            } ?: return@launch
            _session.value = s
            navigate(Screen.Editor(id))
        }
    }

    /** Saves the edited look (and depth if painted) and makes it the active wallpaper. */
    fun saveAndActivate(look: Look, activate: Boolean, done: () -> Unit) {
        val s = _session.value ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                if (s.depthDirty) { store.saveDepth(s.project.id, s.depth); s.depthDirty = false }
                store.saveMeta(s.project.copy(look = look))
            }
            if (activate) { prefs.activeId = s.project.id; prefs.appliedCount = prefs.appliedCount + 1 }
            prefs.bump()
            refresh()
            done()
        }
    }

    fun activate(id: String) { prefs.activeId = id; prefs.bump(); _activeId.value = id }

    fun delete(id: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { store.delete(id) }
            if (prefs.activeId == id) {
                prefs.activeId = withContext(Dispatchers.IO) { store.list().firstOrNull()?.id }
                prefs.bump()
            }
            refresh()
        }
    }
}
