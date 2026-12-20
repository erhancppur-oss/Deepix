package com.maximasoft.deepix.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.play.core.review.ReviewManagerFactory
import com.maximasoft.deepix.BuildConfig
import com.maximasoft.deepix.DeepixApp
import com.maximasoft.deepix.R

class MainActivity : AppCompatActivity() {
    private val vm: MainViewModel by viewModels()
    private val app get() = application as DeepixApp

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        app.ads.gatherConsent(this)
        app.billing.start()
        if (savedInstanceState == null) handleShare(intent)
        setContent { DeepixTheme { Root() } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShare(intent)
    }

    private fun handleShare(intent: Intent?) {
        // Debug-only hook used by tools/capture_scenes.sh to open a project's editor directly.
        if (com.maximasoft.deepix.BuildConfig.DEBUG) {
            intent?.getStringExtra("open")?.let { vm.openEditor(it); return }
            intent?.getStringExtra("activate")?.let { vm.prefs.activeId = it; vm.prefs.bump(); return }
        }
        if (intent?.action != Intent.ACTION_SEND) return
        val uri: Uri? = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        else @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_STREAM)
        if (uri != null) vm.startCreate(uri)
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
        maybeAskReview()
    }

    /** Ask for a rating once, after the user has applied a few wallpapers (they like the app). */
    private fun maybeAskReview() {
        val p = vm.prefs
        if (p.appliedCount < 3 || p.sp.getBoolean("reviewAsked", false)) return
        p.sp.edit().putBoolean("reviewAsked", true).apply()
        val rm = ReviewManagerFactory.create(this)
        rm.requestReviewFlow().addOnSuccessListener { info -> rm.launchReviewFlow(this, info) }
    }

    @Composable
    private fun Root() {
        val screen by vm.screen.collectAsState()
        val pro by app.billing.pro.collectAsState()
        val price by app.billing.price.collectAsState()
        val canAds by app.ads.canRequestAds.collectAsState()
        val rewardedReady by app.ads.rewardedReady.collectAsState()
        var showPro by remember { mutableStateOf(false) }
        var unlockItem by remember { mutableStateOf<String?>(null) }

        BackHandler(enabled = screen !is Screen.Home && screen !is Screen.Editor) { vm.back() }

        AnimatedContent(screen, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "screen", contentKey = { it::class }) { s ->
            when (s) {
                Screen.Home -> HomeScreen(vm, pro, onPro = { showPro = true }) { if (canAds) Banner() }
                Screen.Settings -> SettingsScreen(vm, pro) { showPro = true }
                is Screen.Processing -> ProcessingScreen(vm)
                is Screen.Editor -> EditorScreen(vm) { item -> unlockItem = item }
            }
        }

        unlockItem?.let { item ->
            UnlockDialog(
                item, rewardedReady,
                onWatch = {
                    app.ads.showRewarded(this, onReward = {
                        vm.prefs.unlock(item)
                        vm.unlockTick.value++
                        unlockItem = null
                        Toast.makeText(this, getString(R.string.unlocked_toast, getString(itemName(item))), Toast.LENGTH_SHORT).show()
                    }, onUnavailable = {
                        Toast.makeText(this, R.string.ad_unavailable, Toast.LENGTH_SHORT).show()
                    })
                },
                onPro = { unlockItem = null; showPro = true },
                onDismiss = { unlockItem = null },
            )
        }
        if (showPro) {
            ProDialog(
                price, pro,
                onBuy = { if (!app.billing.buy(this)) Toast.makeText(this, R.string.store_unavailable, Toast.LENGTH_SHORT).show() },
                onRestore = { app.billing.restore() },
                onDismiss = { showPro = false },
            )
        }
    }

    @Composable
    private fun Banner() {
        val width = LocalConfiguration.current.screenWidthDp
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                AdView(ctx).apply {
                    setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, width))
                    adUnitId = BuildConfig.AD_BANNER
                    loadAd(AdRequest.Builder().build())
                }
            },
            onRelease = { it.destroy() },
        )
    }
}
