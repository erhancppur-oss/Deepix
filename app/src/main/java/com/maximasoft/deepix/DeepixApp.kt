package com.maximasoft.deepix

import android.app.Application
import com.maximasoft.deepix.ads.AdsManager
import com.maximasoft.deepix.ads.BillingManager
import com.maximasoft.deepix.data.Prefs
import com.maximasoft.deepix.data.ProjectStore
import com.maximasoft.deepix.data.WallpaperProject
import com.maximasoft.deepix.scenes.SceneGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class DeepixApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    lateinit var prefs: Prefs; private set
    lateinit var store: ProjectStore; private set
    val ads by lazy { AdsManager(this, prefs, appScope) }
    val billing by lazy { BillingManager(this, prefs, appScope) }
    private val seedLock = Mutex()

    override fun onCreate() {
        super.onCreate()
        instance = this
        prefs = Prefs(this)
        store = ProjectStore(this)
        com.maximasoft.deepix.depth.Segmenter.prefetch(this)
    }

    /** Installs the built-in 3D scenes once (and again if their art version changes). */
    suspend fun ensureScenes() = seedLock.withLock {
        if (prefs.scenesVersion >= SCENES_VERSION && store.list().count { it.isScene } >= SceneGenerator.scenes.size) return@withLock
        val existing = store.list().filter { it.isScene }.associateBy { it.source }
        SceneGenerator.scenes.forEachIndexed { i, def ->
            val id = existing["scene:${def.id}"]?.id ?: "scene_${def.id}"
            val r = SceneGenerator.load(this, def.id) ?: SceneGenerator.generate(def.id)
            store.savePhoto(id, r.photo)
            store.saveDepth(id, r.depth)
            store.saveMeta(WallpaperProject(id, def.id, 1000L - i, "scene:${def.id}", existing["scene:${def.id}"]?.look ?: def.look))
            r.photo.recycle()
        }
        prefs.scenesVersion = SCENES_VERSION
        if (prefs.activeId == null || store.load(prefs.activeId!!) == null) prefs.activeId = "scene_${SceneGenerator.scenes.first().id}"
        prefs.bump()
    }

    companion object {
        const val SCENES_VERSION = 3
        lateinit var instance: DeepixApp; private set
    }
}
