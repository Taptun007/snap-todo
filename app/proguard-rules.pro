# Keep kotlinx.serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.example.todofromimage.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.todofromimage.** {
    kotlinx.serialization.KSerializer serializer(...);
}