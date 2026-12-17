# Musix Proguard / R8 Rules
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Keep domain models and serialized data classes
-keep class com.musix.app.data.model.** { *; }
-keep class com.musix.app.data.preferences.ThemeMode { *; }

# Keep Coroutines internal FastServiceLoader / MainDispatcherFactory
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.flow.**

# Keep line numbers & source file for Play Console stack trace deobfuscation
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Fix lifecycle-runtime-compose 2.8.x + Compose 1.6.x R8 reflection lookup for LocalLifecycleOwner
-keep public class androidx.compose.ui.platform.AndroidCompositionLocals_androidKt {
    public static androidx.compose.runtime.ProvidableCompositionLocal getLocalLifecycleOwner();
}
