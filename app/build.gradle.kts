import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// 광고 ID. 기본값은 구글 공식 테스트 ID. 실제 ID 는 gradle.properties 또는 -P 옵션으로 지정
val admobAppId = (findProperty("admobAppId") as String?) ?: "ca-app-pub-3940256099942544~3347511713"
val admobBannerId = (findProperty("admobBannerId") as String?) ?: "ca-app-pub-3940256099942544/9214589741"

// Firebase(출시 알림 신청 집계)는 app/google-services.json 이 있을 때만 켠다
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

// 서명 정보는 저장소 밖(keystore.properties, git 제외)에서 읽는다.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.happyfamily1984.bungaevpn"
    compileSdk = 37
    ndkVersion = "30.0.14904198"

    defaultConfig {
        applicationId = "com.happyfamily1984.bungaevpn"
        minSdk = 26
        targetSdk = 36
        versionCode = 10
        versionName = "1.0.0"
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
        manifestPlaceholders["admobAppId"] = admobAppId
        buildConfigField("String", "ADMOB_BANNER_ID", "\"$admobBannerId\"")
    }

    // 라이브러리(:openvpn)에만 있는 플레이버 차원 지정
    flavorDimensions += listOf("implementation")
    productFlavors {
        create("skeleton") { dimension = "implementation" }
    }

    signingConfigs {
        create("release") {
            if (keystoreProps.isNotEmpty()) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        getByName("release") {
            optimization {
                enable = true
                keepRules { files.add(file("proguard-rules.pro")) }
            }
            signingConfig = if (keystoreProps.isNotEmpty()) signingConfigs.getByName("release")
                            else signingConfigs.getByName("debug")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        // OpenVPN 실행 파일(libovpnexec.so)을 nativeLibraryDir 에 풀어야 실행 가능
        jniLibs {
            useLegacyPackaging = true
            // OpenVPN3 엔진·속도측정 라이브러리는 사용하지 않으므로 제외 (용량 절감)
            excludes += setOf("**/libovpn3.so", "**/libosslspeedtest.so")
        }
    }

    compileOptions {
        targetCompatibility = JavaVersion.VERSION_17
        sourceCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.systemProperty("robolectric.graphicsMode", "NATIVE")
                it.systemProperty("roborazzi.test.record", "true")
                it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2/")
            }
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

dependencies {
    implementation(project(":openvpn"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.androidx.core.ktx)

    // 광고(하단 배너) + 광고 동의
    implementation(libs.play.ads)
    implementation(libs.ump)
    // 출시 알림: 신청 수 집계(Analytics) + 알림 발송(Messaging 토픽)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.messaging)

    // 화면 캡처(스토어 스크린샷·디자인 확인)용 테스트
    testImplementation(libs.junit)
    testImplementation(libs.robolectric.shot)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}
