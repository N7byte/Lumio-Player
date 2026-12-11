# Keep Media3, Room, Coroutines, and Kotlin Serialization classes
-keepattributes *Annotation*
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class * extends com.squareup.okhttp3.ResponseBody
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-dontwarn androidx.media3.**
-keep class androidx.media3.** { *; }
-keep class com.example.data.local.** { *; }
