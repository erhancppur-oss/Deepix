package com.maximasoft.deepix.ui

import android.graphics.BitmapFactory
import android.opengl.GLSurfaceView
import android.util.LruCache
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.maximasoft.deepix.render.MotionController
import com.maximasoft.deepix.render.ParallaxRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object DX {
    val bg = Color(0xFF07080F)
    val surface = Color(0xFF12141F)
    val surface2 = Color(0xFF1B1E2D)
    val line = Color(0x22FFFFFF)
    val text = Color(0xFFF2F3FA)
    val dim = Color(0xFF9CA0B8)
    val cyan = Color(0xFF49E3FF)
    val violet = Color(0xFF8B5CFF)
    val pink = Color(0xFFFF5CA8)
    val gold = Color(0xFFFFC857)
    val accent = Brush.linearGradient(listOf(cyan, violet, pink))
    val goldBrush = Brush.linearGradient(listOf(Color(0xFFFFE08A), Color(0xFFFFB347)))
}

@Composable
fun DeepixTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = DX.violet, secondary = DX.cyan, tertiary = DX.pink,
            background = DX.bg, surface = DX.surface, surfaceVariant = DX.surface2,
            onPrimary = Color.White, onBackground = DX.text, onSurface = DX.text, onSurfaceVariant = DX.dim,
        ),
        content = content,
    )
}

/** A GLSurfaceView hosting a [ParallaxRenderer]; follows the composable's lifecycle. */
@Composable
fun GlPreview(renderer: ParallaxRenderer, motion: MotionController?, modifier: Modifier = Modifier) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var view by remember { mutableStateOf<GLSurfaceView?>(null) }
    DisposableEffect(lifecycle, view) {
        val v = view
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> { motion?.start(); v?.onResume() }
                Lifecycle.Event.ON_PAUSE -> { motion?.stop(); v?.onPause() }
                else -> Unit
            }
        }
        lifecycle.addObserver(obs)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) motion?.start()
        onDispose { lifecycle.removeObserver(obs); motion?.stop() }
    }
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(3)
                setEGLConfigChooser(8, 8, 8, 8, 0, 0)
                preserveEGLContextOnPause = true
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                view = this
            }
        },
        onRelease = { it.onPause() },
    )
}

private val thumbCache = LruCache<String, ImageBitmap>(48)

@Composable
fun rememberThumb(file: File, key: Any? = null): ImageBitmap? {
    val k = file.path + ":" + file.lastModified() + ":" + key
    var bmp by remember(k) { mutableStateOf(thumbCache.get(k)) }
    LaunchedEffect(k) {
        if (bmp == null) {
            bmp = withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(file.path)?.asImageBitmap() }.getOrNull()
            }?.also { thumbCache.put(k, it) }
        }
    }
    return bmp
}

@Composable
fun GradientButton(text: String, modifier: Modifier = Modifier, icon: (@Composable () -> Unit)? = null, brush: Brush = DX.accent, textColor: Color = Color.White, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(brush)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (icon != null) { icon(); Spacer(Modifier.width(10.dp)) }
            Text(text, color = textColor, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
    }
}

@Composable
fun Chip(label: String, selected: Boolean, locked: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .clip(shape)
            .then(if (selected) Modifier.background(DX.accent) else Modifier.background(DX.surface2))
            .border(1.dp, if (selected) Color.Transparent else DX.line, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = if (selected) Color.White else DX.text, fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
            if (locked) {
                Spacer(Modifier.width(5.dp))
                Icon(Icons.Default.Lock, null, tint = DX.gold, modifier = Modifier.size(13.dp))
            }
        }
    }
}

@Composable
fun LabeledSlider(label: String, value: Float, onChange: (Float) -> Unit, onDone: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = DX.text, fontSize = 13.sp, modifier = Modifier.width(118.dp), maxLines = 2, lineHeight = 15.sp)
        Slider(
            value = value, onValueChange = onChange, onValueChangeFinished = onDone,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = DX.violet, inactiveTrackColor = DX.surface2),
            modifier = Modifier.weight(1f),
        )
        Text("${(value * 100).toInt()}", color = DX.dim, fontSize = 12.sp, modifier = Modifier.width(30.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}

@Composable
fun SwitchRow(label: String, checked: Boolean, sub: String? = null, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled) { onChange(!checked) }.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = if (enabled) DX.text else DX.dim, fontSize = 15.sp)
            if (sub != null) Text(sub, color = DX.dim, fontSize = 12.sp)
        }
        Switch(
            checked = checked, onCheckedChange = onChange, enabled = enabled,
            colors = SwitchDefaults.colors(checkedTrackColor = DX.violet, checkedThumbColor = Color.White),
        )
    }
}

@Composable
fun ProBadge(modifier: Modifier = Modifier) {
    Box(modifier.clip(CircleShape).background(DX.goldBrush).padding(horizontal = 8.dp, vertical = 2.dp)) {
        Text("PRO", color = Color(0xFF3A2400), fontSize = 11.sp, fontWeight = FontWeight.Black)
    }
}
