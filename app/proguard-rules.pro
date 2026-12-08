# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
-renamesourcefileattribute SourceFile

-keep class com.example.data.models.** { *; }
-keep class com.example.data.database.** { *; }
-keep class com.example.ui.navigation.** { *; }
-keepclassmembers class com.example.ui.navigation.** { *; }

-keepclassmembers public class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}

-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# Kotlinx Serialization
-keepattributes *Annotation*,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
    @kotlinx.serialization.Serializable <methods>;
}
-keepclasseswithmembers class * {
    @kotlinx.serialization.Serializable <init>(...);
}
-keepclassmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class * extends kotlinx.serialization.KSerializer {
    <fields>;
    <methods>;
}
-keep class kotlinx.serialization.** { *; }
-dontwarn kotlinx.serialization.**

# Google Play Billing Library
-keep class com.android.billingclient.api.** { *; }
-dontwarn com.android.billingclient.api.**
-keep class com.example.data.billing.** { *; }



