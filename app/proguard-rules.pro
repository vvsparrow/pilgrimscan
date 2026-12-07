-keepattributes *Annotation*, InnerClasses, EnclosingMethod, Signature

-keepclassmembers class * {
    *** Companion;
}

-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,allowobfuscation,allowshrinking class * {
    @kotlinx.serialization.Serializable class *;
}

-keep class androidx.media3.exoplayer.rtsp.** { *; }
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.common.** { *; }
-keep class androidx.media3.ui.** { *; }
-dontwarn androidx.media3.**

-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn coil3.**

-keep class com.pilgrimscan.feat.discovery.model.** { *; }
-keep class com.pilgrimscan.feat.provision.model.** { *; }
-keep class com.pilgrimscan.feat.cloud.model.** { *; }
-keep class ru.pilgrimcloud.scan.discovery.** { *; }

-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}
