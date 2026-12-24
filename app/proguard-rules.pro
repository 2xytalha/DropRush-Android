# Keep kotlinx.serialization serializers for save/progress schemas
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.talhaates.droprush.core.**$$serializer { *; }
-keepclassmembers class com.talhaates.droprush.core.** {
    *** Companion;
}
-keepclasseswithmembers class com.talhaates.droprush.core.** {
    kotlinx.serialization.KSerializer serializer(...);
}
# Keep JBox2D classes intact
-keep class org.jbox2d.** { *; }
# Keep WorkManager ReminderWorker instantiated via reflection
-keep class com.talhaates.droprush.services.ReminderWorker { *; }
