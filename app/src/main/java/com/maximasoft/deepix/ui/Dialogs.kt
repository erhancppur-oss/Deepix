package com.maximasoft.deepix.ui

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.maximasoft.deepix.R

@Composable
fun UnlockDialog(item: String, rewardedReady: Boolean, onWatch: () -> Unit, onPro: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.clip(RoundedCornerShape(26.dp)).background(DX.surface).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(DX.accent), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(stringResource(R.string.locked_title, stringResource(itemName(item))), color = DX.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.locked_body), color = DX.dim, fontSize = 13.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            GradientButton(
                stringResource(R.string.watch_ad), Modifier.fillMaxWidth(),
                icon = { Icon(Icons.Default.PlayCircle, null, tint = Color.White) },
            ) { onWatch() }
            if (!rewardedReady) Text(stringResource(R.string.ad_loading), color = DX.dim, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(10.dp))
            GradientButton(stringResource(R.string.get_pro), Modifier.fillMaxWidth(), brush = DX.goldBrush, textColor = Color(0xFF3A2400)) { onPro() }
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = DX.dim) }
        }
    }
}

@Composable
fun ProDialog(price: String?, owned: Boolean, onBuy: () -> Unit, onRestore: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.padding(18.dp).clip(RoundedCornerShape(30.dp)).background(DX.surface).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Deepix", style = TextStyle(brush = DX.accent, fontSize = 32.sp, fontWeight = FontWeight.Black))
            ProBadge(Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(18.dp))
            if (owned) {
                Text(stringResource(R.string.pro_owned), color = DX.text, fontSize = 16.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                TextButton(onClick = onDismiss) { Text("OK", color = DX.cyan) }
                return@Column
            }
            Feature(Icons.Default.Block, stringResource(R.string.pro_f1))
            Feature(Icons.Default.AutoAwesome, stringResource(R.string.pro_f2))
            Feature(Icons.Default.Shuffle, stringResource(R.string.pro_f3))
            Feature(Icons.Default.Speed, stringResource(R.string.pro_f4))
            Feature(Icons.Default.Favorite, stringResource(R.string.pro_f5))
            Spacer(Modifier.height(18.dp))
            GradientButton(
                if (price != null) stringResource(R.string.pro_buy, price) else stringResource(R.string.pro_buy_noprice),
                Modifier.fillMaxWidth(), brush = DX.goldBrush, textColor = Color(0xFF3A2400),
            ) { onBuy() }
            Text(stringResource(R.string.pro_lifetime), color = DX.dim, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            Row(horizontalArrangement = Arrangement.Center) {
                TextButton(onClick = onRestore) { Text(stringResource(R.string.restore), color = DX.dim, fontSize = 13.sp) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.not_now), color = DX.dim, fontSize = 13.sp) }
            }
        }
    }
}

@Composable
private fun Feature(icon: ImageVector, text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(DX.surface2), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = DX.gold, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(text, color = DX.text, fontSize = 15.sp)
    }
}
