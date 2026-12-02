# LDRLife R8 规则（v0.0.15 起启用混淆）
# 原则：闭源 SDK 与 JNI 组件保守 keep（正确性优先于体积）；自家代码放心混淆

# --- BouncyCastle：加密原语（X25519/Ed25519/ChaCha20），JCA provider 注册 ---
-keep class org.bouncycastle.** { *; }
-dontwarn org.bouncycastle.**

# --- SQLCipher：JNI 按类名对齐，混淆即崩 ---
-keep class net.zetetic.** { *; }
-dontwarn net.zetetic.**

# --- 高德地图：闭源 SDK，反射与 JNI 多 ---
-keep class com.amap.** { *; }
-dontwarn com.amap.**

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
