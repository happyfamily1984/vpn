# OpenVPN 엔진: JNI/SWIG 및 AIDL 에서 리플렉션으로 접근하는 클래스 보존
-keep class de.blinkt.openvpn.** { *; }
-keep class net.openvpn.ovpn3.** { *; }
-keep class org.spongycastle.** { *; }
-dontwarn de.blinkt.openvpn.**
-dontwarn net.openvpn.ovpn3.**
