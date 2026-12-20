package com.maximasoft.deepix.ads

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.maximasoft.deepix.BuildConfig
import com.maximasoft.deepix.data.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * AdMob rules of the app:
 * - consent first (UMP); no ads ever on the wallpaper itself;
 * - a banner only on the home screen, never in the editor;
 * - an interstitial only after a wallpaper has been applied (a natural break), at most every
 *   3 minutes and never in the first 60 s of a session or for the first applied wallpaper;
 * - rewarded videos are always the user's choice (unlock one effect or filter forever).
 */
class AdsManager(private val context: Context, private val prefs: Prefs, private val scope: CoroutineScope) {
    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(context)
    private val initialized = AtomicBoolean(false)
    private val _canRequest = MutableStateFlow(false)
    val canRequestAds: StateFlow<Boolean> = _canRequest.asStateFlow()
    private val _rewardedReady = MutableStateFlow(false)
    val rewardedReady: StateFlow<Boolean> = _rewardedReady.asStateFlow()

    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    private var lastInterstitial = 0L
    private val sessionStart = SystemClock.elapsedRealtime()

    val privacyOptionsRequired: Boolean
        get() = consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun gatherConsent(activity: Activity) {
        val params = ConsentRequestParameters.Builder().build()
        consent.requestConsentInfoUpdate(activity, params, {
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ -> afterConsent() }
        }, { _ -> afterConsent() })
        if (consent.canRequestAds()) afterConsent()
    }

    fun showPrivacyOptions(activity: Activity) = UserMessagingPlatform.showPrivacyOptionsForm(activity) { }

    private fun afterConsent() {
        if (!consent.canRequestAds()) return
        _canRequest.value = true
        if (!initialized.getAndSet(true)) {
            scope.launch(Dispatchers.IO) {
                MobileAds.initialize(context) {}
                launch(Dispatchers.Main) { loadRewarded(); if (!prefs.pro) loadInterstitial() }
            }
        }
    }

    private fun loadInterstitial() {
        if (!_canRequest.value || interstitial != null || prefs.pro) return
        InterstitialAd.load(context, BuildConfig.AD_INTERSTITIAL, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad }
            override fun onAdFailedToLoad(error: LoadAdError) { interstitial = null }
        })
    }

    private fun loadRewarded() {
        if (!_canRequest.value || rewarded != null) return
        RewardedAd.load(context, BuildConfig.AD_REWARDED, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) { rewarded = ad; _rewardedReady.value = true }
            override fun onAdFailedToLoad(error: LoadAdError) { rewarded = null; _rewardedReady.value = false }
        })
    }

    fun onNaturalBreak(activity: Activity, then: () -> Unit = {}) {
        val now = SystemClock.elapsedRealtime()
        val ad = interstitial
        val allowed = !prefs.pro && _canRequest.value && ad != null && prefs.appliedCount > 1 &&
            now - sessionStart > 60_000 && (lastInterstitial == 0L || now - lastInterstitial > 180_000)
        if (!allowed || ad == null) { then(); loadInterstitial(); return }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { interstitial = null; loadInterstitial(); then() }
            override fun onAdFailedToShowFullScreenContent(error: AdError) { interstitial = null; loadInterstitial(); then() }
        }
        lastInterstitial = now
        ad.show(activity)
    }

    fun showRewarded(activity: Activity, onReward: () -> Unit, onUnavailable: () -> Unit) {
        val ad = rewarded
        if (ad == null) { onUnavailable(); loadRewarded(); return }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewarded = null; _rewardedReady.value = false; loadRewarded()
                if (earned) onReward()
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewarded = null; _rewardedReady.value = false; loadRewarded(); onUnavailable()
            }
        }
        ad.show(activity) { earned = true }
    }
}
