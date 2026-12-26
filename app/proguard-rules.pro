# Keep kotlinx.serialization generated serializers
-keepattributes *Annotation*, InnerClasses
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
