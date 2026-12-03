-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, Exceptions

# Keep all app network APIs and Serializable models intact under R8
-keep class com.professor360.app.core.model.** { *; }
-keep class com.professor360.app.core.update.AppVersionManifest** { *; }
-keep interface com.professor360.app.core.network.Professor360Api { *; }

-keep,includedescriptorclasses class *$$serializer { *; }
-keepclassmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <methods>;
}

-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
