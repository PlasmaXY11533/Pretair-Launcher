# Keep kotlinx.serialization generated serializers for data and system DTOs
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.pretair.launcher.data.**$$serializer { *; }
-keepclassmembers class com.pretair.launcher.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.pretair.launcher.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.pretair.launcher.data.** { *; }

-keep,includedescriptorclasses class com.pretair.launcher.system.**$$serializer { *; }
-keepclassmembers class com.pretair.launcher.system.** {
    *** Companion;
}
-keepclasseswithmembers class com.pretair.launcher.system.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.pretair.launcher.system.*Dto* { *; }
-keep class com.pretair.launcher.system.OculusDb* { *; }
