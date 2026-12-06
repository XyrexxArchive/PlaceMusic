# PlaceMusic ProGuard rules

# NewPipeExtractor uses reflection-heavy model classes
-keep class org.schabi.newpipe.extractor.** { *; }
-dontwarn org.schabi.newpipe.extractor.**

# OkHttp platform warnings
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Rhino (transitive dep of NewPipeExtractor) references Java desktop APIs
# (java.beans, javax.script) that don't exist on Android; the JS-engine paths
# that use them are never exercised on-device, so suppressing is safe.
-dontwarn java.beans.**
-dontwarn javax.script.**

# Coil
-dontwarn coil.**

# Keep JNI bridge symbols for place_core
-keepclasseswithmembernames class com.dapskikir.placemusic.data.native.PlaceNativeCore {
    native <methods>;
}
