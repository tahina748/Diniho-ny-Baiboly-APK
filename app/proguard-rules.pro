# Arovy ny classes an'ny Kotlin sy Kotlinx
-dontwarn kotlin.**
-keep class kotlin.Metadata { *; }
-keep class kotlin.coroutines.** { *; }
-keep class kotlinx.coroutines.** { *; }
-keep class kotlinx.serialization.** { *; }
-keepnames class kotlinx.serialization.internal.*

# Arovy ireo data class misy annotation
-keepattributes *Annotation*
-keep,allowobfuscation @kotlinx.serialization.Serializable class * {
    *;
}

-keepclassmembers,allowshrinking class * {
    @kotlin.jvm.JvmStatic <methods>;
}

-keepclassmembers class * {
    @kotlinx.serialization.Transient <fields>;
}

# Arovy manokana ireo data class namboarinao (Fomba matanjaka kokoa)
-keepnames class com.example.diniho_ny_baiboly.** { *; }
-dontwarn com.example.diniho_ny_baiboly.**

# Arovy ny anaran'ny Composable functions
-keepclassmembers class * {
    @androidx.compose.runtime.Composable <methods>;
}
-keep class androidx.compose.runtime.internal.ComposableLambda { *; }

# Arovy ny class-n'ny Cryptography (TENA ZAVA-DEHIBE)
-keep public class java.security.** { *; }
-keep class org.conscrypt.** { *; }