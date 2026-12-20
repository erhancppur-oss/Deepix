package com.maximasoft.deepix.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import com.maximasoft.deepix.BuildConfig
import com.maximasoft.deepix.DeepixApp
import com.maximasoft.deepix.R
import com.maximasoft.deepix.render.MotionController

private val LANGS = listOf(
    "" to null, "en" to "English", "tr" to "Türkçe", "de" to "Deutsch", "es" to "Español", "fr" to "Français",
    "it" to "Italiano", "pt" to "Português", "ru" to "Русский", "ar" to "العربية", "hi" to "हिन्दी",
    "in" to "Bahasa Indonesia", "ja" to "日本語", "ko" to "한국어", "zh" to "中文",
)

const val PRIVACY_URL = "https://erhancppur-oss.github.io/Deepix/privacy.html"

@Composable
fun SettingsScreen(vm: MainViewModel, pro: Boolean, onPro: () -> Unit) {
    val context = LocalContext.current
    val activity = context as Activity
    val app = context.applicationContext as DeepixApp
    val prefs = vm.prefs
    var sens by remember { mutableFloatStateOf(prefs.sensitivity) }
    var invX by remember { mutableStateOf(prefs.invertX) }
    var invY by remember { mutableStateOf(prefs.invertY) }
    var fps60 by remember { mutableStateOf(prefs.fps60) }
    var saver by remember { mutableStateOf(prefs.batterySaver) }
    var scroll by remember { mutableStateOf(prefs.scrollPan) }
    var unlockZoom by remember { mutableStateOf(prefs.unlockZoom) }
    var dbl by remember { mutableStateOf(prefs.doubleTapNext) }
    var playlist by remember { mutableIntStateOf(prefs.playlist) }
    var langMenu by remember { mutableStateOf(false) }
    val hasGyro = remember { MotionController(context).hasSensor }

    Column(Modifier.fillMaxSize().background(DX.bg).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = DX.text) }
            Text(stringResource(R.string.settings), color = DX.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding()) {
            if (!pro) {
                GradientButton(stringResource(R.string.get_pro), Modifier.fillMaxWidth(), brush = DX.goldBrush, textColor = androidx.compose.ui.graphics.Color(0xFF3A2400), onClick = onPro)
                Spacer(Modifier.height(8.dp))
            }
            Header(stringResource(R.string.s_motion))
            if (!hasGyro) Text(stringResource(R.string.no_gyro), color = DX.gold, fontSize = 12.sp)
            LabeledSlider(stringResource(R.string.s_sensitivity), sens, { sens = it }, { prefs.sensitivity = sens })
            SwitchRow(stringResource(R.string.s_invert_x), invX) { invX = it; prefs.invertX = it }
            SwitchRow(stringResource(R.string.s_invert_y), invY) { invY = it; prefs.invertY = it }

            Header(stringResource(R.string.s_wallpaper))
            SwitchRow(stringResource(R.string.s_unlock), unlockZoom) { unlockZoom = it; prefs.unlockZoom = it }
            SwitchRow(stringResource(R.string.s_scroll), scroll) { scroll = it; prefs.scrollPan = it }
            SwitchRow(stringResource(R.string.s_doubletap), dbl) { dbl = it; prefs.doubleTapNext = it }
            SwitchRow(stringResource(R.string.s_battery), saver, stringResource(R.string.s_battery_d)) { saver = it; prefs.batterySaver = it }
            SwitchRow(stringResource(R.string.s_fps60), fps60 && pro) { v -> if (!pro) onPro() else { fps60 = v; prefs.fps60 = v } }
            Text(stringResource(R.string.s_playlist), color = DX.text, fontSize = 15.sp, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(R.string.pl_off, R.string.pl_unlock, R.string.pl_1h, R.string.pl_6h, R.string.pl_24h).forEachIndexed { i, res ->
                    Chip(stringResource(res), playlist == i, locked = i > 0 && !pro) {
                        if (i > 0 && !pro) onPro() else { playlist = i; prefs.playlist = i; prefs.lastSwitch = System.currentTimeMillis() }
                    }
                }
            }

            Header(stringResource(R.string.s_language))
            val current = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-').substringBefore(',')
            val label = LANGS.firstOrNull { it.first == current && current.isNotEmpty() }?.second ?: stringResource(R.string.lang_system)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(DX.surface).clickable { langMenu = true }.padding(14.dp)) {
                Text(label, color = DX.text, fontSize = 15.sp)
                DropdownMenu(expanded = langMenu, onDismissRequest = { langMenu = false }) {
                    LANGS.forEach { (tag, name) ->
                        DropdownMenuItem(text = { Text(name ?: stringResource(R.string.lang_system)) }, onClick = {
                            langMenu = false
                            AppCompatDelegate.setApplicationLocales(if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag))
                        })
                    }
                }
            }

            Header(stringResource(R.string.s_about))
            if (app.ads.privacyOptionsRequired) Link(stringResource(R.string.s_privacy_options)) { app.ads.showPrivacyOptions(activity) }
            Link(stringResource(R.string.s_privacy_policy)) { open(activity, PRIVACY_URL) }
            Link(stringResource(R.string.s_rate)) { open(activity, "market://details?id=${context.packageName}") }
            Link(stringResource(R.string.restore)) { app.billing.restore() }
            Text(stringResource(R.string.s_version, BuildConfig.VERSION_NAME), color = DX.dim, fontSize = 12.sp, modifier = Modifier.padding(vertical = 14.dp))
            Text(stringResource(R.string.made_by), color = DX.dim, fontSize = 12.sp)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Header(text: String) {
    Text(text.uppercase(), color = DX.violet, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, modifier = Modifier.padding(top = 20.dp, bottom = 4.dp))
}

@Composable
private fun Link(text: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 13.dp)) {
        Text(text, color = DX.text, fontSize = 15.sp)
        Spacer(Modifier.width(4.dp))
    }
}

fun open(activity: Activity, url: String) {
    try { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: ActivityNotFoundException) {
        if (url.startsWith("market://")) runCatching {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + url.substringAfter("id="))))
        }
    }
}
