# The Xposed API is compileOnly: the framework provides it at runtime.
-dontwarn io.github.libxposed.**

# Mochi 0.3.0's default palette generator references MaterialKolor 4.x.
# AppMochiTheme supplies explicit MIUIX colors with MaterialKolor 6.x.
# Remove these exceptions when Mochi no longer references the legacy scheme.
-dontwarn com.materialkolor.scheme.DynamicScheme
-dontwarn com.materialkolor.scheme.DynamicScheme$Platform

-adaptresourcefilecontents META-INF/xposed/java_init.list
-keep,allowoptimization,allowobfuscation public class * extends io.github.libxposed.api.XposedModule {
    public <init>();
}

# Root app_process starts this read-only preview helper by its binary name.
-keep class top.lucas04.hyperchanger.CcPreviewMediaRoot { *; }

# Standalone injected entry for solidified com.miui.home APK.
-keep class top.lucas04.hyperchanger.hyperpatch.HomeSolidifierEntry { *; }

# Separate native search paths for optional runtimes. Keep the child loader
# implementations and the public interfaces shared with the app loader.
-keep class top.lucas04.hyperchanger.OcrBridge { *; }
-keep class top.lucas04.hyperchanger.HeifBridge { *; }
-keep interface top.lucas04.hyperchanger.OcrFactory { *; }
-keep interface top.lucas04.hyperchanger.OcrSession { *; }
-keep interface top.lucas04.hyperchanger.HeifDecoder { *; }
-keep class com.googlecode.tesseract.** { *; }
-keep class com.googlecode.leptonica.** { *; }
-keep class com.radzivon.bartoshyk.avif.** { *; }
