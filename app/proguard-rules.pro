# LDRLife R8 规则（v0.0.15 起启用混淆）
# 原则：闭源 SDK 与 JNI 组件保守 keep（正确性优先于体积）；自家代码放心混淆

# --- BouncyCastle：加密原语（X25519/Ed25519/ChaCha20），JCA provider 注册 ---
-keep class org.bouncycastle.** { *; }
-dontwarn org.bouncycastle.**

# --- SQLCipher：JNI 按类名对齐，混淆即崩 ---
-keep class net.zetetic.** { *; }
-dontwarn net.zetetic.**

# --- 高德地图：闭源 SDK，反射与 JNI 多 ---
# 3dmap 的 jar 里同时含 com.amap.** 和 com.autonavi.**（后者是真正的地图引擎，
# GLMapEngine/MapCore 等由 native 层按类名 JNI FindClass 加载）。
# v0.0.15 只 keep 了 com.amap.**，结果 R8 重命名 146 个 autonavi 类、删除 312 个，
# 一进地图页 native 找不到类 → SIGABRT 闪退。两个包必须全量 keep。
-keep class com.amap.** { *; }
-dontwarn com.amap.**
-keep class com.autonavi.** { *; }
-dontwarn com.autonavi.**

# JNI：native 方法与声明它的类名都不能动（通用保护，覆盖其余 SDK/自研 JNI）
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# 反射加载的类名（Class.forName 等入口）
-keepnames class com.amap.api.maps.** { *; }
-keepnames class com.autonavi.** { *; }

# --- kotlinx.serialization：@Serializable 类的合成 serializer 反射访问 ---
-keepclassmembers class com.mengpolar.ldrlife.** {
    *** Companion;
}
-keepclasseswithmembers class com.mengpolar.ldrlife.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.mengpolar.ldrlife.**$$serializer { *; }

# --- 保留崩溃行号（排查线上问题） ---
-keepattributes SourceFile,LineNumberTable
