# ProGuard rules for Universal TV Remote
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.bouncycastle.**
-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-keep class org.bouncycastle.** { *; }
-keep class com.example.kodakremote.** { *; }
