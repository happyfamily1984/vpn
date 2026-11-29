package com.happyfamily1984.bungaevpn.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.messaging.FirebaseMessaging

/**
 * "번개 전용 서버" 출시 알림 신청.
 * - 신청 수: Firebase Analytics 이벤트 premium_interest (콘솔에서 사용자 수 확인)
 * - 출시 알림: FCM 토픽 premium_launch 구독 → 콘솔에서 이 토픽으로 알림 발송
 * Firebase 설정(google-services.json)이 없으면 기기에만 기록한다.
 */
object PremiumInterest {
    const val TOPIC = "premium_launch"
    const val CHANNEL_ID = "bungae_news"

    fun isSignedUp(context: Context) =
        context.getSharedPreferences("bungae_prefs", Context.MODE_PRIVATE).getBoolean("premium_interest", false)

    fun signUp(context: Context) {
        context.getSharedPreferences("bungae_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("premium_interest", true).apply()
        ensureChannel(context)
        if (!firebaseReady(context)) return
        try {
            FirebaseAnalytics.getInstance(context).logEvent("premium_interest", null)
            FirebaseAnalytics.getInstance(context).setUserProperty("premium_interest", "yes")
            FirebaseMessaging.getInstance().subscribeToTopic(TOPIC)
        } catch (_: Exception) {
        }
    }

    fun cancel(context: Context) {
        context.getSharedPreferences("bungae_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("premium_interest", false).apply()
        if (!firebaseReady(context)) return
        try {
            FirebaseAnalytics.getInstance(context).setUserProperty("premium_interest", "no")
            FirebaseMessaging.getInstance().unsubscribeFromTopic(TOPIC)
        } catch (_: Exception) {
        }
    }

    private fun firebaseReady(context: Context) = FirebaseApp.getApps(context).isNotEmpty()

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "새 소식", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "번개 전용 서버 출시 등 새 소식 알림"
                }
            )
        }
    }
}
