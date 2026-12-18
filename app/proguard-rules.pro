# Keep JNI bridge methods intact for Rust native library
-keep class com.muzrc.mydatahub.core.nativebridge.RustCore {
    *;
}

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.muzrc.mydatahub.**$$serializer { *; }
-keepclassmembers class com.muzrc.mydatahub.** {
    *** Companion;
}
-keepclasseswithmembers class com.muzrc.mydatahub.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
