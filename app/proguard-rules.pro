# Keep JavaScript bridge methods for WebCatalog and OnlineRadioPlayerScreen
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Room database & generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Media3 / ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Coil
-dontwarn coil.**
-keep class coil.util.** { *; }

# Compose & Kotlin metadata
-keepattributes *Annotation*
-keepclassmembers class * {
    @androidx.compose.runtime.Immutable <methods>;
}
