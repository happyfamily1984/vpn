# OpenVPN 엔진은 AIDL·JNI·리플렉션을 사용하므로 전체 보존 (라이브러리 consumer rules 와 동일)
-keep class de.blinkt.openvpn.** { *; }
-keep class net.openvpn.ovpn3.** { *; }
-dontwarn de.blinkt.openvpn.**
-dontwarn net.openvpn.ovpn3.**
-dontwarn org.bouncycastle.**

# WorkManager(광고 SDK 가 사용)는 Room DB 구현 클래스를 리플렉션으로 생성한다.
# 기본 생성자가 지워지면 앱 시작 즉시 종료되므로 반드시 보존.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class androidx.work.** { <init>(...); }
