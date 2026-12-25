# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses, Signature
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

# Android app entry points & components
-keep class app.aural.music.AuralApp { *; }
-keep class app.aural.music.MainActivity { *; }
-keep class app.aural.music.playback.AuralMediaService { *; }
-keep class app.aural.music.widget.** { *; }
-keep class androidx.media3.session.MediaButtonReceiver { *; }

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

# Room entities & generated implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class app.aural.music.data.db.**_Impl { *; }
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**
