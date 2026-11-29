package com.happyfamily1984.bungaevpn

import android.os.Looper
import com.happyfamily1984.bungaevpn.activities.MainActivity
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** 실제 Application·MainActivity 로 앱 시작이 죽지 않는지 확인 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LaunchTest {
    @Test
    fun appStartsWithoutCrash() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        app.getSharedPreferences("bungae_prefs", 0).edit().putBoolean("consent", true).commit()
        val controller = Robolectric.buildActivity(MainActivity::class.java).create().start().resume()
        repeat(10) { shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(100)) }
        println("LAUNCH_OK")
    }
}
