# ToBeVPN ProGuard Rules

# Keep line numbers for crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# libv2ray (Go/gomobile bindings)
-keep class libv2ray.** { *; }
-keep class go.** { *; }

# Retrofit
-keepattributes Signature
-keepattributes *Annotation*
# Retrofit creates these service interfaces through java.lang.reflect.Proxy.
# Keep their identity and annotated methods stable under R8 full-mode; otherwise
# a minified release can fail with ClassCastException in Retrofit.create().
-keep interface com.tobevpn.app.data.remote.*Api { *; }
-keep class com.tobevpn.app.data.remote.dto.** { *; }
-keep class com.tobevpn.app.data.remote.ExchangeRateResponse { *; }
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**

# Gson
-keep class com.google.gson.** { *; }
-keepattributes *Annotation*

# Room
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Kotlin Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }

# Coroutines
-dontwarn kotlinx.coroutines.**

# Hilt
-dontwarn dagger.hilt.**

# ML Kit Code Scanner
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_code_scanner.** { *; }

# SQLCipher
-keep class net.zetetic.database.** { *; }

# Strip normal log calls from release to prevent accidental PII / endpoint
# leaks. SafeDiagnostics deliberately uses Log.println for curated messages
# that contain only an operation label and exception class.
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
}

# Router section: JSch loads its algorithms by class name, and they use
# BouncyCastle's lightweight API.
-keep class com.jcraft.jsch.** { *; }
-dontwarn com.jcraft.jsch.**
-keep class org.bouncycastle.math.ec.rfc7748.** { *; }
-keep class org.bouncycastle.math.ec.rfc8032.** { *; }
-keep class org.bouncycastle.crypto.** { *; }
-dontwarn org.bouncycastle.**

# Play In-App Review (review-ktx 2.0.2) refers to an annotation from
# play-services-basement that is not on the classpath; it has no runtime use.
-dontwarn com.google.android.gms.common.annotation.NoNullnessRewrite
