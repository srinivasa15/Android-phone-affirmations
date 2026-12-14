# Add project specific ProGuard rules here.
-keepattributes *Annotation*
-keepattributes SourceFile,LineNumberTable
-keep class com.affirmations.** { *; }
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
