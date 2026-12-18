# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Preserve @Keep classes/members and Firestore model classes used via reflection
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

-keep class com.example.data.model.** { *; }
-keepclassmembers enum com.example.data.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve Compose / Kotlin reflection safety for Credential Manager & Biometric
-dontwarn org.bouncycastle.**
-dontwarn javax.annotation.**

# Preserve Jetpack Glance ActionCallback subclasses invoked via reflection
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}

