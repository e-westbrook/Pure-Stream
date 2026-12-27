# Keep Jellyfin Kotlin SDK & kotlinx.serialization models
-keep class org.jellyfin.sdk.model.** { *; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class org.jellyfin.sdk.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-dontwarn org.slf4j.**

# Keep AndroidX Media3 & ExoPlayer reflection hooks
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Keep Coil image loader & OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class coil.** { *; }

# Keep Android TV global search ContentProvider
-keep class com.personal.jellyfintv.data.tv.JellyfinSearchProvider { *; }
