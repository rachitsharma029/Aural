# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class app.aural.music.**$$serializer { *; }
-keepclassmembers class app.aural.music.** {
    *** Companion;
}
-keepclasseswithmembers class app.aural.music.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# JAudioTagger uses reflection and references desktop java.awt/javax.imageio in unused code paths
-keep class org.jaudiotagger.** { *; }
-dontwarn org.jaudiotagger.**
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-dontwarn javax.swing.**
-dontwarn java.beans.**

# Media3 / Guava
-dontwarn com.google.common.**
-dontwarn org.checkerframework.**
-dontwarn com.google.errorprone.**
-keep class androidx.media3.** { *; }

# Room entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Preserve widget receivers
-keep class app.aural.music.widget.** { *; }
