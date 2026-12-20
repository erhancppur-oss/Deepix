package com.maximasoft.deepix.wallpaper

import android.content.Context
import android.content.SharedPreferences
import android.opengl.GLSurfaceView
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.SurfaceHolder
import com.maximasoft.deepix.DeepixApp
import com.maximasoft.deepix.render.MotionController
import com.maximasoft.deepix.render.ParallaxRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The live wallpaper: the active 3D photo, moved by the gyroscope, rendered with OpenGL ES 3. */
class DepthWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = DepthEngine()

    inner class DepthEngine : Engine(), SharedPreferences.OnSharedPreferenceChangeListener {
        private val app = application as DeepixApp
        private val prefs = app.prefs
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        private val motion = MotionController(this@DepthWallpaperService)
        private val renderer = ParallaxRenderer(motion)
        private var view: WallpaperGLView? = null
        private var loadedId: String? = null
        private var loadedRev = -1L
        private var contentKey = ""
        private var loadJob: Job? = null
        private var hiddenAt = 0L
        private val main = Handler(Looper.getMainLooper())
        private val gestures = GestureDetector(this@DepthWallpaperService, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (prefs.doubleTapNext) next()
                return true
            }
        })

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            setOffsetNotificationsEnabled(true)
            applySettings()
            view = WallpaperGLView(this@DepthWallpaperService)
            prefs.sp.registerOnSharedPreferenceChangeListener(this)
            load(force = true)
        }

        private fun applySettings() {
            motion.sensitivity = prefs.sensitivity
            renderer.invertX = prefs.invertX
            renderer.invertY = prefs.invertY
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            val saver = prefs.batterySaver && pm.isPowerSaveMode
            renderer.targetFps = when {
                saver -> 24
                prefs.fps60 && prefs.pro -> 60
                else -> 30
            }
            if (!prefs.scrollPan) renderer.scroll = 0f
        }

        private fun load(force: Boolean = false) {
            val rev = prefs.revision
            val id = prefs.activeId
            if (!force && id == loadedId && rev == loadedRev) return
            loadJob?.cancel()
            loadJob = scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    var pid = prefs.activeId
                    var project = pid?.let { app.store.load(it) }
                    if (project == null) {
                        app.ensureScenes()
                        pid = prefs.activeId
                        project = pid?.let { app.store.load(it) } ?: app.store.list().firstOrNull()
                    }
                    if (project == null) return@withContext false
                    val key = project.id + ":" + app.store.photoFile(project.id).lastModified() + ":" + app.store.depthFile(project.id).lastModified()
                    if (key != contentKey || !renderer.hasContent) {
                        val photo = app.store.loadPhoto(project.id, 2048) ?: return@withContext false
                        val depth = app.store.loadDepth(project.id) ?: return@withContext false
                        renderer.setContent(photo, depth, fadeIn = project.id != loadedId)
                    }
                    renderer.look = project.look
                    loadedId = project.id
                    contentKey = key
                    true
                }
                if (ok) loadedRev = rev
            }
        }

        /** Next wallpaper of the playlist (Pro) or of the user's photos. */
        private fun next() {
            val list = app.store.list()
            if (list.size < 2) return
            val photos = list.filter { !it.isScene }.ifEmpty { list }
            val i = photos.indexOfFirst { it.id == prefs.activeId }
            prefs.activeId = photos[(i + 1).mod(photos.size)].id
            prefs.lastSwitch = System.currentTimeMillis()
        }

        private fun playlistDue(): Boolean {
            if (!prefs.pro) return false
            val now = System.currentTimeMillis()
            return when (prefs.playlist) {
                1 -> SystemClock.uptimeMillis() - hiddenAt > 8_000
                2 -> now - prefs.lastSwitch > 3_600_000L
                3 -> now - prefs.lastSwitch > 6 * 3_600_000L
                4 -> now - prefs.lastSwitch > 24 * 3_600_000L
                else -> false
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            if (visible) {
                applySettings()
                if (hiddenAt > 0L && playlistDue()) next()
                load()
                motion.start()
                view?.onResume()
                if (prefs.unlockZoom && (hiddenAt == 0L || SystemClock.uptimeMillis() - hiddenAt > 1500)) renderer.playIntro()
            } else {
                hiddenAt = SystemClock.uptimeMillis()
                motion.stop()
                view?.onPause()
            }
        }

        override fun onOffsetsChanged(xOffset: Float, yOffset: Float, xStep: Float, yStep: Float, xPixels: Int, yPixels: Int) {
            super.onOffsetsChanged(xOffset, yOffset, xStep, yStep, xPixels, yPixels)
            renderer.scroll = if (prefs.scrollPan && xStep > 0f && xStep < 1f) (xOffset - 0.5f) * 0.9f else 0f
        }

        override fun onTouchEvent(event: MotionEvent) {
            gestures.onTouchEvent(event)
            super.onTouchEvent(event)
        }

        override fun onSharedPreferenceChanged(sp: SharedPreferences?, key: String?) {
            main.post {
                when (key) {
                    "activeId", "revision" -> load()
                    else -> applySettings()
                }
            }
        }

        override fun onDestroy() {
            prefs.sp.unregisterOnSharedPreferenceChangeListener(this)
            motion.stop()
            scope.cancel()
            view?.onDetached()
            view = null
            super.onDestroy()
        }

        /** GLSurfaceView that draws into the wallpaper's surface instead of a window. */
        inner class WallpaperGLView(context: Context) : GLSurfaceView(context) {
            init {
                setEGLContextClientVersion(3)
                setEGLConfigChooser(8, 8, 8, 8, 0, 0)
                preserveEGLContextOnPause = true
                setRenderer(renderer)
                renderMode = RENDERMODE_CONTINUOUSLY
            }
            override fun getHolder(): SurfaceHolder = surfaceHolder
            fun onDetached() = super.onDetachedFromWindow()
        }
    }
}
