# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Keep youtubedl-android and FFmpeg wrapper library classes (use JNI)
-keep class com.yausername.youtubedl_android.** { *; }
-keep class com.yausername.ffmpeg.** { *; }

# Keep Room generated database implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class com.zelloD.data.** { *; }

# Keep Moshi models and classes using reflection
-keep class * {
    @com.squareup.moshi.Json class *;
    @com.squareup.moshi.JsonQualifier class *;
}
-keepclassmembers class * {
    @com.squareup.moshi.Json class *;
}
-keep class com.zelloD.ui.** { *; }

# Ignore warnings for optional/missing JSE/TLS/Jackson classes in dependencies
-dontwarn okhttp3.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn java.beans.**
-dontwarn com.fasterxml.jackson.**
-dontwarn org.tukaani.xz.**
-dontwarn org.apache.commons.compress.**

# Keep Apache Commons Compress classes for reflection and dynamic loading
-keep class org.apache.commons.compress.** { *; }

# youtubedl-android parses yt-dlp's JSON (video info, formats) with Jackson via reflection
-keep class com.fasterxml.jackson.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
