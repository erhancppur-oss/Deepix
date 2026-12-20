package com.maximasoft.deepix.ui

import android.app.Activity
import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maximasoft.deepix.DeepixApp
import com.maximasoft.deepix.R
import com.maximasoft.deepix.data.Effects
import com.maximasoft.deepix.data.Filters
import com.maximasoft.deepix.data.Look
import com.maximasoft.deepix.depth.ImageOps
import com.maximasoft.deepix.render.MotionController
import com.maximasoft.deepix.render.ParallaxRenderer
import com.maximasoft.deepix.wallpaper.DepthWallpaperService
import kotlinx.coroutines.delay
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

fun effectName(id: String): Int = when (id) {
    Effects.SNOW -> R.string.fx_snow
    Effects.DUST -> R.string.fx_dust
    Effects.RAIN -> R.string.fx_rain
    Effects.FIREFLIES -> R.string.fx_fireflies
    Effects.BOKEH -> R.string.fx_bokeh
    Effects.PETALS -> R.string.fx_petals
    Effects.STARS -> R.string.fx_stars
    Effects.EMBERS -> R.string.fx_embers
    Effects.BUBBLES -> R.string.fx_bubbles
    else -> R.string.fx_none
}

fun filterName(id: String): Int = when (id) {
    Filters.VIVID -> R.string.flt_vivid
    Filters.WARM -> R.string.flt_warm
    Filters.COOL -> R.string.flt_cool
    Filters.CINEMA -> R.string.flt_cinema
    Filters.DREAM -> R.string.flt_dream
    Filters.NOIR -> R.string.flt_noir
    else -> R.string.flt_none
}

fun itemName(id: String): Int = if (id in Effects.ALL) effectName(id) else filterName(id)

@Composable
fun EditorScreen(vm: MainViewModel, onUnlock: (String) -> Unit) {
    val session by vm.session.collectAsState()
    val s = session
    if (s == null) {
        Box(Modifier.fillMaxSize().background(DX.bg), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = DX.violet) }
        return
    }
    val context = LocalContext.current
    val activity = context as Activity
    val app = context.applicationContext as DeepixApp
    val unlockTick by vm.unlockTick.collectAsState()
    val motion = remember { MotionController(context) }
    val renderer = remember(s) { ParallaxRenderer(motion).apply { setContent(s.photo, s.depth.copy()) } }
    var look by remember(s) { mutableStateOf(s.project.look) }
    // A built-in scene ships with its own effect + filter: those stay free on that scene.
    val included = remember(s) {
        com.maximasoft.deepix.scenes.SceneGenerator.scenes.firstOrNull { "scene:${it.id}" == s.project.source }
            ?.look?.let { setOf(it.effect, it.filter) } ?: emptySet()
    }
    fun ok(item: String) = vm.prefs.isUnlocked(item) || item in included
    var tab by remember { mutableIntStateOf(0) }
    var showDepth by remember { mutableStateOf(false) }
    var brush by remember { mutableIntStateOf(0) }
    var brushSize by remember { mutableFloatStateOf(0.09f) }
    var undoCount by remember(s) { mutableIntStateOf(s.undo.size) }
    var hint by remember { mutableStateOf(true) }
    val lookState = rememberUpdatedState(look)
    val tabState = rememberUpdatedState(tab)

    SideEffect {
        renderer.look = if (tab == 3) look.copy(autoMotion = false) else look
        renderer.depthView = if (tab == 3 || showDepth) 1f else 0f
        if (tab == 3) renderer.touchTilt = floatArrayOf(0f, 0f) else if (renderer.touchTilt?.let { it[0] == 0f && it[1] == 0f } == true) renderer.touchTilt = null
        renderer.invertX = vm.prefs.invertX; renderer.invertY = vm.prefs.invertY
        motion.sensitivity = vm.prefs.sensitivity
    }
    LaunchedEffect(Unit) { delay(3500); hint = false }

    val chooser = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val ours = WallpaperManager.getInstance(context).wallpaperInfo?.packageName == context.packageName
        if (ours) {
            Toast.makeText(context, R.string.applied, Toast.LENGTH_SHORT).show()
            app.ads.onNaturalBreak(activity)
        }
    }

    fun lockedItem(): String? = listOf(look.effect, look.filter).firstOrNull { !ok(it) }

    fun apply() {
        lockedItem()?.let { onUnlock(it); return }
        vm.saveAndActivate(look, activate = true) {
            val ours = WallpaperManager.getInstance(context).wallpaperInfo?.packageName == context.packageName
            if (ours) {
                Toast.makeText(context, R.string.applied, Toast.LENGTH_SHORT).show()
                app.ads.onNaturalBreak(activity)
            } else {
                val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                    .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(context, DepthWallpaperService::class.java))
                try { chooser.launch(intent) } catch (_: ActivityNotFoundException) {
                    try { chooser.launch(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) } catch (_: ActivityNotFoundException) { }
                }
                Toast.makeText(context, R.string.finish_in_system, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun leave() {
        val l = lockedItem()
        val safe = if (l == null) look else look.copy(
            effect = if (ok(look.effect)) look.effect else Effects.NONE,
            filter = if (ok(look.filter)) look.filter else Filters.NONE,
        )
        vm.saveAndActivate(safe, activate = false) { }
        vm.back()
    }
    BackHandler { leave() }

    // ---- depth brush --------------------------------------------------------------------------
    var smoothRef: FloatArray? = null
    var lastUpload = 0L
    fun dab(vx: Float, vy: Float) {
        val m = renderer.viewToPhoto(vx, vy) ?: return
        val size = renderer.viewSize()
        val d = s.depth
        val cx = m[0] * d.width; val cy = m[1] * d.height
        val rx = max(2f, brushSize * m[2] * d.width)
        val ry = max(2f, brushSize * size[0].toFloat() / size[1] * m[3] * d.height)
        val x0 = max(0, (cx - rx).toInt()); val x1 = min(d.width - 1, (cx + rx).toInt())
        val y0 = max(0, (cy - ry).toInt()); val y1 = min(d.height - 1, (cy + ry).toInt())
        val sm = smoothRef
        for (y in y0..y1) for (x in x0..x1) {
            val nx = (x - cx) / rx; val ny = (y - cy) / ry
            val r2 = nx * nx + ny * ny
            if (r2 > 1f) continue
            val g = exp(-r2 * 3f)
            val k = y * d.width + x
            d.data[k] = when (brush) {
                0 -> d.data[k] + 0.03f * g
                1 -> d.data[k] - 0.03f * g
                else -> d.data[k] + ((sm?.get(k) ?: d.data[k]) - d.data[k]) * 0.3f * g
            }.coerceIn(0f, 1f)
        }
    }
    fun upload(force: Boolean) {
        val now = SystemClock.uptimeMillis()
        if (force || now - lastUpload > 45) { renderer.updateDepth(s.depth.copy()); lastUpload = now }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        GlPreview(renderer, motion, Modifier.fillMaxSize())
        Box(
            Modifier.fillMaxSize().pointerInput(s) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val w = size.width.toFloat(); val h = size.height.toFloat()
                    if (tabState.value == 3) {
                        s.undo.addLast(s.depth.data.copyOf()); while (s.undo.size > 8) s.undo.removeFirst()
                        undoCount = s.undo.size
                        if (brush == 2) smoothRef = ImageOps.blur(s.depth.data, s.depth.width, s.depth.height, max(2, (brushSize * s.depth.width / 3).toInt()))
                        var last = down.position
                        dab(last.x / w, last.y / h); upload(false)
                        while (true) {
                            val ev = awaitPointerEvent()
                            val c = ev.changes.firstOrNull { it.pressed } ?: break
                            val p = c.position
                            val dist = hypot(p.x - last.x, p.y - last.y)
                            val spacing = max(3f, brushSize * w / 3f)
                            if (dist >= spacing) {
                                val n = (dist / spacing).toInt()
                                for (i in 1..n) { val t = i / n.toFloat(); dab((last.x + (p.x - last.x) * t) / w, (last.y + (p.y - last.y) * t) / h) }
                                last = p
                                upload(false)
                            }
                            ev.changes.forEach { it.consume() }
                        }
                        s.depthDirty = true
                        smoothRef = null
                        upload(true)
                    } else {
                        hint = false
                        val start = down.position
                        while (true) {
                            val ev = awaitPointerEvent()
                            val pressed = ev.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break
                            if (pressed.size >= 2) {
                                val zoom = ev.calculateZoom(); val pan = ev.calculatePan()
                                val l = lookState.value
                                look = l.copy(
                                    zoom = (l.zoom + (zoom - 1f) * 1.4f).coerceIn(0f, 1f),
                                    panX = (l.panX - pan.x / w * 3f).coerceIn(-1f, 1f),
                                    panY = (l.panY - pan.y / h * 3f).coerceIn(-1f, 1f),
                                )
                                renderer.touchTilt = null
                            } else {
                                val p = pressed[0].position
                                renderer.touchTilt = floatArrayOf(((p.x - start.x) / w * 2.4f).coerceIn(-1f, 1f), ((p.y - start.y) / h * 3.2f).coerceIn(-1f, 1f))
                            }
                            ev.changes.forEach { it.consume() }
                        }
                        renderer.touchTilt = null
                    }
                }
            },
        )

        // ---- top bar ----
        Row(
            Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xAA000000), Color.Transparent))).statusBarsPadding().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { leave() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White) }
            Spacer(Modifier.weight(1f))
            if (tab != 3) {
                IconButton(onClick = { showDepth = !showDepth }) {
                    Icon(if (showDepth) Icons.Default.VisibilityOff else Icons.Default.Visibility, stringResource(R.string.show_depth), tint = Color.White)
                }
            }
        }

        AnimatedVisibility(hint && tab != 3, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 64.dp)) {
            Text(
                stringResource(R.string.preview_hint), color = Color.White, fontSize = 14.sp,
                modifier = Modifier.clip(CircleShape).background(Color(0x99000000)).padding(horizontal = 16.dp, vertical = 9.dp),
            )
        }

        // ---- bottom panel ----
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6070810), Color(0xF5070810))))
                .navigationBarsPadding().padding(top = 28.dp, bottom = 10.dp),
        ) {
            val locked = lockedItem()
            if (locked != null) {
                Row(
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0x33FFC857))
                        .clickable { onUnlock(locked) }.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Lock, null, tint = DX.gold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.premium_preview, stringResource(itemName(locked))), color = DX.gold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text(stringResource(R.string.unlock), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Spacer(Modifier.height(8.dp))
            }
            // tabs
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf(R.string.tab_3d, R.string.tab_effects, R.string.tab_look, R.string.tab_depth).forEachIndexed { i, res ->
                    val sel = tab == i
                    Box(
                        Modifier.clip(CircleShape).then(if (sel) Modifier.background(Color(0x22FFFFFF)) else Modifier)
                            .clickable { tab = i }.padding(horizontal = 16.dp, vertical = 8.dp),
                    ) { Text(stringResource(res), color = if (sel) Color.White else DX.dim, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, fontSize = 14.sp) }
                }
            }
            Spacer(Modifier.height(6.dp))
            Column(Modifier.fillMaxWidth().heightIn(max = 210.dp).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                when (tab) {
                    0 -> {
                        LabeledSlider(stringResource(R.string.depth_amount), look.strength, { look = look.copy(strength = it) })
                        LabeledSlider(stringResource(R.string.focus), look.focus, { look = look.copy(focus = it) })
                        LabeledSlider(stringResource(R.string.zoom), look.zoom, { look = look.copy(zoom = it) })
                        LabeledSlider(stringResource(R.string.smoothness), look.smooth, { look = look.copy(smooth = it) })
                        SwitchRow(stringResource(R.string.auto_motion), look.autoMotion) { look = look.copy(autoMotion = it) }
                        Text(stringResource(R.string.frame_hint), color = DX.dim, fontSize = 12.sp)
                    }
                    1 -> {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Effects.ALL.forEach { e ->
                                val lk = unlockTick >= 0 && !ok(e)
                                Chip(stringResource(effectName(e)), look.effect == e, lk) { look = look.copy(effect = e) }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        if (look.effect != Effects.NONE) LabeledSlider(stringResource(R.string.density), look.density, { look = look.copy(density = it) })
                        Text(stringResource(R.string.effects_hint), color = DX.dim, fontSize = 12.sp)
                    }
                    2 -> {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Filters.ALL.forEach { f ->
                                val lk = unlockTick >= 0 && !ok(f)
                                Chip(stringResource(filterName(f)), look.filter == f, lk) { look = look.copy(filter = f) }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        LabeledSlider(stringResource(R.string.dof), look.dof, { look = look.copy(dof = it) })
                        LabeledSlider(stringResource(R.string.shimmer), look.shimmer, { look = look.copy(shimmer = it) })
                        LabeledSlider(stringResource(R.string.vignette), look.vignette, { look = look.copy(vignette = it) })
                    }
                    else -> {
                        Text(stringResource(R.string.depth_hint), color = DX.dim, fontSize = 12.sp)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Chip(stringResource(R.string.brush_near), brush == 0) { brush = 0 }
                            Chip(stringResource(R.string.brush_far), brush == 1) { brush = 1 }
                            Chip(stringResource(R.string.brush_smooth), brush == 2) { brush = 2 }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = {
                                s.undo.removeLastOrNull()?.let { prev -> prev.copyInto(s.depth.data); s.depthDirty = true; upload(true) }
                                undoCount = s.undo.size
                            }, enabled = undoCount > 0) { Icon(Icons.AutoMirrored.Filled.Undo, stringResource(R.string.undo), tint = if (undoCount > 0) Color.White else DX.dim) }
                            IconButton(onClick = {
                                s.undo.addLast(s.depth.data.copyOf()); undoCount = s.undo.size
                                s.original.data.copyInto(s.depth.data); s.depthDirty = true; upload(true)
                            }) { Icon(Icons.Default.Refresh, stringResource(R.string.reset_depth), tint = Color.White) }
                        }
                        LabeledSlider(stringResource(R.string.brush_size), (brushSize - 0.03f) / 0.22f, { brushSize = 0.03f + it * 0.22f })
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            GradientButton(
                stringResource(R.string.set_wallpaper),
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                icon = { Icon(Icons.Default.Wallpaper, null, tint = Color.White) },
            ) { apply() }
        }
    }
}
