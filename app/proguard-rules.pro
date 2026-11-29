# OpenVPN 엔진은 AIDL·JNI·리플렉션을 사용하므로 전체 보존 (라이브러리 consumer rules 와 동일)
-keep class de.blinkt.openvpn.** { *; }
-keep class net.openvpn.ovpn3.** { *; }
-dontwarn de.blinkt.openvpn.**
-dontwarn net.openvpn.ovpn3.**
-dontwarn org.bouncycastle.**
