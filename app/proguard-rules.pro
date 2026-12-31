# Add project specific ProGuard rules here.
# Keep Media3 / ExoPlayer classes and reflection metadata
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
-keep class io.github.anilbeesetti.nextlib.** { *; }
-dontwarn io.github.anilbeesetti.nextlib.**

# Keep OkHttp & Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes Signature,InnerClasses,EnclosingMethod,AnnotationDefault,*Annotation*

# Keep Coil image loader
-dontwarn coil.**
-keep class coil.** { *; }

# Keep DataStore preferences
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Preserve line numbers for clean crash diagnostics
-keepattributes SourceFile,LineNumberTable
