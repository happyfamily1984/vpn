package com.happyfamily1984.bungaevpn.ads

import android.app.Activity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.happyfamily1984.bungaevpn.BuildConfig
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 광고: 화면 하단 배너만 사용한다. (전면·보상형 광고 없음)
 * 광고 동의(UMP)를 먼저 받고, 동의 가능 상태가 되면 SDK 를 초기화한다.
 */
object Ads {
    /** SDK 초기화가 끝나 배너를 띄울 수 있는 상태 */
    var ready by mutableStateOf(false)
        private set

    private val started = AtomicBoolean(false)
    private var consentInfo: ConsentInformation? = null

    /** 직전 실행이 비정상 종료됐으면 이번 실행은 광고를 끈다 */
    var safeMode = false

    fun init(activity: Activity) {
        if (safeMode) return
        try {
            initInternal(activity)
        } catch (e: Throwable) {
            android.util.Log.e("BungaeAds", "광고 초기화 실패", e)
        }
    }

    private fun initInternal(activity: Activity) {
        val info = UserMessagingPlatform.getConsentInformation(activity)
        consentInfo = info
        info.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                // 동의가 필요한 지역(EU 등)이면 동의 창을 띄운다. 한국 등은 바로 통과
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { startSdk(activity) }
            },
            { startSdk(activity) },
        )
        // 이전 실행에서 이미 동의를 받았다면 기다리지 않고 바로 시작
        if (info.canRequestAds()) startSdk(activity)
    }

    private fun startSdk(activity: Activity) {
        if (consentInfo?.canRequestAds() != true) return
        if (!started.compareAndSet(false, true)) return
        val app = activity.applicationContext
        // 구글 권장: 초기화는 백그라운드 스레드에서
        Thread {
            try {
                MobileAds.initialize(app) { android.os.Handler(android.os.Looper.getMainLooper()).post { ready = true } }
            } catch (e: Throwable) {
                android.util.Log.e("BungaeAds", "광고 SDK 시작 실패", e)
            }
        }.start()
    }

    /** 설정 화면 "광고 개인정보 설정" 노출 여부 */
    fun privacyOptionsRequired(): Boolean =
        consentInfo?.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { }
    }
}

/** 화면 폭에 맞춘 하단 적응형 배너. 광고를 못 받으면 자리를 차지하지 않는다. */
@Composable
fun BannerAd(modifier: Modifier = Modifier) {
    if (!Ads.ready || Ads.safeMode) return
    val context = LocalContext.current
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val widthDp = maxWidth.value.toInt().coerceAtLeast(320)
        val size = remember(widthDp) { AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp) }
        var loaded by remember { mutableStateOf(false) }
        val adView = remember(widthDp) {
            runCatching { AdView(context) }.getOrNull()?.apply {
                setAdSize(size)
                adUnitId = BuildConfig.ADMOB_BANNER_ID
                adListener = object : AdListener() {
                    override fun onAdLoaded() { loaded = true }
                    override fun onAdFailedToLoad(error: LoadAdError) { loaded = false }
                }
                loadAd(AdRequest.Builder().build())
            }
        }
        if (adView == null) return@BoxWithConstraints
        DisposableEffect(adView) { onDispose { runCatching { adView.destroy() } } }
        Box(
            Modifier.fillMaxWidth().height(if (loaded) size.height.dp else 0.dp),
            contentAlignment = Alignment.Center,
        ) {
            AndroidView(factory = { adView })
        }
    }
}
