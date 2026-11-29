pluginManagement {
    repositories {
        google()
        // Maven Central 의 구글 미러(속도 제한 회피). 없으면 원본으로 넘어간다.
        maven(url = "https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Maven Central 의 구글 미러(속도 제한 회피). 없으면 원본으로 넘어간다.
        maven(url = "https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
    }
}
rootProject.name = "BungaeVPN"

include(":app")
// OpenVPN 엔진(ics-openvpn, GPLv2)을 라이브러리로 사용. 서브모듈 원본은 수정하지 않고
// 빌드 스크립트만 openvpn-lib.gradle.kts 로 교체한다.
include(":openvpn")
project(":openvpn").projectDir = file("third_party/ics-openvpn/main")
project(":openvpn").buildFileName = "../../../openvpn-lib.gradle.kts"
