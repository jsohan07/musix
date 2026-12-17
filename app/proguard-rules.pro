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
