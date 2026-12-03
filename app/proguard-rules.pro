# Keep Android manifest components & public constructors
-keep class com.geminidictation.android.MainActivity { *; }
-keep class com.geminidictation.android.service.** { *; }

# Keep @Serializable data classes, serializers, and companions intact under R8
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep,includedescriptorclasses class com.geminidictation.android.**$$serializer { *; }
-keepclassmembers class com.geminidictation.android.** {
    *** Companion;
}
-keepclasseswithmembers class com.geminidictation.android.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# OkHttp / Okio optional platform classes
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
