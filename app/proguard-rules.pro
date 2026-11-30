# PlaceMusic ProGuard rules

# NewPipeExtractor uses reflection-heavy model classes
-keep class org.schabi.newpipe.extractor.** { *; }
-dontwarn org.schabi.newpipe.extractor.**

# OkHttp platform warnings
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Coil
-dontwarn coil.**

# Keep JNI bridge symbols for place_core
-keepclasseswithmembernames class com.dapskikir.placemusic.data.native.PlaceNativeCore {
    native <methods>;
}
