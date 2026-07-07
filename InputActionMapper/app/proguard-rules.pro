# Keep Room generated implementations.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Keep the accessibility service entry point (referenced from the manifest / system).
-keep class com.inputmapper.services.** { *; }

# Kotlin coroutines / metadata.
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }
-dontwarn kotlinx.coroutines.**

# Compose keeps most of what it needs via its own consumer rules; nothing extra required.
