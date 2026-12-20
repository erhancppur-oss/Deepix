package com.maximasoft.deepix.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maximasoft.deepix.R

@Composable
fun ProcessingScreen(vm: MainViewModel) {
    val st by vm.processing.collectAsState()
    val stages = listOf(R.string.stage_read, R.string.stage_read, R.string.stage_subjects, R.string.stage_sky, R.string.stage_focus, R.string.stage_sculpt, R.string.stage_polish)
    val inf = rememberInfiniteTransition(label = "scan")
    val scan by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse), label = "y")
    val pulse by inf.animateFloat(0.3f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "p")
    Column(
        Modifier.fillMaxSize().background(DX.bg).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (st.failed) {
            Text(stringResource(R.string.proc_failed), color = DX.text, fontSize = 18.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            GradientButton(stringResource(R.string.back)) { vm.back() }
            return@Column
        }
        val img = remember(st.preview) { st.preview?.asImageBitmap() }
        Box(Modifier.fillMaxWidth(0.72f).aspectRatio(9f / 16f).clip(RoundedCornerShape(28.dp)).background(DX.surface)) {
            img?.let { Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
            Canvas(Modifier.fillMaxSize()) {
                val y = size.height * scan
                // tint the "scanned" part with depth-like colours
                drawRect(
                    Brush.verticalGradient(listOf(DX.violet.copy(alpha = 0.0f), DX.violet.copy(alpha = 0.28f), DX.cyan.copy(alpha = 0.18f)), startY = 0f, endY = y),
                    size = size.copy(height = y),
                )
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, DX.cyan.copy(alpha = 0.55f * pulse), Color.Transparent), startY = y - 60f, endY = y + 60f), topLeft = Offset(0f, y - 60f), size = size.copy(height = 120f))
                drawLine(Color.White.copy(alpha = 0.9f), Offset(0f, y), Offset(size.width, y), strokeWidth = 3f)
                // grid points to suggest the 3D mesh
                val step = size.width / 9f
                var gy = step / 2
                while (gy < y) {
                    var gx = step / 2
                    while (gx < size.width) { drawCircle(Color.White.copy(alpha = 0.25f), 2.2f, Offset(gx, gy)); gx += step }
                    gy += step
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        Text(stringResource(R.string.proc_title), color = DX.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        AnimatedContent(st.stage, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "stage") { s ->
            Text(stringResource(stages[s.coerceIn(0, stages.size - 1)]), color = DX.cyan, fontSize = 14.sp)
        }
        Spacer(Modifier.height(16.dp))
        LinearProgressIndicator(
            progress = { (st.stage + 1) / 7f },
            modifier = Modifier.fillMaxWidth(0.7f).height(5.dp).clip(RoundedCornerShape(3.dp)),
            color = DX.violet, trackColor = DX.surface2,
        )
        Spacer(Modifier.height(22.dp))
        Text(stringResource(R.string.proc_private), color = DX.dim, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}
