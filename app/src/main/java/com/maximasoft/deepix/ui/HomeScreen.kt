package com.maximasoft.deepix.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maximasoft.deepix.DeepixApp
import com.maximasoft.deepix.R
import com.maximasoft.deepix.data.WallpaperProject
import com.maximasoft.deepix.render.MotionController
import com.maximasoft.deepix.render.ParallaxRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun sceneName(id: String): Int = when (id) {
    "alpine" -> R.string.scene_alpine
    "space" -> R.string.scene_space
    "neon" -> R.string.scene_neon
    "forest" -> R.string.scene_forest
    "ocean" -> R.string.scene_ocean
    else -> R.string.scene_dunes
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(vm: MainViewModel, pro: Boolean, onPro: () -> Unit, banner: @Composable () -> Unit) {
    val projects by vm.projects.collectAsState()
    val activeId by vm.activeId.collectAsState()
    val scenesReady by vm.scenesReady.collectAsState()
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.startCreate(uri)
    }
    val pick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    var toDelete by remember { mutableStateOf<WallpaperProject?>(null) }

    val mine = projects.filter { !it.isScene }
    val scenes = projects.filter { it.isScene }
    val active = projects.firstOrNull { it.id == activeId } ?: projects.firstOrNull()

    Column(Modifier.fillMaxSize().background(DX.bg)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).statusBarsPadding().padding(bottom = 16.dp),
        ) {
            // ---- header ----
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.app_name),
                        style = TextStyle(brush = DX.accent, fontSize = 30.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp),
                    )
                    Text(stringResource(R.string.tagline), color = DX.dim, fontSize = 13.sp)
                }
                if (!pro) {
                    Box(Modifier.clip(CircleShape).background(DX.goldBrush).clickable(onClick = onPro).padding(horizontal = 14.dp, vertical = 7.dp)) {
                        Text("PRO", color = Color(0xFF3A2400), fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                }
                IconButton(onClick = { vm.navigate(Screen.Settings) }) { Icon(Icons.Default.Settings, stringResource(R.string.settings), tint = DX.text) }
            }

            // ---- live hero preview ----
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 56.dp).aspectRatio(9f / 16f)
                    .clip(RoundedCornerShape(30.dp))
                    .border(1.5.dp, Brush.linearGradient(listOf(DX.cyan.copy(alpha = 0.7f), DX.violet.copy(alpha = 0.3f), DX.pink.copy(alpha = 0.7f))), RoundedCornerShape(30.dp))
                    .background(DX.surface)
                    .clickable(enabled = active != null) { active?.let { vm.openEditor(it.id) } },
                contentAlignment = Alignment.Center,
            ) {
                if (active != null) HeroPreview(vm, active)
                else CircularProgressIndicator(color = DX.violet)
                if (!scenesReady && projects.isEmpty()) {
                    Text(stringResource(R.string.preparing_scenes), color = DX.dim, fontSize = 13.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
                }
                Row(
                    Modifier.align(Alignment.BottomCenter).padding(14.dp).clip(CircleShape).background(Color(0x99000000)).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.ScreenRotation, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.tilt_hint), color = Color.White, fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(18.dp))
            GradientButton(
                stringResource(R.string.create_from_photo),
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                icon = { Icon(Icons.Default.AddPhotoAlternate, null, tint = Color.White) },
                onClick = pick,
            )
            Text(
                stringResource(R.string.create_hint), color = DX.dim, fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )

            // ---- my wallpapers ----
            SectionTitle(stringResource(R.string.my_wallpapers))
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Box(
                        Modifier.width(104.dp).aspectRatio(9f / 16f).clip(RoundedCornerShape(18.dp))
                            .border(1.dp, DX.line, RoundedCornerShape(18.dp)).background(DX.surface).clickable(onClick = pick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(42.dp).clip(CircleShape).background(DX.accent), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Add, null, tint = Color.White)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(stringResource(R.string.new_short), color = DX.dim, fontSize = 12.sp)
                        }
                    }
                }
                items(mine, key = { it.id }) { p ->
                    ThumbCard(vm, p, p.id == activeId, Modifier.width(104.dp), onClick = { vm.openEditor(p.id) }, onLongClick = { toDelete = p })
                }
            }
            if (mine.isEmpty()) {
                Text(stringResource(R.string.empty_mine), color = DX.dim, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp))
            }

            // ---- scenes ----
            SectionTitle(stringResource(R.string.scenes))
            scenes.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { p ->
                        Column(Modifier.weight(1f)) {
                            ThumbCard(vm, p, p.id == activeId, Modifier.fillMaxWidth(), onClick = { vm.openEditor(p.id) }, onLongClick = null)
                            Text(stringResource(sceneName(p.source.removePrefix("scene:"))), color = DX.text, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp, start = 2.dp))
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (!scenesReady && scenes.isEmpty()) {
                Row(Modifier.padding(22.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = DX.violet, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.preparing_scenes), color = DX.dim, fontSize = 13.sp)
                }
            }
            Text(stringResource(R.string.made_by), color = DX.dim.copy(alpha = 0.6f), fontSize = 11.sp, modifier = Modifier.fillMaxWidth().padding(top = 18.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
        Box(Modifier.fillMaxWidth().navigationBarsPadding()) { if (!pro) banner() }
    }

    toDelete?.let { p ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.delete_q)) },
            confirmButton = { TextButton(onClick = { vm.delete(p.id); toDelete = null }) { Text(stringResource(R.string.delete), color = DX.pink) } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.cancel)) } },
            containerColor = DX.surface,
        )
    }
    LaunchedEffect(Unit) { (context.applicationContext as DeepixApp).billing.start() }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = DX.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, top = 22.dp, bottom = 10.dp))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ThumbCard(vm: MainViewModel, p: WallpaperProject, active: Boolean, modifier: Modifier, onClick: () -> Unit, onLongClick: (() -> Unit)?) {
    val thumb = rememberThumb(vm.store.thumbFile(p.id))
    Box(
        modifier.aspectRatio(9f / 16f).clip(RoundedCornerShape(18.dp))
            .border(if (active) 2.dp else 1.dp, if (active) DX.accent else Brush.linearGradient(listOf(DX.line, DX.line)), RoundedCornerShape(18.dp))
            .background(DX.surface)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        thumb?.let { Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        if (active) {
            Icon(Icons.Default.CheckCircle, null, tint = Color.White, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(20.dp))
        }
    }
}

/** Live 3D preview of the active wallpaper on the home screen. */
@Composable
private fun HeroPreview(vm: MainViewModel, p: WallpaperProject) {
    val context = LocalContext.current
    val motion = remember { MotionController(context) }
    val renderer = remember { ParallaxRenderer(motion).apply { targetFps = 60 } }
    val key = vm.store.depthFile(p.id).lastModified().toString() + p.id
    LaunchedEffect(key) {
        val data = withContext(Dispatchers.IO) {
            val photo = vm.store.loadPhoto(p.id, 1280) ?: return@withContext null
            val depth = vm.store.loadDepth(p.id) ?: return@withContext null
            photo to depth
        }
        if (data != null) renderer.setContent(data.first, data.second)
    }
    renderer.look = p.look
    renderer.invertX = vm.prefs.invertX
    renderer.invertY = vm.prefs.invertY
    motion.sensitivity = vm.prefs.sensitivity
    DisposableEffect(Unit) { onDispose { } }
    GlPreview(renderer, motion, Modifier.fillMaxSize())
}
