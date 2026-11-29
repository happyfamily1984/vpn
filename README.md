# 번개 VPN

VPN Gate(쓰쿠바 대학 학술 실험)의 무료 공개 서버 중 **속도가 빠른 국가만** 골라 원터치로 연결하는 안드로이드 VPN 앱.

- 엔진: [ics-openvpn](https://github.com/schwabe/ics-openvpn) (GPLv2, `third_party/ics-openvpn` 서브모듈, 원본 무수정)
  - 라이브러리 빌드 스크립트: `openvpn-lib.gradle.kts`
- UI: Jetpack Compose (`app/`)

## 빌드

```bash
git submodule update --init --recursive
# 필요: Android SDK 37, NDK 30.0.14904198, CMake 3.31.5, swig
./gradlew :app:assembleSkeletonRelease      # 테스트용 APK
./gradlew :app:testSkeletonDebugUnitTest    # 화면 캡처 → app/build/shots/
```

출시 서명은 저장소 밖의 `keystore.properties`(storeFile, storePassword, keyAlias, keyPassword)로 한다. 이 파일과 `*.jks`는 커밋하지 않는다.

## 라이선스

OpenVPN 엔진이 GPLv2이므로 앱 전체 소스를 GPLv2로 공개한다.
