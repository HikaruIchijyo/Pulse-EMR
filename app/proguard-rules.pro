# Pulse EMR - keep Room/DataStore/Compose generated bits minimal
-keepattributes SourceFile,LineNumberTable
-dontobfuscate

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers class * {
    @androidx.room.* <methods>;
}

# Keep data models used by Room/reflective access
-keep class com.pulse.emr.data.** { *; }

# Kotlin metadata
-keep class kotlin.Metadata { *; }

# Suppress warnings for optional libs
-dontwarn javax.annotation.**
-dontwarn org.jetbrains.annotations.**
