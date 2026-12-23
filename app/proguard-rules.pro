# FunChat R8 release optimization rules (narrow & safe for JSON, OkHttp, Crypto, DataStore)

# Preserve FunChat models & enums used with JSONObject codecs and Backup/Restore
-keep class com.example.model.** { *; }
-keepclassmembers enum com.example.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve sync DTOs, data layer & crypto envelopes
-keep class com.example.network.** { *; }
-keep class com.example.security.** { *; }
-keep class com.example.data.** { *; }
-keep class com.example.ui.FunChatUiState { *; }

# Keep coroutines & JCE crypto safely under aggressive R8 optimization
-keep class kotlinx.coroutines.** { *; }
-keep class javax.crypto.** { *; }

# Keep org.json safely
-keep class org.json.** { *; }

# Suppress harmless optional warnings from OkHttp / platform reflection
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Preserve source lines for readable crash reports without inflating APK
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
