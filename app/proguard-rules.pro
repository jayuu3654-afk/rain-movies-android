# Rain Movies Android — R8 / ProGuard Rules

# Preserve data & domain models for clean stack traces & reflection safety
-keep class com.rainmovies.app.data.model.** { *; }
-keep class com.rainmovies.domain.model.** { *; }
-keep class com.rainmovies.core.** { *; }

# WebView JS / ChromeClient safety
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Media3 ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Coil
-dontwarn coil.**
-keep class coil.util.** { *; }

# Coroutines
-dontwarn kotlinx.coroutines.**
